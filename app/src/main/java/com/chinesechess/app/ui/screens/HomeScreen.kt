package com.chinesechess.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.data.DifficultyStats
import com.chinesechess.app.data.EndgameProgress
import com.chinesechess.app.data.EndgamePuzzles
import com.chinesechess.app.data.GameSettings
import com.chinesechess.app.engine.AiLevel
import com.chinesechess.app.engine.Local2PLayout
import com.chinesechess.app.engine.Side
import com.chinesechess.app.engine.TimerMode
import com.chinesechess.app.ui.components.ImportTranscriptDialog
import com.chinesechess.app.ui.components.NewAiGameDialog
import com.chinesechess.app.ui.components.NewLocal2PDialog
import com.chinesechess.app.ui.components.SettingsDialog
import com.chinesechess.app.ui.components.StatsDialog
import com.chinesechess.app.ui.theme.LocalBoardPalette

@Composable
fun HomeScreen(
    hasSavedGame: Boolean,
    endgameProgress: Map<String, EndgameProgress>,
    settings: GameSettings,
    stats: Map<AiLevel, DifficultyStats>,
    onResumeSaved: () -> Unit,
    onStartAi: (Side, AiLevel, TimerMode) -> Unit,
    onStart2P: (TimerMode, Local2PLayout) -> Unit,
    onOpenEndgames: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenLan: () -> Unit,
    onImportTranscript: (String) -> Result<Unit>,
    onUpdateSettings: (GameSettings) -> Unit,
    onClearStats: () -> Unit
) {
    val palette = LocalBoardPalette.current
    var showAiDialog by remember { mutableStateOf(false) }
    var show2PDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }

    val clearedCount = endgameProgress.size
    val totalStars = endgameProgress.values.sumOf { it.stars }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.appBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))

        // Traditional emblem header
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(palette.pieceFaceLight, palette.pieceFaceDark)))
                .border(3.5.dp, palette.redInk, CircleShape)
                .padding(6.dp)
                .border(1.5.dp, palette.redInk.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "帅",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = palette.redInk
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "中国象棋",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            color = palette.textPrimary,
            letterSpacing = 6.sp
        )
        Text(
            text = "楚河汉界 · 运筹帷幄 · v4.0",
            fontSize = 13.sp,
            color = palette.textSecondary,
            letterSpacing = 2.sp
        )

        Spacer(Modifier.height(22.dp))

        if (hasSavedGame) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onResumeSaved),
                shape = RoundedCornerShape(16.dp),
                color = palette.topBarBg,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.goldAccent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFFFFE6A8))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("继续上次对局", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("已自动保存当前棋局进度", color = Color(0xFFE7D3BB), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        ModeCard(
            title = "人机对战",
            subtitle = "四档离线 AI（含开局库）· 复盘胜率分析",
            icon = Icons.Default.SmartToy,
            accentColor = palette.primaryAccent,
            onClick = { showAiDialog = true }
        )
        Spacer(Modifier.height(12.dp))

        ModeCard(
            title = "双人同屏",
            subtitle = "同向 / 对向面对面布局 · 支持翻转棋盘",
            icon = Icons.Default.Group,
            accentColor = palette.secondaryAccent,
            onClick = { show2PDialog = true }
        )
        Spacer(Modifier.height(12.dp))

        ModeCard(
            title = "局域网联机",
            subtitle = "同一 Wi-Fi 免服务器双机面对面对战",
            icon = Icons.Default.Wifi,
            accentColor = palette.secondaryAccent,
            onClick = onOpenLan
        )
        Spacer(Modifier.height(12.dp))

        ModeCard(
            title = "残局挑战",
            subtitle = "精选 60 关古谱杀法 · 支持自建残局收藏",
            icon = Icons.Default.Extension,
            accentColor = palette.goldAccent,
            badgeText = "$clearedCount/${EndgamePuzzles.all.size} · ★$totalStars",
            onClick = onOpenEndgames
        )
        Spacer(Modifier.height(12.dp))

        ModeCard(
            title = "自定义摆盘",
            subtitle = "自由布子 · 支持 FEN 导入导出与校验",
            icon = Icons.Default.Edit,
            accentColor = palette.boardLine,
            onClick = onOpenSetup
        )

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("导入棋谱", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { showStats = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("战绩", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { showSettings = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("设置", fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showAiDialog) {
        NewAiGameDialog(
            defaultTimer = settings.defaultTimerMode,
            onDismiss = { showAiDialog = false },
            onStart = { side, diff, timer ->
                showAiDialog = false
                onStartAi(side, diff, timer)
            }
        )
    }

    if (show2PDialog) {
        NewLocal2PDialog(
            defaultTimer = settings.defaultTimerMode,
            onDismiss = { show2PDialog = false },
            onStart = { timer, layout ->
                show2PDialog = false
                onStart2P(timer, layout)
            }
        )
    }

    if (showImportDialog) {
        ImportTranscriptDialog(
            onImport = onImportTranscript,
            onDismiss = { showImportDialog = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onUpdate = onUpdateSettings,
            onDismiss = { showSettings = false }
        )
    }

    if (showStats) {
        StatsDialog(
            stats = stats,
            clearedEndgames = clearedCount,
            totalEndgames = EndgamePuzzles.all.size,
            totalStars = totalStars,
            onClear = onClearStats,
            onDismiss = { showStats = false }
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalBoardPalette.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(25.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = palette.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = palette.textSecondary)
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(badgeText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accentColor)
                }
            }
        }
    }
}
