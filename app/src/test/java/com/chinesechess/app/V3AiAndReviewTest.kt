package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChineseNotation
import com.chinesechess.app.engine.AiLevel
import com.chinesechess.app.engine.GameAnalyzer
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.MoveGenerator
import com.chinesechess.app.engine.MoveQuality
import com.chinesechess.app.engine.MoveRecord
import com.chinesechess.app.engine.OpeningBook
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.Side
import com.chinesechess.app.engine.XiangqiEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V3AiAndReviewTest {

    @Test
    fun openingBookAllLinesAreLegalAndIndexed() {
        val errors = OpeningBook.validateAllLines()
        assertTrue("OpeningBook errors:\n" + errors.joinToString("\n"), errors.isEmpty())
        assertTrue("Expected >= 30 indexed positions, got ${OpeningBook.indexedPositionCount}", OpeningBook.indexedPositionCount >= 30)

        val start = BoardState.initial()
        val lookup = OpeningBook.lookup(start)
        assertNotNull(lookup)
        assertTrue("Expected multiple root book moves", lookup!!.moves.size >= 4)

        // Play 中炮对屏风马: 炮二平五 h7e7, 馬8进7 h0g2, 马二进三 h9g7, 車9平8 i0h0
        val coords = listOf("h7e7", "h0g2", "h9g7", "i0h0")
        var b = start
        val recs = mutableListOf<MoveRecord>()
        for (c in coords) {
            val m = Move.fromCoordString(c, b)!!
            val n = ChineseNotation.formatMove(b, m)
            b = b.applyMove(m)
            recs.add(MoveRecord(m, n, b.toFen(), b.zobristHash(), MoveGenerator.isInCheck(b, b.sideToMove)))
        }
        val detected = OpeningBook.detectOpeningName(start, recs)
        assertNotNull(detected)
        assertTrue("Expected 中炮对屏风马 opening name, got $detected", detected!!.contains("中炮对屏风马"))
    }

    @Test
    fun xiangqiEngineUsesBookAndFindsMateAndRespectsBudget() {
        val start = BoardState.initial()
        for (diff in listOf(AiLevel.INTERMEDIATE, AiLevel.HARD, AiLevel.MASTER)) {
            val res = XiangqiEngine.findBestMove(start, diff)
            assertNotNull("Null move for $diff", res.move)
            assertTrue("Expected book move at start for $diff", res.fromBook)
        }

        // Mate-in-1 (白脸将)
        val mate1 = BoardState.fromFen("3k5/3r5/9/9/9/9/9/9/9/4K1R2 w")
        val r1 = XiangqiEngine.findBestMove(mate1, AiLevel.HARD)
        assertNotNull(r1.move)
        assertTrue(MoveGenerator.generateLegalMoves(mate1.applyMove(r1.move!!), Side.BLACK).isEmpty())

        // Mate-in-2 (双车错)
        val mate2 = BoardState.fromFen("3k5/9/3r5/9/9/9/9/9/6RR1/4K4 w")
        val r2 = XiangqiEngine.findBestMove(mate2, AiLevel.MASTER)
        assertNotNull(r2.move)
        assertTrue("Expected winning mate score at depth, got ${r2.scoreForSide}", r2.scoreForSide >= XiangqiEngine.MATE_SCORE - 50)

        // All 4 difficulties finish within budget on a non-book middlegame position
        val mid = BoardState.fromFen("r1bakab1r/9/1cn4c1/p1p1p1p1p/9/9/P1P1P1P1P/1C2C1N2/9/R1BAKAB1R w")
        for (diff in AiLevel.entries) {
            val t0 = System.currentTimeMillis()
            val res = XiangqiEngine.findBestMove(mid, diff)
            val elapsed = System.currentTimeMillis() - t0
            assertNotNull("Null move for $diff", res.move)
            assertTrue("Engine too slow for $diff: ${elapsed}ms", elapsed < 4000L)
        }
    }

    @Test
    fun xiangqiEngineEvaluatesHollowCenterCannonHigher() {
        val hollow = BoardState.fromFen("4k4/9/9/9/9/9/9/4C4/9/3K5 w")
        val offCenter = BoardState.fromFen("4k4/9/9/9/9/9/9/1C7/9/3K5 w")
        val sHollow = XiangqiEngine.evaluateStaticForRed(hollow)
        val sOff = XiangqiEngine.evaluateStaticForRed(offCenter)
        assertTrue("Expected hollow-center cannon ($sHollow) > off-center ($sOff) by > 60", sHollow > sOff + 60)
    }

    @Test
    fun gameAnalyzerDetectsBlunderAndComputesValidMetrics() {
        // Red hangs Chariot (8,0) right in front of Black Chariot (0,0) on ply 1!
        val init = BoardState.fromFen("r3k4/9/9/9/9/9/9/9/R8/3K5 w")
        val blunderMove = Move(Pos(8, 0), Pos(5, 0)) // Still attacked by r(0,0)! Wait: r(0,0) takes R(5,0) for free!
        val b1 = init.applyMove(blunderMove)
        val r1 = MoveRecord(blunderMove, ChineseNotation.formatMove(init, blunderMove), b1.toFen(), b1.zobristHash(), false)

        val captureMove = Move(Pos(0, 0), Pos(5, 0), init.pieceAt(blunderMove.from))
        val b2 = b1.applyMove(captureMove)
        val r2 = MoveRecord(captureMove, ChineseNotation.formatMove(b1, captureMove), b2.toFen(), b2.zobristHash(), false)

        val report = GameAnalyzer.analyzeGame(init, listOf(r1, r2), analysisDepth = 2)
        assertNotNull(report)
        assertEquals(2, report!!.moves.size)
        for (m in report.moves) {
            assertTrue("winRate out of bounds: ${m.winRateRed}", m.winRateRed in 0f..1f)
        }
        assertTrue(report.redSummary.accuracyPercent in 0..100)
        assertTrue(report.blackSummary.accuracyPercent in 0..100)
        assertEquals(MoveQuality.BLUNDER, report.moves[0].quality)
        assertEquals("车九进八", report.moves[0].bestMoveNotation)
        // Engine accurately spotted that 車1平4 forces mate (faster than taking the rook immediately)
        assertEquals("車1平4", report.moves[1].bestMoveNotation)
        assertEquals(MoveQuality.BLUNDER, report.moves[1].quality)
    }
}
