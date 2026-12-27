package com.chinesechess.app.engine

import kotlin.random.Random

data class BookMove(
    val move: Move,
    val weight: Int,
    val openingName: String
)

data class BookLookupResult(
    val moves: List<BookMove>,
    val openingName: String?
)

/**
 * Curated Xiangqi opening book covering classic mainlines:
 * 中炮(屏风马/顺炮/列炮/反宫马/单提马), 仙人指路, 飞相局, 起马局.
 * Every line is indexed from BoardState.initial() by Zobrist hash so hashes are exact.
 */
object OpeningBook {

    private data class BookLine(
        val name: String,
        val weight: Int,
        val coords: List<String>
    )

    // Coordinates: col a..i (0..8), row 0 (Black back) .. 9 (Red back)
    // Red 炮二平五 = h7e7, 马二进三 = h9g7, 车一平二 = i9h9, 兵七进一 = c6c5
    // Black 馬8进7 = h0g2, 馬2进3 = b0c2, 砲8平5 = h2e2, 卒7进1 = g3g4
    private val LINES: List<BookLine> = listOf(
        // === 中炮对屏风马 ===
        BookLine("中炮对屏风马·过河车", 32, listOf("h7e7", "h0g2", "h9g7", "i0h0", "i9h9", "b0c2", "c6c5", "g3g4", "h9h3")),
        BookLine("中炮对屏风马·过河车平炮兑车", 28, listOf("h7e7", "h0g2", "h9g7", "i0h0", "i9h9", "b0c2", "c6c5", "g3g4", "h9h3", "h2i2")),
        BookLine("中炮对屏风马·进七兵", 24, listOf("h7e7", "h0g2", "h9g7", "g3g4", "i9h9", "b0c2", "c6c5", "i0h0", "b9c7")),
        BookLine("中炮对屏风马·五七炮", 26, listOf("h7e7", "h0g2", "h9g7", "g3g4", "i9h9", "b0c2", "c6c5", "i0h0", "b7c7")),
        BookLine("中炮对屏风马·五六炮", 18, listOf("h7e7", "h0g2", "h9g7", "b0c2", "i9h9", "i0h0", "c6c5", "g3g4", "b7d7")),
        BookLine("中炮对屏风马·左正马", 16, listOf("h7e7", "h0g2", "h9g7", "b0c2", "b9c7", "i0h0", "i9h9", "g3g4")),
        BookLine("中炮对屏风马·进三兵", 14, listOf("h7e7", "h0g2", "h9g7", "c3c4", "i9h9", "b0c2", "g6g5", "i0h0")),
        BookLine("中炮对屏风马·缓开车", 15, listOf("h7e7", "h0g2", "h9g7", "i0h0", "i9h9", "b0c2", "b9c7", "c3c4", "g6g5")),
        BookLine("中炮对屏风马·急进中兵", 14, listOf("h7e7", "h0g2", "h9g7", "i0h0", "i9h9", "b0c2", "e6e5", "g3g4", "e5e4")),
        BookLine("左中炮对屏风马", 18, listOf("b7e7", "b0c2", "b9c7", "a0b0", "a9b9", "h0g2", "g6g5", "c3c4")),
        BookLine("左中炮对屏风马·过河车", 14, listOf("b7e7", "b0c2", "b9c7", "h0g2", "a9b9", "a0b0", "g6g5", "c3c4", "b9b3")),

        // === 中炮对顺炮 ===
        BookLine("顺炮直车对横车", 22, listOf("h7e7", "h2e2", "h9g7", "h0g2", "i9h9", "i0i1", "b9c7", "i1d1")),
        BookLine("顺炮直车对横车·两头蛇", 16, listOf("h7e7", "h2e2", "h9g7", "h0g2", "i9h9", "i0i1", "c6c5", "i1d1", "g6g5")),
        BookLine("顺炮横车对直车", 20, listOf("h7e7", "h2e2", "h9g7", "h0g2", "i9i8", "i0h0", "i8d8", "b0c2")),
        BookLine("顺炮缓开车", 14, listOf("h7e7", "h2e2", "h9g7", "h0g2", "b9c7", "b0c2", "i9h9", "i0h0")),
        BookLine("左顺炮直车对横车", 12, listOf("b7e7", "b2e2", "b9c7", "b0c2", "a9b9", "a0a1")),

        // === 中炮对列炮 ===
        BookLine("中炮对列手炮", 18, listOf("h7e7", "b2e2", "h9g7", "h0g2", "i9h9", "b0c2", "b9c7", "i0h0")),
        BookLine("中炮对列手炮·进马护炮", 12, listOf("h7e7", "b2e2", "h9g7", "b0c2", "i9h9", "a0b0", "c6c5", "h0g2")),
        BookLine("中炮对小列炮", 10, listOf("h7e7", "b2e2", "h9g7", "c3c4", "i9h9", "h0g2")),

        // === 中炮对反宫马 ===
        BookLine("中炮对反宫马", 18, listOf("h7e7", "h0g2", "h9g7", "b2d2", "i9h9", "b0c2", "c6c5", "g3g4")),
        BookLine("中炮对反宫马·进七兵", 14, listOf("h7e7", "h0g2", "h9g7", "b2d2", "c6c5", "b0c2", "i9h9", "a0b0")),
        BookLine("中炮对反宫马·五六炮", 12, listOf("h7e7", "h0g2", "h9g7", "b2d2", "b7d7", "b0c2", "b9c7")),

        // === 中炮对单提马 ===
        BookLine("中炮对单提马", 12, listOf("h7e7", "h0g2", "h9g7", "a0a1", "i9h9", "b0a2", "c6c5", "c3c4")),
        BookLine("中炮对单提马·横车", 10, listOf("h7e7", "b0a2", "h9g7", "h0g2", "i9h9", "i0i1")),

        // === 仙人指路 ===
        BookLine("仙人指路对卒底炮", 18, listOf("c6c5", "b2c2", "h7e7", "h0g2", "h9g7", "g3g4")),
        BookLine("仙人指路对起马", 14, listOf("c6c5", "b0c2", "h7e7", "h0g2", "h9g7", "g3g4")),
        BookLine("仙人指路对飞象", 12, listOf("c6c5", "c0e2", "h7e7", "h0g2", "h9g7")),
        BookLine("仙人指路对挺卒", 12, listOf("c6c5", "c3c4", "h9g7", "h0g2", "i9h9", "i0h0")),
        BookLine("仙人指路(三路)对卒底炮", 10, listOf("g6g5", "h2g2", "b7e7", "b0c2", "b9c7")),
        BookLine("仙人指路(三路)对起马", 10, listOf("g6g5", "h0g2", "b7e7", "b0c2", "b9c7")),

        // === 飞相局 ===
        BookLine("飞相局对左中炮", 16, listOf("g9e7", "b2e2", "h9g7", "b0c2", "b9c7", "a0b0")),
        BookLine("飞相局对过宫炮", 14, listOf("g9e7", "h2d2", "h9g7", "h0g2", "b9c7", "i0h0")),
        BookLine("飞相局对进卒", 12, listOf("g9e7", "c3c4", "b9c7", "b0c2", "h9g7", "h0g2")),
        BookLine("飞左相对右中炮", 12, listOf("c9e7", "h2e2", "b9c7", "h0g2", "h9g7", "i0h0")),
        BookLine("飞左相对过宫炮", 10, listOf("c9e7", "b2f2", "b9c7", "b0c2", "h9g7")),

        // === 起马局 ===
        BookLine("起马局对挺卒", 12, listOf("h9g7", "c3c4", "c6c5", "h0g2", "i9h9", "b0c2")),
        BookLine("起马局对飞象", 10, listOf("h9g7", "g0e2", "b7e7", "h0g2", "i9h9")),
        BookLine("左起马对挺卒", 10, listOf("b9c7", "g3g4", "g6g5", "b0c2", "a9b9", "h0g2")),

        // === 补防分支（黑方中炮/士角炮） ===
        BookLine("士角炮开局", 6, listOf("h7f7", "h0g2", "h9g7", "b0c2", "i9h9")),
        BookLine("中炮对中炮·边马", 6, listOf("h7e7", "h2e2", "h9g7", "h0i2", "i9h9"))
    )

    private val table: Map<Long, MutableList<BookMove>>
    private val positionNames: Map<Long, String>
    private val validationErrors: List<String>

    init {
        val map = mutableMapOf<Long, MutableList<BookMove>>()
        val names = mutableMapOf<Long, String>()
        val errors = mutableListOf<String>()

        for (line in LINES) {
            var board = BoardState.initial()
            for ((plyIdx, coord) in line.coords.withIndex()) {
                val move = Move.fromCoordString(coord, board)
                if (move == null) {
                    errors.add("Line '${line.name}' ply ${plyIdx + 1}: invalid coord '$coord'")
                    break
                }
                val legal = MoveGenerator.generateLegalMovesFrom(board, move.from)
                    .firstOrNull { it.to == move.to }
                if (legal == null) {
                    errors.add("Line '${line.name}' ply ${plyIdx + 1}: illegal move '$coord' at FEN=${board.toFen()}")
                    break
                }
                val hash = board.zobristHash()
                val list = map.getOrPut(hash) { mutableListOf() }
                val existingIdx = list.indexOfFirst { it.move.from == legal.from && it.move.to == legal.to }
                if (existingIdx >= 0) {
                    val prev = list[existingIdx]
                    list[existingIdx] = prev.copy(weight = prev.weight + line.weight)
                } else {
                    list.add(BookMove(legal, line.weight, line.name))
                }
                board = board.applyMove(legal)
                val afterHash = board.zobristHash()
                // Prefer earlier/shorter generic name or first registered name if absent
                if (!names.containsKey(afterHash)) {
                    names[afterHash] = line.name
                }
            }
        }

        table = map
        positionNames = names
        validationErrors = errors
    }

    val indexedPositionCount: Int get() = table.size

    fun validateAllLines(): List<String> = validationErrors

    fun lookup(board: BoardState): BookLookupResult? {
        val hash = board.zobristHash()
        val moves = table[hash] ?: return null
        if (moves.isEmpty()) return null
        return BookLookupResult(
            moves = moves.sortedByDescending { it.weight },
            openingName = positionNames[hash]
        )
    }

    fun pickWeightedMove(board: BoardState, random: Random = Random.Default): BookMove? {
        val moves = table[board.zobristHash()] ?: return null
        if (moves.isEmpty()) return null
        val totalWeight = moves.sumOf { it.weight.coerceAtLeast(1) }
        var pick = random.nextInt(totalWeight)
        for (bm in moves) {
            pick -= bm.weight.coerceAtLeast(1)
            if (pick < 0) return bm
        }
        return moves.first()
    }

    fun isBookMove(boardBefore: BoardState, move: Move): Boolean {
        val moves = table[boardBefore.zobristHash()] ?: return false
        return moves.any { it.move.from == move.from && it.move.to == move.to }
    }

    fun detectOpeningName(initialBoard: BoardState, records: List<MoveRecord>): String? {
        if (initialBoard.toFen() != BoardState.INITIAL_FEN || records.isEmpty()) return null
        var bestName: String? = null
        for (rec in records.take(16)) {
            val name = positionNames[rec.zobristHash]
            if (name != null) bestName = name
        }
        return bestName
    }
}
