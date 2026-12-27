package com.chinesechess.app.engine

import kotlin.math.abs

object ChineseNotation {
    private val RED_NUMERALS = arrayOf("", "一", "二", "三", "四", "五", "六", "七", "八", "九")

    private fun formatFile(col: Int, side: Side): String {
        return if (side == Side.RED) {
            RED_NUMERALS[9 - col]
        } else {
            (col + 1).toString()
        }
    }

    private fun formatNum(n: Int, side: Side): String {
        return if (side == Side.RED) {
            if (n in 1..9) RED_NUMERALS[n] else n.toString()
        } else {
            n.toString()
        }
    }

    fun formatMove(boardBefore: BoardState, move: Move): String {
        val piece = boardBefore.pieceAt(move.from) ?: return move.toCoordString()
        val side = piece.side
        val type = piece.type
        val char = piece.label

        val fromCol = move.from.col
        val fromRow = move.from.row
        val toCol = move.to.col
        val toRow = move.to.row

        // Check same-file identical pieces for disambiguation
        val sameColRows = mutableListOf<Int>()
        for (r in 0..9) {
            val p = boardBefore.pieceAt(r, fromCol)
            if (p == piece) sameColRows.add(r)
        }

        val prefixAndName: String = if (sameColRows.size <= 1) {
            char + formatFile(fromCol, side)
        } else {
            // Sort front-to-back relative to side (Red: smaller row is front; Black: larger row is front)
            val ordered = if (side == Side.RED) sameColRows.sorted() else sameColRows.sortedDescending()
            val idx = ordered.indexOf(fromRow)
            when (ordered.size) {
                2 -> {
                    val posLabel = if (idx == 0) "前" else "后"
                    posLabel + char
                }
                3 -> {
                    val posLabel = when (idx) {
                        0 -> "前"
                        1 -> "中"
                        else -> "后"
                    }
                    posLabel + char
                }
                else -> {
                    formatNum(idx + 1, side) + char
                }
            }
        }

        val dr = toRow - fromRow
        val action: String
        val target: String

        if (dr == 0) {
            action = "平"
            target = formatFile(toCol, side)
        } else {
            val isForward = if (side == Side.RED) dr < 0 else dr > 0
            action = if (isForward) "进" else "退"
            val isDiagonalPiece = type == PieceType.HORSE ||
                type == PieceType.ELEPHANT ||
                type == PieceType.ADVISOR
            target = if (isDiagonalPiece) {
                formatFile(toCol, side)
            } else {
                formatNum(abs(dr), side)
            }
        }

        return prefixAndName + action + target
    }

    fun exportGameText(
        title: String,
        initialFen: String,
        currentFen: String,
        records: List<MoveRecord>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("【中国象棋棋谱】$title")
        sb.appendLine("初始局面 FEN: $initialFen")
        sb.appendLine("当前局面 FEN: $currentFen")
        sb.appendLine("共 ${records.size} 步（${(records.size + 1) / 2} 回合）")
        sb.appendLine()
        if (records.isEmpty()) {
            sb.appendLine("（尚未落子）")
        } else {
            val rounds = records.chunked(2)
            rounds.forEachIndexed { idx, pair ->
                val red = pair[0].notation + if (pair[0].gaveCheck) "!" else ""
                if (pair.size > 1) {
                    val black = pair[1].notation + if (pair[1].gaveCheck) "!" else ""
                    sb.appendLine("${idx + 1}. $red  $black")
                } else {
                    sb.appendLine("${idx + 1}. $red")
                }
            }
        }
        return sb.toString().trimEnd()
    }
}
