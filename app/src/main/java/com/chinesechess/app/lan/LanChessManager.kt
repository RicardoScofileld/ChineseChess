package com.chinesechess.app.lan

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.chinesechess.app.engine.Side
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

data class DiscoveredRoom(
    val serviceName: String,
    val hostIp: String,
    val port: Int
)

sealed class LanState {
    data object Idle : LanState()
    data class Hosting(val localIp: String, val port: Int, val hostSide: Side) : LanState()
    data class Connecting(val target: String) : LanState()
    data class Connected(val peerName: String, val localSide: Side) : LanState()
    data class Error(val message: String) : LanState()
}

class LanChessManager(context: Context) {
    private val nsdManager: NsdManager? =
        runCatching { context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager }.getOrNull()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<LanState>(LanState.Idle)
    val state: StateFlow<LanState> = _state.asStateFlow()

    private val _discoveredRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _discoveredRooms.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<LanMessage>(extraBufferCapacity = 32)
    val incomingMessages: SharedFlow<LanMessage> = _incomingMessages.asSharedFlow()

    private var serverSocket: ServerSocket? = null
    private var activeSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private var ioJob: Job? = null

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val resolveQueue = ConcurrentLinkedQueue<NsdServiceInfo>()
    private val isResolving = AtomicBoolean(false)

    companion object {
        private const val SERVICE_TYPE = "_chinesechess._tcp."
        private const val SERVICE_NAME_PREFIX = "Xiangqi-"
    }

    fun startHosting(playerName: String, hostSide: Side) {
        disconnect()
        val safeName = playerName.trim().ifBlank { "房主" }
        ioJob = scope.launch {
            runCatching {
                val ss = ServerSocket(0)
                serverSocket = ss
                val port = ss.localPort
                val ip = getLocalIpv4Address() ?: "未知 IP"
                _state.value = LanState.Hosting(ip, port, hostSide)
                registerService(safeName, port)

                val client = ss.accept()
                unregisterService()
                activeSocket = client
                val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                val out = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))
                writer = out

                // Send host Hello immediately
                writeLineLocked(out, LanProtocol.encode(LanMessage.Hello(safeName, hostSide)))

                // Read peer Hello
                val helloLine = reader.readLine()
                val peerName = (helloLine?.let { LanProtocol.decode(it) } as? LanMessage.Hello)?.playerName ?: "对手"
                _state.value = LanState.Connected(peerName, hostSide)

                readLoop(reader)
            }.onFailure { e ->
                if (_state.value !is LanState.Idle) {
                    _state.value = LanState.Error("创建房间失败：${e.localizedMessage ?: "连接中断"}")
                }
            }
        }
    }

    fun joinRoom(ip: String, port: Int, playerName: String) {
        val trimmedIp = ip.trim()
        if (trimmedIp.isEmpty() || port !in 1..65535) {
            _state.value = LanState.Error("请输入有效的 IP 地址和端口")
            return
        }
        disconnect()
        val safeName = playerName.trim().ifBlank { "棋友" }
        _state.value = LanState.Connecting("$trimmedIp:$port")
        ioJob = scope.launch {
            runCatching {
                val sock = Socket()
                sock.connect(InetSocketAddress(trimmedIp, port), 5000)
                activeSocket = sock
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val out = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                writer = out

                // Read host Hello first to learn host side
                val helloLine = reader.readLine()
                val hostHello = helloLine?.let { LanProtocol.decode(it) } as? LanMessage.Hello
                    ?: throw IllegalStateException("未收到房主握手信息")
                val localSide = hostHello.hostSide.opposite()

                // Reply with guest Hello
                writeLineLocked(out, LanProtocol.encode(LanMessage.Hello(safeName, localSide)))
                _state.value = LanState.Connected(hostHello.playerName, localSide)

                readLoop(reader)
            }.onFailure { e ->
                if (_state.value !is LanState.Idle) {
                    _state.value = LanState.Error("连接失败：${e.localizedMessage ?: "无法连接房主"}")
                }
            }
        }
    }

    fun send(msg: LanMessage) {
        val out = writer ?: return
        val line = LanProtocol.encode(msg)
        scope.launch {
            runCatching {
                writeLineLocked(out, line)
            }
        }
    }

    @Synchronized
    private fun writeLineLocked(out: BufferedWriter, line: String) {
        out.write(line)
        out.newLine()
        out.flush()
    }

    private suspend fun readLoop(reader: BufferedReader) {
        try {
            while (true) {
                val line = reader.readLine() ?: break
                val msg = LanProtocol.decode(line) ?: continue
                _incomingMessages.emit(msg)
                if (msg is LanMessage.Bye) break
            }
        } finally {
            if (_state.value is LanState.Connected) {
                _incomingMessages.emit(LanMessage.Bye)
            }
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        val mgr = nsdManager ?: return
        _discoveredRooms.value = emptyList()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType == SERVICE_TYPE && service.serviceName.startsWith(SERVICE_NAME_PREFIX)) {
                    resolveQueue.add(service)
                    processNextResolve()
                }
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                _discoveredRooms.update { list -> list.filterNot { it.serviceName == service.serviceName } }
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { mgr.stopServiceDiscovery(this) }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discoveryListener = listener
        runCatching {
            mgr.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    @Suppress("DEPRECATION")
    private fun processNextResolve() {
        val mgr = nsdManager ?: return
        if (!isResolving.compareAndSet(false, true)) return
        val next = resolveQueue.poll() ?: run {
            isResolving.set(false)
            return
        }
        runCatching {
            mgr.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    isResolving.set(false)
                    processNextResolve()
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val hostIp = serviceInfo.host?.hostAddress
                    val port = serviceInfo.port
                    if (!hostIp.isNullOrBlank() && port > 0) {
                        val room = DiscoveredRoom(serviceInfo.serviceName, hostIp, port)
                        _discoveredRooms.update { list ->
                            (list.filterNot { it.serviceName == room.serviceName } + room)
                        }
                    }
                    isResolving.set(false)
                    processNextResolve()
                }
            })
        }.onFailure {
            isResolving.set(false)
            processNextResolve()
        }
    }

    fun stopDiscovery() {
        resolveQueue.clear()
        isResolving.set(false)
        discoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListener = null
    }

    private fun registerService(playerName: String, port: Int) {
        val mgr = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = SERVICE_NAME_PREFIX + playerName.take(12)
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {}
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(arg0: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching {
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterService() {
        registrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        registrationListener = null
    }

    fun disconnect(sendBye: Boolean = false) {
        if (sendBye) {
            runCatching {
                writer?.let { out ->
                    writeLineLocked(out, LanProtocol.encode(LanMessage.Bye))
                }
            }
        }
        unregisterService()
        stopDiscovery()
        ioJob?.cancel()
        ioJob = null
        runCatching { writer?.close() }
        writer = null
        runCatching { activeSocket?.close() }
        activeSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.value = LanState.Idle
    }

    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in Collections.list(intf.inetAddresses)) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress
                        if (!ip.isNullOrBlank()) return ip
                    }
                }
            }
            null
        }.getOrNull()
    }
}
