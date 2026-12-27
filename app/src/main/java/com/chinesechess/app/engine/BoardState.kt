package com.chinesechess.app.engine

object Zobrist {
    // 14 piece indices (0..6 RED, 7..13 BLACK) x 90 squares
    val pieceKeys: Array<LongArray> = Array(14) { LongArray(90) }
    val sideKey: Long

    init {
        var state = 0x9E3779B97F4A7C15UL
        fun nextLong(): Long {
            state += 0x9E3779B97F4A7C15UL
            var z = state
            z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9UL
            z = (z xor (z shr 27)) * 0x94D049BB133111EBUL
            z = z xor (z shr 31)
            return z.toLong()
        }
        for (p in 0 until 14) {
            for (sq in 0 until 90) {
                pieceKeys[p][sq] = nextLong()
            }
        }
        sideKey = nextLong()
    }

    fun pieceIndex(piece: Piece): Int {
        val base = if (piece.side == Side.RED) 0 else 7
        return base + piece.type.ordinal
    }

    fun computeHash(board: BoardState): Long {
        var hash = 0L
        for (i in 0 until 90) {
            val p = board.cells[i]
            if (p != null) {
                hash = hash xor pieceKeys[pieceIndex(p)][i]
            }
        }
        if (board.sideToMove == Side.BLACK) {
            hash = hash xor sideKey
        }
        return hash
    }
}

class BoardState(
    cells: Array<Piece?>,
    val sideToMove: Side = Side.RED
) {
    val cells: Array<Piece?> = if (cells.size == 90) cells.copyOf() else {
        throw IllegalArgumentException("BoardState requires exactly 90 cells, got ${cells.size}")
    }

    fun pieceAt(row: Int, col: Int): Piece? {
        if (row !in 0..9 || col !in 0..8) return null
        return cells[row * 9 + col]
    }

    fun pieceAt(pos: Pos): Piece? = pieceAt(pos.row, pos.col)

    fun withPiece(pos: Pos, piece: Piece?): BoardState {
        val next = cells.copyOf()
        next[pos.index] = piece
        return BoardState(next, sideToMove)
    }

    fun withSideToMove(side: Side): BoardState = BoardState(cells, side)

    fun applyMove(move: Move): BoardState {
        val next = cells.copyOf()
        val moving = next[move.from.index]
        next[move.from.index] = null
        next[move.to.index] = moving
        return BoardState(next, sideToMove.opposite())
    }

    fun findGeneral(side: Side): Pos? {
        val rRange = if (side == Side.RED) 7..9 else 0..2
        for (r in rRange) {
            for (c in 3..5) {
                val p = cells[r * 9 + c]
                if (p != null && p.side == side && p.type == PieceType.GENERAL) {
                    return Pos(r, c)
                }
            }
        }
        // Fallback scan for setup validation edge cases
        for (i in 0 until 90) {
            val p = cells[i]
            if (p != null && p.side == side && p.type == PieceType.GENERAL) {
                return Pos.fromIndex(i)
            }
        }
        return null
    }

    fun countPieces(piece: Piece): Int {
        var count = 0
        for (p in cells) {
            if (p == piece) count++
        }
        return count
    }

    fun pieceCounts(): Map<Piece, Int> {
        val map = mutableMapOf<Piece, Int>()
        for (p in cells) {
            if (p != null) map[p] = (map[p] ?: 0) + 1
        }
        return map
    }

    fun zobristHash(): Long = Zobrist.computeHash(this)

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 0..9) {
            var empty = 0
            for (c in 0..8) {
                val p = cells[r * 9 + c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 9) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (sideToMove == Side.RED) 'w' else 'b')
        return sb.toString()
    }

    fun materialBalance(forSide: Side): Int {
        var score = 0
        for (p in cells) {
            if (p == null || p.type == PieceType.GENERAL) continue
            val v = p.type.materialValue
            score += if (p.side == forSide) v else -v
        }
        return score
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BoardState) return false
        return sideToMove == other.sideToMove && cells.contentEquals(other.cells)
    }

    override fun hashCode(): Int {
        var result = cells.contentHashCode()
        result = 31 * result + sideToMove.hashCode()
        return result
    }

    companion object {
        const val INITIAL_FEN = "rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w"

        private val RED_ADVISOR_SQUARES = setOf(
            Pos(9, 3), Pos(9, 5), Pos(8, 4), Pos(7, 3), Pos(7, 5)
        )
        private val BLACK_ADVISOR_SQUARES = setOf(
            Pos(0, 3), Pos(0, 5), Pos(1, 4), Pos(2, 3), Pos(2, 5)
        )
        private val RED_ELEPHANT_SQUARES = setOf(
            Pos(9, 2), Pos(9, 6), Pos(7, 0), Pos(7, 4), Pos(7, 8), Pos(5, 2), Pos(5, 6)
        )
        private val BLACK_ELEPHANT_SQUARES = setOf(
            Pos(0, 2), Pos(0, 6), Pos(2, 0), Pos(2, 4), Pos(2, 8), Pos(4, 2), Pos(4, 6)
        )

        fun initial(): BoardState = fromFen(INITIAL_FEN)

        fun generalsOnly(): BoardState = fromFen("4k4/9/9/9/9/9/9/9/9/4K4 w")

        fun fromFen(fen: String): BoardState {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.isNotEmpty()) { "Empty FEN" }
            val ranks = parts[0].split('/')
            require(ranks.size == 10) { "FEN must have 10 ranks, got ${ranks.size}: $fen" }
            val cells = arrayOfNulls<Piece>(90)
            for (r in 0..9) {
                var c = 0
                for (ch in ranks[r]) {
                    if (ch.isDigit()) {
                        c += ch - '0'
                    } else {
                        val piece = PieceType.fromFenChar(ch)
                            ?: throw IllegalArgumentException("Invalid FEN char '$ch' in $fen")
                        require(c in 0..8) { "Column overflow in rank $r of $fen" }
                        cells[r * 9 + c] = piece
                        c++
                    }
                }
                require(c == 9) { "Rank $r does not sum to 9 (got $c) in $fen" }
            }
            val side = if (parts.size >= 2 && (parts[1] == "b" || parts[1] == "B")) {
                Side.BLACK
            } else {
                Side.RED
            }
            return BoardState(cells, side)
        }

        fun isInPalace(pos: Pos, side: Side): Boolean {
            return if (side == Side.RED) {
                pos.row in 7..9 && pos.col in 3..5
            } else {
                pos.row in 0..2 && pos.col in 3..5
            }
        }

        fun isValidPlacement(piece: Piece, pos: Pos): Boolean {
            if (!pos.isInsideBoard()) return false
            return when (piece.type) {
                PieceType.GENERAL -> isInPalace(pos, piece.side)
                PieceType.ADVISOR -> if (piece.side == Side.RED) {
                    pos in RED_ADVISOR_SQUARES
                } else {
                    pos in BLACK_ADVISOR_SQUARES
                }
                PieceType.ELEPHANT -> if (piece.side == Side.RED) {
                    pos in RED_ELEPHANT_SQUARES
                } else {
                    pos in BLACK_ELEPHANT_SQUARES
                }
                PieceType.SOLDIER -> {
                    if (piece.side == Side.RED) {
                        when (pos.row) {
                            in 7..9 -> false
                            5, 6 -> pos.col % 2 == 0
                            else -> true
                        }
                    } else {
                        when (pos.row) {
                            in 0..2 -> false
                            3, 4 -> pos.col % 2 == 0
                            else -> true
                        }
                    }
                }
                PieceType.CHARIOT, PieceType.HORSE, PieceType.CANNON -> true
            }
        }

        fun placementErrorReason(piece: Piece, pos: Pos): String? {
            if (isValidPlacement(piece, pos)) return null
            val sideName = piece.side.displayName
            return when (piece.type) {
                PieceType.GENERAL -> "${sideName}${piece.label}只能放在本方九宫格内"
                PieceType.ADVISOR -> "${sideName}${piece.label}只能放在本方九宫格斜角或中心位置"
                PieceType.ELEPHANT -> "${sideName}${piece.label}只能放在本方合法象位且不能过河"
                PieceType.SOLDIER -> "${sideName}${piece.label}不能放在后方底线或未过河的错位"
                else -> "该位置非法"
            }
        }

        fun validateSetupPosition(board: BoardState): SetupValidationResult {
            var redGenerals = 0
            var blackGenerals = 0
            val counts = mutableMapOf<Piece, Int>()

            for (i in 0 until 90) {
                val p = board.cells[i] ?: continue
                val pos = Pos.fromIndex(i)
                if (p.type == PieceType.GENERAL) {
                    if (p.side == Side.RED) redGenerals++ else blackGenerals++
                }
                counts[p] = (counts[p] ?: 0) + 1
                if (!isValidPlacement(p, pos)) {
                    return SetupValidationResult(false, placementErrorReason(p, pos) ?: "存在非法摆位")
                }
            }

            if (redGenerals != 1) {
                return SetupValidationResult(false, "红方必须有且仅有一个帅")
            }
            if (blackGenerals != 1) {
                return SetupValidationResult(false, "黑方必须有且仅有一个将")
            }
            for ((piece, cnt) in counts) {
                if (cnt > piece.type.maxCount) {
                    return SetupValidationResult(
                        false,
                        "${piece.side.displayName}${piece.label}数量超出上限（最多${piece.type.maxCount}个）"
                    )
                }
            }
            if (MoveGenerator.areGeneralsFacing(board)) {
                return SetupValidationResult(false, "将帅不能直接照面")
            }
            val nonMover = board.sideToMove.opposite()
            if (MoveGenerator.isInCheck(board, nonMover)) {
                return SetupValidationResult(false, "${nonMover.displayName}当前正被将军，无法由${board.sideToMove.displayName}先走")
            }
            val legal = MoveGenerator.generateLegalMoves(board, board.sideToMove)
            if (legal.isEmpty()) {
                val msg = if (MoveGenerator.isInCheck(board, board.sideToMove)) {
                    "${board.sideToMove.displayName}已被绝杀，请调整局面"
                } else {
                    "${board.sideToMove.displayName}已无子可走（困毙），请调整局面"
                }
                return SetupValidationResult(false, msg)
            }
            return SetupValidationResult(true, null)
        }
    }
}
