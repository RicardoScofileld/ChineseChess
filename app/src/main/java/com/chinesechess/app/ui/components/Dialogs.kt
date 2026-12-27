package com.chinesechess.app.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.data.DifficultyStats
import com.chinesechess.app.data.GameSettings
import com.chinesechess.app.engine.ChineseNotation
import com.chinesechess.app.engine.AiLevel
import com.chinesechess.app.engine.GameStatus
import com.chinesechess.app.engine.Local2PLayout
import com.chinesechess.app.engine.MoveRecord
import com.chinesechess.app.engine.Side
import com.chinesechess.app.engine.TimerMode
import com.chinesechess.app.ui.theme.BoardTheme
import com.chinesechess.app.ui.theme.LocalBoardPalette
import com.chinesechess.app.ui.theme.paletteFor

@Composable
fun NewAiGameDialog(
    defaultTimer: TimerMode,
    onDismiss: () -> Unit,
    onStart: (Side, AiLevel, TimerMode) -> Unit
) {
    val palette = LocalBoardPalette.current
    var selectedSide by remember { mutableStateOf(Side.RED) }
    var selectedDiff by remember { mutableStateOf(AiLevel.INTERMEDIATE) }
    var selectedTimer by remember { mutableStateOf(defaultTimer) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("人机对战设置", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("选择执子", fontSize = 13.sp, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSide == Side.RED,
                        onClick = { selectedSide = Side.RED },
                        label = { Text("执红（先手）") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primaryAccent.copy(alpha = 0.16f),
                            selectedLabelColor = palette.primaryAccent
                        )
                    )
                    FilterChip(
                        selected = selectedSide == Side.BLACK,
                        onClick = { selectedSide = Side.BLACK },
                        label = { Text("执黑（后手）") }
                    )
                }

                Text("AI 难度", fontSize = 13.sp, color = palette.textSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AiLevel.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { diff ->
                                FilterChip(
                                    selected = selectedDiff == diff,
                                    onClick = { selectedDiff = diff },
                                    label = { Text(diff.label) }
                                )
                            }
                        }
                    }
                    Text(selectedDiff.desc, fontSize = 11.sp, color = palette.textSecondary)
                }

                Text("对局计时", fontSize = 13.sp, color = palette.textSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TimerMode.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { tm ->
                                FilterChip(
                                    selected = selectedTimer == tm,
                                    onClick = { selectedTimer = tm },
                                    label = { Text(tm.label, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            Button(
                onClick = { onStart(selectedSide, selectedDiff, selectedTimer) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
            ) {
                Text("开始对局")
            }
        }
    )
}

@Composable
fun NewLocal2PDialog(
    defaultTimer: TimerMode,
    onDismiss: () -> Unit,
    onStart: (TimerMode, Local2PLayout) -> Unit
) {
    val palette = LocalBoardPalette.current
    var selectedTimer by remember { mutableStateOf(defaultTimer) }
    var selectedLayout by remember { mutableStateOf(Local2PLayout.SAME_DIRECTION) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("双人同屏设置", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("对局布局", fontSize = 13.sp, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Local2PLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = selectedLayout == layout,
                            onClick = { selectedLayout = layout },
                            label = { Text(layout.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.secondaryAccent.copy(alpha = 0.16f),
                                selectedLabelColor = palette.secondaryAccent
                            )
                        )
                    }
                }
                Text(selectedLayout.desc, fontSize = 12.sp, color = palette.textSecondary)
                Text("对局计时", fontSize = 13.sp, color = palette.textSecondary)
                TimerMode.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { tm ->
                            FilterChip(
                                selected = selectedTimer == tm,
                                onClick = { selectedTimer = tm },
                                label = { Text(tm.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            Button(
                onClick = { onStart(selectedTimer, selectedLayout) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
            ) {
                Text("开始对局")
            }
        }
    )
}

@Composable
fun SettingsDialog(
    settings: GameSettings,
    onUpdate: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBoardPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("设置与皮肤", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingSwitchRow("棋子音效", settings.soundEnabled, palette.textPrimary) {
                    onUpdate(settings.copy(soundEnabled = it))
                }
                SettingSwitchRow("语音播报（将军/吃/绝杀）", settings.voiceEnabled, palette.textPrimary) {
                    onUpdate(settings.copy(voiceEnabled = it))
                }
                SettingSwitchRow("触感震动", settings.vibrationEnabled, palette.textPrimary) {
                    onUpdate(settings.copy(vibrationEnabled = it))
                }
                SettingSwitchRow("显示棋盘坐标", settings.showCoordinates, palette.textPrimary) {
                    onUpdate(settings.copy(showCoordinates = it))
                }
                SettingSwitchRow("显示局势评估条", settings.showEvalBar, palette.textPrimary) {
                    onUpdate(settings.copy(showEvalBar = it))
                }

                HorizontalDivider(color = palette.divider)
                Spacer(Modifier.height(2.dp))
                Text("棋盘主题皮肤", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)

                BoardTheme.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { theme ->
                            val tp = paletteFor(theme)
                            val selected = settings.boardTheme == theme
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) palette.secondaryAccent.copy(alpha = 0.16f) else palette.chipBg)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.secondaryAccent else palette.divider,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onUpdate(settings.copy(boardTheme = theme)) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(tp.boardLight)
                                        .border(2.5.dp, tp.boardFrame, CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = theme.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("完成") }
        }
    )
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    textColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = textColor)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun StatsDialog(
    stats: Map<AiLevel, DifficultyStats>,
    clearedEndgames: Int,
    totalEndgames: Int,
    totalStars: Int,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBoardPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("战绩统计", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AiLevel.entries.forEach { diff ->
                    val st = stats[diff] ?: DifficultyStats()
                    val rate = if (st.total > 0) "${(st.wins * 100 / st.total)}%" else "-"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.chipBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI ${diff.label}", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text(
                            "${st.wins}胜 ${st.losses}负 ${st.draws}和 ($rate)",
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )
                    }
                }
                HorizontalDivider(color = palette.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("残局通关进度", color = palette.textPrimary, fontWeight = FontWeight.Medium)
                    Text(
                        "$clearedEndgames / $totalEndgames  ★$totalStars/${totalEndgames * 3}",
                        color = palette.secondaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onClear) { Text("清空战绩", color = palette.primaryAccent) }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
fun FenImportExportDialog(
    currentFen: String,
    onImport: (String) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("FEN 导入 / 导出", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("当前局面 FEN", fontSize = 12.sp, color = palette.textSecondary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.chipBg)
                        .padding(10.dp)
                ) {
                    Text(currentFen, fontSize = 11.sp, color = palette.textPrimary, lineHeight = 15.sp)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(currentFen))
                        feedback = "已复制当前 FEN 到剪贴板"
                        isError = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("复制当前 FEN", fontSize = 13.sp)
                }

                HorizontalDivider(color = palette.divider)

                Text("导入外部 FEN", fontSize = 12.sp, color = palette.textSecondary)
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        feedback = null
                    },
                    placeholder = { Text("粘贴 FEN 字符串...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                input = clip.trim()
                                feedback = null
                            } else {
                                feedback = "剪贴板为空"
                                isError = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("粘贴", fontSize = 12.sp) }
                    Button(
                        onClick = {
                            val res = onImport(input)
                            res.onSuccess {
                                onDismiss()
                            }.onFailure { e ->
                                feedback = e.message ?: "导入失败"
                                isError = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
                    ) { Text("导入局面", fontSize = 12.sp) }
                }

                if (feedback != null) {
                    Text(
                        text = feedback!!,
                        fontSize = 12.sp,
                        color = if (isError) palette.primaryAccent else palette.secondaryAccent
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
fun GameOverDialog(
    status: GameStatus,
    moveCount: Int,
    isEndgame: Boolean,
    hasNextEndgame: Boolean,
    playerWon: Boolean,
    starsEarned: Int,
    parMoves: Int,
    onReplay: () -> Unit,
    onAnalyze: () -> Unit,
    onRestart: () -> Unit,
    onNextEndgame: () -> Unit,
    onHome: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val rounds = (moveCount + 1) / 2

    AlertDialog(
        onDismissRequest = {},
        containerColor = palette.cardBg,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = status.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (status.winner) {
                        Side.RED -> palette.primaryAccent
                        Side.BLACK -> palette.textPrimary
                        null -> palette.secondaryAccent
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(status.reason, fontSize = 14.sp, color = palette.textSecondary)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isEndgame && playerWon && starsEarned > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { i ->
                            val filled = i < starsEarned
                            Icon(
                                imageVector = if (filled) Icons.Default.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (filled) palette.goldAccent else palette.textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        "用时 $rounds 步（三星标准 ≤ $parMoves 步）",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryAccent
                    )
                } else {
                    Text("共进行 $rounds 回合（$moveCount 步）", fontSize = 13.sp, color = palette.textSecondary)
                }

                Spacer(Modifier.height(4.dp))
                if (isEndgame && playerWon && hasNextEndgame) {
                    Button(
                        onClick = onNextEndgame,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
                    ) { Text("下一关") }
                }
                Button(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                ) { Text(if (isEndgame) "重玩本关" else "再来一局") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        enabled = moveCount > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text("复盘查看") }
                    OutlinedButton(
                        onClick = onAnalyze,
                        enabled = moveCount > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text("AI 分析") }
                }
                TextButton(onClick = onHome) { Text("返回主页") }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun ImportTranscriptDialog(
    onImport: (String) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg,
        title = { Text("导入完整棋谱", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "支持粘贴本应用导出的棋谱文本、中文纵线记谱（如：1. 炮二平五 馬8进7）或坐标步法（如：h7e7 h0g2）。",
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        errorMsg = null
                    },
                    placeholder = { Text("粘贴棋谱内容…", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                )
                OutlinedButton(
                    onClick = {
                        val clip = clipboard.getText()?.text
                        if (!clip.isNullOrBlank()) {
                            input = clip
                            errorMsg = null
                        } else {
                            errorMsg = "剪贴板为空"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("从剪贴板粘贴", fontSize = 12.sp) }
                if (errorMsg != null) {
                    Text(errorMsg!!, fontSize = 12.sp, color = palette.primaryAccent)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            Button(
                onClick = {
                    val res = onImport(input)
                    res.onSuccess { onDismiss() }
                        .onFailure { e -> errorMsg = e.message ?: "导入失败" }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
            ) { Text("载入复盘") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveHistorySheet(
    title: String,
    initialFen: String,
    currentFen: String,
    records: List<MoveRecord>,
    currentReplayIndex: Int?,
    onSelectPly: (Int) -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("对局棋谱", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text("点击任意一步可复盘定位", fontSize = 12.sp, color = palette.textSecondary)
            }
            Spacer(Modifier.height(10.dp))

            // Export / Copy / Share actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val txt = ChineseNotation.exportGameText(title, initialFen, currentFen, records)
                        clipboard.setText(AnnotatedString(txt))
                        onFeedback("已复制棋谱文本")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("复制棋谱", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(currentFen))
                        onFeedback("已复制当前 FEN")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("复制 FEN", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = {
                        val txt = ChineseNotation.exportGameText(title, initialFen, currentFen, records)
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "中国象棋棋谱 - $title")
                                putExtra(Intent.EXTRA_TEXT, txt)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "分享棋谱"))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("分享", fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("尚未落子", color = palette.textSecondary)
                }
            } else {
                val rounds = records.chunked(2)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(rounds) { roundIdx, pair ->
                        val redPly = roundIdx * 2 + 1
                        val blackPly = roundIdx * 2 + 2
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${roundIdx + 1}.",
                                modifier = Modifier.width(34.dp),
                                color = palette.textSecondary,
                                fontSize = 13.sp
                            )
                            MoveChip(
                                text = pair[0].notation + if (pair[0].gaveCheck) "!" else "",
                                isRed = true,
                                isSelected = currentReplayIndex == redPly,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectPly(redPly) }
                            )
                            Spacer(Modifier.width(8.dp))
                            if (pair.size > 1) {
                                MoveChip(
                                    text = pair[1].notation + if (pair[1].gaveCheck) "!" else "",
                                    isRed = false,
                                    isSelected = currentReplayIndex == blackPly,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSelectPly(blackPly) }
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveChip(
    text: String,
    isRed: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalBoardPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) palette.goldAccent.copy(alpha = 0.28f) else palette.chipBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isRed) palette.primaryAccent else palette.textPrimary
        )
    }
}
