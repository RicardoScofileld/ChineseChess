package com.chinesechess.app

import com.chinesechess.app.data.EndgamePuzzles
import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChessAI
import com.chinesechess.app.engine.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EndgamePuzzlesTest {

    @Test
    fun all36EndgamePuzzlesAreValidAndSolvable() {
        assertEquals(36, EndgamePuzzles.all.size)
        val ids = EndgamePuzzles.all.map { it.id }.toSet()
        assertEquals(36, ids.size)

        val failures = mutableListOf<String>()
        for (puzzle in EndgamePuzzles.all) {
            if (puzzle.parMoves <= 0) {
                failures.add("${puzzle.id}: parMoves must be > 0")
                continue
            }
            val board = BoardState.fromFen(puzzle.fen)
            if (puzzle.fen != board.toFen()) {
                failures.add("${puzzle.id}: FEN round-trip mismatch (${board.toFen()})")
                continue
            }
            if (board.sideToMove != Side.RED) {
                failures.add("${puzzle.id}: expected Red to move")
                continue
            }
            val validation = BoardState.validateSetupPosition(board)
            if (!validation.isValid) {
                failures.add("${puzzle.id} (${puzzle.title}) invalid: ${validation.errorMessage}")
                continue
            }
            val maxMoves = puzzle.maxSuggestedMoves
            if (maxMoves != null && !ChessAI.hasForcedWinInMoves(board, maxMoves)) {
                failures.add("${puzzle.id} (${puzzle.title}) NO forced win in $maxMoves moves! FEN=${puzzle.fen}")
            }
        }
        assertTrue("Endgame puzzle failures:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun calculateStarsBoundariesWork() {
        val sample = EndgamePuzzles.all.first { it.parMoves == 2 }
        assertEquals(3, EndgamePuzzles.calculateStars(sample, 1))
        assertEquals(3, EndgamePuzzles.calculateStars(sample, 2))
        assertEquals(2, EndgamePuzzles.calculateStars(sample, 3))
        assertEquals(2, EndgamePuzzles.calculateStars(sample, 4))
        assertEquals(1, EndgamePuzzles.calculateStars(sample, 5))
    }
}
