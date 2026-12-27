package com.chinesechess.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.engine.GameReviewReport
import com.chinesechess.app.engine.MoveAnalysis
import com.chinesechess.app.engine.MoveQuality
import com.chinesechess.app.engine.SideReviewSummary
import com.chinesechess.app.ui.theme.LocalBoardPalette
import kotlin.math.roundToInt

fun qualityColor(quality: MoveQuality): Color = when (quality) {
    MoveQuality.BOOK -> Color(0xFF5D6D7E)
    MoveQuality.BRILLIANT -> Color(0xFF1F9D85)
    MoveQuality.GOOD -> Color(0xFF3E8E5A)
    MoveQuality.INACCURACY -> Color(0xFFD49A2A)
    MoveQuality.MISTAKE -> Color(0xFFD96B27)
    MoveQuality.BLUNDER -> Color(0xFFC62828)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewAnalysisSheet(
    report: GameReviewReport?,
    isAnalyzing: Boolean,
    progress: Pair<Int, Int>?,
    currentReplayIndex: Int?,
    onSelectPly: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBoardPalette.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.cardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("AI 复盘分析", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                if (isAnalyzing && progress != null) {
                    Text(
                        "分析中 ${progress.first}/${progress.second}",
                        fontSize = 12.sp,
                        color = palette.secondaryAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text("点击曲线或招法跳转定位", fontSize = 12.sp, color = palette.textSecondary)
                }
            }

            if (isAnalyzing) {
                val frac = if (progress != null && progress.second > 0) {
                    progress.first.toFloat() / progress.second.toFloat()
                } else 0f
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = palette.secondaryAccent
                )
            }

            if (report == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isAnalyzing) "正在逐手评估对局质量…" else "暂无分析数据",
                        color = palette.textSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                // Win-rate curve
                Text("红方胜率曲线", fontSize = 12.sp, color = palette.textSecondary, fontWeight = FontWeight.Medium)
                WinRateCurveChart(
                    report = report,
                    selectedPly = currentReplayIndex ?: report.moves.size,
                    onSelectPly = onSelectPly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                )

                // Red vs Black Accuracy summaries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "红方",
                        accent = palette.primaryAccent,
                        summary = report.redSummary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "黑方",
                        accent = Color(0xFF3E3B36),
                        summary = report.blackSummary,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = palette.divider)

                // Key annotated moves list
                val keyMoves = report.moves.filter {
                    it.quality == MoveQuality.BRILLIANT ||
                        it.quality == MoveQuality.INACCURACY ||
                        it.quality == MoveQuality.MISTAKE ||
                        it.quality == MoveQuality.BLUNDER
                }
                Text(
                    if (keyMoves.isNotEmpty()) "关键招法（${keyMoves.size} 手）" else "全部招法",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Medium
                )
                val listItems = if (keyMoves.isNotEmpty()) keyMoves else report.moves
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(listItems, key = { _, item -> item.ply }) { _, item ->
                        AnnotatedMoveRow(
                            analysis = item,
                            isSelected = currentReplayIndex == item.ply,
                            onClick = { onSelectPly(item.ply) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WinRateCurveChart(
    report: GameReviewReport,
    selectedPly: Int,
    onSelectPly: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBoardPalette.current
    val points = buildList {
        add(report.initialWinRateRed)
        report.moves.forEach { add(it.winRateRed) }
    }
    val totalPlies = (points.size - 1).coerceAtLeast(1)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .pointerInput(totalPlies) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val ply = (frac * totalPlies).roundToInt().coerceIn(0, totalPlies)
                    onSelectPly(ply)
                }
            },
        color = palette.chipBg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Canvas(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            val w = size.width
            val h = size.height
            val midY = h * 0.5f

            fun xOf(ply: Int): Float = (ply.toFloat() / totalPlies) * w
            fun yOf(winRate: Float): Float = (1f - winRate.coerceIn(0f, 1f)) * h

            // 50% dashed midline
            drawLine(
                color = palette.textSecondary.copy(alpha = 0.45f),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )

            // Filled area relative to 50%
            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(xOf(0), midY)
                    for (i in points.indices) {
                        lineTo(xOf(i), yOf(points[i]))
                    }
                    lineTo(xOf(points.lastIndex), midY)
                    close()
                }
                drawPath(fillPath, color = palette.primaryAccent.copy(alpha = 0.16f))

                val linePath = Path().apply {
                    moveTo(xOf(0), yOf(points[0]))
                    for (i in 1 until points.size) {
                        lineTo(xOf(i), yOf(points[i]))
                    }
                }
                drawPath(
                    path = linePath,
                    color = palette.primaryAccent,
                    style = Stroke(width = 3.2f)
                )
            }

            // Key move markers
            for (m in report.moves) {
                if (m.quality == MoveQuality.MISTAKE ||
                    m.quality == MoveQuality.BLUNDER ||
                    m.quality == MoveQuality.BRILLIANT
                ) {
                    drawCircle(
                        color = qualityColor(m.quality),
                        radius = if (m.quality == MoveQuality.BLUNDER) 6.5f else 5f,
                        center = Offset(xOf(m.ply), yOf(m.winRateRed))
                    )
                }
            }

            // Selected ply indicator
            val selClamped = selectedPly.coerceIn(0, totalPlies)
            val selX = xOf(selClamped)
            drawLine(
                color = palette.secondaryAccent,
                start = Offset(selX, 0f),
                end = Offset(selX, h),
                strokeWidth = 2.6f
            )
            drawCircle(
                color = palette.secondaryAccent,
                radius = 6f,
                center = Offset(selX, yOf(points[selClamped]))
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    accent: Color,
    summary: SideReviewSummary,
    modifier: Modifier = Modifier
) {
    val palette = LocalBoardPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = palette.chipBg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = accent)
                Text(
                    "精准度 ${summary.accuracyPercent}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
            Text(
                "妙${summary.brilliantCount} · 好${summary.goodCount} · 缓${summary.inaccuracyCount} · 误${summary.mistakeCount} · 漏${summary.blunderCount}",
                fontSize = 10.sp,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun AnnotatedMoveRow(
    analysis: MoveAnalysis,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val badgeColor = qualityColor(analysis.quality)
    val roundNum = (analysis.ply + 1) / 2
    val sideTag = if (analysis.mover.name == "RED") "红" else "黑"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) palette.goldAccent.copy(alpha = 0.25f) else palette.chipBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(analysis.quality.badge, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "第${roundNum}回合($sideTag) ${analysis.playedNotation}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "胜率 ${(analysis.winRateRed * 100).roundToInt()}%",
                    fontSize = 11.sp,
                    color = palette.textSecondary
                )
            }
            Text(analysis.comment, fontSize = 11.sp, color = palette.textSecondary)
        }
    }
}
