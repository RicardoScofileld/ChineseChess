package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChessAI
import com.chinesechess.app.engine.Difficulty
import com.chinesechess.app.engine.MoveGenerator
import com.chinesechess.app.engine.Side
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessAITest {

    @Test
    fun aiFindsImmediateMateInOne() {
        // White-face mate: Red R(9,6) -> (0,6) mates Black k(0,3)
        val board = BoardState.fromFen("3k5/3r5/9/9/9/9/9/9/9/4K1R2 w")
        val best = ChessAI.findBestMove(board, Difficulty.INTERMEDIATE)
        assertNotNull(best)
        val after = board.applyMove(best!!)
        assertTrue(
            "Expected immediate mate, got $best",
            MoveGenerator.generateLegalMoves(after, Side.BLACK).isEmpty()
        )
    }

    @Test
    fun aiReturnsLegalMoveAcrossAllDifficulties() {
        val board = BoardState.initial()
        val legal = MoveGenerator.generateLegalMoves(board, Side.RED).map { it.toCoordString() }.toSet()
        for (diff in Difficulty.entries) {
            val start = System.currentTimeMillis()
            val move = ChessAI.findBestMove(board, diff)
            val elapsed = System.currentTimeMillis() - start
            assertNotNull("Null move for $diff", move)
            assertTrue("Illegal move $move for $diff", move!!.toCoordString() in legal)
            assertTrue("AI took too long for $diff: ${elapsed}ms", elapsed < 4500L)
        }
    }
}
