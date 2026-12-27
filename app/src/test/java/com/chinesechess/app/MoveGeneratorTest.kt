package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.GameStatus
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.MoveGenerator
import com.chinesechess.app.engine.MoveRecord
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveGeneratorTest {

    @Test
    fun initialPositionHas44LegalMovesForRed() {
        val board = BoardState.initial()
        val moves = MoveGenerator.generateLegalMoves(board, Side.RED)
        assertEquals(44, moves.size)
        val blackMoves = MoveGenerator.generateLegalMoves(board, Side.BLACK)
        assertEquals(44, blackMoves.size)
    }

    @Test
    fun horseLegBlockingPreventsMove() {
        // Red horse at (7,1), blocker at (6,1) blocks upward jumps (5,0) and (5,2)
        val board = BoardState.fromFen("4k4/9/9/9/9/9/1P7/1N7/9/3K5 w")
        val horseMoves = MoveGenerator.generateLegalMovesFrom(board, Pos(7, 1)).map { it.to }.toSet()
        assertFalse(Pos(5, 0) in horseMoves)
        assertFalse(Pos(5, 2) in horseMoves)
        assertTrue(Pos(6, 3) in horseMoves)
        assertTrue(Pos(8, 3) in horseMoves)
    }

    @Test
    fun elephantEyeBlockingAndNoRiverCrossing() {
        // Red elephant at (5,2): cannot cross to row 3; if (6,3) occupied cannot go to (7,4)
        val board = BoardState.fromFen("4k4/9/9/9/9/2B6/3P5/9/9/3K5 w")
        val moves = MoveGenerator.generateLegalMovesFrom(board, Pos(5, 2)).map { it.to }.toSet()
        assertFalse(Pos(3, 0) in moves)
        assertFalse(Pos(3, 4) in moves)
        assertFalse(Pos(7, 4) in moves)
        assertTrue(Pos(7, 0) in moves)
    }

    @Test
    fun cannonJumpsExactlyOneScreenToCapture() {
        // Red cannon at (7,1), screen at (4,1), enemy at (1,1), enemy behind at (0,1)
        val board = BoardState.fromFen("1r2k4/1p7/9/9/1P7/9/9/1C7/9/3K5 w")
        val targets = MoveGenerator.generateLegalMovesFrom(board, Pos(7, 1)).map { it.to }.toSet()
        assertTrue(Pos(1, 1) in targets) // capture first behind screen
        assertFalse(Pos(0, 1) in targets) // cannot jump two
        assertFalse(Pos(4, 1) in targets) // cannot capture screen directly
        assertTrue(Pos(5, 1) in targets) // can move freely before screen
    }

    @Test
    fun soldierCannotMoveSidewaysBeforeRiverButCanAfter() {
        val before = BoardState.fromFen("4k4/9/9/9/9/9/4P4/9/9/3K5 w")
        val beforeTargets = MoveGenerator.generateLegalMovesFrom(before, Pos(6, 4)).map { it.to }.toSet()
        assertEquals(setOf(Pos(5, 4)), beforeTargets)

        val after = BoardState.fromFen("4k4/9/9/9/4P4/9/9/9/9/3K5 w")
        val afterTargets = MoveGenerator.generateLegalMovesFrom(after, Pos(4, 4)).map { it.to }.toSet()
        assertEquals(setOf(Pos(3, 4), Pos(4, 3), Pos(4, 5)), afterTargets)
    }

    @Test
    fun flyingGeneralPreventsExposingKing() {
        // Red rook at (5,4) between Black k(0,4) and Red K(9,4) cannot leave col 4
        val board = BoardState.fromFen("4k4/9/9/9/9/4R4/9/9/9/4K4 w")
        val targets = MoveGenerator.generateLegalMovesFrom(board, Pos(5, 4)).map { it.to }.toSet()
        assertTrue(targets.all { it.col == 4 })
    }

    @Test
    fun stalemateIsLossInXiangqi() {
        // Black k at (0,3) is NOT in check, but (0,4) is faced by K(9,4), (1,3) covered by R(1,8)
        val board = BoardState.fromFen("3k5/8R/9/9/9/9/9/9/9/4K4 b")
        assertFalse(MoveGenerator.isInCheck(board, Side.BLACK))
        val status = MoveGenerator.evaluateGameEnd(board, emptyList(), emptyList(), 0)
        assertEquals(GameStatus.RED_WIN_STALEMATE, status)
    }

    @Test
    fun checkmateDetectedProperly() {
        val board = BoardState.fromFen("3k2R2/3r5/9/9/9/9/9/9/9/4K4 b")
        assertTrue(MoveGenerator.isInCheck(board, Side.BLACK))
        val status = MoveGenerator.evaluateGameEnd(board, emptyList(), emptyList(), 0)
        assertEquals(GameStatus.RED_WIN_CHECKMATE, status)
    }

    @Test
    fun repetitionAndPerpetualCheckDetected() {
        val b = BoardState.fromFen("4k4/9/9/9/9/9/9/9/3R5/4K4 w")
        val h1 = b.zobristHash()
        val h2 = h1 + 1L
        val dummyMove = Move(Pos(8, 3), Pos(8, 4))
        // Non-checking 3-fold repetition -> DRAW_REPETITION
        val nonCheckRecs = listOf(
            MoveRecord(dummyMove, "a", b.toFen(), h2, false),
            MoveRecord(dummyMove, "b", b.toFen(), h1, false),
            MoveRecord(dummyMove, "c", b.toFen(), h2, false),
            MoveRecord(dummyMove, "d", b.toFen(), h1, false)
        )
        val drawStatus = MoveGenerator.evaluateGameEnd(b, listOf(h1, h2, h1, h2, h1), nonCheckRecs, 0)
        assertEquals(GameStatus.DRAW_REPETITION, drawStatus)

        // Perpetual check by Black (last mover is Black since sideToMove is RED)
        val checkRecs = listOf(
            MoveRecord(dummyMove, "a", b.toFen(), h2, false),
            MoveRecord(dummyMove, "b", b.toFen(), h1, true),
            MoveRecord(dummyMove, "c", b.toFen(), h2, false),
            MoveRecord(dummyMove, "d", b.toFen(), h1, true)
        )
        val perpStatus = MoveGenerator.evaluateGameEnd(b, listOf(h1, h2, h1, h2, h1), checkRecs, 0)
        assertEquals(GameStatus.RED_WIN_PERPETUAL_CHECK, perpStatus)
    }

    @Test
    fun insufficientMaterialDrawDetected() {
        val board = BoardState.fromFen("3ak4/4a4/2b1b4/9/9/9/9/4B4/4A4/4K4 w")
        assertEquals(GameStatus.DRAW_INSUFFICIENT_MATERIAL, MoveGenerator.evaluateGameEnd(board, emptyList(), emptyList(), 0))
    }
}
