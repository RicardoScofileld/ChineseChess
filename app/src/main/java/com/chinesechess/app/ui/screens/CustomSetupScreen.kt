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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.AiLevel
import com.chinesechess.app.engine.Piece
import com.chinesechess.app.engine.Side
import com.chinesechess.app.ui.components.FenImportExportDialog
import com.chinesechess.app.ui.components.XiangqiBoard
import com.chinesechess.app.ui.theme.LocalBoardPalette
import com.chinesechess.app.viewmodel.SetupTool
import com.chinesechess.app.viewmodel.SetupUiState
import com.chinesechess.app.viewmodel.SetupViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSetupScreen(
    state: SetupUiState,
    viewModel: SetupViewModel,
    showCoordinates: Boolean,
    onStartGame: (BoardState, Boolean, Side, AiLevel) -> Unit,
    onSaveCustomEndgame: (title: String, fen: String, note: String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showFenDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        containerColor = palette.appBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("自定义摆盘", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.topBarBg,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(
                        enabled = state.isValid,
                        onClick = { showSaveDialog = true }
                    ) {
                        Text("收藏", color = if (state.isValid) Color(0xFFFFE6A8) else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showFenDialog = true }) {
                        Text("FEN", color = Color(0xFFFFE6A8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { viewModel.loadGeneralsOnly() }) {
                        Text("清空", color = Color.White, fontSize = 12.sp)
                    }
                    TextButton(onClick = { viewModel.loadStandardOpening() }) {
                        Text("开局", color = Color.White, fontSize = 12.sp)
                    }
                    IconButton(onClick = { viewModel.toggleFlip() }) {
                        Icon(Icons.Default.SwapVert, contentDescription = "翻转")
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
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live validation status banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = if (state.isValid) palette.secondaryAccent.copy(alpha = 0.14f) else palette.primaryAccent.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.isValid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = if (state.isValid) palette.secondaryAccent else palette.primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isValid) "局面合法，可以开始对局" else (state.validationError ?: "局面非法"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.isValid) palette.secondaryAccent else palette.primaryAccent
                    )
                }
            }

            // Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                XiangqiBoard(
                    board = state.board,
                    modifier = Modifier.fillMaxSize(),
                    isFlipped = state.isFlipped,
                    showCoordinates = showCoordinates,
                    selectedPos = state.selectedBoardPos,
                    animateMoves = false,
                    onSquareTap = { pos -> viewModel.onSquareTapped(pos) }
                )
            }

            // Piece Palette
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = palette.cardBg,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaletteRow(
                        pieces = SetupViewModel.ALL_RED_PIECES,
                        remaining = state.remainingCounts,
                        selectedTool = state.selectedTool,
                        onPick = { viewModel.selectTool(SetupTool.Place(it)) }
                    )
                    PaletteRow(
                        pieces = SetupViewModel.ALL_BLACK_PIECES,
                        remaining = state.remainingCounts,
                        selectedTool = state.selectedTool,
                        onPick = { viewModel.selectTool(SetupTool.Place(it)) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolChip(
                            selected = state.selectedTool is SetupTool.Move,
                            label = "移动",
                            icon = { Icon(Icons.Default.OpenWith, null, modifier = Modifier.size(16.dp)) },
                            onClick = { viewModel.selectTool(SetupTool.Move) },
                            modifier = Modifier.weight(1f)
                        )
                        ToolChip(
                            selected = state.selectedTool is SetupTool.Erase,
                            label = "橡皮擦",
                            icon = { Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp)) },
                            onClick = { viewModel.selectTool(SetupTool.Erase) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Launch config bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = palette.cardBg,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("先手:", fontSize = 12.sp, color = palette.textSecondary)
                        FilterChip(
                            selected = state.sideToMove == Side.RED,
                            onClick = { viewModel.setSideToMove(Side.RED) },
                            label = { Text("红", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = state.sideToMove == Side.BLACK,
                            onClick = { viewModel.setSideToMove(Side.BLACK) },
                            label = { Text("黑", fontSize = 12.sp) }
                        )
                        Spacer(Modifier.weight(1f))
                        FilterChip(
                            selected = state.launchAsAi,
                            onClick = { viewModel.setLaunchAsAi(true) },
                            label = { Text("人机", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = !state.launchAsAi,
                            onClick = { viewModel.setLaunchAsAi(false) },
                            label = { Text("双人", fontSize = 12.sp) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.launchAsAi) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                AiLevel.entries.forEach { diff ->
                                    FilterChip(
                                        selected = state.difficulty == diff,
                                        onClick = { viewModel.setDifficulty(diff) },
                                        label = { Text(diff.label, fontSize = 10.sp) }
                                    )
                                }
                            }
                        } else {
                            Text("双人轮流走子", fontSize = 12.sp, color = palette.textSecondary)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            enabled = state.isValid,
                            onClick = {
                                onStartGame(
                                    state.board,
                                    state.launchAsAi,
                                    state.sideToMove,
                                    state.difficulty
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                        ) {
                            Text("开始对局", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showFenDialog) {
        FenImportExportDialog(
            currentFen = state.board.toFen(),
            onImport = { fen -> viewModel.importFen(fen) },
            onDismiss = { showFenDialog = false }
        )
    }

    if (showSaveDialog) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = palette.cardBg,
            title = { Text("收藏到自建残局", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("残局名称") },
                        placeholder = { Text("例如：巧胜双士") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("提示/备注（可选）") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("取消") } },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomEndgame(title, state.board.toFen(), note)
                        showSaveDialog = false
                        scope.launch { snackbarHostState.showSnackbar("已保存到「残局挑战 · 自建残局」") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryAccent)
                ) { Text("保存") }
            }
        )
    }
}

@Composable
private fun PaletteRow(
    pieces: List<Piece>,
    remaining: Map<Piece, Int>,
    selectedTool: SetupTool,
    onPick: (Piece) -> Unit
) {
    val palette = LocalBoardPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        for (piece in pieces) {
            val count = remaining[piece] ?: 0
            val isSelected = selectedTool is SetupTool.Place && selectedTool.piece == piece
            val isRed = piece.side == Side.RED
            val enabled = count > 0
            val ink = if (isRed) palette.redInk else palette.blackInk

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) palette.goldAccent.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable(enabled = enabled) { onPick(piece) }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (enabled) palette.pieceFaceLight else palette.chipBg)
                            .border(
                                width = if (isSelected) 2.2.dp else 1.3.dp,
                                color = if (enabled) ink else palette.textSecondary.copy(alpha = 0.35f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = piece.label,
                            fontSize = 17.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) ink else palette.textSecondary.copy(alpha = 0.45f)
                        )
                    }
                    Text(
                        text = "x$count",
                        fontSize = 10.sp,
                        color = if (enabled) palette.textSecondary else palette.textSecondary.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolChip(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBoardPalette.current
    val bg = if (selected) palette.secondaryAccent.copy(alpha = 0.16f) else palette.chipBg
    val fg = if (selected) palette.secondaryAccent else palette.textPrimary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            icon()
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = fg)
        }
    }
}
