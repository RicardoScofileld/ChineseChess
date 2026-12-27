package com.chinesechess.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.engine.Side
import com.chinesechess.app.lan.DiscoveredRoom
import com.chinesechess.app.lan.LanState
import com.chinesechess.app.ui.theme.LocalBoardPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanLobbyScreen(
    lanState: LanState,
    discoveredRooms: List<DiscoveredRoom>,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onHostRoom: (playerName: String, hostSide: Side) -> Unit,
    onJoinRoom: (ip: String, port: Int, playerName: String) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalBoardPalette.current
    var playerName by remember { mutableStateOf("棋友") }
    var hostSide by remember { mutableStateOf(Side.RED) }
    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onStartDiscovery()
        onDispose { onStopDiscovery() }
    }

    Scaffold(
        containerColor = palette.appBg,
        topBar = {
            TopAppBar(
                title = { Text("局域网联机", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.topBarBg,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        onCancel()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onStartDiscovery) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新房间")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hint banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = palette.goldAccent.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "请确保两台手机连接同一 Wi-Fi 或同一手机热点，免服务器直连对弈。",
                        fontSize = 12.sp,
                        color = palette.textPrimary
                    )
                }
            }

            // Player nickname
            OutlinedTextField(
                value = playerName,
                onValueChange = { playerName = it },
                label = { Text("我的昵称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Current status banner if hosting / connecting / error
            when (lanState) {
                is LanState.Hosting -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.secondaryAccent.copy(alpha = 0.15f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.secondaryAccent)
                                Spacer(Modifier.width(8.dp))
                                Text("等待对手加入…", fontWeight = FontWeight.Bold, color = palette.secondaryAccent)
                            }
                            Text(
                                "本机地址：${lanState.localIp}   端口：${lanState.port}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                "对方可在下方列表点击加入，或手动输入上述 IP 与端口。",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                            OutlinedButton(onClick = onCancel) { Text("取消建房") }
                        }
                    }
                }
                is LanState.Connecting -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.secondaryAccent.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("正在连接 ${lanState.target} …", color = palette.textPrimary, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = onCancel) { Text("取消") }
                        }
                    }
                }
                is LanState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.primaryAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            lanState.message,
                            color = palette.primaryAccent,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                else -> {}
            }

            // Host room card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = palette.cardBg)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("创建房间", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = hostSide == Side.RED,
                            onClick = { hostSide = Side.RED },
                            label = { Text("房主执红（先手）") }
                        )
                        FilterChip(
                            selected = hostSide == Side.BLACK,
                            onClick = { hostSide = Side.BLACK },
                            label = { Text("房主执黑（后手）") }
                        )
                    }
                    Button(
                        onClick = { onHostRoom(playerName, hostSide) },
                        enabled = lanState !is LanState.Hosting && lanState !is LanState.Connecting,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                    ) {
                        Text("创建局域网房间")
                    }
                }
            }

            // Join room card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = palette.cardBg)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("加入房间", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.textPrimary)

                    if (discoveredRooms.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.chipBg)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("暂未发现附近房间（点击右上角刷新，或下方手动输入）", fontSize = 12.sp, color = palette.textSecondary)
                        }
                    } else {
                        discoveredRooms.forEach { room ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.chipBg)
                                    .clickable { onJoinRoom(room.hostIp, room.port, playerName) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.serviceName.removePrefix("Xiangqi-"), fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text("${room.hostIp}:${room.port}", fontSize = 11.sp, color = palette.textSecondary)
                                }
                                Text("加入", color = palette.secondaryAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)
                    Text("手动直连（当路由器屏蔽组播时使用）", fontSize = 12.sp, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualIp,
                            onValueChange = { manualIp = it },
                            label = { Text("IP 地址") },
                            placeholder = { Text("192.168.1.x") },
                            singleLine = true,
                            modifier = Modifier.weight(1.7f)
                        )
                        OutlinedTextField(
                            value = manualPort,
                            onValueChange = { manualPort = it.filter { ch -> ch.isDigit() } },
                            label = { Text("端口") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val p = manualPort.toIntOrNull() ?: 0
                            onJoinRoom(manualIp, p, playerName)
                        },
                        enabled = manualIp.isNotBlank() && manualPort.isNotBlank() && lanState !is LanState.Connecting,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
                    ) {
                        Text("连接房主")
                    }
                }
            }
        }
    }
}
