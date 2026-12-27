package com.chinesechess.app

import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChineseNotation
import com.chinesechess.app.engine.GameStatus
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.MoveGenerator
import com.chinesechess.app.engine.MoveRecord
import com.chinesechess.app.engine.NotationImporter
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.Side
import com.chinesechess.app.lan.LanMessage
import com.chinesechess.app.lan.LanProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V4FeaturesTest {

    @Test
    fun notationImporterParsesExportedChineseAndCoordTranscripts() {
        val start = BoardState.initial()
        val coords = listOf("h7e7", "h0g2", "h9g7", "i0h0")
        var b = start
        val recs = mutableListOf<MoveRecord>()
        for (c in coords) {
            val m = Move.fromCoordString(c, b)!!
            val n = ChineseNotation.formatMove(b, m)
            b = b.applyMove(m)
            recs.add(MoveRecord(m, n, b.toFen(), b.zobristHash(), false))
        }

        // 1. Round-trip exported transcript
        val exported = ChineseNotation.exportGameText("导出测试", start.toFen(), b.toFen(), recs)
        val imported1 = NotationImporter.importTranscript(exported).getOrThrow()
        assertEquals(4, imported1.records.size)
        assertEquals(b, imported1.finalBoard)

        // 2. Raw mixed simplified/traditional Chinese notation
        val rawChinese = "1. 炮二平五 馬8进7\n2. 马二进三 車9平8"
        val imported2 = NotationImporter.importTranscript(rawChinese).getOrThrow()
        assertEquals(4, imported2.records.size)
        assertEquals(b, imported2.finalBoard)

        // 3. Coordinate moves
        val imported3 = NotationImporter.importTranscript("h7e7 h0g2 h9g7 i0h0").getOrThrow()
        assertEquals(b, imported3.finalBoard)

        // 4. Custom FEN header
        val customFen = "3k5/3r5/9/9/9/9/9/9/9/4K1R2 w"
        val imported4 = NotationImporter.importTranscript("FEN: $customFen\n1. 车三进九").getOrThrow()
        assertEquals(1, imported4.records.size)
        assertTrue(MoveGenerator.generateLegalMoves(imported4.finalBoard, Side.BLACK).isEmpty())

        // 5. Illegal move fails cleanly
        assertTrue(NotationImporter.importTranscript("1. 车一进九").isFailure)
    }

    @Test
    fun perpetualChaseAdjudicatedAsLoss() {
        val b = BoardState.fromFen("4k4/9/9/4n4/9/9/9/9/4R4/3K5 w")
        val chaseMove = Move(Pos(8, 4), Pos(6, 4))
        val bAfter = b.applyMove(chaseMove)
        assertTrue("Expected chase move to detect chasing unprotected horse", MoveGenerator.didMoveChase(b, chaseMove, bAfter))

        val h1 = b.zobristHash()
        val h2 = h1 + 1L
        val dummy = Move(Pos(8, 4), Pos(7, 4))
        val records = listOf(
            MoveRecord(dummy, "r1", b.toFen(), h2, gaveCheck = false, chasedEnemy = true),
            MoveRecord(dummy, "b1", b.toFen(), h1, gaveCheck = false, chasedEnemy = false),
            MoveRecord(dummy, "r2", b.toFen(), h2, gaveCheck = false, chasedEnemy = true),
            MoveRecord(dummy, "b2", b.toFen(), h1, gaveCheck = false, chasedEnemy = false)
        )
        val status = MoveGenerator.evaluateGameEnd(b, listOf(h1, h2, h1, h2, h1), records, 0)
        assertEquals(GameStatus.BLACK_WIN_PERPETUAL_CHASE, status)
    }

    @Test
    fun lanProtocolRoundTripsAllMessageTypes() {
        val samples = listOf(
            LanMessage.Hello("房主小王", Side.RED),
            LanMessage.MoveMsg("h7e7"),
            LanMessage.Resign,
            LanMessage.DrawOffer,
            LanMessage.DrawResponse(true),
            LanMessage.UndoRequest,
            LanMessage.UndoResponse(false),
            LanMessage.RestartRequest,
            LanMessage.RestartResponse(true),
            LanMessage.Bye
        )
        for (msg in samples) {
            val encoded = LanProtocol.encode(msg)
            val decoded = LanProtocol.decode(encoded)
            assertNotNull("Failed to decode: $encoded", decoded)
            assertEquals(msg, decoded)
        }
    }

    @Test
    fun local2PLayoutEnumValuesExist() {
        val values = com.chinesechess.app.engine.Local2PLayout.entries
        assertEquals(2, values.size)
        assertEquals("同向", com.chinesechess.app.engine.Local2PLayout.SAME_DIRECTION.label)
        assertEquals("对向", com.chinesechess.app.engine.Local2PLayout.FACE_TO_FACE.label)
    }
}
