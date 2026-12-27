package com.chinesechess.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesechess.app.data.EndgamePuzzles
import com.chinesechess.app.engine.GameMode
import com.chinesechess.app.engine.Local2PLayout
import com.chinesechess.app.engine.MoveAnalysis
import com.chinesechess.app.engine.Piece
import com.chinesechess.app.engine.Side
import com.chinesechess.app.engine.TimerMode
import com.chinesechess.app.ui.components.GameOverDialog
import com.chinesechess.app.ui.components.MoveHistorySheet
import com.chinesechess.app.ui.components.ReviewAnalysisSheet
import com.chinesechess.app.ui.components.SettingsDialog
import com.chinesechess.app.ui.components.XiangqiBoard
import com.chinesechess.app.ui.components.qualityColor
import com.chinesechess.app.ui.theme.LocalBoardPalette
import com.chinesechess.app.viewmodel.GameUiState
import com.chinesechess.app.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showHistory by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showResignConfirm by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showCheckBanner by remember { mutableStateOf(false) }
    var gameOverDismissed by remember(state.status) { mutableStateOf(false) }

    LaunchedEffect(state.messageToast) {
        val msg = state.messageToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(state.checkBannerId) {
        if (state.checkBannerId > 0) {
            showCheckBanner = true
            delay(1100L)
            showCheckBanner = false
        }
    }

    val titleText = when (state.gameMode) {
        GameMode.AI -> "人机 · ${state.difficulty.label}"
        GameMode.LOCAL_2P -> "双人同屏"
        GameMode.LAN -> "局域网 · vs ${state.lanPeerName ?: "对手"}"
        GameMode.ENDGAME -> state.activeEndgame?.let { "残局 ${it.index} · ${it.title}" } ?: "残局挑战"
        GameMode.CUSTOM_AI -> "摆盘 · 人机(${state.difficulty.label})"
        GameMode.CUSTOM_2P -> "摆盘 · 双人"
    }

    val topSide = if (state.isFlipped) Side.RED else Side.BLACK
    val bottomSide = topSide.opposite()
    val isLocal2P = state.gameMode == GameMode.LOCAL_2P || state.gameMode == GameMode.CUSTOM_2P
    val isFaceToFace = isLocal2P && state.local2PLayout == Local2PLayout.FACE_TO_FACE
    val capByRed = state.displayedCapturedByRed
    val capByBlack = state.displayedCapturedByBlack
    val redMatAdv = state.displayedBoard.materialBalance(Side.RED) / 100

    Scaffold(
        containerColor = palette.appBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(titleText, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.topBarBg,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.pauseActiveSession()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (isLocal2P) {
                        TextButton(onClick = { viewModel.toggleLocal2PLayout() }) {
                            Text(
                                text = state.local2PLayout.label,
                                color = Color(0xFFFFE6A8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.toggleFlip() }) {
                        Icon(Icons.Default.SwapVert, contentDescription = "翻转棋盘")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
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
            if (state.settings.showEvalBar) {
                EvalBar(scoreForRed = state.displayedEvalScoreForRed)
                Spacer(Modifier.height(3.dp))
            }

            if (!state.openingName.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.goldAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "定式：${state.openingName}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                }
                Spacer(Modifier.height(3.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = if (isFaceToFace) 180f else 0f }
            ) {
                PlayerInfoStrip(
                    side = topSide,
                    label = sideLabel(topSide, state),
                    isActiveTurn = !state.status.isFinished && !state.isReplayMode && state.board.sideToMove == topSide,
                    isThinking = state.isAiThinking && state.board.sideToMove == topSide,
                    timerMs = if (topSide == Side.RED) state.redRemainingMs else state.blackRemainingMs,
                    showTimer = state.timerMode != TimerMode.NONE,
                    isInCheck = state.displayedInCheckSide == topSide,
                    capturedPieces = if (topSide == Side.RED) capByRed else capByBlack,
                    materialAdvantage = if (topSide == Side.RED) redMatAdv else -redMatAdv
                )
            }

            // Center board area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                XiangqiBoard(
                    board = state.displayedBoard,
                    modifier = Modifier.fillMaxSize(),
                    isFlipped = state.isFlipped,
                    rotateTopSidePieces = isFaceToFace,
                    showCoordinates = state.settings.showCoordinates,
                    selectedPos = if (state.isReplayMode) null else state.selectedPos,
                    legalTargets = if (state.isReplayMode) emptySet() else state.legalTargets,
                    lastMove = state.displayedLastMove,
                    hintMove = state.displayedHintMove,
                    inCheckSide = state.displayedInCheckSide,
                    animateMoves = !state.isReplayMode,
                    enableDrag = state.isHumanTurn,
                    onSquareTap = { pos -> viewModel.onSquareTapped(pos) },
                    onDragStart = { from -> viewModel.onDragStart(from) },
                    onDragDrop = { from, to -> viewModel.onDragDrop(from, to) },
                    onDragCancel = { viewModel.onDragCancel() }
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = showCheckBanner,
                    enter = fadeIn() + scaleIn(initialScale = 0.6f),
                    exit = fadeOut() + scaleOut(targetScale = 1.15f)
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                rotationZ = if (isFaceToFace && state.displayedInCheckSide == topSide) 180f else 0f
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.primaryAccent.copy(alpha = 0.92f))
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "将军！",
                            color = Color(0xFFFFF3CC),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 4.sp
                        )
                    }
                }
            }

            PlayerInfoStrip(
                side = bottomSide,
                label = sideLabel(bottomSide, state),
                isActiveTurn = !state.status.isFinished && !state.isReplayMode && state.board.sideToMove == bottomSide,
                isThinking = state.isAiThinking && state.board.sideToMove == bottomSide,
                timerMs = if (bottomSide == Side.RED) state.redRemainingMs else state.blackRemainingMs,
                showTimer = state.timerMode != TimerMode.NONE,
                isInCheck = state.displayedInCheckSide == bottomSide,
                capturedPieces = if (bottomSide == Side.RED) capByRed else capByBlack,
                materialAdvantage = if (bottomSide == Side.RED) redMatAdv else -redMatAdv
            )

            // Endgame hint strip
            state.activeEndgame?.let { puzzle ->
                Spacer(Modifier.height(4.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = palette.goldAccent.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            puzzle.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.goldAccent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(puzzle.hint, fontSize = 12.sp, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            if (state.isReplayMode) {
                state.currentReplayAnalysis?.let { analysis ->
                    MoveReviewBanner(
                        analysis = analysis,
                        showArrow = state.showReviewBestMove,
                        onToggleArrow = { viewModel.toggleShowReviewBestMove() },
                        onOpenReport = { showReviewSheet = true }
                    )
                    Spacer(Modifier.height(4.dp))
                }
                ReplayControlBar(
                    current = state.replayIndex ?: 0,
                    total = state.moveHistory.size,
                    isAnalyzing = state.isAnalyzingGame,
                    onFirst = { viewModel.replayTo(0) },
                    onPrev = { viewModel.replayStep(-1) },
                    onNext = { viewModel.replayStep(1) },
                    onLast = { viewModel.replayTo(state.moveHistory.size) },
                    onAnalyze = {
                        if (state.reviewReport == null && !state.isAnalyzingGame) {
                            viewModel.startGameAnalysis()
                        }
                        showReviewSheet = true
                    },
                    onExit = { viewModel.exitReplay() }
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBg,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ToolbarAction(
                            icon = Icons.AutoMirrored.Filled.Undo,
                            label = "悔棋",
                            enabled = state.canUndo,
                            onClick = { viewModel.undoMove() }
                        )
                        ToolbarAction(
                            icon = Icons.Default.Lightbulb,
                            label = if (state.isHintLoading) "计算中" else "提示",
                            enabled = state.isHumanTurn && !state.isHintLoading && !state.gameMode.isLan,
                            onClick = { viewModel.requestHint() }
                        )
                        ToolbarAction(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            label = "棋谱",
                            enabled = true,
                            onClick = { showHistory = true }
                        )
                        if (state.canOfferDraw) {
                            ToolbarAction(
                                icon = Icons.Default.Handshake,
                                label = "和棋",
                                enabled = state.isHumanTurn,
                                onClick = { viewModel.offerDraw() }
                            )
                        }
                        if (!state.status.isFinished) {
                            ToolbarAction(
                                icon = Icons.Default.Flag,
                                label = "认输",
                                enabled = state.canResign,
                                tint = palette.primaryAccent,
                                onClick = { showResignConfirm = true }
                            )
                        }
                        ToolbarAction(
                            icon = Icons.Default.Refresh,
                            label = "重开",
                            enabled = true,
                            onClick = {
                                if (state.moveHistory.isNotEmpty() && !state.status.isFinished) {
                                    showRestartConfirm = true
                                } else {
                                    viewModel.restartCurrentGame()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showHistory) {
        MoveHistorySheet(
            title = titleText,
            initialFen = state.initialBoard.toFen(),
            currentFen = state.displayedBoard.toFen(),
            records = state.moveHistory,
            currentReplayIndex = state.replayIndex,
            onSelectPly = { ply ->
                showHistory = false
                viewModel.enterReplay(ply)
            },
            onFeedback = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
            onDismiss = { showHistory = false }
        )
    }

    if (showReviewSheet) {
        ReviewAnalysisSheet(
            report = state.reviewReport,
            isAnalyzing = state.isAnalyzingGame,
            progress = state.analysisProgress,
            currentReplayIndex = state.replayIndex,
            onSelectPly = { ply ->
                showReviewSheet = false
                viewModel.enterReplay(ply)
            },
            onDismiss = { showReviewSheet = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = state.settings,
            onUpdate = { viewModel.updateSettings(it) },
            onDismiss = { showSettings = false }
        )
    }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            containerColor = palette.cardBg,
            title = { Text("确认认输？", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = { Text("认输后本局将立即结束。", color = palette.textSecondary) },
            dismissButton = { TextButton(onClick = { showResignConfirm = false }) { Text("取消") } },
            confirmButton = {
                Button(onClick = {
                    showResignConfirm = false
                    viewModel.resign()
                }) { Text("确认认输") }
            }
        )
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            containerColor = palette.cardBg,
            title = { Text("重新开局？", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = { Text("当前未完成的对局将被清空。", color = palette.textSecondary) },
            dismissButton = { TextButton(onClick = { showRestartConfirm = false }) { Text("取消") } },
            confirmButton = {
                Button(onClick = {
                    showRestartConfirm = false
                    viewModel.restartCurrentGame()
                }) { Text("重新开局") }
            }
        )
    }

    if (state.showDrawOfferDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.respondDrawOffer(false) },
            containerColor = palette.cardBg,
            title = { Text("对方请求和棋", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = { Text("是否同意本局和棋？", color = palette.textSecondary) },
            dismissButton = {
                TextButton(onClick = { viewModel.respondDrawOffer(false) }) { Text("拒绝") }
            },
            confirmButton = {
                Button(onClick = { viewModel.respondDrawOffer(true) }) { Text("同意和棋") }
            }
        )
    }

    if (state.showRemoteUndoDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.respondRemoteUndo(false) },
            containerColor = palette.cardBg,
            title = { Text("对手请求悔棋", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = { Text("是否同意对方退回上一步？", color = palette.textSecondary) },
            dismissButton = { TextButton(onClick = { viewModel.respondRemoteUndo(false) }) { Text("拒绝") } },
            confirmButton = { Button(onClick = { viewModel.respondRemoteUndo(true) }) { Text("同意") } }
        )
    }

    if (state.showRemoteRestartDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.respondRemoteRestart(false) },
            containerColor = palette.cardBg,
            title = { Text("对手请求重开", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = { Text("是否同意重新开始一局？", color = palette.textSecondary) },
            dismissButton = { TextButton(onClick = { viewModel.respondRemoteRestart(false) }) { Text("拒绝") } },
            confirmButton = { Button(onClick = { viewModel.respondRemoteRestart(true) }) { Text("同意") } }
        )
    }

    if (state.status.isFinished && !state.isReplayMode && !gameOverDismissed) {
        val nextPuzzle = state.activeEndgame?.let { EndgamePuzzles.nextAfter(it.id) }
        GameOverDialog(
            status = state.status,
            moveCount = state.moveHistory.size,
            isEndgame = state.gameMode == GameMode.ENDGAME,
            hasNextEndgame = nextPuzzle != null,
            playerWon = state.status.winner == state.playerSide,
            starsEarned = state.lastEndgameStars,
            parMoves = state.activeEndgame?.parMoves ?: 1,
            onReplay = {
                gameOverDismissed = true
                viewModel.enterReplay(state.moveHistory.size)
            },
            onAnalyze = {
                gameOverDismissed = true
                viewModel.startGameAnalysis()
                showReviewSheet = true
            },
            onRestart = { viewModel.restartCurrentGame() },
            onNextEndgame = {
                if (nextPuzzle != null) viewModel.startEndgame(nextPuzzle)
            },
            onHome = onBack
        )
    }
}

@Composable
private fun EvalBar(scoreForRed: Int) {
    val palette = LocalBoardPalette.current
    // Map score [-1200, +1200] linearly to [0.08, 0.92]
    val targetFraction = (0.5f + (scoreForRed.coerceIn(-1200, 1200) / 2850f)).coerceIn(0.08f, 0.92f)
    val redFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(280),
        label = "evalFraction"
    )
    val label = when {
        abs(scoreForRed) < 60 -> "均势"
        scoreForRed > 0 -> "红优 +%.1f".format(scoreForRed / 100f)
        else -> "黑优 +%.1f".format(-scoreForRed / 100f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2B2623)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .weight(redFraction)
                .background(palette.primaryAccent),
            contentAlignment = Alignment.CenterStart
        ) {
            if (scoreForRed >= 60) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f - redFraction)
                .background(Color(0xFF2B2623)),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (scoreForRed <= -60) {
                Text(
                    text = label,
                    color = Color(0xFFE7DFD3),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 6.dp)
                )
            } else if (abs(scoreForRed) < 60) {
                Text(
                    text = "均势",
                    color = Color(0xFFE7DFD3),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }
    }
}

private fun sideLabel(side: Side, state: GameUiState): String {
    return when {
        state.gameMode.isVsAi -> {
            if (side == state.playerSide) "${side.displayName}（玩家）" else "${side.displayName}（电脑）"
        }
        state.gameMode.isLan -> {
            if (side == state.playerSide) "${side.displayName}（我）" else "${side.displayName}（${state.lanPeerName ?: "对手"}）"
        }
        else -> side.displayName
    }
}

@Composable
private fun PlayerInfoStrip(
    side: Side,
    label: String,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    timerMs: Long,
    showTimer: Boolean,
    isInCheck: Boolean,
    capturedPieces: List<Piece>,
    materialAdvantage: Int
) {
    val palette = LocalBoardPalette.current
    val bgColor = if (isActiveTurn) {
        if (side == Side.RED) palette.primaryAccent.copy(alpha = 0.14f)
        else palette.secondaryAccent.copy(alpha = 0.14f)
    } else {
        palette.cardBg
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (side == Side.RED) palette.primaryAccent else Color(0xFF282320)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (side == Side.RED) "红" else "黑",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                Spacer(Modifier.width(8.dp))
                if (isInCheck) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.primaryAccent)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text("被将军", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (isThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = palette.primaryAccent
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("思考中...", fontSize = 12.sp, color = palette.textSecondary)
                } else if (isActiveTurn) {
                    Text("轮到走子", fontSize = 12.sp, color = palette.secondaryAccent, fontWeight = FontWeight.Medium)
                }

                Spacer(Modifier.weight(1f))

                if (showTimer) {
                    val sec = (timerMs / 1000L).coerceAtLeast(0L)
                    val mm = sec / 60L
                    val ss = sec % 60L
                    Text(
                        text = "%02d:%02d".format(mm, ss),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (timerMs < 30_000L && isActiveTurn) palette.primaryAccent else palette.textPrimary
                    )
                }
            }

            if (capturedPieces.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "已吃: " + capturedPieces.take(10).joinToString(" ") { it.label } +
                            if (capturedPieces.size > 10) "…" else "",
                        fontSize = 10.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (materialAdvantage > 0) {
                        Text(
                            text = "+$materialAdvantage",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.secondaryAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val base = tint ?: palette.textPrimary
    val c = if (enabled) base else palette.textSecondary.copy(alpha = 0.38f)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = c, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = c)
    }
}

@Composable
private fun MoveReviewBanner(
    analysis: MoveAnalysis,
    showArrow: Boolean,
    onToggleArrow: () -> Unit,
    onOpenReport: () -> Unit
) {
    val palette = LocalBoardPalette.current
    val badgeColor = qualityColor(analysis.quality)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenReport),
        shape = RoundedCornerShape(10.dp),
        color = badgeColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeColor)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(analysis.quality.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = analysis.comment,
                fontSize = 12.sp,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (analysis.evalDrop >= 45 && analysis.bestMove != null) {
                TextButton(onClick = onToggleArrow) {
                    Text(if (showArrow) "隐箭" else "荐着", fontSize = 11.sp, color = palette.secondaryAccent)
                }
            }
        }
    }
}

@Composable
private fun ReplayControlBar(
    current: Int,
    total: Int,
    isAnalyzing: Boolean,
    onFirst: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onLast: () -> Unit,
    onAnalyze: () -> Unit,
    onExit: () -> Unit
) {
    val palette = LocalBoardPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = palette.cardBg,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onFirst, enabled = current > 0) {
                Icon(Icons.Default.FirstPage, contentDescription = "开局")
            }
            IconButton(onClick = onPrev, enabled = current > 0) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "上一步")
            }
            Text("$current/$total", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.textPrimary)
            IconButton(onClick = onNext, enabled = current < total) {
                Icon(Icons.Default.ChevronRight, contentDescription = "下一步")
            }
            IconButton(onClick = onLast, enabled = current < total) {
                Icon(Icons.AutoMirrored.Filled.LastPage, contentDescription = "末步")
            }
            IconButton(onClick = onAnalyze) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.secondaryAccent)
                } else {
                    Icon(Icons.Default.Analytics, contentDescription = "复盘分析", tint = palette.secondaryAccent)
                }
            }
            TextButton(onClick = onExit) {
                Text("退出", fontSize = 12.sp, color = palette.primaryAccent, fontWeight = FontWeight.Bold)
            }
        }
    }
}
