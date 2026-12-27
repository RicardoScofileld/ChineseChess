package com.chinesechess.app.engine

import kotlin.math.abs
import kotlin.random.Random

data class EngineSearchResult(
    val move: Move?,
    val scoreForSide: Int,
    val depthReached: Int,
    val fromBook: Boolean = false,
    val openingName: String? = null
)

/**
 * Upgraded v3.0 offline Xiangqi engine featuring:
 * - Built-in Opening Book integration
 * - Principal Variation Search (PVS) + Alpha-Beta + Iterative Deepening
 * - Null-Move Pruning (R = 2) and Late Move Reductions (LMR)
 * - 128K Transposition Table, Killer Moves, History Heuristic, MVV-LVA
 * - Enhanced evaluation (hollow-center cannon, horse outpost, full defense, passed soldiers)
 */
object XiangqiEngine {

    private const val RED = 0
    private const val BLACK = 1

    private const val EMPTY = 0
    private const val GENERAL = 1
    private const val ADVISOR = 2
    private const val ELEPHANT = 3
    private const val HORSE = 4
    private const val CHARIOT = 5
    private const val CANNON = 6
    private const val SOLDIER = 7

    private const val INF = 300000
    const val MATE_SCORE = 100000

    private const val TT_SIZE = 1 shl 17 // 131,072 entries
    private const val TT_MASK = TT_SIZE - 1
    private const val TT_EXACT = 0
    private const val TT_LOWER = 1
    private const val TT_UPPER = 2

    private val MATERIAL = intArrayOf(0, 10000, 220, 220, 450, 960, 495, 100)

    private val PST_GENERAL = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 1, 1, 1, 0, 0, 0,
        0, 0, 0, 2, 8, 2, 0, 0, 0,
        0, 0, 0, 12, 18, 12, 0, 0, 0
    )

    private val PST_ADVISOR = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 16, 0, 16, 0, 0, 0,
        0, 0, 0, 0, 26, 0, 0, 0, 0,
        0, 0, 0, 18, 0, 18, 0, 0, 0
    )

    private val PST_ELEPHANT = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 16, 0, 0, 0, 16, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        14, 0, 0, 0, 24, 0, 0, 0, 14,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 18, 0, 0, 0, 18, 0, 0
    )

    private val PST_HORSE = intArrayOf(
        4, 8, 16, 12, 4, 12, 16, 8, 4,
        6, 12, 30, 18, 8, 18, 30, 12, 6,
        14, 18, 38, 28, 18, 28, 38, 18, 14,
        10, 26, 22, 26, 22, 26, 22, 26, 10,
        8, 16, 16, 20, 18, 20, 16, 16, 8,
        4, 12, 18, 14, 12, 14, 18, 12, 4,
        2, 6, 8, 6, 10, 6, 8, 6, 2,
        4, 2, 10, 8, 4, 8, 10, 2, 4,
        0, 2, 4, 4, -2, 4, 4, 2, 0,
        0, -4, 0, 0, 0, 0, 0, -4, 0
    )

    private val PST_CHARIOT = intArrayOf(
        18, 18, 16, 22, 18, 22, 16, 18, 18,
        18, 24, 22, 28, 30, 28, 22, 24, 18,
        14, 14, 14, 20, 20, 20, 14, 14, 14,
        14, 22, 18, 24, 24, 24, 18, 22, 14,
        14, 18, 16, 22, 22, 22, 16, 18, 14,
        12, 18, 14, 22, 22, 22, 14, 18, 12,
        6, 12, 8, 16, 16, 16, 8, 12, 6,
        4, 10, 6, 16, 14, 16, 6, 10, 4,
        8, 4, 8, 16, 8, 16, 8, 4, 8,
        -4, 10, 6, 14, 12, 14, 6, 10, -4
    )

    private val PST_CANNON = intArrayOf(
        8, 6, 2, -8, -10, -8, 2, 6, 8,
        4, 4, 0, -4, -12, -4, 0, 4, 4,
        2, 2, 0, -10, -8, -10, 0, 2, 2,
        0, 0, -2, 6, 12, 6, -2, 0, 0,
        0, 0, 0, 4, 10, 4, 0, 0, 0,
        -2, 0, 4, 2, 8, 2, 4, 0, -2,
        0, 0, 0, 2, 6, 2, 0, 0, 0,
        4, 0, 8, 8, 14, 8, 8, 0, 4,
        0, 2, 4, 6, 6, 6, 4, 2, 0,
        0, 0, 2, 6, 6, 6, 2, 0, 0
    )

    private val PST_SOLDIER = intArrayOf(
        0, 4, 8, 12, 16, 12, 8, 4, 0,
        22, 42, 64, 92, 130, 92, 64, 42, 22,
        16, 30, 48, 66, 90, 66, 48, 30, 16,
        12, 22, 34, 40, 48, 40, 34, 22, 12,
        8, 14, 20, 22, 24, 22, 20, 14, 8,
        2, 0, 8, 0, 10, 0, 8, 0, 2,
        0, 0, -2, 0, 6, 0, -2, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0, 0
    )

    private val PST_BY_TYPE = arrayOf(
        IntArray(90),
        PST_GENERAL,
        PST_ADVISOR,
        PST_ELEPHANT,
        PST_HORSE,
        PST_CHARIOT,
        PST_CANNON,
        PST_SOLDIER
    )

    private val ORTHO_DR = intArrayOf(-1, 1, 0, 0)
    private val ORTHO_DC = intArrayOf(0, 0, -1, 1)
    private val DIAG_DR = intArrayOf(-1, -1, 1, 1)
    private val DIAG_DC = intArrayOf(-1, 1, -1, 1)
    private val HORSE_LEG_DR = intArrayOf(-1, -1, 1, 1, 0, 0, 0, 0)
    private val HORSE_LEG_DC = intArrayOf(0, 0, 0, 0, -1, -1, 1, 1)
    private val HORSE_DST_DR = intArrayOf(-2, -2, 2, 2, -1, 1, -1, 1)
    private val HORSE_DST_DC = intArrayOf(-1, 1, -1, 1, -2, -2, 2, 2)

    private fun packMove(from: Int, to: Int): Int = (from shl 8) or to
    private fun moveFrom(m: Int): Int = (m ushr 8) and 0xFF
    private fun moveTo(m: Int): Int = m and 0xFF

    private fun pieceTypeOf(p: Int): Int = p and 7
    private fun pieceSideOf(p: Int): Int = p ushr 3
    private fun makePiece(side: Int, type: Int): Int = (side shl 3) or type

    private fun typeToZobristIdx(p: Int): Int {
        val side = pieceSideOf(p)
        val type = pieceTypeOf(p)
        return (if (side == RED) 0 else 7) + (type - 1)
    }

    private fun pieceFromModel(piece: Piece): Int {
        val side = if (piece.side == Side.RED) RED else BLACK
        return makePiece(side, piece.type.ordinal + 1)
    }

    private class SearchContext(
        val board: IntArray,
        var sideToMove: Int,
        var hash: Long,
        val historyHashes: Set<Long>,
        val deadlineMs: Long,
        val allowNullMove: Boolean,
        val shouldStop: () -> Boolean
    ) {
        val ttKey = LongArray(TT_SIZE)
        val ttScore = IntArray(TT_SIZE)
        val ttDepth = IntArray(TT_SIZE)
        val ttFlag = ByteArray(TT_SIZE)
        val ttMove = IntArray(TT_SIZE)

        val killers = Array(64) { IntArray(2) }
        val historyHeur = Array(2) { IntArray(90 * 90) }
        val moveBufs = Array(64) { IntArray(128) }
        val scoreBufs = Array(64) { IntArray(128) }

        var nodes = 0
        var aborted = false
        var redGeneralPos = -1
        var blackGeneralPos = -1

        init {
            for (i in 0 until 90) {
                val p = board[i]
                if (p == makePiece(RED, GENERAL)) redGeneralPos = i
                if (p == makePiece(BLACK, GENERAL)) blackGeneralPos = i
            }
        }

        fun checkTime() {
            if ((nodes and 1023) == 0) {
                if (shouldStop() || System.currentTimeMillis() >= deadlineMs) {
                    aborted = true
                }
            }
        }

        fun makeMove(move: Int): Int {
            val from = moveFrom(move)
            val to = moveTo(move)
            val moving = board[from]
            val captured = board[to]

            hash = hash xor Zobrist.pieceKeys[typeToZobristIdx(moving)][from]
            if (captured != EMPTY) {
                hash = hash xor Zobrist.pieceKeys[typeToZobristIdx(captured)][to]
            }
            hash = hash xor Zobrist.pieceKeys[typeToZobristIdx(moving)][to]
            hash = hash xor Zobrist.sideKey

            board[to] = moving
            board[from] = EMPTY
            if (moving == makePiece(RED, GENERAL)) redGeneralPos = to
            else if (moving == makePiece(BLACK, GENERAL)) blackGeneralPos = to
            if (captured == makePiece(RED, GENERAL)) redGeneralPos = -1
            else if (captured == makePiece(BLACK, GENERAL)) blackGeneralPos = -1

            sideToMove = sideToMove xor 1
            return captured
        }

        fun unmakeMove(move: Int, captured: Int) {
            val from = moveFrom(move)
            val to = moveTo(move)
            val moving = board[to]

            sideToMove = sideToMove xor 1
            hash = hash xor Zobrist.sideKey
            hash = hash xor Zobrist.pieceKeys[typeToZobristIdx(moving)][to]
            if (captured != EMPTY) {
                hash = hash xor Zobrist.pieceKeys[typeToZobristIdx(captured)][to]
            }
            hash = hash xor Zobrist.pieceKeys[typeToZobristIdx(moving)][from]

            board[from] = moving
            board[to] = captured
            if (moving == makePiece(RED, GENERAL)) redGeneralPos = from
            else if (moving == makePiece(BLACK, GENERAL)) blackGeneralPos = from
            if (captured == makePiece(RED, GENERAL)) redGeneralPos = to
            else if (captured == makePiece(BLACK, GENERAL)) blackGeneralPos = to
        }

        fun hasMajorPiece(side: Int): Boolean {
            for (i in 0 until 90) {
                val p = board[i]
                if (p != EMPTY && pieceSideOf(p) == side) {
                    val t = pieceTypeOf(p)
                    if (t == CHARIOT || t == HORSE || t == CANNON) return true
                }
            }
            return false
        }

        fun areGeneralsFacing(): Boolean {
            if (redGeneralPos < 0 || blackGeneralPos < 0) return false
            val rc = redGeneralPos % 9
            val bc = blackGeneralPos % 9
            if (rc != bc) return false
            val minR = (blackGeneralPos / 9) + 1
            val maxR = (redGeneralPos / 9) - 1
            for (r in minR..maxR) {
                if (board[r * 9 + rc] != EMPTY) return false
            }
            return true
        }

        fun isInCheck(side: Int): Boolean {
            val gPos = if (side == RED) redGeneralPos else blackGeneralPos
            if (gPos < 0) return true
            if (areGeneralsFacing()) return true
            val enemy = side xor 1
            val gr = gPos / 9
            val gc = gPos % 9

            for (d in 0..3) {
                val dr = ORTHO_DR[d]
                val dc = ORTHO_DC[d]
                var r = gr + dr
                var c = gc + dc
                var blockers = 0
                while (r in 0..9 && c in 0..8) {
                    val p = board[r * 9 + c]
                    if (p != EMPTY) {
                        if (blockers == 0) {
                            if (pieceSideOf(p) == enemy && pieceTypeOf(p) == CHARIOT) return true
                            blockers = 1
                        } else {
                            if (pieceSideOf(p) == enemy && pieceTypeOf(p) == CANNON) return true
                            break
                        }
                    }
                    r += dr
                    c += dc
                }
            }

            for (i in 0..7) {
                val hr = gr + HORSE_DST_DR[i]
                val hc = gc + HORSE_DST_DC[i]
                if (hr !in 0..9 || hc !in 0..8) continue
                val p = board[hr * 9 + hc]
                if (p != EMPTY && pieceSideOf(p) == enemy && pieceTypeOf(p) == HORSE) {
                    val dRow = gr - hr
                    val dCol = gc - hc
                    val legR = if (abs(dRow) == 2) hr + dRow / 2 else hr
                    val legC = if (abs(dCol) == 2) hc + dCol / 2 else hc
                    if (board[legR * 9 + legC] == EMPTY) return true
                }
            }

            val forwardFrom = if (side == RED) gr - 1 else gr + 1
            if (forwardFrom in 0..9) {
                val p = board[forwardFrom * 9 + gc]
                if (p != EMPTY && pieceSideOf(p) == enemy && pieceTypeOf(p) == SOLDIER) return true
            }
            if (gc - 1 >= 0) {
                val p = board[gr * 9 + gc - 1]
                if (p != EMPTY && pieceSideOf(p) == enemy && pieceTypeOf(p) == SOLDIER) return true
            }
            if (gc + 1 <= 8) {
                val p = board[gr * 9 + gc + 1]
                if (p != EMPTY && pieceSideOf(p) == enemy && pieceTypeOf(p) == SOLDIER) return true
            }
            return false
        }

        fun generateMoves(out: IntArray, capturesOnly: Boolean): Int {
            var count = 0
            val side = sideToMove
            for (from in 0 until 90) {
                val p = board[from]
                if (p == EMPTY || pieceSideOf(p) != side) continue
                val type = pieceTypeOf(p)
                val r = from / 9
                val c = from % 9
                when (type) {
                    GENERAL -> {
                        val rMin = if (side == RED) 7 else 0
                        val rMax = if (side == RED) 9 else 2
                        for (d in 0..3) {
                            val nr = r + ORTHO_DR[d]
                            val nc = c + ORTHO_DC[d]
                            if (nr in rMin..rMax && nc in 3..5) {
                                val t = board[nr * 9 + nc]
                                if (t == EMPTY) {
                                    if (!capturesOnly) out[count++] = packMove(from, nr * 9 + nc)
                                } else if (pieceSideOf(t) != side) {
                                    out[count++] = packMove(from, nr * 9 + nc)
                                }
                            }
                        }
                    }
                    ADVISOR -> {
                        val rMin = if (side == RED) 7 else 0
                        val rMax = if (side == RED) 9 else 2
                        for (d in 0..3) {
                            val nr = r + DIAG_DR[d]
                            val nc = c + DIAG_DC[d]
                            if (nr in rMin..rMax && nc in 3..5) {
                                val t = board[nr * 9 + nc]
                                if (t == EMPTY) {
                                    if (!capturesOnly) out[count++] = packMove(from, nr * 9 + nc)
                                } else if (pieceSideOf(t) != side) {
                                    out[count++] = packMove(from, nr * 9 + nc)
                                }
                            }
                        }
                    }
                    ELEPHANT -> {
                        for (d in 0..3) {
                            val nr = r + DIAG_DR[d] * 2
                            val nc = c + DIAG_DC[d] * 2
                            if (nr !in 0..9 || nc !in 0..8) continue
                            if (side == RED && nr < 5) continue
                            if (side == BLACK && nr > 4) continue
                            val eye = (r + DIAG_DR[d]) * 9 + (c + DIAG_DC[d])
                            if (board[eye] != EMPTY) continue
                            val t = board[nr * 9 + nc]
                            if (t == EMPTY) {
                                if (!capturesOnly) out[count++] = packMove(from, nr * 9 + nc)
                            } else if (pieceSideOf(t) != side) {
                                out[count++] = packMove(from, nr * 9 + nc)
                            }
                        }
                    }
                    HORSE -> {
                        for (i in 0..7) {
                            val nr = r + HORSE_DST_DR[i]
                            val nc = c + HORSE_DST_DC[i]
                            if (nr !in 0..9 || nc !in 0..8) continue
                            val leg = (r + HORSE_LEG_DR[i]) * 9 + (c + HORSE_LEG_DC[i])
                            if (board[leg] != EMPTY) continue
                            val t = board[nr * 9 + nc]
                            if (t == EMPTY) {
                                if (!capturesOnly) out[count++] = packMove(from, nr * 9 + nc)
                            } else if (pieceSideOf(t) != side) {
                                out[count++] = packMove(from, nr * 9 + nc)
                            }
                        }
                    }
                    CHARIOT -> {
                        for (d in 0..3) {
                            var nr = r + ORTHO_DR[d]
                            var nc = c + ORTHO_DC[d]
                            while (nr in 0..9 && nc in 0..8) {
                                val sq = nr * 9 + nc
                                val t = board[sq]
                                if (t == EMPTY) {
                                    if (!capturesOnly) out[count++] = packMove(from, sq)
                                } else {
                                    if (pieceSideOf(t) != side) {
                                        out[count++] = packMove(from, sq)
                                    }
                                    break
                                }
                                nr += ORTHO_DR[d]
                                nc += ORTHO_DC[d]
                            }
                        }
                    }
                    CANNON -> {
                        for (d in 0..3) {
                            var nr = r + ORTHO_DR[d]
                            var nc = c + ORTHO_DC[d]
                            var jumped = false
                            while (nr in 0..9 && nc in 0..8) {
                                val sq = nr * 9 + nc
                                val t = board[sq]
                                if (!jumped) {
                                    if (t == EMPTY) {
                                        if (!capturesOnly) out[count++] = packMove(from, sq)
                                    } else {
                                        jumped = true
                                    }
                                } else if (t != EMPTY) {
                                    if (pieceSideOf(t) != side) {
                                        out[count++] = packMove(from, sq)
                                    }
                                    break
                                }
                                nr += ORTHO_DR[d]
                                nc += ORTHO_DC[d]
                            }
                        }
                    }
                    SOLDIER -> {
                        val fr = if (side == RED) r - 1 else r + 1
                        if (fr in 0..9) {
                            val sq = fr * 9 + c
                            val t = board[sq]
                            if (t == EMPTY) {
                                if (!capturesOnly) out[count++] = packMove(from, sq)
                            } else if (pieceSideOf(t) != side) {
                                out[count++] = packMove(from, sq)
                            }
                        }
                        val crossed = if (side == RED) r <= 4 else r >= 5
                        if (crossed) {
                            if (c > 0) {
                                val sq = r * 9 + c - 1
                                val t = board[sq]
                                if (t == EMPTY) {
                                    if (!capturesOnly) out[count++] = packMove(from, sq)
                                } else if (pieceSideOf(t) != side) {
                                    out[count++] = packMove(from, sq)
                                }
                            }
                            if (c < 8) {
                                val sq = r * 9 + c + 1
                                val t = board[sq]
                                if (t == EMPTY) {
                                    if (!capturesOnly) out[count++] = packMove(from, sq)
                                } else if (pieceSideOf(t) != side) {
                                    out[count++] = packMove(from, sq)
                                }
                            }
                        }
                    }
                }
            }
            return count
        }

        private fun isHollowCenterCannon(row: Int, col: Int, side: Int): Boolean {
            if (col != 4) return false
            val enemyG = if (side == RED) blackGeneralPos else redGeneralPos
            if (enemyG < 0 || enemyG % 9 != 4) return false
            val gRow = enemyG / 9
            val minR = minOf(row, gRow) + 1
            val maxR = maxOf(row, gRow) - 1
            for (r in minR..maxR) {
                if (board[r * 9 + 4] != EMPTY) return false
            }
            return true
        }

        fun evaluate(): Int {
            var redScore = 0
            var blackScore = 0
            var redAdvisors = 0
            var redElephants = 0
            var blackAdvisors = 0
            var blackElephants = 0
            var redMajor = 0
            var blackMajor = 0
            var redCrossedSoldiers = 0
            var blackCrossedSoldiers = 0

            for (i in 0 until 90) {
                val p = board[i]
                if (p == EMPTY) continue
                val type = pieceTypeOf(p)
                val side = pieceSideOf(p)
                val row = i / 9
                val col = i % 9
                val pstIdx = if (side == RED) i else (9 - row) * 9 + col
                var value = MATERIAL[type] + PST_BY_TYPE[type][pstIdx]

                when (type) {
                    ADVISOR -> if (side == RED) redAdvisors++ else blackAdvisors++
                    ELEPHANT -> if (side == RED) redElephants++ else blackElephants++
                    CHARIOT -> {
                        if (side == RED) redMajor++ else blackMajor++
                        // Bonus for bottom-rank invading chariot
                        if ((side == RED && row == 0) || (side == BLACK && row == 9)) value += 22
                    }
                    HORSE -> {
                        if (side == RED) redMajor++ else blackMajor++
                        // Crouching/corner horse threat near enemy palace
                        if (side == RED && row in 1..2 && col in 2..6) value += 24
                        else if (side == BLACK && row in 7..8 && col in 2..6) value += 24
                    }
                    CANNON -> {
                        if (side == RED) redMajor++ else blackMajor++
                        // Hollow-center cannon (空头炮) huge attacking bonus!
                        if (isHollowCenterCannon(row, col, side)) value += 95
                    }
                    SOLDIER -> {
                        if (side == RED && row <= 4) redCrossedSoldiers++
                        else if (side == BLACK && row >= 5) blackCrossedSoldiers++
                    }
                }

                if (side == RED) redScore += value else blackScore += value
            }

            // Full defensive structure bonus when opponent still has major attacking pieces
            if (blackMajor >= 2 && redAdvisors == 2 && redElephants == 2) redScore += 28
            if (redMajor >= 2 && blackAdvisors == 2 && blackElephants == 2) blackScore += 28

            // Linked crossed-river soldiers bonus
            if (redCrossedSoldiers >= 2) redScore += 18
            if (blackCrossedSoldiers >= 2) blackScore += 18

            return if (sideToMove == RED) redScore - blackScore else blackScore - redScore
        }

        fun scoreMoves(moves: IntArray, scores: IntArray, count: Int, ply: Int, ttBest: Int) {
            val k0 = killers[ply][0]
            val k1 = killers[ply][1]
            val hTable = historyHeur[sideToMove]
            for (i in 0 until count) {
                val m = moves[i]
                if (m == ttBest) {
                    scores[i] = 1_000_000
                } else {
                    val to = moveTo(m)
                    val cap = board[to]
                    if (cap != EMPTY) {
                        val atk = board[moveFrom(m)]
                        scores[i] = 100_000 + MATERIAL[pieceTypeOf(cap)] * 16 - MATERIAL[pieceTypeOf(atk)]
                    } else if (m == k0) {
                        scores[i] = 90_000
                    } else if (m == k1) {
                        scores[i] = 80_000
                    } else {
                        scores[i] = hTable[moveFrom(m) * 90 + to]
                    }
                }
            }
        }

        private fun pickNext(moves: IntArray, scores: IntArray, start: Int, count: Int): Int {
            var bestIdx = start
            var bestScore = scores[start]
            for (i in start + 1 until count) {
                if (scores[i] > bestScore) {
                    bestScore = scores[i]
                    bestIdx = i
                }
            }
            val tmpM = moves[start]
            moves[start] = moves[bestIdx]
            moves[bestIdx] = tmpM
            val tmpS = scores[start]
            scores[start] = scores[bestIdx]
            scores[bestIdx] = tmpS
            return moves[start]
        }

        fun quiescence(alphaIn: Int, beta: Int, ply: Int, qDepth: Int): Int {
            nodes++
            checkTime()
            if (aborted) return 0

            val standPat = evaluate()
            if (standPat >= beta) return beta
            var alpha = if (standPat > alphaIn) standPat else alphaIn
            if (qDepth <= 0 || ply >= 60) return alpha

            val moves = moveBufs[ply]
            val scores = scoreBufs[ply]
            val count = generateMoves(moves, capturesOnly = true)
            scoreMoves(moves, scores, count, ply, 0)

            val mover = sideToMove
            for (i in 0 until count) {
                val m = pickNext(moves, scores, i, count)
                val cap = makeMove(m)
                if (isInCheck(mover)) {
                    unmakeMove(m, cap)
                    continue
                }
                val score = -quiescence(-beta, -alpha, ply + 1, qDepth - 1)
                unmakeMove(m, cap)
                if (aborted) return 0
                if (score >= beta) return beta
                if (score > alpha) alpha = score
            }
            return alpha
        }

        fun negamax(depth: Int, alphaIn: Int, beta: Int, ply: Int, canNull: Boolean): Int {
            nodes++
            checkTime()
            if (aborted) return 0

            val inCheck = isInCheck(sideToMove)
            val effDepth = if (inCheck && ply < 24) depth + 1 else depth
            if (effDepth <= 0 || ply >= 60) {
                return quiescence(alphaIn, beta, ply, 5)
            }

            if (ply > 0 && hash in historyHashes) {
                return 0
            }

            val isPv = (beta - alphaIn) > 1
            val ttIdx = hash.toInt() and TT_MASK
            var ttBest = 0
            if (ttKey[ttIdx] == hash) {
                ttBest = ttMove[ttIdx]
                if (!isPv && ttDepth[ttIdx] >= effDepth) {
                    var ttVal = ttScore[ttIdx]
                    if (ttVal > MATE_SCORE - 100) ttVal -= ply
                    else if (ttVal < -MATE_SCORE + 100) ttVal += ply
                    when (ttFlag[ttIdx].toInt()) {
                        TT_EXACT -> return ttVal
                        TT_LOWER -> if (ttVal >= beta) return ttVal
                        TT_UPPER -> if (ttVal <= alphaIn) return ttVal
                    }
                }
            }

            // Null-Move Pruning (R = 2) when safe
            if (allowNullMove && canNull && !inCheck && !isPv && effDepth >= 3 && hasMajorPiece(sideToMove)) {
                val r = if (effDepth >= 6) 3 else 2
                sideToMove = sideToMove xor 1
                hash = hash xor Zobrist.sideKey
                val nullScore = -negamax(effDepth - 1 - r, -beta, -beta + 1, ply + 1, false)
                hash = hash xor Zobrist.sideKey
                sideToMove = sideToMove xor 1
                if (aborted) return 0
                if (nullScore >= beta && nullScore < MATE_SCORE - 200) {
                    return beta
                }
            }

            val moves = moveBufs[ply]
            val scores = scoreBufs[ply]
            val count = generateMoves(moves, capturesOnly = false)
            scoreMoves(moves, scores, count, ply, ttBest)

            var alpha = alphaIn
            var bestScore = -INF
            var bestMove = 0
            var legalCount = 0
            val origAlpha = alphaIn
            val mover = sideToMove

            for (i in 0 until count) {
                val m = pickNext(moves, scores, i, count)
                val cap = makeMove(m)
                if (isInCheck(mover)) {
                    unmakeMove(m, cap)
                    continue
                }
                legalCount++
                val givesCheck = isInCheck(sideToMove)

                val score: Int
                if (legalCount == 1) {
                    score = -negamax(effDepth - 1, -beta, -alpha, ply + 1, true)
                } else {
                    // Late Move Reductions (LMR) for quiet late moves
                    val reduce = if (
                        effDepth >= 3 &&
                        legalCount >= 5 &&
                        cap == EMPTY &&
                        !inCheck &&
                        !givesCheck &&
                        !isPv
                    ) {
                        if (legalCount >= 12 && effDepth >= 5) 2 else 1
                    } else 0

                    var s = -negamax(effDepth - 1 - reduce, -alpha - 1, -alpha, ply + 1, true)
                    if (s > alpha && reduce > 0) {
                        s = -negamax(effDepth - 1, -alpha - 1, -alpha, ply + 1, true)
                    }
                    if (s > alpha && s < beta) {
                        s = -negamax(effDepth - 1, -beta, -alpha, ply + 1, true)
                    }
                    score = s
                }

                unmakeMove(m, cap)
                if (aborted) return 0

                if (score > bestScore) {
                    bestScore = score
                    bestMove = m
                }
                if (score > alpha) {
                    alpha = score
                    if (alpha >= beta) {
                        if (cap == EMPTY) {
                            killers[ply][1] = killers[ply][0]
                            killers[ply][0] = m
                            val hKey = moveFrom(m) * 90 + moveTo(m)
                            val prevH = historyHeur[mover][hKey]
                            if (prevH < 60_000) {
                                historyHeur[mover][hKey] = prevH + effDepth * effDepth
                            }
                        }
                        break
                    }
                }
            }

            if (legalCount == 0) {
                return -MATE_SCORE + ply
            }

            val storeScore = when {
                bestScore > MATE_SCORE - 100 -> bestScore + ply
                bestScore < -MATE_SCORE + 100 -> bestScore - ply
                else -> bestScore
            }
            ttKey[ttIdx] = hash
            ttScore[ttIdx] = storeScore
            ttDepth[ttIdx] = effDepth
            ttMove[ttIdx] = bestMove
            ttFlag[ttIdx] = when {
                bestScore <= origAlpha -> TT_UPPER.toByte()
                bestScore >= beta -> TT_LOWER.toByte()
                else -> TT_EXACT.toByte()
            }
            return bestScore
        }
    }

    private fun createContext(
        board: BoardState,
        historyHashes: Set<Long>,
        deadlineMs: Long,
        allowNullMove: Boolean,
        shouldStop: () -> Boolean
    ): SearchContext {
        val intBoard = IntArray(90)
        for (i in 0 until 90) {
            val p = board.cells[i]
            if (p != null) intBoard[i] = pieceFromModel(p)
        }
        val side = if (board.sideToMove == Side.RED) RED else BLACK
        return SearchContext(
            board = intBoard,
            sideToMove = side,
            hash = board.zobristHash(),
            historyHashes = historyHashes,
            deadlineMs = deadlineMs,
            allowNullMove = allowNullMove,
            shouldStop = shouldStop
        )
    }

    fun evaluateStaticForRed(board: BoardState): Int {
        val ctx = createContext(board, emptySet(), Long.MAX_VALUE, false) { false }
        val score = ctx.evaluate()
        return if (board.sideToMove == Side.RED) score else -score
    }

    fun findBestMove(
        board: BoardState,
        difficulty: AiLevel,
        historyHashes: Set<Long> = emptySet(),
        shouldStop: () -> Boolean = { false }
    ): EngineSearchResult {
        val legalMoves = MoveGenerator.generateLegalMoves(board, board.sideToMove)
        if (legalMoves.isEmpty()) return EngineSearchResult(null, -MATE_SCORE, 0)
        if (legalMoves.size == 1) return EngineSearchResult(legalMoves[0], 0, 1)

        // Opening book lookup (used consistently for INTERMEDIATE/HARD/MASTER, 30% for BEGINNER)
        val useBook = difficulty != AiLevel.BEGINNER || Random.nextInt(100) < 30
        if (useBook) {
            val bookMove = OpeningBook.pickWeightedMove(board)
            if (bookMove != null) {
                return EngineSearchResult(
                    move = bookMove.move,
                    scoreForSide = 0,
                    depthReached = 0,
                    fromBook = true,
                    openingName = bookMove.openingName
                )
            }
        }

        val maxDepth: Int
        val timeBudgetMs: Long
        val useNullMove: Boolean
        when (difficulty) {
            AiLevel.BEGINNER -> {
                maxDepth = 2
                timeBudgetMs = 300L
                useNullMove = false
            }
            AiLevel.INTERMEDIATE -> {
                maxDepth = 3
                timeBudgetMs = 850L
                useNullMove = false
            }
            AiLevel.HARD -> {
                maxDepth = 5
                timeBudgetMs = 1700L
                useNullMove = true
            }
            AiLevel.MASTER -> {
                maxDepth = 7
                timeBudgetMs = 2800L
                useNullMove = true
            }
        }

        return searchIterative(board, legalMoves, maxDepth, timeBudgetMs, useNullMove, difficulty == AiLevel.BEGINNER, historyHashes, shouldStop)
    }

    fun findHintMove(
        board: BoardState,
        historyHashes: Set<Long> = emptySet(),
        shouldStop: () -> Boolean = { false }
    ): EngineSearchResult = findBestMove(board, AiLevel.HARD, historyHashes, shouldStop)

    fun analyzeAtDepth(
        board: BoardState,
        depth: Int,
        shouldStop: () -> Boolean = { false }
    ): EngineSearchResult {
        val legalMoves = MoveGenerator.generateLegalMoves(board, board.sideToMove)
        if (legalMoves.isEmpty()) return EngineSearchResult(null, -MATE_SCORE, 0)
        if (legalMoves.size == 1) {
            val next = board.applyMove(legalMoves[0])
            val ctx = createContext(next, emptySet(), Long.MAX_VALUE, false, shouldStop)
            val s = -ctx.evaluate()
            return EngineSearchResult(legalMoves[0], s, 1)
        }
        val capped = depth.coerceIn(1, 5)
        return searchIterative(
            board = board,
            legalMoves = legalMoves,
            maxDepth = capped,
            timeBudgetMs = 600L,
            useNullMove = capped >= 3,
            randomizeBeginner = false,
            historyHashes = emptySet(),
            shouldStop = shouldStop
        )
    }

    private fun searchIterative(
        board: BoardState,
        legalMoves: List<Move>,
        maxDepth: Int,
        timeBudgetMs: Long,
        useNullMove: Boolean,
        randomizeBeginner: Boolean,
        historyHashes: Set<Long>,
        shouldStop: () -> Boolean
    ): EngineSearchResult {
        val startMs = System.currentTimeMillis()
        val ctx = createContext(board, historyHashes, startMs + timeBudgetMs, useNullMove, shouldStop)

        var lastRootScores = ArrayList<Pair<Move, Int>>(legalMoves.size)
        for (m in legalMoves) lastRootScores.add(m to 0)
        var reachedDepth = 0

        for (depth in 1..maxDepth) {
            if (depth > 2 && (shouldStop() || System.currentTimeMillis() >= ctx.deadlineMs)) break
            ctx.aborted = false
            val currentScores = ArrayList<Pair<Move, Int>>(legalMoves.size)
            val orderedMoves = lastRootScores.map { it.first }
            var bestScore = -INF
            var alpha = -INF
            val beta = INF

            for (move in orderedMoves) {
                val packed = packMove(move.from.index, move.to.index)
                val cap = ctx.makeMove(packed)
                val score = if (currentScores.isEmpty()) {
                    -ctx.negamax(depth - 1, -beta, -alpha, 1, true)
                } else {
                    var s = -ctx.negamax(depth - 1, -alpha - 1, -alpha, 1, true)
                    if (s > alpha && s < beta) {
                        s = -ctx.negamax(depth - 1, -beta, -alpha, 1, true)
                    }
                    s
                }
                ctx.unmakeMove(packed, cap)
                if (ctx.aborted && depth > 1) break

                val adjScore = if (ctx.hash in historyHashes && score < MATE_SCORE - 50) {
                    score - 35
                } else {
                    score
                }
                currentScores.add(move to adjScore)
                if (adjScore > bestScore) bestScore = adjScore
                if (adjScore > alpha) alpha = adjScore
            }

            if (!ctx.aborted || depth == 1) {
                currentScores.sortByDescending { it.second }
                lastRootScores = currentScores
                reachedDepth = depth
                if (bestScore >= MATE_SCORE - 30) break
            } else {
                break
            }
        }

        if (lastRootScores.isEmpty()) {
            return EngineSearchResult(legalMoves.first(), 0, reachedDepth)
        }

        val chosen = if (randomizeBeginner) {
            val topScore = lastRootScores[0].second
            if (topScore >= MATE_SCORE - 50) {
                lastRootScores[0]
            } else {
                val pool = lastRootScores.filter { it.second >= topScore - 45 }.take(4)
                pool[Random.nextInt(pool.size)]
            }
        } else {
            lastRootScores[0]
        }

        return EngineSearchResult(
            move = chosen.first,
            scoreForSide = chosen.second,
            depthReached = reachedDepth,
            fromBook = false
        )
    }
}
