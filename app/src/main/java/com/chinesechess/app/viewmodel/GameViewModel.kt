package com.chinesechess.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chinesechess.app.audio.SoundManager
import com.chinesechess.app.data.CustomEndgame
import com.chinesechess.app.data.DifficultyStats
import com.chinesechess.app.data.EndgameProgress
import com.chinesechess.app.data.EndgamePuzzle
import com.chinesechess.app.data.EndgamePuzzles
import com.chinesechess.app.data.GameSettings
import com.chinesechess.app.data.GameStorage
import com.chinesechess.app.data.SavedGame
import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.ChineseNotation
import com.chinesechess.app.engine.AiLevel
import com.chinesechess.app.engine.GameAnalyzer
import com.chinesechess.app.engine.GameMode
import com.chinesechess.app.engine.GameReviewReport
import com.chinesechess.app.engine.GameStatus
import com.chinesechess.app.engine.Local2PLayout
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.MoveAnalysis
import com.chinesechess.app.engine.MoveGenerator
import com.chinesechess.app.engine.MoveRecord
import com.chinesechess.app.engine.NotationImporter
import com.chinesechess.app.engine.OpeningBook
import com.chinesechess.app.engine.Piece
import com.chinesechess.app.engine.PieceType
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.PositionEvaluator
import com.chinesechess.app.engine.Side
import com.chinesechess.app.engine.TimerMode
import com.chinesechess.app.engine.XiangqiEngine
import com.chinesechess.app.lan.DiscoveredRoom
import com.chinesechess.app.lan.LanChessManager
import com.chinesechess.app.lan.LanMessage
import com.chinesechess.app.lan.LanState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GameUiState(
    val board: BoardState = BoardState.initial(),
    val initialBoard: BoardState = BoardState.initial(),
    val moveHistory: List<MoveRecord> = emptyList(),
    val historyHashes: List<Long> = listOf(BoardState.initial().zobristHash()),
    val halfMoveClock: Int = 0,
    val selectedPos: Pos? = null,
    val legalTargets: Set<Pos> = emptySet(),
    val lastMove: Move? = null,
    val hintMove: Move? = null,
    val isAiThinking: Boolean = false,
    val isHintLoading: Boolean = false,
    val status: GameStatus = GameStatus.PLAYING,
    val inCheckSide: Side? = null,
    val checkBannerId: Int = 0,
    val gameMode: GameMode = GameMode.AI,
    val difficulty: AiLevel = AiLevel.INTERMEDIATE,
    val playerSide: Side = Side.RED,
    val isFlipped: Boolean = false,
    val local2PLayout: Local2PLayout = Local2PLayout.SAME_DIRECTION,
    val timerMode: TimerMode = TimerMode.NONE,
    val redRemainingMs: Long = 0L,
    val blackRemainingMs: Long = 0L,
    val activeEndgame: EndgamePuzzle? = null,
    val lastEndgameStars: Int = 0,
    val openingName: String? = null,
    val reviewReport: GameReviewReport? = null,
    val isAnalyzingGame: Boolean = false,
    val analysisProgress: Pair<Int, Int>? = null,
    val showReviewBestMove: Boolean = true,
    val replayIndex: Int? = null, // null = live game; 0 = initial board; 1..size = after ply i
    val evalScoreForRed: Int = 0,
    val capturedByRed: List<Piece> = emptyList(),
    val capturedByBlack: List<Piece> = emptyList(),
    val settings: GameSettings = GameSettings(),
    val stats: Map<AiLevel, DifficultyStats> = emptyMap(),
    val endgameProgress: Map<String, EndgameProgress> = emptyMap(),
    val customEndgames: List<CustomEndgame> = emptyList(),
    val clearedEndgames: Set<String> = emptySet(),
    val hasSavedGame: Boolean = false,
    val messageToast: String? = null,
    val showDrawOfferDialog: Boolean = false,
    val lanPeerName: String? = null,
    val showRemoteUndoDialog: Boolean = false,
    val showRemoteRestartDialog: Boolean = false
) {
    val displayedBoard: BoardState
        get() = when (val idx = replayIndex) {
            null -> board
            0 -> initialBoard
            else -> {
                val rec = moveHistory.getOrNull(idx - 1)
                if (rec != null) BoardState.fromFen(rec.fenAfter) else board
            }
        }

    val displayedEvalScoreForRed: Int
        get() = if (replayIndex == null) evalScoreForRed else PositionEvaluator.evaluateForRed(displayedBoard)

    val displayedCapturedByRed: List<Piece>
        get() = if (replayIndex == null) {
            capturedByRed
        } else {
            computeCaptured(moveHistory.take(replayIndex)).first
        }

    val displayedCapturedByBlack: List<Piece>
        get() = if (replayIndex == null) {
            capturedByBlack
        } else {
            computeCaptured(moveHistory.take(replayIndex)).second
        }

    val displayedLastMove: Move?
        get() = when (val idx = replayIndex) {
            null -> lastMove
            0 -> null
            else -> moveHistory.getOrNull(idx - 1)?.move
        }

    val displayedInCheckSide: Side?
        get() = if (replayIndex == null) {
            inCheckSide
        } else {
            val b = displayedBoard
            when {
                MoveGenerator.isInCheck(b, Side.RED) -> Side.RED
                MoveGenerator.isInCheck(b, Side.BLACK) -> Side.BLACK
                else -> null
            }
        }

    val isReplayMode: Boolean get() = replayIndex != null

    val currentReplayAnalysis: MoveAnalysis?
        get() {
            val idx = replayIndex ?: return null
            if (idx <= 0) return null
            return reviewReport?.moves?.getOrNull(idx - 1)
        }

    val displayedHintMove: Move?
        get() = if (replayIndex != null && showReviewBestMove) {
            val a = currentReplayAnalysis
            if (a != null && a.evalDrop >= 45) a.bestMove else null
        } else if (replayIndex == null) {
            hintMove
        } else null

    val canUndo: Boolean get() = replayIndex == null && moveHistory.isNotEmpty() && !status.isFinished

    val canOfferDraw: Boolean get() = replayIndex == null && !status.isFinished && gameMode != GameMode.ENDGAME

    val canResign: Boolean get() = replayIndex == null && !status.isFinished

    val isHumanTurn: Boolean
        get() {
            if (status.isFinished || replayIndex != null || isAiThinking) return false
            return when {
                gameMode.isVsAi -> board.sideToMove == playerSide
                gameMode.isLan -> board.sideToMove == playerSide
                else -> true
            }
        }

    companion object {
        fun computeCaptured(records: List<MoveRecord>): Pair<List<Piece>, List<Piece>> {
            val byRed = mutableListOf<Piece>()
            val byBlack = mutableListOf<Piece>()
            for (rec in records) {
                val cap = rec.move.captured ?: continue
                if (cap.side == Side.BLACK) byRed.add(cap) else byBlack.add(cap)
            }
            byRed.sortByDescending { it.type.materialValue }
            byBlack.sortByDescending { it.type.materialValue }
            return byRed to byBlack
        }
    }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application)
    private val sound = SoundManager(application)
    val lanManager = LanChessManager(application)

    val lanState: StateFlow<LanState> = lanManager.state
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = lanManager.discoveredRooms

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var aiJob: Job? = null
    private var hintJob: Job? = null
    private var timerJob: Job? = null
    private var analysisJob: Job? = null
    private var gameSessionId: Int = 0

    init {
        val settings = storage.loadSettings()
        sound.soundEnabled = settings.soundEnabled
        sound.vibrationEnabled = settings.vibrationEnabled
        sound.voiceEnabled = settings.voiceEnabled
        if (settings.voiceEnabled) {
            sound.initVoiceIfNeeded()
        }
        val progress = storage.loadEndgameProgress()
        _uiState.update {
            it.copy(
                settings = settings,
                stats = storage.loadAllStats(),
                endgameProgress = progress,
                customEndgames = storage.loadCustomEndgames(),
                clearedEndgames = progress.keys,
                hasSavedGame = storage.hasSavedGame()
            )
        }
        viewModelScope.launch {
            lanManager.incomingMessages.collect { msg -> handleIncomingLanMessage(msg) }
        }
        viewModelScope.launch {
            lanManager.state.collect { st ->
                if (st is LanState.Connected) {
                    startLanGameSession(st.localSide, st.peerName)
                }
            }
        }
    }

    fun updateSettings(settings: GameSettings) {
        storage.saveSettings(settings)
        sound.soundEnabled = settings.soundEnabled
        sound.vibrationEnabled = settings.vibrationEnabled
        sound.voiceEnabled = settings.voiceEnabled
        if (settings.voiceEnabled) {
            sound.initVoiceIfNeeded()
        }
        _uiState.update { it.copy(settings = settings) }
    }

    fun clearStats() {
        storage.clearStats()
        _uiState.update { it.copy(stats = storage.loadAllStats()) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(messageToast = null) }
    }

    fun startNewAiGame(playerSide: Side, difficulty: AiLevel, timerMode: TimerMode) {
        startSession(
            initialBoard = BoardState.initial(),
            mode = GameMode.AI,
            difficulty = difficulty,
            playerSide = playerSide,
            timerMode = timerMode,
            endgame = null,
            isFlipped = playerSide == Side.BLACK
        )
    }

    fun startNewLocal2PGame(
        timerMode: TimerMode,
        layout: Local2PLayout = Local2PLayout.SAME_DIRECTION
    ) {
        startSession(
            initialBoard = BoardState.initial(),
            mode = GameMode.LOCAL_2P,
            difficulty = AiLevel.INTERMEDIATE,
            playerSide = Side.RED,
            timerMode = timerMode,
            endgame = null,
            isFlipped = false,
            local2PLayout = layout
        )
    }

    fun startEndgame(puzzle: EndgamePuzzle) {
        val initial = BoardState.fromFen(puzzle.fen)
        startSession(
            initialBoard = initial,
            mode = GameMode.ENDGAME,
            difficulty = AiLevel.HARD,
            playerSide = initial.sideToMove,
            timerMode = TimerMode.NONE,
            endgame = puzzle,
            isFlipped = initial.sideToMove == Side.BLACK
        )
    }

    fun startCustomGame(
        board: BoardState,
        asAi: Boolean,
        playerSide: Side,
        difficulty: AiLevel,
        timerMode: TimerMode
    ) {
        startSession(
            initialBoard = board,
            mode = if (asAi) GameMode.CUSTOM_AI else GameMode.CUSTOM_2P,
            difficulty = difficulty,
            playerSide = playerSide,
            timerMode = timerMode,
            endgame = null,
            isFlipped = asAi && playerSide == Side.BLACK
        )
    }

    fun saveCustomEndgame(title: String, fen: String, note: String) {
        storage.saveCustomEndgame(title, fen, note)
        _uiState.update { it.copy(customEndgames = storage.loadCustomEndgames()) }
    }

    fun deleteCustomEndgame(id: String) {
        storage.deleteCustomEndgame(id)
        _uiState.update { it.copy(customEndgames = storage.loadCustomEndgames()) }
    }

    fun importTranscriptGame(rawText: String): Result<Unit> {
        val result = NotationImporter.importTranscript(rawText)
        return result.map { imported ->
            cancelJobs()
            gameSessionId++
            val hashes = mutableListOf(imported.initialBoard.zobristHash())
            imported.records.forEach { hashes.add(it.zobristHash) }
            val (capRed, capBlack) = GameUiState.computeCaptured(imported.records)
            val finalBoard = imported.finalBoard
            val status = MoveGenerator.evaluateGameEnd(finalBoard, hashes, imported.records, 0)
            val checkSide = if (MoveGenerator.isInCheck(finalBoard, finalBoard.sideToMove)) finalBoard.sideToMove else null
            _uiState.update {
                it.copy(
                    board = finalBoard,
                    initialBoard = imported.initialBoard,
                    moveHistory = imported.records,
                    historyHashes = hashes,
                    halfMoveClock = 0,
                    selectedPos = null,
                    legalTargets = emptySet(),
                    lastMove = imported.records.lastOrNull()?.move,
                    hintMove = null,
                    isAiThinking = false,
                    isHintLoading = false,
                    status = status,
                    inCheckSide = checkSide,
                    gameMode = GameMode.LOCAL_2P,
                    difficulty = AiLevel.INTERMEDIATE,
                    playerSide = Side.RED,
                    isFlipped = false,
                    timerMode = TimerMode.NONE,
                    redRemainingMs = 0L,
                    blackRemainingMs = 0L,
                    activeEndgame = null,
                    lastEndgameStars = 0,
                    openingName = OpeningBook.detectOpeningName(imported.initialBoard, imported.records),
                    reviewReport = null,
                    isAnalyzingGame = false,
                    analysisProgress = null,
                    replayIndex = 0,
                    evalScoreForRed = PositionEvaluator.evaluateForRed(finalBoard),
                    capturedByRed = capRed,
                    capturedByBlack = capBlack,
                    showDrawOfferDialog = false,
                    messageToast = "已导入棋谱，共 ${imported.records.size} 步"
                )
            }
        }
    }

    // ==================== LAN Multiplayer ====================
    fun startLanHost(playerName: String, hostSide: Side) = lanManager.startHosting(playerName, hostSide)
    fun startLanDiscovery() = lanManager.startDiscovery()
    fun stopLanDiscovery() = lanManager.stopDiscovery()
    fun joinLanRoom(ip: String, port: Int, playerName: String) = lanManager.joinRoom(ip, port, playerName)
    fun disconnectLan(sendBye: Boolean = false) {
        lanManager.disconnect(sendBye)
        _uiState.update { it.copy(lanPeerName = null, showRemoteUndoDialog = false, showRemoteRestartDialog = false) }
    }

    private fun startLanGameSession(localSide: Side, peerName: String) {
        startSession(
            initialBoard = BoardState.initial(),
            mode = GameMode.LAN,
            difficulty = AiLevel.INTERMEDIATE,
            playerSide = localSide,
            timerMode = TimerMode.NONE,
            endgame = null,
            isFlipped = localSide == Side.BLACK
        )
        _uiState.update {
            it.copy(
                lanPeerName = peerName,
                messageToast = "已连接对手：$peerName（你执${localSide.displayName}）"
            )
        }
    }

    private fun handleIncomingLanMessage(msg: LanMessage) {
        val state = _uiState.value
        if (state.gameMode != GameMode.LAN) return
        when (msg) {
            is LanMessage.Hello -> {}
            is LanMessage.MoveMsg -> {
                if (state.board.sideToMove == state.playerSide || state.status.isFinished) return
                val legal = MoveGenerator.generateLegalMoves(state.board, state.board.sideToMove)
                val matched = legal.firstOrNull { it.toCoordString() == msg.coord } ?: return
                applyMoveAndAdvance(matched, fromRemote = true)
            }
            is LanMessage.Resign -> {
                if (state.status.isFinished) return
                val loser = state.playerSide.opposite()
                val status = if (loser == Side.RED) GameStatus.BLACK_WIN_RESIGN else GameStatus.RED_WIN_RESIGN
                _uiState.update { it.copy(status = status, selectedPos = null, legalTargets = emptySet()) }
                handleGameFinished(status)
            }
            is LanMessage.DrawOffer -> _uiState.update { it.copy(showDrawOfferDialog = true) }
            is LanMessage.DrawResponse -> {
                if (msg.accepted) {
                    _uiState.update { it.copy(status = GameStatus.DRAW_AGREED, selectedPos = null, legalTargets = emptySet()) }
                    handleGameFinished(GameStatus.DRAW_AGREED)
                } else {
                    _uiState.update { it.copy(messageToast = "对手拒绝了和棋请求") }
                }
            }
            is LanMessage.UndoRequest -> _uiState.update { it.copy(showRemoteUndoDialog = true) }
            is LanMessage.UndoResponse -> {
                if (msg.accepted) {
                    performUndoInternal(pliesToUndo = 1)
                    _uiState.update { it.copy(messageToast = "对手已同意悔棋") }
                } else {
                    _uiState.update { it.copy(messageToast = "对手拒绝了悔棋请求") }
                }
            }
            is LanMessage.RestartRequest -> _uiState.update { it.copy(showRemoteRestartDialog = true) }
            is LanMessage.RestartResponse -> {
                if (msg.accepted) {
                    startLanGameSession(state.playerSide, state.lanPeerName ?: "对手")
                } else {
                    _uiState.update { it.copy(messageToast = "对手拒绝了重开请求") }
                }
            }
            is LanMessage.Bye -> {
                _uiState.update { it.copy(messageToast = "对手已断开连接") }
                lanManager.disconnect(false)
            }
        }
    }

    fun respondRemoteUndo(accepted: Boolean) {
        _uiState.update { it.copy(showRemoteUndoDialog = false) }
        lanManager.send(LanMessage.UndoResponse(accepted))
        if (accepted) performUndoInternal(pliesToUndo = 1)
    }

    fun respondRemoteRestart(accepted: Boolean) {
        _uiState.update { it.copy(showRemoteRestartDialog = false) }
        lanManager.send(LanMessage.RestartResponse(accepted))
        if (accepted) {
            val s = _uiState.value
            startLanGameSession(s.playerSide, s.lanPeerName ?: "对手")
        }
    }

    fun restartCurrentGame() {
        val s = _uiState.value
        if (s.gameMode == GameMode.LAN) {
            lanManager.send(LanMessage.RestartRequest)
            _uiState.update { it.copy(messageToast = "已发送重开请求，等待对手确认") }
            return
        }
        val endgame = s.activeEndgame
        if (endgame != null) {
            startEndgame(endgame)
        } else {
            startSession(
                initialBoard = s.initialBoard,
                mode = s.gameMode,
                difficulty = s.difficulty,
                playerSide = s.playerSide,
                timerMode = s.timerMode,
                endgame = null,
                isFlipped = s.isFlipped,
                local2PLayout = s.local2PLayout
            )
        }
    }

    fun resumeSavedGame(): Boolean {
        val saved = storage.loadSavedGame() ?: return false
        return runCatching {
            val initBoard = BoardState.fromFen(saved.initialFen)
            var current = initBoard
            val records = mutableListOf<MoveRecord>()
            val hashes = mutableListOf(initBoard.zobristHash())
            var halfClock = 0

            for (coord in saved.moves) {
                val move = Move.fromCoordString(coord, current) ?: break
                val notation = ChineseNotation.formatMove(current, move)
                current = current.applyMove(move)
                val hash = current.zobristHash()
                val gaveCheck = MoveGenerator.isInCheck(current, current.sideToMove)
                halfClock = if (move.captured != null) 0 else halfClock + 1
                records.add(MoveRecord(move, notation, current.toFen(), hash, gaveCheck))
                hashes.add(hash)
            }

            cancelJobs()
            gameSessionId++
            val status = MoveGenerator.evaluateGameEnd(current, hashes, records, halfClock)
            val checkSide = if (MoveGenerator.isInCheck(current, current.sideToMove)) current.sideToMove else null
            val (capRed, capBlack) = GameUiState.computeCaptured(records)
            _uiState.update {
                it.copy(
                    board = current,
                    initialBoard = initBoard,
                    moveHistory = records,
                    historyHashes = hashes,
                    halfMoveClock = halfClock,
                    selectedPos = null,
                    legalTargets = emptySet(),
                    lastMove = records.lastOrNull()?.move,
                    hintMove = null,
                    isAiThinking = false,
                    isHintLoading = false,
                    status = status,
                    inCheckSide = checkSide,
                    gameMode = saved.mode,
                    difficulty = saved.difficulty,
                    playerSide = saved.playerSide,
                    isFlipped = saved.isFlipped,
                    local2PLayout = saved.local2PLayout,
                    timerMode = saved.timerMode,
                    redRemainingMs = saved.redTimeMs,
                    blackRemainingMs = saved.blackTimeMs,
                    activeEndgame = saved.endgameId?.let { id -> EndgamePuzzles.byId(id) },
                    lastEndgameStars = 0,
                    openingName = OpeningBook.detectOpeningName(initBoard, records),
                    reviewReport = null,
                    isAnalyzingGame = false,
                    analysisProgress = null,
                    replayIndex = null,
                    evalScoreForRed = PositionEvaluator.evaluateForRed(current),
                    capturedByRed = capRed,
                    capturedByBlack = capBlack,
                    hasSavedGame = !status.isFinished,
                    showDrawOfferDialog = false
                )
            }
            if (!status.isFinished) {
                startTimerIfNeeded()
                if (saved.mode.isVsAi && current.sideToMove != saved.playerSide) {
                    triggerAiMove()
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun startSession(
        initialBoard: BoardState,
        mode: GameMode,
        difficulty: AiLevel,
        playerSide: Side,
        timerMode: TimerMode,
        endgame: EndgamePuzzle?,
        isFlipped: Boolean,
        local2PLayout: Local2PLayout = Local2PLayout.SAME_DIRECTION
    ) {
        cancelJobs()
        gameSessionId++
        val initialHash = initialBoard.zobristHash()
        val initialTime = when (timerMode) {
            TimerMode.NONE -> 0L
            TimerMode.TEN_MIN, TimerMode.TWENTY_MIN -> timerMode.totalMs
            TimerMode.PER_MOVE_60S -> timerMode.perMoveMs
        }
        val checkSide = if (MoveGenerator.isInCheck(initialBoard, initialBoard.sideToMove)) {
            initialBoard.sideToMove
        } else {
            null
        }
        _uiState.update {
            it.copy(
                board = initialBoard,
                initialBoard = initialBoard,
                moveHistory = emptyList(),
                historyHashes = listOf(initialHash),
                halfMoveClock = 0,
                selectedPos = null,
                legalTargets = emptySet(),
                lastMove = null,
                hintMove = null,
                isAiThinking = false,
                isHintLoading = false,
                status = GameStatus.PLAYING,
                inCheckSide = checkSide,
                gameMode = mode,
                difficulty = difficulty,
                playerSide = playerSide,
                isFlipped = isFlipped,
                local2PLayout = local2PLayout,
                timerMode = timerMode,
                redRemainingMs = initialTime,
                blackRemainingMs = initialTime,
                activeEndgame = endgame,
                lastEndgameStars = 0,
                openingName = null,
                reviewReport = null,
                isAnalyzingGame = false,
                analysisProgress = null,
                replayIndex = null,
                evalScoreForRed = PositionEvaluator.evaluateForRed(initialBoard),
                capturedByRed = emptyList(),
                capturedByBlack = emptyList(),
                hasSavedGame = true,
                showDrawOfferDialog = false,
                messageToast = null
            )
        }
        persistCurrentGame()
        startTimerIfNeeded()
        if (mode.isVsAi && initialBoard.sideToMove != playerSide) {
            triggerAiMove()
        }
    }

    fun onSquareTapped(pos: Pos) {
        val state = _uiState.value
        if (!state.isHumanTurn) return

        val tappedPiece = state.board.pieceAt(pos)
        val selected = state.selectedPos

        if (selected == null) {
            if (tappedPiece != null && tappedPiece.side == state.board.sideToMove) {
                val legal = MoveGenerator.generateLegalMovesFrom(state.board, pos)
                sound.playSelect()
                _uiState.update {
                    it.copy(
                        selectedPos = pos,
                        legalTargets = legal.map { m -> m.to }.toSet()
                    )
                }
            }
            return
        }

        if (selected == pos) {
            _uiState.update { it.copy(selectedPos = null, legalTargets = emptySet()) }
            return
        }

        if (pos in state.legalTargets) {
            val movingPiece = state.board.pieceAt(selected) ?: return
            val move = Move(selected, pos, tappedPiece)
            if (movingPiece.side == state.board.sideToMove) {
                applyMoveAndAdvance(move)
            }
            return
        }

        if (tappedPiece != null && tappedPiece.side == state.board.sideToMove) {
            val legal = MoveGenerator.generateLegalMovesFrom(state.board, pos)
            sound.playSelect()
            _uiState.update {
                it.copy(
                    selectedPos = pos,
                    legalTargets = legal.map { m -> m.to }.toSet()
                )
            }
        } else {
            _uiState.update { it.copy(selectedPos = null, legalTargets = emptySet()) }
        }
    }

    fun onDragStart(from: Pos) {
        val state = _uiState.value
        if (!state.isHumanTurn) return
        val piece = state.board.pieceAt(from) ?: return
        if (piece.side != state.board.sideToMove) return
        val legal = MoveGenerator.generateLegalMovesFrom(state.board, from)
        sound.playSelect()
        _uiState.update {
            it.copy(
                selectedPos = from,
                legalTargets = legal.map { m -> m.to }.toSet()
            )
        }
    }

    fun onDragDrop(from: Pos, to: Pos) {
        val state = _uiState.value
        if (!state.isHumanTurn || from == to) {
            _uiState.update { it.copy(selectedPos = null, legalTargets = emptySet()) }
            return
        }
        val legal = MoveGenerator.generateLegalMovesFrom(state.board, from)
        val matched = legal.firstOrNull { it.to == to }
        if (matched != null) {
            applyMoveAndAdvance(matched)
        } else {
            _uiState.update { it.copy(selectedPos = null, legalTargets = emptySet()) }
        }
    }

    fun onDragCancel() {
        _uiState.update { it.copy(selectedPos = null, legalTargets = emptySet()) }
    }

    private fun applyMoveAndAdvance(move: Move, fromRemote: Boolean = false) {
        hintJob?.cancel()
        val state = _uiState.value
        val before = state.board
        val notation = ChineseNotation.formatMove(before, move)
        val after = before.applyMove(move)
        val newHash = after.zobristHash()
        val gaveCheck = MoveGenerator.isInCheck(after, after.sideToMove)
        val chased = MoveGenerator.didMoveChase(before, move, after)
        val newRecords = state.moveHistory + MoveRecord(move, notation, after.toFen(), newHash, gaveCheck, chased)
        val newHashes = state.historyHashes + newHash
        val newHalfClock = if (move.captured != null) 0 else state.halfMoveClock + 1
        val nextStatus = MoveGenerator.evaluateGameEnd(after, newHashes, newRecords, newHalfClock)
        val (capRed, capBlack) = GameUiState.computeCaptured(newRecords)
        val detectedOpening = OpeningBook.detectOpeningName(state.initialBoard, newRecords)

        val redTime = if (state.timerMode == TimerMode.PER_MOVE_60S && after.sideToMove == Side.RED) {
            state.timerMode.perMoveMs
        } else state.redRemainingMs
        val blackTime = if (state.timerMode == TimerMode.PER_MOVE_60S && after.sideToMove == Side.BLACK) {
            state.timerMode.perMoveMs
        } else state.blackRemainingMs

        val checkSide = if (gaveCheck) after.sideToMove else null
        val newCheckBannerId = if (gaveCheck && !nextStatus.isFinished) state.checkBannerId + 1 else state.checkBannerId

        _uiState.update {
            it.copy(
                board = after,
                moveHistory = newRecords,
                historyHashes = newHashes,
                halfMoveClock = newHalfClock,
                selectedPos = null,
                legalTargets = emptySet(),
                lastMove = move,
                hintMove = null,
                isAiThinking = false,
                isHintLoading = false,
                status = nextStatus,
                inCheckSide = checkSide,
                checkBannerId = newCheckBannerId,
                redRemainingMs = redTime,
                blackRemainingMs = blackTime,
                evalScoreForRed = PositionEvaluator.evaluateForRed(after),
                capturedByRed = capRed,
                capturedByBlack = capBlack,
                openingName = detectedOpening,
                reviewReport = null
            )
        }

        if (nextStatus.isFinished) {
            if (state.gameMode == GameMode.LAN && !fromRemote) {
                lanManager.send(LanMessage.MoveMsg(move.toCoordString()))
            }
            handleGameFinished(nextStatus)
        } else {
            when {
                gaveCheck -> sound.playCheck()
                move.captured != null -> {
                    val isMajor = move.captured.type == PieceType.CHARIOT ||
                        move.captured.type == PieceType.HORSE ||
                        move.captured.type == PieceType.CANNON
                    sound.playCapture(announceVoice = isMajor)
                }
                else -> sound.playMove()
            }
            if (state.gameMode == GameMode.LAN && !fromRemote) {
                lanManager.send(LanMessage.MoveMsg(move.toCoordString()))
            }
            persistCurrentGame()
            if (state.gameMode.isVsAi && after.sideToMove != state.playerSide) {
                triggerAiMove()
            }
        }
    }

    private fun triggerAiMove() {
        val state = _uiState.value
        if (state.status.isFinished || !state.gameMode.isVsAi) return
        val sessionId = gameSessionId
        val boardSnapshot = state.board
        val difficulty = state.difficulty
        val historySet = state.historyHashes.toSet()

        aiJob?.cancel()
        _uiState.update { it.copy(isAiThinking = true, selectedPos = null, legalTargets = emptySet()) }

        aiJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val bestResult = withContext(Dispatchers.Default) {
                XiangqiEngine.findBestMove(
                    board = boardSnapshot,
                    difficulty = difficulty,
                    historyHashes = historySet,
                    shouldStop = { gameSessionId != sessionId }
                )
            }
            val bestMove = bestResult.move
            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < 260L) {
                delay(260L - elapsed)
            }
            if (gameSessionId != sessionId) return@launch
            val latest = _uiState.value
            if (latest.status.isFinished || latest.board != boardSnapshot) {
                _uiState.update { it.copy(isAiThinking = false) }
                return@launch
            }
            if (bestMove != null) {
                applyMoveAndAdvance(bestMove)
            } else {
                _uiState.update { it.copy(isAiThinking = false) }
            }
        }
    }

    fun undoMove() {
        val state = _uiState.value
        if (!state.canUndo) return
        if (state.gameMode == GameMode.LAN) {
            lanManager.send(LanMessage.UndoRequest)
            _uiState.update { it.copy(messageToast = "已发送悔棋请求，等待对手确认") }
            return
        }
        val pliesToUndo = if (state.gameMode.isVsAi) {
            if (state.isAiThinking || state.board.sideToMove != state.playerSide) 1 else minOf(2, state.moveHistory.size)
        } else {
            1
        }
        performUndoInternal(pliesToUndo)
    }

    private fun performUndoInternal(pliesToUndo: Int) {
        val state = _uiState.value
        aiJob?.cancel()
        hintJob?.cancel()
        gameSessionId++
        val keepCount = (state.moveHistory.size - pliesToUndo).coerceAtLeast(0)
        val newRecords = state.moveHistory.take(keepCount)
        val newHashes = state.historyHashes.take(keepCount + 1)
        val newBoard = if (newRecords.isEmpty()) state.initialBoard else BoardState.fromFen(newRecords.last().fenAfter)
        val lastMove = newRecords.lastOrNull()?.move
        val checkSide = if (MoveGenerator.isInCheck(newBoard, newBoard.sideToMove)) newBoard.sideToMove else null
        val (capRed, capBlack) = GameUiState.computeCaptured(newRecords)
        val detectedOpening = OpeningBook.detectOpeningName(state.initialBoard, newRecords)

        var clock = 0
        for (i in newRecords.lastIndex downTo 0) {
            if (newRecords[i].move.captured != null) break
            clock++
        }

        _uiState.update {
            it.copy(
                board = newBoard,
                moveHistory = newRecords,
                historyHashes = newHashes,
                halfMoveClock = clock,
                selectedPos = null,
                legalTargets = emptySet(),
                lastMove = lastMove,
                hintMove = null,
                isAiThinking = false,
                isHintLoading = false,
                status = GameStatus.PLAYING,
                inCheckSide = checkSide,
                evalScoreForRed = PositionEvaluator.evaluateForRed(newBoard),
                capturedByRed = capRed,
                capturedByBlack = capBlack,
                openingName = OpeningBook.detectOpeningName(state.initialBoard, newRecords),
                reviewReport = null
            )
        }
        sound.playSelect()
        persistCurrentGame()
        if (state.gameMode.isVsAi && newBoard.sideToMove != state.playerSide) {
            triggerAiMove()
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (!state.isHumanTurn || state.isHintLoading) return
        val boardSnapshot = state.board
        val historySet = state.historyHashes.toSet()
        val sessionId = gameSessionId

        hintJob?.cancel()
        _uiState.update { it.copy(isHintLoading = true, hintMove = null) }
        hintJob = viewModelScope.launch {
            val hintRes = withContext(Dispatchers.Default) {
                XiangqiEngine.findHintMove(boardSnapshot, historySet) { gameSessionId != sessionId }
            }
            val move = hintRes.move
            if (gameSessionId != sessionId || _uiState.value.board != boardSnapshot) {
                _uiState.update { it.copy(isHintLoading = false) }
                return@launch
            }
            if (move != null) {
                val notation = ChineseNotation.formatMove(boardSnapshot, move)
                val suffix = if (hintRes.fromBook) "（开局定式）" else ""
                _uiState.update {
                    it.copy(
                        hintMove = move,
                        isHintLoading = false,
                        messageToast = "推荐走法：$notation$suffix"
                    )
                }
            } else {
                _uiState.update { it.copy(isHintLoading = false, messageToast = "暂无推荐走法") }
            }
        }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
        persistCurrentGame()
    }

    fun toggleLocal2PLayout() {
        val next = if (_uiState.value.local2PLayout == Local2PLayout.SAME_DIRECTION) {
            Local2PLayout.FACE_TO_FACE
        } else {
            Local2PLayout.SAME_DIRECTION
        }
        val msg = if (next == Local2PLayout.FACE_TO_FACE) "已切换为对向（面对面）布局" else "已切换为同向布局"
        _uiState.update { it.copy(local2PLayout = next, messageToast = msg) }
        persistCurrentGame()
    }

    fun resign() {
        val state = _uiState.value
        if (!state.canResign) return
        if (state.gameMode == GameMode.LAN) {
            lanManager.send(LanMessage.Resign)
        }
        val loser = if (state.gameMode.isVsAi || state.gameMode.isLan) state.playerSide else state.board.sideToMove
        val status = if (loser == Side.RED) GameStatus.BLACK_WIN_RESIGN else GameStatus.RED_WIN_RESIGN
        _uiState.update { it.copy(status = status, isAiThinking = false, selectedPos = null, legalTargets = emptySet()) }
        handleGameFinished(status)
    }

    fun offerDraw() {
        val state = _uiState.value
        if (!state.canOfferDraw) return
        if (state.gameMode == GameMode.LAN) {
            lanManager.send(LanMessage.DrawOffer)
            _uiState.update { it.copy(messageToast = "已发送和棋请求，等待对手确认") }
            return
        }
        if (state.gameMode == GameMode.LOCAL_2P || state.gameMode == GameMode.CUSTOM_2P) {
            _uiState.update { it.copy(showDrawOfferDialog = true) }
            return
        }
        val aiSide = state.playerSide.opposite()
        val balance = state.board.materialBalance(aiSide)
        if (state.moveHistory.size >= 10 && balance <= 120) {
            _uiState.update {
                it.copy(
                    status = GameStatus.DRAW_AGREED,
                    isAiThinking = false,
                    selectedPos = null,
                    legalTargets = emptySet()
                )
            }
            handleGameFinished(GameStatus.DRAW_AGREED)
        } else {
            _uiState.update {
                it.copy(
                    messageToast = if (state.moveHistory.size < 10) "开局未满5回合，电脑拒绝和棋" else "电脑局面占优，拒绝和棋"
                )
            }
        }
    }

    fun respondDrawOffer(accepted: Boolean) {
        val state = _uiState.value
        _uiState.update { it.copy(showDrawOfferDialog = false) }
        if (state.gameMode == GameMode.LAN) {
            lanManager.send(LanMessage.DrawResponse(accepted))
        }
        if (accepted) {
            _uiState.update {
                it.copy(
                    status = GameStatus.DRAW_AGREED,
                    selectedPos = null,
                    legalTargets = emptySet()
                )
            }
            handleGameFinished(GameStatus.DRAW_AGREED)
        } else {
            _uiState.update { it.copy(messageToast = "对方拒绝和棋") }
        }
    }

    // Replay controls
    fun enterReplay(atPly: Int? = null) {
        val state = _uiState.value
        if (state.moveHistory.isEmpty()) return
        val target = (atPly ?: state.moveHistory.size).coerceIn(0, state.moveHistory.size)
        _uiState.update {
            it.copy(replayIndex = target, selectedPos = null, legalTargets = emptySet(), hintMove = null)
        }
    }

    fun replayTo(ply: Int) {
        val state = _uiState.value
        if (state.replayIndex == null) return
        _uiState.update { it.copy(replayIndex = ply.coerceIn(0, it.moveHistory.size)) }
    }

    fun replayStep(delta: Int) {
        val state = _uiState.value
        val cur = state.replayIndex ?: return
        _uiState.update { it.copy(replayIndex = (cur + delta).coerceIn(0, it.moveHistory.size)) }
    }

    fun exitReplay() {
        _uiState.update { it.copy(replayIndex = null) }
    }

    fun toggleShowReviewBestMove() {
        _uiState.update { it.copy(showReviewBestMove = !it.showReviewBestMove) }
    }

    fun startGameAnalysis() {
        val state = _uiState.value
        if (state.moveHistory.isEmpty() || state.isAnalyzingGame) return
        val initBoard = state.initialBoard
        val recordsSnapshot = state.moveHistory
        val sessionId = gameSessionId

        analysisJob?.cancel()
        _uiState.update {
            it.copy(
                isAnalyzingGame = true,
                analysisProgress = 0 to recordsSnapshot.size,
                replayIndex = it.replayIndex ?: recordsSnapshot.size,
                selectedPos = null,
                legalTargets = emptySet()
            )
        }

        analysisJob = viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                GameAnalyzer.analyzeGame(
                    initialBoard = initBoard,
                    records = recordsSnapshot,
                    analysisDepth = 3,
                    onProgress = { done, total ->
                        if (gameSessionId == sessionId) {
                            _uiState.update { it.copy(analysisProgress = done to total) }
                        }
                    },
                    shouldStop = { gameSessionId != sessionId }
                )
            }
            if (gameSessionId != sessionId) return@launch
            _uiState.update {
                it.copy(
                    isAnalyzingGame = false,
                    analysisProgress = null,
                    reviewReport = report,
                    showReviewBestMove = true
                )
            }
        }
    }

    fun cancelGameAnalysis() {
        analysisJob?.cancel()
        _uiState.update { it.copy(isAnalyzingGame = false, analysisProgress = null) }
    }

    private fun handleGameFinished(status: GameStatus) {
        cancelJobs()
        storage.clearSavedGame()

        val state = _uiState.value
        val playerWon = status.winner == state.playerSide
        val isDraw = status.winner == null
        var earnedStars = 0

        when {
            state.gameMode == GameMode.AI -> {
                val res = when {
                    isDraw -> "draw"
                    playerWon -> "win"
                    else -> "loss"
                }
                storage.recordResult(state.difficulty, res)
            }
            state.gameMode == GameMode.ENDGAME && playerWon -> {
                state.activeEndgame?.let { puzzle ->
                    val movesUsed = ((state.moveHistory.size + 1) / 2).coerceAtLeast(1)
                    earnedStars = EndgamePuzzles.calculateStars(puzzle, movesUsed)
                    storage.recordEndgameClear(puzzle.id, earnedStars, movesUsed)
                }
            }
        }

        val isCheckmate = status == GameStatus.RED_WIN_CHECKMATE || status == GameStatus.BLACK_WIN_CHECKMATE
        when {
            isDraw -> sound.playMove()
            state.gameMode.isVsAi -> if (playerWon) sound.playWin(isCheckmate) else sound.playLose()
            else -> sound.playWin(isCheckmate)
        }

        val progress = storage.loadEndgameProgress()
        _uiState.update {
            it.copy(
                hasSavedGame = false,
                isAiThinking = false,
                isHintLoading = false,
                lastEndgameStars = earnedStars,
                stats = storage.loadAllStats(),
                endgameProgress = progress,
                clearedEndgames = progress.keys
            )
        }
    }

    private fun startTimerIfNeeded() {
        timerJob?.cancel()
        val state = _uiState.value
        if (state.timerMode == TimerMode.NONE || state.status.isFinished) return

        timerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val cur = _uiState.value
                if (cur.status.isFinished || cur.replayIndex != null) break
                val side = cur.board.sideToMove
                if (side == Side.RED) {
                    val next = (cur.redRemainingMs - 250L).coerceAtLeast(0L)
                    if (next == 0L) {
                        val endStatus = GameStatus.BLACK_WIN_TIMEOUT
                        _uiState.update { it.copy(redRemainingMs = 0L, status = endStatus) }
                        handleGameFinished(endStatus)
                        break
                    } else {
                        _uiState.update { it.copy(redRemainingMs = next) }
                    }
                } else {
                    val next = (cur.blackRemainingMs - 250L).coerceAtLeast(0L)
                    if (next == 0L) {
                        val endStatus = GameStatus.RED_WIN_TIMEOUT
                        _uiState.update { it.copy(blackRemainingMs = 0L, status = endStatus) }
                        handleGameFinished(endStatus)
                        break
                    } else {
                        _uiState.update { it.copy(blackRemainingMs = next) }
                    }
                }
            }
        }
    }

    private fun persistCurrentGame() {
        val state = _uiState.value
        if (state.status.isFinished) {
            storage.clearSavedGame()
            return
        }
        storage.saveGame(
            SavedGame(
                mode = state.gameMode,
                difficulty = state.difficulty,
                playerSide = state.playerSide,
                initialFen = state.initialBoard.toFen(),
                moves = state.moveHistory.map { it.move.toCoordString() },
                timerMode = state.timerMode,
                redTimeMs = state.redRemainingMs,
                blackTimeMs = state.blackRemainingMs,
                endgameId = state.activeEndgame?.id,
                isFlipped = state.isFlipped,
                local2PLayout = state.local2PLayout
            )
        )
        _uiState.update { it.copy(hasSavedGame = true) }
    }

    fun pauseActiveSession() {
        timerJob?.cancel()
        if (!_uiState.value.status.isFinished) {
            persistCurrentGame()
        }
    }

    private fun cancelJobs() {
        aiJob?.cancel()
        hintJob?.cancel()
        timerJob?.cancel()
        analysisJob?.cancel()
    }

    override fun onCleared() {
        cancelJobs()
        lanManager.disconnect(false)
        sound.release()
        super.onCleared()
    }
}
