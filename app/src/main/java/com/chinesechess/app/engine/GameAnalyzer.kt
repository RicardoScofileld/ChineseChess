package com.chinesechess.app.engine

import kotlin.math.exp
import kotlin.math.roundToInt

enum class MoveQuality(val label: String, val badge: String) {
    BOOK("开局", "书"),
    BRILLIANT("妙手", "妙"),
    GOOD("好棋", "好"),
    INACCURACY("缓手", "缓"),
    MISTAKE("失误", "误"),
    BLUNDER("漏招", "漏")
}

data class MoveAnalysis(
    val ply: Int,
    val mover: Side,
    val playedNotation: String,
    val evalForRedAfter: Int,
    val winRateRed: Float,
    val evalDrop: Int,
    val quality: MoveQuality,
    val bestMove: Move?,
    val bestMoveNotation: String?,
    val comment: String
)

data class SideReviewSummary(
    val accuracyPercent: Int,
    val brilliantCount: Int,
    val goodCount: Int,
    val inaccuracyCount: Int,
    val mistakeCount: Int,
    val blunderCount: Int
)

data class GameReviewReport(
    val initialEvalForRed: Int,
    val initialWinRateRed: Float,
    val moves: List<MoveAnalysis>,
    val redSummary: SideReviewSummary,
    val blackSummary: SideReviewSummary
)

object GameAnalyzer {

    fun scoreToRedWinRate(scoreForRed: Int): Float {
        if (scoreForRed >= XiangqiEngine.MATE_SCORE - 500) return 0.99f
        if (scoreForRed <= -(XiangqiEngine.MATE_SCORE - 500)) return 0.01f
        val rate = 1.0 / (1.0 + exp(-scoreForRed / 360.0))
        return rate.toFloat().coerceIn(0.02f, 0.98f)
    }

    fun analyzeGame(
        initialBoard: BoardState,
        records: List<MoveRecord>,
        analysisDepth: Int = 3,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        shouldStop: () -> Boolean = { false }
    ): GameReviewReport? {
        if (records.isEmpty()) return null

        val initEval = XiangqiEngine.evaluateStaticForRed(initialBoard)
        val initWinRate = scoreToRedWinRate(initEval)

        val analyzed = ArrayList<MoveAnalysis>(records.size)
        var currentBoard = initialBoard

        for (i in records.indices) {
            if (shouldStop()) return null
            val rec = records[i]
            val mover = currentBoard.sideToMove
            val move = rec.move
            val boardAfter = currentBoard.applyMove(move)
            val isBook = OpeningBook.isBookMove(currentBoard, move)

            val analysis = if (isBook) {
                val evalRed = XiangqiEngine.evaluateStaticForRed(boardAfter)
                MoveAnalysis(
                    ply = i + 1,
                    mover = mover,
                    playedNotation = rec.notation,
                    evalForRedAfter = evalRed,
                    winRateRed = scoreToRedWinRate(evalRed),
                    evalDrop = 0,
                    quality = MoveQuality.BOOK,
                    bestMove = move,
                    bestMoveNotation = rec.notation,
                    comment = "开局定式"
                )
            } else {
                val staticBeforeForMover = XiangqiEngine.evaluateStaticForRed(currentBoard) *
                    if (mover == Side.RED) 1 else -1
                val bestRes = XiangqiEngine.analyzeAtDepth(currentBoard, analysisDepth, shouldStop)
                if (shouldStop()) return null
                val bestMove = bestRes.move
                val bestScoreForMover = bestRes.scoreForSide
                val matchedBest = bestMove != null &&
                    bestMove.from == move.from &&
                    bestMove.to == move.to

                val playedScoreForMover = if (matchedBest) {
                    bestScoreForMover
                } else {
                    val afterRes = XiangqiEngine.analyzeAtDepth(
                        board = boardAfter,
                        depth = (analysisDepth - 1).coerceAtLeast(2),
                        shouldStop = shouldStop
                    )
                    if (shouldStop()) return null
                    -afterRes.scoreForSide
                }

                val evalDrop = (bestScoreForMover - playedScoreForMover).coerceAtLeast(0)
                val evalRedAfter = if (mover == Side.RED) playedScoreForMover else -playedScoreForMover
                val missedMate = bestScoreForMover >= XiangqiEngine.MATE_SCORE - 200 &&
                    playedScoreForMover < 10_000

                val quality = when {
                    missedMate || evalDrop >= 260 -> MoveQuality.BLUNDER
                    evalDrop >= 120 -> MoveQuality.MISTAKE
                    evalDrop >= 45 -> MoveQuality.INACCURACY
                    evalDrop <= 10 && (
                        bestScoreForMover >= XiangqiEngine.MATE_SCORE - 200 ||
                            (matchedBest && playedScoreForMover - staticBeforeForMover >= 180)
                        ) -> MoveQuality.BRILLIANT
                    else -> MoveQuality.GOOD
                }

                val bestNotation = bestMove?.let { ChineseNotation.formatMove(currentBoard, it) }
                val lossStr = "%.1f".format(evalDrop / 100f)
                val comment = when (quality) {
                    MoveQuality.BOOK -> "开局定式"
                    MoveQuality.BRILLIANT -> if (bestScoreForMover >= XiangqiEngine.MATE_SCORE - 200) {
                        "妙手！发现必杀机会"
                    } else {
                        "妙手！走出关键战术着法"
                    }
                    MoveQuality.GOOD -> "好棋，保持最佳节奏"
                    MoveQuality.INACCURACY -> "略缓（-$lossStr），推荐 $bestNotation"
                    MoveQuality.MISTAKE -> "失误（-$lossStr），更佳着法：$bestNotation"
                    MoveQuality.BLUNDER -> when {
                        missedMate -> "漏杀！推荐 $bestNotation 可胜"
                        evalDrop >= 50_000 -> "严重漏招，陷入被杀，推荐 $bestNotation"
                        else -> "严重漏招（-$lossStr），推荐 $bestNotation"
                    }
                }

                MoveAnalysis(
                    ply = i + 1,
                    mover = mover,
                    playedNotation = rec.notation,
                    evalForRedAfter = evalRedAfter,
                    winRateRed = scoreToRedWinRate(evalRedAfter),
                    evalDrop = evalDrop,
                    quality = quality,
                    bestMove = bestMove,
                    bestMoveNotation = bestNotation,
                    comment = comment
                )
            }

            analyzed.add(analysis)
            currentBoard = boardAfter
            onProgress(i + 1, records.size)
        }

        return GameReviewReport(
            initialEvalForRed = initEval,
            initialWinRateRed = initWinRate,
            moves = analyzed,
            redSummary = summarize(analyzed.filter { it.mover == Side.RED }),
            blackSummary = summarize(analyzed.filter { it.mover == Side.BLACK })
        )
    }

    private fun summarize(moves: List<MoveAnalysis>): SideReviewSummary {
        if (moves.isEmpty()) {
            return SideReviewSummary(100, 0, 0, 0, 0, 0)
        }
        var brilliant = 0
        var good = 0
        var inaccuracy = 0
        var mistake = 0
        var blunder = 0
        var penaltySum = 0.0

        for (m in moves) {
            when (m.quality) {
                MoveQuality.BOOK -> good++
                MoveQuality.BRILLIANT -> brilliant++
                MoveQuality.GOOD -> good++
                MoveQuality.INACCURACY -> {
                    inaccuracy++
                    penaltySum += 6.0
                }
                MoveQuality.MISTAKE -> {
                    mistake++
                    penaltySum += 16.0
                }
                MoveQuality.BLUNDER -> {
                    blunder++
                    penaltySum += 30.0
                }
            }
        }
        val accuracy = (100.0 - penaltySum / moves.size).roundToInt().coerceIn(15, 100)
        return SideReviewSummary(
            accuracyPercent = accuracy,
            brilliantCount = brilliant,
            goodCount = good,
            inaccuracyCount = inaccuracy,
            mistakeCount = mistake,
            blunderCount = blunder
        )
    }
}
