package com.chinesechess.app.lan

import com.chinesechess.app.engine.Side
import org.json.JSONObject

sealed class LanMessage {
    data class Hello(val playerName: String, val hostSide: Side) : LanMessage()
    data class MoveMsg(val coord: String) : LanMessage()
    data object Resign : LanMessage()
    data object DrawOffer : LanMessage()
    data class DrawResponse(val accepted: Boolean) : LanMessage()
    data object UndoRequest : LanMessage()
    data class UndoResponse(val accepted: Boolean) : LanMessage()
    data object RestartRequest : LanMessage()
    data class RestartResponse(val accepted: Boolean) : LanMessage()
    data object Bye : LanMessage()
}

object LanProtocol {
    fun encode(msg: LanMessage): String {
        val obj = JSONObject()
        when (msg) {
            is LanMessage.Hello -> {
                obj.put("t", "HELLO")
                obj.put("name", msg.playerName)
                obj.put("hostSide", msg.hostSide.name)
            }
            is LanMessage.MoveMsg -> {
                obj.put("t", "MOVE")
                obj.put("c", msg.coord)
            }
            is LanMessage.Resign -> obj.put("t", "RESIGN")
            is LanMessage.DrawOffer -> obj.put("t", "DRAW_OFFER")
            is LanMessage.DrawResponse -> {
                obj.put("t", "DRAW_RESP")
                obj.put("ok", msg.accepted)
            }
            is LanMessage.UndoRequest -> obj.put("t", "UNDO_REQ")
            is LanMessage.UndoResponse -> {
                obj.put("t", "UNDO_RESP")
                obj.put("ok", msg.accepted)
            }
            is LanMessage.RestartRequest -> obj.put("t", "RESTART_REQ")
            is LanMessage.RestartResponse -> {
                obj.put("t", "RESTART_RESP")
                obj.put("ok", msg.accepted)
            }
            is LanMessage.Bye -> obj.put("t", "BYE")
        }
        return obj.toString()
    }

    fun decode(line: String): LanMessage? {
        return runCatching {
            val obj = JSONObject(line)
            when (obj.getString("t")) {
                "HELLO" -> LanMessage.Hello(
                    playerName = obj.optString("name", "对手").ifBlank { "对手" },
                    hostSide = runCatching { Side.valueOf(obj.getString("hostSide")) }.getOrDefault(Side.RED)
                )
                "MOVE" -> LanMessage.MoveMsg(obj.getString("c"))
                "RESIGN" -> LanMessage.Resign
                "DRAW_OFFER" -> LanMessage.DrawOffer
                "DRAW_RESP" -> LanMessage.DrawResponse(obj.optBoolean("ok", false))
                "UNDO_REQ" -> LanMessage.UndoRequest
                "UNDO_RESP" -> LanMessage.UndoResponse(obj.optBoolean("ok", false))
                "RESTART_REQ" -> LanMessage.RestartRequest
                "RESTART_RESP" -> LanMessage.RestartResponse(obj.optBoolean("ok", false))
                "BYE" -> LanMessage.Bye
                else -> null
            }
        }.getOrNull()
    }
}
