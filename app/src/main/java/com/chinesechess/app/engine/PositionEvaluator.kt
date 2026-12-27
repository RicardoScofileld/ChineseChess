package com.chinesechess.app.engine

/**
 * Lightweight static position evaluator from Red's perspective for the UI evaluation bar.
 * Positive values favor Red; negative values favor Black (units roughly in centipawns).
 */
object PositionEvaluator {

    private val PST_SOLDIER_RED = intArrayOf(
        0, 3, 6, 9, 12, 9, 6, 3, 0,
        18, 36, 56, 80, 120, 80, 56, 36, 18,
        14, 26, 42, 60, 80, 60, 42, 26, 14,
        10, 20, 30, 34, 40, 34, 30, 20, 10,
        6, 12, 18, 18, 20, 18, 18, 12, 6,
        2, 0, 8, 0, 8, 0, 8, 0, 2,
        0, 0, -2, 0, 4, 0, -2, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0
    )

    private val PST_HORSE_RED = intArrayOf(
        4, 8, 16, 12, 4, 12, 16, 8, 4,
        4, 10, 28, 16, 8, 16, 28, 10, 4,
        12, 14, 16, 20, 18, 20, 16, 14, 12,
        8, 24, 18, 24, 20, 24, 18, 24, 8,
        6, 16, 14, 18, 16, 18, 14, 16, 6,
        4, 12, 16, 14, 12, 14, 16, 12, 4,
        2, 6, 8, 6, 10, 6, 8, 6, 2,
        4, 2, 8, 8, 4, 8, 8, 2, 4,
        0, 2, 4, 4, -2, 4, 4, 2, 0,
        0, -4, 0, 0, 0, 0, 0, -4, 0
    )

    private val PST_CHARIOT_RED = intArrayOf(
        14, 14, 12, 18, 16, 18, 12, 14, 14,
        16, 20, 18, 24, 26, 24, 18, 20, 16,
        12, 12, 12, 18, 18, 18, 12, 12, 12,
        12, 18, 16, 22, 22, 22, 16, 18, 12,
        12, 14, 12, 18, 18, 18, 12, 14, 12,
        12, 16, 14, 20, 20, 20, 14, 16, 12,
        6, 10, 8, 14, 14, 14, 8, 10, 6,
        4, 8, 6, 14, 12, 14, 6, 8, 4,
        8, 4, 8, 16, 8, 16, 8, 4, 8,
        -2, 10, 6, 14, 12, 14, 6, 10, -2
    )

    private val PST_CANNON_RED = intArrayOf(
        6, 4, 0, -10, -12, -10, 0, 4, 6,
        2, 2, 0, -4, -14, -4, 0, 2, 2,
        2, 2, 0, -10, -8, -10, 0, 2, 2,
        0, 0, -2, 4, 10, 4, -2, 0, 0,
        0, 0, 0, 2, 8, 2, 0, 0, 0,
        -2, 0, 4, 2, 6, 2, 4, 0, -2,
        0, 0, 0, 2, 4, 2, 0, 0, 0,
        4, 0, 8, 6, 10, 6, 8, 0, 4,
        0, 2, 4, 6, 6, 6, 4, 2, 0,
        0, 0, 2, 6, 6, 6, 2, 0, 0
    )

    fun evaluateForRed(board: BoardState): Int {
        var score = 0
        for (i in 0 until 90) {
            val piece = board.cells[i] ?: continue
            if (piece.type == PieceType.GENERAL) continue
            val row = i / 9
            val col = i % 9
            val redIdx = if (piece.side == Side.RED) i else (9 - row) * 9 + col
            val base = piece.type.materialValue
            val bonus = when (piece.type) {
                PieceType.SOLDIER -> PST_SOLDIER_RED[redIdx]
                PieceType.HORSE -> PST_HORSE_RED[redIdx]
                PieceType.CHARIOT -> PST_CHARIOT_RED[redIdx]
                PieceType.CANNON -> PST_CANNON_RED[redIdx]
                PieceType.ADVISOR -> if (col == 4) 12 else 6
                PieceType.ELEPHANT -> if (col == 4) 10 else 6
                PieceType.GENERAL -> 0
            }
            val value = base + bonus
            score += if (piece.side == Side.RED) value else -value
        }
        return score
    }
}
