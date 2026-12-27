package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChineseNotation
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.Pos
import org.junit.Assert.assertEquals
import org.junit.Test

class ChineseNotationTest {

    @Test
    fun openingRedAndBlackMoves() {
        val start = BoardState.initial()
        // Red Cannon 2 to 5: (7,7) -> (7,4)
        val redCannon = Move(Pos(7, 7), Pos(7, 4))
        assertEquals("炮二平五", ChineseNotation.formatMove(start, redCannon))

        // Red Horse 2 to 3: (9,7) -> (7,6)
        val redHorse = Move(Pos(9, 7), Pos(7, 6))
        assertEquals("马二进三", ChineseNotation.formatMove(start, redHorse))

        // Red Soldier 7 forward 1: (6,2) -> (5,2)
        val redSoldier = Move(Pos(6, 2), Pos(5, 2))
        assertEquals("兵七进一", ChineseNotation.formatMove(start, redSoldier))

        // Black Cannon 8 to 5: (2,7) -> (2,4)
        val afterRed = start.applyMove(redCannon)
        val blackCannon = Move(Pos(2, 7), Pos(2, 4))
        assertEquals("砲8平5", ChineseNotation.formatMove(afterRed, blackCannon))

        // Black Horse 8 to 7: (0,7) -> (2,6)
        val blackHorse = Move(Pos(0, 7), Pos(2, 6))
        assertEquals("馬8进7", ChineseNotation.formatMove(afterRed, blackHorse))
    }

    @Test
    fun sameColumnDisambiguationWorks() {
        // Two Red chariots on col 0: front at (3,0), rear at (7,0)
        val board = BoardState.fromFen("4k4/9/9/R8/9/9/9/R8/9/4K4 w")
        assertEquals("前车进二", ChineseNotation.formatMove(board, Move(Pos(3, 0), Pos(1, 0))))
        assertEquals("后车退一", ChineseNotation.formatMove(board, Move(Pos(7, 0), Pos(8, 0))))
    }
}
