package com.chinesechess.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chinesechess.app.engine.TimerMode
import com.chinesechess.app.lan.LanState
import com.chinesechess.app.ui.screens.CustomSetupScreen
import com.chinesechess.app.ui.screens.EndgameListScreen
import com.chinesechess.app.ui.screens.GameScreen
import com.chinesechess.app.ui.screens.HomeScreen
import com.chinesechess.app.ui.screens.LanLobbyScreen
import com.chinesechess.app.ui.theme.ChineseChessTheme
import com.chinesechess.app.viewmodel.GameViewModel
import com.chinesechess.app.viewmodel.SetupViewModel

private enum class AppRoute {
    HOME, GAME, ENDGAME_LIST, CUSTOM_SETUP, LAN_LOBBY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChineseChessApp()
        }
    }
}

@Composable
private fun ChineseChessApp(
    gameViewModel: GameViewModel = viewModel(),
    setupViewModel: SetupViewModel = viewModel()
) {
    val gameState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val setupState by setupViewModel.uiState.collectAsStateWithLifecycle()
    val lanState by gameViewModel.lanState.collectAsStateWithLifecycle()
    val discoveredRooms by gameViewModel.discoveredRooms.collectAsStateWithLifecycle()
    var route by rememberSaveable { mutableStateOf(AppRoute.HOME) }

    LaunchedEffect(lanState) {
        if (lanState is LanState.Connected && route == AppRoute.LAN_LOBBY) {
            route = AppRoute.GAME
        }
    }

    ChineseChessTheme(boardTheme = gameState.settings.boardTheme) {
        BackHandler(enabled = route != AppRoute.HOME) {
            if (route == AppRoute.GAME) {
                if (gameState.gameMode.isLan) {
                    gameViewModel.disconnectLan(sendBye = true)
                } else {
                    gameViewModel.pauseActiveSession()
                }
            } else if (route == AppRoute.LAN_LOBBY) {
                gameViewModel.disconnectLan(sendBye = false)
            }
            route = AppRoute.HOME
        }

        when (route) {
            AppRoute.HOME -> {
                HomeScreen(
                    hasSavedGame = gameState.hasSavedGame,
                    endgameProgress = gameState.endgameProgress,
                    settings = gameState.settings,
                    stats = gameState.stats,
                    onResumeSaved = {
                        if (gameViewModel.resumeSavedGame()) {
                            route = AppRoute.GAME
                        }
                    },
                    onStartAi = { side, diff, timer ->
                        gameViewModel.startNewAiGame(side, diff, timer)
                        route = AppRoute.GAME
                    },
                    onStart2P = { timer, layout ->
                        gameViewModel.startNewLocal2PGame(timer, layout)
                        route = AppRoute.GAME
                    },
                    onOpenEndgames = { route = AppRoute.ENDGAME_LIST },
                    onOpenSetup = { route = AppRoute.CUSTOM_SETUP },
                    onOpenLan = { route = AppRoute.LAN_LOBBY },
                    onImportTranscript = { text ->
                        val res = gameViewModel.importTranscriptGame(text)
                        if (res.isSuccess) route = AppRoute.GAME
                        res
                    },
                    onUpdateSettings = { gameViewModel.updateSettings(it) },
                    onClearStats = { gameViewModel.clearStats() }
                )
            }

            AppRoute.GAME -> {
                GameScreen(
                    state = gameState,
                    viewModel = gameViewModel,
                    onBack = {
                        if (gameState.gameMode.isLan) {
                            gameViewModel.disconnectLan(sendBye = true)
                        } else {
                            gameViewModel.pauseActiveSession()
                        }
                        route = AppRoute.HOME
                    }
                )
            }

            AppRoute.ENDGAME_LIST -> {
                EndgameListScreen(
                    progressMap = gameState.endgameProgress,
                    customEndgames = gameState.customEndgames,
                    onSelectPuzzle = { puzzle ->
                        gameViewModel.startEndgame(puzzle)
                        route = AppRoute.GAME
                    },
                    onDeleteCustom = { id -> gameViewModel.deleteCustomEndgame(id) },
                    onBack = { route = AppRoute.HOME }
                )
            }

            AppRoute.LAN_LOBBY -> {
                LanLobbyScreen(
                    lanState = lanState,
                    discoveredRooms = discoveredRooms,
                    onStartDiscovery = { gameViewModel.startLanDiscovery() },
                    onStopDiscovery = { gameViewModel.stopLanDiscovery() },
                    onHostRoom = { name, side -> gameViewModel.startLanHost(name, side) },
                    onJoinRoom = { ip, port, name -> gameViewModel.joinLanRoom(ip, port, name) },
                    onCancel = { gameViewModel.disconnectLan(sendBye = false) },
                    onBack = {
                        gameViewModel.disconnectLan(sendBye = false)
                        route = AppRoute.HOME
                    }
                )
            }

            AppRoute.CUSTOM_SETUP -> {
                CustomSetupScreen(
                    state = setupState,
                    viewModel = setupViewModel,
                    showCoordinates = gameState.settings.showCoordinates,
                    onStartGame = { board, asAi, playerSide, diff ->
                        gameViewModel.startCustomGame(
                            board = board,
                            asAi = asAi,
                            playerSide = playerSide,
                            difficulty = diff,
                            timerMode = TimerMode.NONE
                        )
                        route = AppRoute.GAME
                    },
                    onSaveCustomEndgame = { title, fen, note ->
                        gameViewModel.saveCustomEndgame(title, fen, note)
                    },
                    onBack = { route = AppRoute.HOME }
                )
            }
        }
    }
}
