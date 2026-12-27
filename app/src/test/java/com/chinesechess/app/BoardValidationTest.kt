package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.Piece
import com.chinesechess.app.engine.PieceType
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardValidationTest {

    @Test
    fun fenRoundTripPreservesPosition() {
        val initial = BoardState.initial()
        assertEquals(BoardState.INITIAL_FEN, initial.toFen())
        assertEquals(initial, BoardState.fromFen(initial.toFen()))
    }

    @Test
    fun initialAndGeneralsOnlyAreValid() {
        assertTrue(BoardState.validateSetupPosition(BoardState.initial()).isValid)
        assertTrue(BoardState.validateSetupPosition(BoardState.generalsOnly().withPiece(Pos(5, 4), Piece(Side.RED, PieceType.SOLDIER))).isValid)
    }

    @Test
    fun missingGeneralRejected() {
        val b = BoardState.fromFen("9/9/9/9/9/9/9/9/9/4K4 w")
        assertFalse(BoardState.validateSetupPosition(b).isValid)
    }

    @Test
    fun facingGeneralsRejected() {
        val b = BoardState.generalsOnly() // K(9,4) directly facing k(0,4)
        assertFalse(BoardState.validateSetupPosition(b).isValid)
    }

    @Test
    fun nonMoverInCheckRejected() {
        // Black k(0,4) already in check by Red R(0,8), yet Red to move
        val b = BoardState.fromFen("4k3R/9/9/9/9/9/9/9/9/3K5 w")
        assertFalse(BoardState.validateSetupPosition(b).isValid)
    }

    @Test
    fun invalidPlacementZonesRejected() {
        assertFalse(BoardState.isValidPlacement(Piece(Side.RED, PieceType.ELEPHANT), Pos(4, 2))) // crossed river
        assertFalse(BoardState.isValidPlacement(Piece(Side.RED, PieceType.ADVISOR), Pos(8, 3))) // not advisor square
        assertFalse(BoardState.isValidPlacement(Piece(Side.RED, PieceType.SOLDIER), Pos(8, 4))) // behind start line
        assertFalse(BoardState.isValidPlacement(Piece(Side.BLACK, PieceType.SOLDIER), Pos(1, 4))) // behind start line
        assertFalse(BoardState.isValidPlacement(Piece(Side.RED, PieceType.GENERAL), Pos(6, 4))) // outside palace
    }
}
