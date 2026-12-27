package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChineseNotation
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.MoveGenerator
import com.chinesechess.app.engine.MoveRecord
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.PositionEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V2FeaturesTest {

    @Test
    fun positionEvaluatorIsBalancedAtStartAndDetectsMaterialAdvantage() {
        val start = BoardState.initial()
        val startScore = PositionEvaluator.evaluateForRed(start)
        assertTrue("Expected near-zero start eval, got $startScore", startScore in -30..30)

        // Missing Black Chariot at (0,0) -> Red should be ahead by > 800
        val advantage = start.withPiece(Pos(0, 0), null)
        val advScore = PositionEvaluator.evaluateForRed(advantage)
        assertTrue("Expected Red > +800 without Black rook, got $advScore", advScore > 800)
    }

    @Test
    fun exportGameTextIncludesFensAndNumberedChineseMoves() {
        val start = BoardState.initial()
        val m1 = Move(Pos(7, 7), Pos(7, 4)) // 炮二平五
        val b1 = start.applyMove(m1)
        val n1 = ChineseNotation.formatMove(start, m1)
        val rec1 = MoveRecord(m1, n1, b1.toFen(), b1.zobristHash(), MoveGenerator.isInCheck(b1, b1.sideToMove))

        val m2 = Move(Pos(0, 7), Pos(2, 6)) // 馬8进7
        val b2 = b1.applyMove(m2)
        val n2 = ChineseNotation.formatMove(b1, m2)
        val rec2 = MoveRecord(m2, n2, b2.toFen(), b2.zobristHash(), MoveGenerator.isInCheck(b2, b2.sideToMove))

        val text = ChineseNotation.exportGameText("测试对局", start.toFen(), b2.toFen(), listOf(rec1, rec2))
        assertTrue(text.contains("测试对局"))
        assertTrue(text.contains(start.toFen()))
        assertTrue(text.contains("1. 炮二平五  馬8进7"))
    }

    @Test
    fun fenParserHandlesTrailingCounters() {
        val fullFen = "${BoardState.INITIAL_FEN} - - 0 1"
        val parsed = BoardState.fromFen(fullFen)
        assertEquals(BoardState.initial(), parsed)
    }
}
