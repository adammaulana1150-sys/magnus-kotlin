package com.magnuskotlin.chess.presentation.viewmodel

import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.ChessStartingPosition
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.domain.model.PendingPromotion
import com.magnuskotlin.chess.domain.model.ClockState
import com.magnuskotlin.chess.domain.model.TimeControl
import com.magnuskotlin.chess.domain.model.GameMode
import com.magnuskotlin.chess.domain.model.ComputerStrength

data class ChessboardUiState(
    val pieces: Map<ChessPosition, ChessPiece> = ChessStartingPosition.pieces,
    val selectedSquare: ChessPosition? = null,
    val destinationSquares: Set<ChessPosition> = emptySet(),
    val sideToMove: PieceColor = PieceColor.WHITE,
    val pendingPromotion: PendingPromotion? = null,
    val gameResult: GameResult = GameResult.IN_PROGRESS,
    val isInCheck: Boolean = false,
    val moveHistory: List<String> = emptyList(),
    val isFlipped: Boolean = false,
    val uciHistory: List<String> = emptyList(),
    val timeControl: TimeControl = TimeControl.DEFAULT,
    val clockState: ClockState = ClockState(
        whiteRemainingMillis = TimeControl.DEFAULT.startingTimeMillis,
        blackRemainingMillis = TimeControl.DEFAULT.startingTimeMillis,
        activeSide = null,
        hasStarted = false,
        isRunning = false,
        flaggedSide = null
    ),
    val boardMoveAnimation: BoardMoveAnimation? = null,
    val feedbackEvent: GameFeedbackEvent? = null,
    val feedbackEventId: Long = 0L,
    val gameMode: GameMode = GameMode.LOCAL_TWO_PLAYER,
    val playerColor: PieceColor = PieceColor.WHITE,
    val computerStrength: ComputerStrength = ComputerStrength.MEDIUM,
    val computerThinking: Boolean = false,
    val computerError: String? = null
)

data class BoardMoveAnimation(
    val id: Long,
    val from: ChessPosition,
    val to: ChessPosition,
    val piece: ChessPiece,
    val isUndo: Boolean,
    val boardWasFlipped: Boolean
)

enum class GameFeedbackEvent {
    PIECE_SELECTED,
    MOVE,
    CAPTURE,
    CHECK,
    CASTLE,
    PROMOTION,
    GAME_END,
    ILLEGAL_MOVE
}
