package com.chinesechess.app.engine

data class ImportedGame(
    val initialBoard: BoardState,
    val records: List<MoveRecord>,
    val finalBoard: BoardState
)

/**
 * Parses full Xiangqi transcripts exported by this app or pasted from common websites.
 * Supports:
 * - Optional "初始局面 FEN: ..." / "FEN: ..." header line
 * - 4-char coordinate tokens (e.g., h7e7)
 * - 4-char Chinese standard notation (simplified/traditional & Chinese/Arabic numerals normalized)
 */
object NotationImporter {

    private val CHAR_NORMALIZE = mapOf(
        // Traditional / variant pieces -> canonical single char
        '帥' to '帅', '將' to '将', '帅' to '帅', '将' to '将',
        '仕' to '士', '士' to '士',
        '相' to '象', '象' to '象',
        '馬' to '马', '马' to '马',
        '車' to '车', '车' to '车',
        '砲' to '炮', '炮' to '炮',
        '卒' to '兵', '兵' to '兵',
        // Numerals -> Arabic digits
        '一' to '1', '二' to '2', '三' to '3', '四' to '4', '五' to '5',
        '六' to '6', '七' to '7', '八' to '8', '九' to '9',
        '１' to '1', '２' to '2', '３' to '3', '４' to '4', '５' to '5',
        '６' to '6', '７' to '7', '８' to '8', '９' to '9',
        // Fullwidth action chars / variants
        '進' to '进', '退' to '退', '平' to '平',
        '前' to '前', '中' to '中', '后' to '后', '後' to '后'
    )

    private fun normalizeNotation(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            sb.append(CHAR_NORMALIZE[ch] ?: ch)
        }
        return sb.toString()
    }

    fun importTranscript(rawText: String): Result<ImportedGame> {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return Result.failure(IllegalArgumentException("棋谱内容为空"))
        }

        var initialFen: String? = null
        val moveTokens = mutableListOf<String>()
        val fenLineRegex = Regex("""(?i)(?:初始局面\s*FEN|initial\s*fen|^fen)\s*[:：]\s*(.+)""")

        val lines = text.lines()
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val fenMatch = fenLineRegex.find(line)
            if (fenMatch != null && initialFen == null) {
                initialFen = fenMatch.groupValues[1].trim()
                continue
            }

            // Skip known metadata header lines
            if (line.startsWith("【") ||
                line.startsWith("当前局面") ||
                line.startsWith("共 ") ||
                line.startsWith("#") ||
                line.startsWith("//")
            ) {
                continue
            }

            // Strip inline comments {...} or (...)
            val cleaned = line
                .replace(Regex("""\{[^}]*}"""), " ")
                .replace(Regex("""（[^）]*）"""), " ")
                .replace(Regex("""第\d+回合"""), " ")
                .replace(Regex("""\b\d+[.、)）]"""), " ")
                .replace(Regex("""[!！?？]+"""), " ")

            val parts = cleaned.split(Regex("""[\s,;，；]+""")).filter { it.isNotBlank() }
            for (part in parts) {
                if (part.all { it.isDigit() || it == '.' }) continue
                if (part == "1-0" || part == "0-1" || part == "1/2-1/2" || part == "*") continue
                moveTokens.add(part)
            }
        }

        val initialBoard = try {
            if (initialFen != null) BoardState.fromFen(initialFen) else BoardState.initial()
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("初始 FEN 格式无效：$initialFen"))
        }

        if (moveTokens.isEmpty()) {
            return Result.failure(IllegalArgumentException("未在文本中找到任何有效着法（支持中文纵线记谱或如 h7e7 的坐标）"))
        }

        var current = initialBoard
        val records = mutableListOf<MoveRecord>()

        for ((idx, token) in moveTokens.withIndex()) {
            val legal = MoveGenerator.generateLegalMoves(current, current.sideToMove)
            val matched = matchToken(current, legal, token)
                ?: return Result.failure(
                    IllegalArgumentException("第 ${idx + 1} 步“$token”无法匹配当前局面的合法走法")
                )

            val notation = ChineseNotation.formatMove(current, matched)
            val after = current.applyMove(matched)
            val gaveCheck = MoveGenerator.isInCheck(after, after.sideToMove)
            val chased = MoveGenerator.didMoveChase(current, matched, after)
            records.add(
                MoveRecord(
                    move = matched,
                    notation = notation,
                    fenAfter = after.toFen(),
                    zobristHash = after.zobristHash(),
                    gaveCheck = gaveCheck,
                    chasedEnemy = chased
                )
            )
            current = after
        }

        return Result.success(ImportedGame(initialBoard, records, current))
    }

    private fun matchToken(board: BoardState, legalMoves: List<Move>, token: String): Move? {
        val lower = token.lowercase()
        // 1. Try 4-char coordinate move (e.g., h7e7)
        if (lower.length == 4 && lower[0] in 'a'..'i' && lower[1] in '0'..'9' && lower[2] in 'a'..'i' && lower[3] in '0'..'9') {
            return legalMoves.firstOrNull { it.toCoordString() == lower }
        }
        // 2. Try normalized Chinese notation
        val targetNorm = normalizeNotation(token)
        return legalMoves.firstOrNull { move ->
            val fmt = ChineseNotation.formatMove(board, move)
            normalizeNotation(fmt) == targetNorm
        }
    }
}
