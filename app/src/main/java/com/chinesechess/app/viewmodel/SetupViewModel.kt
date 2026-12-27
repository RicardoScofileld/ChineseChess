package com.chinesechess.app.viewmodel

import androidx.lifecycle.ViewModel
import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.Difficulty
import com.chinesechess.app.engine.Piece
import com.chinesechess.app.engine.PieceType
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.Side
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed class SetupTool {
    data class Place(val piece: Piece) : SetupTool()
    data object Erase : SetupTool()
    data object Move : SetupTool()
}

data class SetupUiState(
    val board: BoardState = BoardState.generalsOnly(),
    val selectedTool: SetupTool = SetupTool.Place(Piece(Side.RED, PieceType.CHARIOT)),
    val selectedBoardPos: Pos? = null,
    val sideToMove: Side = Side.RED,
    val launchAsAi: Boolean = true,
    val playerSide: Side = Side.RED,
    val difficulty: Difficulty = Difficulty.INTERMEDIATE,
    val isFlipped: Boolean = false,
    val remainingCounts: Map<Piece, Int> = emptyMap(),
    val isValid: Boolean = true,
    val validationError: String? = null,
    val toastMessage: String? = null
)

class SetupViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(computeDerived(SetupUiState()))
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    companion object {
        val ALL_RED_PIECES: List<Piece> = PieceType.entries.map { Piece(Side.RED, it) }
        val ALL_BLACK_PIECES: List<Piece> = PieceType.entries.map { Piece(Side.BLACK, it) }
    }

    private fun computeDerived(state: SetupUiState): SetupUiState {
        val used = state.board.pieceCounts()
        val remaining = mutableMapOf<Piece, Int>()
        for (side in Side.entries) {
            for (type in PieceType.entries) {
                val p = Piece(side, type)
                remaining[p] = (type.maxCount - (used[p] ?: 0)).coerceAtLeast(0)
            }
        }
        val boardWithSide = state.board.withSideToMove(state.sideToMove)
        val validation = BoardState.validateSetupPosition(boardWithSide)
        return state.copy(
            board = boardWithSide,
            remainingCounts = remaining,
            isValid = validation.isValid,
            validationError = validation.errorMessage
        )
    }

    fun selectTool(tool: SetupTool) {
        _uiState.update { it.copy(selectedTool = tool, selectedBoardPos = null) }
    }

    fun setSideToMove(side: Side) {
        _uiState.update { computeDerived(it.copy(sideToMove = side, playerSide = side)) }
    }

    fun setLaunchAsAi(asAi: Boolean) {
        _uiState.update { it.copy(launchAsAi = asAi) }
    }

    fun setDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun loadGeneralsOnly() {
        _uiState.update {
            computeDerived(
                it.copy(
                    board = BoardState.generalsOnly(),
                    selectedBoardPos = null,
                    sideToMove = Side.RED,
                    playerSide = Side.RED,
                    toastMessage = "已重置为仅留将帅"
                )
            )
        }
    }

    fun loadStandardOpening() {
        _uiState.update {
            computeDerived(
                it.copy(
                    board = BoardState.initial(),
                    selectedBoardPos = null,
                    sideToMove = Side.RED,
                    playerSide = Side.RED,
                    toastMessage = "已载入标准开局"
                )
            )
        }
    }

    fun importFen(rawFen: String): Result<Unit> {
        val cleaned = rawFen.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("FEN 不能为空"))
        }
        return runCatching {
            val parsed = BoardState.fromFen(cleaned)
            _uiState.update {
                computeDerived(
                    it.copy(
                        board = parsed,
                        sideToMove = parsed.sideToMove,
                        playerSide = parsed.sideToMove,
                        selectedBoardPos = null,
                        toastMessage = "已导入 FEN 局面"
                    )
                )
            }
        }.recoverCatching {
            throw IllegalArgumentException("FEN 格式无效，请检查后重试（示例：rnbakabnr/... w）")
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun onSquareTapped(pos: Pos) {
        val state = _uiState.value
        val existing = state.board.pieceAt(pos)

        when (val tool = state.selectedTool) {
            is SetupTool.Erase -> {
                if (existing != null) {
                    _uiState.update {
                        computeDerived(it.copy(board = it.board.withPiece(pos, null), selectedBoardPos = null))
                    }
                }
            }

            is SetupTool.Move -> {
                val sel = state.selectedBoardPos
                if (sel == null) {
                    if (existing != null) {
                        _uiState.update { it.copy(selectedBoardPos = pos) }
                    }
                    return
                }
                if (sel == pos) {
                    _uiState.update { it.copy(selectedBoardPos = null) }
                    return
                }
                val moving = state.board.pieceAt(sel) ?: run {
                    _uiState.update { it.copy(selectedBoardPos = null) }
                    return
                }
                if (!BoardState.isValidPlacement(moving, pos)) {
                    _uiState.update { it.copy(toastMessage = BoardState.placementErrorReason(moving, pos)) }
                    return
                }
                val updated = state.board.withPiece(sel, null).withPiece(pos, moving)
                _uiState.update {
                    computeDerived(it.copy(board = updated, selectedBoardPos = null))
                }
            }

            is SetupTool.Place -> {
                val piece = tool.piece
                if (existing == piece) {
                    _uiState.update {
                        computeDerived(it.copy(board = it.board.withPiece(pos, null)))
                    }
                    return
                }
                val avail = state.remainingCounts[piece] ?: 0
                if (avail <= 0) {
                    _uiState.update {
                        it.copy(toastMessage = "${piece.side.displayName}${piece.label}已达上限（最多${piece.type.maxCount}个）")
                    }
                    return
                }
                if (!BoardState.isValidPlacement(piece, pos)) {
                    _uiState.update { it.copy(toastMessage = BoardState.placementErrorReason(piece, pos)) }
                    return
                }
                _uiState.update {
                    computeDerived(it.copy(board = it.board.withPiece(pos, piece)))
                }
            }
        }
    }
}
