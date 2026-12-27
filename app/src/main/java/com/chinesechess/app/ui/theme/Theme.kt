package com.chinesechess.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Legacy named constants kept for convenience in defaults
val ParchmentBg = Color(0xFFF6EDE0)
val ParchmentCard = Color(0xFFFFFAF2)
val WoodDark = Color(0xFF4A2515)
val WoodMedium = Color(0xFF6B3A24)
val BoardLight = Color(0xFFE7C692)
val BoardDark = Color(0xFFD6AE73)
val BoardLine = Color(0xFF5A3118)
val VermilionRed = Color(0xFFB71C1C)
val InkBlack = Color(0xFF1E1A18)
val JadeGreen = Color(0xFF2B6A5A)
val GoldAccent = Color(0xFFC89632)
val SubtleText = Color(0xFF6E5849)
val SoftDivider = Color(0xFFE0D0BA)
val PieceFaceLight = Color(0xFFFAF0DC)
val PieceFaceDark = Color(0xFFE5CE9E)

enum class BoardTheme(val label: String) {
    CLASSIC_WOOD("古典木纹"),
    INK_PAPER("水墨宣纸"),
    JADE_CELADON("青玉素雅"),
    DARK_NIGHT("深色护眼")
}

@Immutable
data class BoardThemePalette(
    val boardFrame: Color,
    val boardLight: Color,
    val boardDark: Color,
    val boardGrain: Color,
    val boardLine: Color,
    val riverText: Color,
    val coordText: Color,
    val pieceFaceLight: Color,
    val pieceFaceDark: Color,
    val pieceRim: Color,
    val redInk: Color,
    val blackInk: Color,
    val appBg: Color,
    val cardBg: Color,
    val chipBg: Color,
    val topBarBg: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val goldAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val isDark: Boolean
)

fun paletteFor(theme: BoardTheme): BoardThemePalette = when (theme) {
    BoardTheme.CLASSIC_WOOD -> BoardThemePalette(
        boardFrame = Color(0xFF4A2515),
        boardLight = Color(0xFFE7C692),
        boardDark = Color(0xFFD6AE73),
        boardGrain = Color(0x148B5A2B),
        boardLine = Color(0xFF5A3118),
        riverText = Color(0xC75A3118),
        coordText = Color(0xFFF3E2C5),
        pieceFaceLight = Color(0xFFFAF0DC),
        pieceFaceDark = Color(0xFFE5CE9E),
        pieceRim = Color(0xFF9C7242),
        redInk = Color(0xFFB71C1C),
        blackInk = Color(0xFF1E1A18),
        appBg = Color(0xFFF6EDE0),
        cardBg = Color(0xFFFFFAF2),
        chipBg = Color(0xFFF1E5D3),
        topBarBg = Color(0xFF4A2515),
        primaryAccent = Color(0xFFB71C1C),
        secondaryAccent = Color(0xFF2B6A5A),
        goldAccent = Color(0xFFC89632),
        textPrimary = Color(0xFF1E1A18),
        textSecondary = Color(0xFF6E5849),
        divider = Color(0xFFE0D0BA),
        isDark = false
    )

    BoardTheme.INK_PAPER -> BoardThemePalette(
        boardFrame = Color(0xFF3E3B36),
        boardLight = Color(0xFFF3EFE6),
        boardDark = Color(0xFFE5DFD2),
        boardGrain = Color(0x10666055),
        boardLine = Color(0xFF3F3B34),
        riverText = Color(0xBA4B463E),
        coordText = Color(0xFFECE6D8),
        pieceFaceLight = Color(0xFFFDFBF6),
        pieceFaceDark = Color(0xFFE5DEC9),
        pieceRim = Color(0xFF8C8474),
        redInk = Color(0xFFA92622),
        blackInk = Color(0xFF20201E),
        appBg = Color(0xFFEDEAE3),
        cardBg = Color(0xFFFBF9F4),
        chipBg = Color(0xFFE6E1D6),
        topBarBg = Color(0xFF35322D),
        primaryAccent = Color(0xFFA92622),
        secondaryAccent = Color(0xFF45665B),
        goldAccent = Color(0xFFB48C3C),
        textPrimary = Color(0xFF20201E),
        textSecondary = Color(0xFF645E54),
        divider = Color(0xFFD5CEC0),
        isDark = false
    )

    BoardTheme.JADE_CELADON -> BoardThemePalette(
        boardFrame = Color(0xFF24473E),
        boardLight = Color(0xFFD5E6DD),
        boardDark = Color(0xFFBAD5C8),
        boardGrain = Color(0x12326658),
        boardLine = Color(0xFF254B40),
        riverText = Color(0xC2254B40),
        coordText = Color(0xFFDDF0E6),
        pieceFaceLight = Color(0xFFF5FBF7),
        pieceFaceDark = Color(0xFFD3E4DA),
        pieceRim = Color(0xFF6A9483),
        redInk = Color(0xFFB42B2B),
        blackInk = Color(0xFF1A2A25),
        appBg = Color(0xFFE7F0EB),
        cardBg = Color(0xFFF7FBF9),
        chipBg = Color(0xFFDAE8E0),
        topBarBg = Color(0xFF24473E),
        primaryAccent = Color(0xFFB42B2B),
        secondaryAccent = Color(0xFF2B6A5A),
        goldAccent = Color(0xFFC09638),
        textPrimary = Color(0xFF1A2A25),
        textSecondary = Color(0xFF4D665D),
        divider = Color(0xFFC2D6CB),
        isDark = false
    )

    BoardTheme.DARK_NIGHT -> BoardThemePalette(
        boardFrame = Color(0xFF1B1917),
        boardLight = Color(0xFF3E352B),
        boardDark = Color(0xFF312A22),
        boardGrain = Color(0x14FFFFFF),
        boardLine = Color(0xFFC0A987),
        riverText = Color(0xB8CCB48E),
        coordText = Color(0xFFBFAF95),
        pieceFaceLight = Color(0xFFEADEC6),
        pieceFaceDark = Color(0xFFC9B694),
        pieceRim = Color(0xFF6E5C42),
        redInk = Color(0xFFB82424),
        blackInk = Color(0xFF1E1A16),
        appBg = Color(0xFF141312),
        cardBg = Color(0xFF211F1D),
        chipBg = Color(0xFF2E2A26),
        topBarBg = Color(0xFF1B1917),
        primaryAccent = Color(0xFFE05252),
        secondaryAccent = Color(0xFF56B096),
        goldAccent = Color(0xFFD8AE4E),
        textPrimary = Color(0xFFF2ECE1),
        textSecondary = Color(0xFFAFA495),
        divider = Color(0xFF3A342E),
        isDark = true
    )
}

val LocalBoardPalette = staticCompositionLocalOf { paletteFor(BoardTheme.CLASSIC_WOOD) }

@Composable
fun ChineseChessTheme(
    boardTheme: BoardTheme = BoardTheme.CLASSIC_WOOD,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(boardTheme)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primaryAccent,
            onPrimary = Color.White,
            secondary = palette.secondaryAccent,
            onSecondary = Color.White,
            tertiary = palette.goldAccent,
            background = palette.appBg,
            onBackground = palette.textPrimary,
            surface = palette.cardBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.chipBg,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.divider
        )
    } else {
        lightColorScheme(
            primary = palette.primaryAccent,
            onPrimary = Color.White,
            secondary = palette.secondaryAccent,
            onSecondary = Color.White,
            tertiary = palette.goldAccent,
            background = palette.appBg,
            onBackground = palette.textPrimary,
            surface = palette.cardBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.chipBg,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.divider
        )
    }

    CompositionLocalProvider(LocalBoardPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
