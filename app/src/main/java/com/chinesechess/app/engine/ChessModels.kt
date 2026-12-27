package com.chinesechess.app.engine

enum class Side {
    RED, BLACK;

    fun opposite(): Side = if (this == RED) BLACK else RED
    val displayName: String get() = if (this == RED) "红方" else "黑方"
}

enum class PieceType(
    val maxCount: Int,
    val fenUpper: Char,
    val materialValue: Int,
    val displayName: String
) {
    GENERAL(1, 'K', 100000, "将帅"),
    ADVISOR(2, 'A', 220, "士仕"),
    ELEPHANT(2, 'B', 220, "象相"),
    HORSE(2, 'N', 450, "马"),
    CHARIOT(2, 'R', 950, "车"),
    CANNON(2, 'C', 500, "炮"),
    SOLDIER(5, 'P', 100, "兵卒");

    fun displayChar(side: Side): String = when (this) {
        GENERAL -> if (side == Side.RED) "帅" else "将"
        ADVISOR -> if (side == Side.RED) "仕" else "士"
        ELEPHANT -> if (side == Side.RED) "相" else "象"
        HORSE -> if (side == Side.RED) "马" else "馬"
        CHARIOT -> if (side == Side.RED) "车" else "車"
        CANNON -> if (side == Side.RED) "炮" else "砲"
        SOLDIER -> if (side == Side.RED) "兵" else "卒"
    }

    fun fenChar(side: Side): Char = if (side == Side.RED) fenUpper else fenUpper.lowercaseChar()

    companion object {
        fun fromFenChar(c: Char): Piece? {
            val side = if (c.isUpperCase()) Side.RED else Side.BLACK
            val type = when (c.uppercaseChar()) {
                'K' -> GENERAL
                'A' -> ADVISOR
                'B', 'E' -> ELEPHANT
                'N', 'H' -> HORSE
                'R' -> CHARIOT
                'C' -> CANNON
                'P' -> SOLDIER
                else -> return null
            }
            return Piece(side, type)
        }
    }
}

data class Piece(val side: Side, val type: PieceType) {
    val label: String get() = type.displayChar(side)
    val fenChar: Char get() = type.fenChar(side)
}

/**
 * row: 0..9 top-to-bottom (0 = Black back rank, 9 = Red back rank)
 * col: 0..8 left-to-right (0 = Red 9 / Black 1, 8 = Red 1 / Black 9)
 */
data class Pos(val row: Int, val col: Int) {
    val index: Int get() = row * 9 + col
    fun isInsideBoard(): Boolean = row in 0..9 && col in 0..8

    fun toCoord(): String = "${('a' + col)}$row"

    companion object {
        fun fromIndex(index: Int): Pos = Pos(index / 9, index % 9)
        fun fromCoord(s: String): Pos? {
            if (s.length != 2) return null
            val col = s[0] - 'a'
            val row = s[1] - '0'
            val p = Pos(row, col)
            return if (p.isInsideBoard()) p else null
        }
    }
}

data class Move(
    val from: Pos,
    val to: Pos,
    val captured: Piece? = null
) {
    fun toCoordString(): String = from.toCoord() + to.toCoord()

    companion object {
        fun fromCoordString(s: String, board: BoardState? = null): Move? {
            if (s.length != 4) return null
            val from = Pos.fromCoord(s.substring(0, 2)) ?: return null
            val to = Pos.fromCoord(s.substring(2, 4)) ?: return null
            val captured = board?.pieceAt(to)
            return Move(from, to, captured)
        }
    }
}

data class MoveRecord(
    val move: Move,
    val notation: String,
    val fenAfter: String,
    val zobristHash: Long,
    val gaveCheck: Boolean,
    val chasedEnemy: Boolean = false
)

enum class GameStatus(
    val isFinished: Boolean,
    val winner: Side?,
    val title: String,
    val reason: String
) {
    PLAYING(false, null, "对局中", ""),
    RED_WIN_CHECKMATE(true, Side.RED, "红方胜", "绝杀！"),
    BLACK_WIN_CHECKMATE(true, Side.BLACK, "黑方胜", "绝杀！"),
    RED_WIN_STALEMATE(true, Side.RED, "红方胜", "黑方困毙，无子可走"),
    BLACK_WIN_STALEMATE(true, Side.BLACK, "黑方胜", "红方困毙，无子可走"),
    RED_WIN_RESIGN(true, Side.RED, "红方胜", "黑方认输"),
    BLACK_WIN_RESIGN(true, Side.BLACK, "黑方胜", "红方认输"),
    RED_WIN_TIMEOUT(true, Side.RED, "红方胜", "黑方超时"),
    BLACK_WIN_TIMEOUT(true, Side.BLACK, "黑方胜", "红方超时"),
    RED_WIN_PERPETUAL_CHECK(true, Side.RED, "红方胜", "黑方长将判负"),
    BLACK_WIN_PERPETUAL_CHECK(true, Side.BLACK, "黑方胜", "红方长将判负"),
    RED_WIN_PERPETUAL_CHASE(true, Side.RED, "红方胜", "黑方长捉违规判负"),
    BLACK_WIN_PERPETUAL_CHASE(true, Side.BLACK, "黑方胜", "红方长捉违规判负"),
    DRAW_AGREED(true, null, "和棋", "双方协议和棋"),
    DRAW_REPETITION(true, null, "和棋", "三次重复局面"),
    DRAW_SIXTY_MOVES(true, null, "和棋", "六十回合无吃子"),
    DRAW_INSUFFICIENT_MATERIAL(true, null, "和棋", "双方均无进攻子力")
}

enum class GameMode(val label: String) {
    AI("人机对战"),
    LOCAL_2P("双人同屏"),
    LAN("局域网联机"),
    ENDGAME("残局挑战"),
    CUSTOM_AI("自定义摆盘(人机)"),
    CUSTOM_2P("自定义摆盘(双人)");

    val isVsAi: Boolean get() = this == AI || this == ENDGAME || this == CUSTOM_AI
    val isLan: Boolean get() = this == LAN
}

enum class Difficulty(val label: String, val desc: String) {
    BEGINNER("新手", "适合入门练习"),
    INTERMEDIATE("进阶", "有一定战术思路"),
    HARD("挑战", "较强计算深度")
}

enum class AiLevel(val label: String, val desc: String) {
    BEGINNER("新手", "适合入门练习"),
    INTERMEDIATE("进阶", "含开局库，战术清晰"),
    HARD("挑战", "开局库与深度剪枝"),
    MASTER("大师", "开局库与超深搜索")
}

enum class TimerMode(val label: String, val totalMs: Long, val perMoveMs: Long) {
    NONE("不限时", 0L, 0L),
    TEN_MIN("局时 10 分钟", 10 * 60_000L, 0L),
    TWENTY_MIN("局时 20 分钟", 20 * 60_000L, 0L),
    PER_MOVE_60S("步时 60 秒", 0L, 60_000L)
}

enum class Local2PLayout(val label: String, val desc: String) {
    SAME_DIRECTION("同向", "并排或传机对弈，双方棋子同一朝向"),
    FACE_TO_FACE("对向", "面对面平放桌面，上方棋子与信息栏旋转180°")
}

data class SetupValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)
