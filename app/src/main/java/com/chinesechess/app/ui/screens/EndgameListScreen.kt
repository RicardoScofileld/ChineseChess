package com.chinesechess.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.data.CustomEndgame
import com.chinesechess.app.data.EndgameProgress
import com.chinesechess.app.data.EndgamePuzzle
import com.chinesechess.app.data.EndgamePuzzles
import com.chinesechess.app.ui.theme.LocalBoardPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndgameListScreen(
    progressMap: Map<String, EndgameProgress>,
    customEndgames: List<CustomEndgame>,
    onSelectPuzzle: (EndgamePuzzle) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalBoardPalette.current
    var selectedCategory by remember { mutableStateOf("全部") }

    val customAsPuzzles = remember(customEndgames) {
        customEndgames.mapIndexed { idx, ce -> ce.toEndgamePuzzle(EndgamePuzzles.all.size + idx + 1) }
    }
    val allCombined = remember(customAsPuzzles) {
        EndgamePuzzles.all + customAsPuzzles
    }
    val filtered = remember(selectedCategory, allCombined) {
        if (selectedCategory == "全部") allCombined
        else allCombined.filter { it.category == selectedCategory }
    }
    val totalStars = progressMap.entries.sumOf { (id, p) ->
        if (EndgamePuzzles.byId(id) != null) p.stars else 0
    }
    val maxStars = EndgamePuzzles.all.size * 3
    val clearedBuiltin = progressMap.keys.count { EndgamePuzzles.byId(it) != null }

    Scaffold(
        containerColor = palette.appBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("残局挑战", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "已通关 $clearedBuiltin/${EndgamePuzzles.all.size} · ★ $totalStars/$maxStars · 自建 ${customEndgames.size}",
                            fontSize = 11.sp,
                            color = Color(0xFFE7D3BB)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.topBarBg,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
        ) {
            // Category filter tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EndgamePuzzles.CATEGORIES.forEach { cat ->
                    val count = if (cat == "全部") allCombined.size else allCombined.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("$cat ($count)", fontSize = 12.sp) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { puzzle ->
                    val progress = progressMap[puzzle.id]
                    val cleared = progress != null
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPuzzle(puzzle) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (cleared) palette.secondaryAccent.copy(alpha = 0.16f)
                                        else palette.primaryAccent.copy(alpha = 0.12f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = puzzle.index.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (cleared) palette.secondaryAccent else palette.primaryAccent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(puzzle.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.goldAccent.copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(puzzle.category, fontSize = 10.sp, color = palette.textPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(puzzle.hint, fontSize = 12.sp, color = palette.textSecondary, maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val earned = progress?.stars ?: 0
                                    repeat(3) { i ->
                                        Icon(
                                            imageVector = if (i < earned) Icons.Default.Star else Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = if (i < earned) palette.goldAccent else palette.textSecondary.copy(alpha = 0.35f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (progress != null && progress.bestMoves < 99) {
                                            "最佳 ${progress.bestMoves} 步"
                                        } else {
                                            "三星 ≤ ${puzzle.parMoves} 步"
                                        },
                                        fontSize = 11.sp,
                                        color = if (progress != null) palette.secondaryAccent else palette.textSecondary
                                    )
                                }
                            }
                            if (puzzle.category == "自建残局") {
                                IconButton(onClick = { onDeleteCustom(puzzle.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "删除自建残局",
                                        tint = palette.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
