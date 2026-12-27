package com.chinesechess.app.engine

object MoveGenerator {

    private val ORTHO_DIRS = arrayOf(
        intArrayOf(-1, 0),
        intArrayOf(1, 0),
        intArrayOf(0, -1),
        intArrayOf(0, 1)
    )

    private val DIAG_DIRS = arrayOf(
        intArrayOf(-1, -1),
        intArrayOf(-1, 1),
        intArrayOf(1, -1),
        intArrayOf(1, 1)
    )

    // (legDR, legDC, dstDR, dstDC)
    private val HORSE_MOVES = arrayOf(
        intArrayOf(-1, 0, -2, -1),
        intArrayOf(-1, 0, -2, 1),
        intArrayOf(1, 0, 2, -1),
        intArrayOf(1, 0, 2, 1),
        intArrayOf(0, -1, -1, -2),
        intArrayOf(0, -1, 1, -2),
        intArrayOf(0, 1, -1, 2),
        intArrayOf(0, 1, 1, 2)
    )

    fun areGeneralsFacing(board: BoardState): Boolean {
        val redG = board.findGeneral(Side.RED) ?: return false
        val blackG = board.findGeneral(Side.BLACK) ?: return false
        if (redG.col != blackG.col) return false
        val minR = minOf(redG.row, blackG.row) + 1
        val maxR = maxOf(redG.row, blackG.row) - 1
        for (r in minR..maxR) {
            if (board.cells[r * 9 + redG.col] != null) return false
        }
        return true
    }

    fun isInCheck(board: BoardState, side: Side): Boolean {
        val gPos = board.findGeneral(side) ?: return true
        if (areGeneralsFacing(board)) return true
        val enemy = side.opposite()
        val gr = gPos.row
        val gc = gPos.col
        val cells = board.cells

        // 1. Orthogonal rays: enemy chariot (0 blockers) or cannon (1 blocker)
        for (d in ORTHO_DIRS) {
            val dr = d[0]
            val dc = d[1]
            var r = gr + dr
            var c = gc + dc
            var blockers = 0
            while (r in 0..9 && c in 0..8) {
                val p = cells[r * 9 + c]
                if (p != null) {
                    if (blockers == 0) {
                        if (p.side == enemy && p.type == PieceType.CHARIOT) return true
                        blockers = 1
                    } else {
                        if (p.side == enemy && p.type == PieceType.CANNON) return true
                        break
                    }
                }
                r += dr
                c += dc
            }
        }

        // 2. Enemy horses attacking (gr, gc)
        for (hm in HORSE_MOVES) {
            val hr = gr + hm[2]
            val hc = gc + hm[3]
            if (hr !in 0..9 || hc !in 0..8) continue
            val p = cells[hr * 9 + hc] ?: continue
            if (p.side == enemy && p.type == PieceType.HORSE) {
                // Horse leg is adjacent orthogonally to the horse, which equals (gr + hm[2] - hm[0], gc + hm[3] - hm[1])
                // Wait: let's compute leg directly from horse -> general!
                val dRow = gr - hr
                val dCol = gc - hc
                val legR = if (kotlin.math.abs(dRow) == 2) hr + dRow / 2 else hr
                val legC = if (kotlin.math.abs(dCol) == 2) hc + dCol / 2 else hc
                if (cells[legR * 9 + legC] == null) return true
            }
        }

        // 3. Enemy soldiers attacking (gr, gc)
        // Red soldiers move toward row 0 (so attack from gr+1, gc) or sideways (gr, gc±1)
        // Black soldiers move toward row 9 (so attack from gr-1, gc) or sideways (gr, gc±1)
        val forwardFrom = if (side == Side.RED) gr - 1 else gr + 1
        if (forwardFrom in 0..9) {
            val p = cells[forwardFrom * 9 + gc]
            if (p != null && p.side == enemy && p.type == PieceType.SOLDIER) return true
        }
        // Sideways soldier attack (must be crossed river, which it is if inside enemy palace)
        if (gc - 1 >= 0) {
            val p = cells[gr * 9 + gc - 1]
            if (p != null && p.side == enemy && p.type == PieceType.SOLDIER) return true
        }
        if (gc + 1 <= 8) {
            val p = cells[gr * 9 + gc + 1]
            if (p != null && p.side == enemy && p.type == PieceType.SOLDIER) return true
        }

        return false
    }

    fun generatePseudoLegalMoves(board: BoardState, side: Side): List<Move> {
        val result = ArrayList<Move>(48)
        for (i in 0 until 90) {
            val p = board.cells[i] ?: continue
            if (p.side != side) continue
            addPseudoLegalMovesFrom(board, Pos.fromIndex(i), p, result)
        }
        return result
    }

    fun generateLegalMoves(board: BoardState, side: Side = board.sideToMove): List<Move> {
        val pseudo = generatePseudoLegalMoves(board, side)
        val legal = ArrayList<Move>(pseudo.size)
        for (move in pseudo) {
            val next = board.applyMove(move)
            if (!isInCheck(next, side)) {
                legal.add(move)
            }
        }
        return legal
    }

    fun generateLegalMovesFrom(board: BoardState, from: Pos): List<Move> {
        val piece = board.pieceAt(from) ?: return emptyList()
        if (piece.side != board.sideToMove) return emptyList()
        val pseudo = ArrayList<Move>(16)
        addPseudoLegalMovesFrom(board, from, piece, pseudo)
        val legal = ArrayList<Move>(pseudo.size)
        for (move in pseudo) {
            val next = board.applyMove(move)
            if (!isInCheck(next, piece.side)) {
                legal.add(move)
            }
        }
        return legal
    }

    private fun addPseudoLegalMovesFrom(
        board: BoardState,
        from: Pos,
        piece: Piece,
        out: MutableList<Move>
    ) {
        val cells = board.cells
        val side = piece.side
        val r = from.row
        val c = from.col

        fun tryAdd(nr: Int, nc: Int) {
            if (nr !in 0..9 || nc !in 0..8) return
            val target = cells[nr * 9 + nc]
            if (target == null || target.side != side) {
                out.add(Move(from, Pos(nr, nc), target))
            }
        }

        when (piece.type) {
            PieceType.GENERAL -> {
                for (d in ORTHO_DIRS) {
                    val nr = r + d[0]
                    val nc = c + d[1]
                    if (BoardState.isInPalace(Pos(nr, nc), side)) {
                        tryAdd(nr, nc)
                    }
                }
            }
            PieceType.ADVISOR -> {
                for (d in DIAG_DIRS) {
                    val nr = r + d[0]
                    val nc = c + d[1]
                    if (BoardState.isInPalace(Pos(nr, nc), side)) {
                        tryAdd(nr, nc)
                    }
                }
            }
            PieceType.ELEPHANT -> {
                for (d in DIAG_DIRS) {
                    val eyeR = r + d[0]
                    val eyeC = c + d[1]
                    val nr = r + d[0] * 2
                    val nc = c + d[1] * 2
                    if (nr !in 0..9 || nc !in 0..8) continue
                    // Cannot cross river
                    if (side == Side.RED && nr < 5) continue
                    if (side == Side.BLACK && nr > 4) continue
                    // Elephant eye must be empty
                    if (cells[eyeR * 9 + eyeC] != null) continue
                    tryAdd(nr, nc)
                }
            }
            PieceType.HORSE -> {
                for (hm in HORSE_MOVES) {
                    val legR = r + hm[0]
                    val legC = c + hm[1]
                    val nr = r + hm[2]
                    val nc = c + hm[3]
                    if (nr !in 0..9 || nc !in 0..8) continue
                    if (cells[legR * 9 + legC] != null) continue
                    tryAdd(nr, nc)
                }
            }
            PieceType.CHARIOT -> {
                for (d in ORTHO_DIRS) {
                    var nr = r + d[0]
                    var nc = c + d[1]
                    while (nr in 0..9 && nc in 0..8) {
                        val target = cells[nr * 9 + nc]
                        if (target == null) {
                            out.add(Move(from, Pos(nr, nc), null))
                        } else {
                            if (target.side != side) {
                                out.add(Move(from, Pos(nr, nc), target))
                            }
                            break
                        }
                        nr += d[0]
                        nc += d[1]
                    }
                }
            }
            PieceType.CANNON -> {
                for (d in ORTHO_DIRS) {
                    var nr = r + d[0]
                    var nc = c + d[1]
                    var jumped = false
                    while (nr in 0..9 && nc in 0..8) {
                        val target = cells[nr * 9 + nc]
                        if (!jumped) {
                            if (target == null) {
                                out.add(Move(from, Pos(nr, nc), null))
                            } else {
                                jumped = true
                            }
                        } else {
                            if (target != null) {
                                if (target.side != side) {
                                    out.add(Move(from, Pos(nr, nc), target))
                                }
                                break
                            }
                        }
                        nr += d[0]
                        nc += d[1]
                    }
                }
            }
            PieceType.SOLDIER -> {
                val forwardR = if (side == Side.RED) r - 1 else r + 1
                tryAdd(forwardR, c)
                val crossedRiver = if (side == Side.RED) r <= 4 else r >= 5
                if (crossedRiver) {
                    tryAdd(r, c - 1)
                    tryAdd(r, c + 1)
                }
            }
        }
    }

    fun hasInsufficientMaterial(board: BoardState): Boolean {
        for (p in board.cells) {
            if (p == null) continue
            when (p.type) {
                PieceType.CHARIOT,
                PieceType.HORSE,
                PieceType.CANNON,
                PieceType.SOLDIER -> return false
                else -> {}
            }
        }
        return true
    }

    fun isSquareAttackedBy(board: BoardState, target: Pos, attackerSide: Side): Boolean {
        val cells = board.cells
        val tr = target.row
        val tc = target.col

        // Orthogonal rays: chariot (0 blockers) or cannon (1 blocker)
        for (d in ORTHO_DIRS) {
            val dr = d[0]
            val dc = d[1]
            var r = tr + dr
            var c = tc + dc
            var blockers = 0
            while (r in 0..9 && c in 0..8) {
                val p = cells[r * 9 + c]
                if (p != null) {
                    if (blockers == 0) {
                        if (p.side == attackerSide && p.type == PieceType.CHARIOT) return true
                        blockers = 1
                    } else {
                        if (p.side == attackerSide && p.type == PieceType.CANNON) return true
                        break
                    }
                }
                r += dr
                c += dc
            }
        }

        // Horses
        for (hm in HORSE_MOVES) {
            val hr = tr + hm[2]
            val hc = tc + hm[3]
            if (hr !in 0..9 || hc !in 0..8) continue
            val p = cells[hr * 9 + hc] ?: continue
            if (p.side == attackerSide && p.type == PieceType.HORSE) {
                val dRow = tr - hr
                val dCol = tc - hc
                val legR = if (kotlin.math.abs(dRow) == 2) hr + dRow / 2 else hr
                val legC = if (kotlin.math.abs(dCol) == 2) hc + dCol / 2 else hc
                if (cells[legR * 9 + legC] == null) return true
            }
        }

        // Soldiers (red moves toward row 0, black toward row 9)
        val fromRow = if (attackerSide == Side.RED) tr + 1 else tr - 1
        if (fromRow in 0..9) {
            val p = cells[fromRow * 9 + tc]
            if (p != null && p.side == attackerSide && p.type == PieceType.SOLDIER) return true
        }
        val crossedForAttacker = if (attackerSide == Side.RED) tr <= 4 else tr >= 5
        if (crossedForAttacker) {
            if (tc - 1 >= 0) {
                val p = cells[tr * 9 + tc - 1]
                if (p != null && p.side == attackerSide && p.type == PieceType.SOLDIER) return true
            }
            if (tc + 1 <= 8) {
                val p = cells[tr * 9 + tc + 1]
                if (p != null && p.side == attackerSide && p.type == PieceType.SOLDIER) return true
            }
        }

        // General / Advisor / Elephant defense or attack (for protection checks)
        for (d in ORTHO_DIRS) {
            val r = tr + d[0]
            val c = tc + d[1]
            if (BoardState.isInPalace(Pos(r, c), attackerSide)) {
                val p = cells[r * 9 + c]
                if (p != null && p.side == attackerSide && p.type == PieceType.GENERAL) return true
            }
        }
        for (d in DIAG_DIRS) {
            val r = tr + d[0]
            val c = tc + d[1]
            if (BoardState.isInPalace(Pos(r, c), attackerSide)) {
                val p = cells[r * 9 + c]
                if (p != null && p.side == attackerSide && p.type == PieceType.ADVISOR) return true
            }
            val eyeR = tr + d[0]
            val eyeC = tc + d[1]
            val er = tr + d[0] * 2
            val ec = tc + d[1] * 2
            if (er in 0..9 && ec in 0..8) {
                val validHalf = if (attackerSide == Side.RED) er >= 5 else er <= 4
                if (validHalf && cells[eyeR * 9 + eyeC] == null) {
                    val p = cells[er * 9 + ec]
                    if (p != null && p.side == attackerSide && p.type == PieceType.ELEPHANT) return true
                }
            }
        }

        return false
    }

    /**
     * Returns opponent pieces that are currently "chased" (unprotected or attacked by a strictly weaker piece).
     */
    fun findVulnerableChasedTargets(board: BoardState, mover: Side): Set<Pos> {
        val enemy = mover.opposite()
        val result = mutableSetOf<Pos>()
        val moverMoves = generatePseudoLegalMoves(board, mover)
        for (m in moverMoves) {
            val target = m.captured ?: continue
            if (target.side != enemy || target.type == PieceType.GENERAL) continue
            val isValuable = target.type == PieceType.CHARIOT ||
                target.type == PieceType.HORSE ||
                target.type == PieceType.CANNON ||
                (target.type == PieceType.SOLDIER && if (enemy == Side.RED) m.to.row <= 4 else m.to.row >= 5)
            if (!isValuable) continue

            val attacker = board.pieceAt(m.from) ?: continue
            val lowerValueAttacker = attacker.type.materialValue < target.type.materialValue
            val unprotected = !isSquareAttackedBy(board, m.to, enemy)
            if (unprotected || lowerValueAttacker) {
                result.add(m.to)
            }
        }
        return result
    }

    fun didMoveChase(boardBefore: BoardState, move: Move, boardAfter: BoardState): Boolean {
        if (move.captured != null) return false
        val mover = boardBefore.sideToMove
        val enemy = mover.opposite()
        if (isInCheck(boardAfter, enemy)) return false

        val afterTargets = findVulnerableChasedTargets(boardAfter, mover)
        if (afterTargets.isEmpty()) return false
        val beforeTargets = findVulnerableChasedTargets(boardBefore, mover)
        if (afterTargets.any { it !in beforeTargets }) return true

        // Check if the moved piece itself is directly threatening a vulnerable enemy target
        val movedPiece = boardAfter.pieceAt(move.to) ?: return false
        val fromMoves = ArrayList<Move>(16)
        addPseudoLegalMovesFrom(boardAfter, move.to, movedPiece, fromMoves)
        return fromMoves.any { it.to in afterTargets }
    }

    /**
     * Evaluates whether the current position is terminal.
     * Note: In Xiangqi, stalemate (困毙) is a LOSS for the stalemated side!
     * On 3-fold repetition, checks perpetual check (长将) and perpetual chase / one-check-one-chase (长捉 / 一将一捉).
     */
    fun evaluateGameEnd(
        board: BoardState,
        historyHashes: List<Long>,
        moveRecords: List<MoveRecord>,
        halfMoveClock: Int
    ): GameStatus {
        val side = board.sideToMove
        val legalMoves = generateLegalMoves(board, side)
        if (legalMoves.isEmpty()) {
            val inCheck = isInCheck(board, side)
            return if (side == Side.RED) {
                if (inCheck) GameStatus.BLACK_WIN_CHECKMATE else GameStatus.BLACK_WIN_STALEMATE
            } else {
                if (inCheck) GameStatus.RED_WIN_CHECKMATE else GameStatus.RED_WIN_STALEMATE
            }
        }

        // 3-fold repetition, perpetual check & perpetual chase check
        if (historyHashes.isNotEmpty()) {
            val currentHash = historyHashes.last()
            val occurrences = historyHashes.count { it == currentHash }
            if (occurrences >= 3) {
                val prevIdx = historyHashes.dropLast(1).indexOfLast { it == currentHash }
                if (prevIdx >= 0 && moveRecords.isNotEmpty()) {
                    val startRec = prevIdx.coerceAtLeast(0)
                    val endRec = (historyHashes.size - 2).coerceAtMost(moveRecords.lastIndex)
                    var redMoves = 0
                    var redChecks = 0
                    var redCheckOrChase = 0
                    var blackMoves = 0
                    var blackChecks = 0
                    var blackCheckOrChase = 0
                    for (i in startRec..endRec) {
                        val rec = moveRecords[i]
                        val pliesFromEnd = endRec - i
                        val mover = if (pliesFromEnd % 2 == 0) board.sideToMove.opposite() else board.sideToMove
                        if (mover == Side.RED) {
                            redMoves++
                            if (rec.gaveCheck) redChecks++
                            if (rec.gaveCheck || rec.chasedEnemy) redCheckOrChase++
                        } else {
                            blackMoves++
                            if (rec.gaveCheck) blackChecks++
                            if (rec.gaveCheck || rec.chasedEnemy) blackCheckOrChase++
                        }
                    }
                    val redPerpetualCheck = redMoves > 0 && redChecks == redMoves
                    val blackPerpetualCheck = blackMoves > 0 && blackChecks == blackMoves
                    if (redPerpetualCheck && !blackPerpetualCheck) {
                        return GameStatus.BLACK_WIN_PERPETUAL_CHECK
                    }
                    if (blackPerpetualCheck && !redPerpetualCheck) {
                        return GameStatus.RED_WIN_PERPETUAL_CHECK
                    }

                    val redPerpetualChase = redMoves > 0 && redCheckOrChase == redMoves
                    val blackPerpetualChase = blackMoves > 0 && blackCheckOrChase == blackMoves
                    if (redPerpetualChase && !blackPerpetualChase) {
                        return GameStatus.BLACK_WIN_PERPETUAL_CHASE
                    }
                    if (blackPerpetualChase && !redPerpetualChase) {
                        return GameStatus.RED_WIN_PERPETUAL_CHASE
                    }
                }
                return GameStatus.DRAW_REPETITION
            }
        }

        if (halfMoveClock >= 120) {
            return GameStatus.DRAW_SIXTY_MOVES
        }

        if (hasInsufficientMaterial(board)) {
            return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        }

        return GameStatus.PLAYING
    }
}
