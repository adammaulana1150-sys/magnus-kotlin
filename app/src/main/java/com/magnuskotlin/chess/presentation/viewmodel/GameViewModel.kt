package com.magnuskotlin.chess.presentation.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import android.os.Handler
import android.os.Looper
import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.core.time.AndroidMonotonicTimeSource
import com.magnuskotlin.chess.domain.ChesslibGameEngine
import com.magnuskotlin.chess.domain.GameEngine
import com.magnuskotlin.chess.domain.computer.ComputerOpponent
import com.magnuskotlin.chess.domain.computer.UciMove
import com.magnuskotlin.chess.domain.computer.UciPosition
import com.magnuskotlin.chess.domain.model.ClockSnapshot
import com.magnuskotlin.chess.domain.model.ComputerStrength
import com.magnuskotlin.chess.domain.model.GameMode
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.domain.model.TimeControl
import com.magnuskotlin.chess.domain.time.ChessClockController
import com.magnuskotlin.chess.domain.time.MonotonicTimeSource
import com.magnuskotlin.chess.presentation.navigation.AppRoute
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import kotlin.math.abs

class GameViewModel private constructor(
    private val savedStateHandle: SavedStateHandle,
    timeSource: MonotonicTimeSource,
    private val engine: GameEngine,
    private val computerWorker: ExecutorService,
    private val mainExecutor: Executor,
    computerOpponentFactory: (() -> ComputerOpponent)?
) : ViewModel() {

    constructor(savedStateHandle: SavedStateHandle = SavedStateHandle()) :
        this(
            savedStateHandle,
            AndroidMonotonicTimeSource(),
            ChesslibGameEngine(),
            Executors.newSingleThreadExecutor(),
            Executor { command -> Handler(Looper.getMainLooper()).post(command) },
            null
        )

    internal constructor(savedStateHandle: SavedStateHandle, timeSource: MonotonicTimeSource) :
        this(
            savedStateHandle,
            timeSource,
            ChesslibGameEngine(),
            Executors.newSingleThreadExecutor(),
            Executor { it.run() },
            null
        )

    internal constructor(
        savedStateHandle: SavedStateHandle,
        timeSource: MonotonicTimeSource,
        computerOpponentFactory: () -> ComputerOpponent,
        computerWorker: ExecutorService,
        mainExecutor: Executor = Executor { it.run() },
        engine: GameEngine = ChesslibGameEngine()
    ) : this(
        savedStateHandle,
        timeSource,
        engine,
        computerWorker,
        mainExecutor,
        computerOpponentFactory
    )

    private var computerOpponentFactory: (() -> ComputerOpponent)? = computerOpponentFactory
    @Volatile
    private var computerOpponent: ComputerOpponent? = null
    private var computerTask: FutureTask<Unit>? = null
    private var computerGeneration = 0L
    private var computerThinking = false
    private var computerError: String? = null
    private val gameMode = resolveEnum(
        savedKey = KEY_GAME_MODE,
        argumentKey = AppRoute.ARG_GAME_MODE,
        default = GameMode.LOCAL_TWO_PLAYER,
        values = GameMode.entries
    )
    private val playerColor = resolveEnum(
        savedKey = KEY_PLAYER_COLOR,
        argumentKey = AppRoute.ARG_PLAYER_COLOR,
        default = PieceColor.WHITE,
        values = PieceColor.entries
    )
    private val computerStrength = resolveEnum(
        savedKey = KEY_COMPUTER_STRENGTH,
        argumentKey = AppRoute.ARG_COMPUTER_STRENGTH,
        default = ComputerStrength.MEDIUM,
        values = ComputerStrength.entries
    )
    private val timeControl = resolveTimeControl()
    private val clockController = ChessClockController(
        timeControl = timeControl,
        timeSource = timeSource,
        restoredState = savedStateHandle.get<ClockSnapshot>(KEY_CLOCK_SNAPSHOT),
        restoredUndoSnapshots = savedStateHandle.get<ArrayList<ClockSnapshot>>(KEY_CLOCK_UNDO)
            .orEmpty()
    )
    private var terminalClockResult: GameResult? =
        savedStateHandle.get<String>(KEY_CLOCK_RESULT)?.let(GameResult::valueOf)
    private var hostPaused = false
    private var confirmationPaused = false
    private var boardMoveAnimation: BoardMoveAnimation? = null
    private var nextAnimationId = 0L
    private var feedbackEvent: GameFeedbackEvent? = null
    private var feedbackEventId = 0L

    private val _uiState = mutableStateOf(ChessboardUiState())
    val uiState: ChessboardUiState
        get() = _uiState.value

    init {
        val savedFlipped = savedStateHandle.get<Boolean>(KEY_IS_FLIPPED) ?: false
        val savedUciMoves = savedStateHandle.get<ArrayList<String>>(KEY_UCI_MOVES)
        savedUciMoves?.forEach(engine::playUci)
        restorePendingPromotion()
        if (engine.isGameOver()) {
            clockController.stop()
        } else if (savedStateHandle.get<ClockSnapshot>(KEY_CLOCK_SNAPSHOT) == null) {
            clockController.startOrResume()
        }
        val restoredClock = clockController.state()
        if (restoredClock.flaggedSide != null && terminalClockResult == null) {
            handleTimeout(restoredClock)
        } else {
            persistClockState()
            _uiState.value = createState(savedFlipped)
            scheduleComputerTurn()
        }
    }

    fun setComputerOpponentFactory(factory: () -> ComputerOpponent) {
        if (computerOpponentFactory == null) {
            computerOpponentFactory = factory
            scheduleComputerTurn()
        }
    }

    private fun <T : Enum<T>> resolveEnum(
        savedKey: String,
        argumentKey: String,
        default: T,
        values: List<T>
    ): T {
        val name = savedStateHandle.get<String>(savedKey)
            ?: savedStateHandle.get<String>(argumentKey)
            ?: default.name
        val resolved = values.firstOrNull { it.name == name }
            ?: error("Invalid saved game setting for $savedKey: $name")
        savedStateHandle[savedKey] = resolved.name
        return resolved
    }

    private fun resolveTimeControl(): TimeControl {
        val starting = savedStateHandle.get<Long>(KEY_CONTROL_START)
            ?: savedStateHandle.get<Long>(AppRoute.ARG_STARTING_TIME_MILLIS)
        val increment = savedStateHandle.get<Long>(KEY_CONTROL_INCREMENT)
            ?: savedStateHandle.get<Long>(AppRoute.ARG_INCREMENT_MILLIS)
        val control = if (starting != null && increment != null) {
            TimeControl(starting, increment)
        } else {
            TimeControl.DEFAULT
        }
        savedStateHandle[KEY_CONTROL_START] = control.startingTimeMillis
        savedStateHandle[KEY_CONTROL_INCREMENT] = control.incrementMillis
        return control
    }

    private fun restorePendingPromotion() {
        val savedFrom = savedStateHandle.get<String>(KEY_PENDING_FROM) ?: return
        val savedTo = savedStateHandle.get<String>(KEY_PENDING_TO) ?: return
        val from = positionFromNotation(savedFrom)
        val to = positionFromNotation(savedTo)

        engine.selectSquare(from)
        engine.moveSelectedTo(to)

        val restoredPending = engine.pendingPromotion()
        if (restoredPending?.from != from || restoredPending?.to != to) {
            savedStateHandle.remove<String>(KEY_PENDING_FROM)
            savedStateHandle.remove<String>(KEY_PENDING_TO)
        }
    }

    private fun positionFromNotation(notation: String): ChessPosition {
        require(notation.length == 2) { "Saved chess position must contain a file and rank." }
        val rank = notation[1].digitToIntOrNull()
            ?: error("Saved chess position has an invalid rank.")
        return ChessPosition(notation[0], rank)
    }

    fun toggleBoardFlip() {
        val nextFlipped = !_uiState.value.isFlipped
        boardMoveAnimation = null
        savedStateHandle[KEY_IS_FLIPPED] = nextFlipped
        updateState(nextFlipped)
    }

    fun onSquareTapped(position: ChessPosition) {
        refreshClock()
        if (!canPlayerMove()) return

        val beforeCount = engine.getUciHistory().size
        val mover = clockController.state().activeSide ?: return
        val currentSelected = engine.selectedSquare()
        val sourcePiece = currentSelected?.let(engine::pieceAt)
        val capturedPiece = engine.pieceAt(position)
        val isLegalDestination = currentSelected != null &&
            engine.legalDestinations().contains(position)
        if (currentSelected == null) {
            engine.selectSquare(position)
        } else if (currentSelected == position) {
            engine.selectSquare(position)
        } else if (isLegalDestination) {
            engine.moveSelectedTo(position)
        } else {
            engine.selectSquare(position)
        }

        if (engine.getUciHistory().size > beforeCount) {
            if (completeClockMoveIfNeeded(beforeCount, mover)) {
                val san = engine.moveHistory().lastOrNull().orEmpty()
                val isCastle = sourcePiece?.type == PieceType.KING &&
                    abs(position.file - currentSelected!!.file) == 2
                val isCapture = capturedPiece != null || san.contains('x')
                emitCompletedMoveFeedback(isCastle, isCapture, isPromotion = false)
                recordMoveAnimation(
                    from = checkNotNull(currentSelected),
                    to = position,
                    piece = sourcePiece,
                    isUndo = false
                )
            }
        } else if (currentSelected == null && engine.selectedSquare() != null) {
            emitFeedback(GameFeedbackEvent.PIECE_SELECTED)
        } else if (currentSelected != null &&
            currentSelected != position &&
            engine.pendingPromotion() == null
        ) {
            if (engine.selectedSquare() != null) {
                emitFeedback(GameFeedbackEvent.PIECE_SELECTED)
            } else if (!isLegalDestination) {
                emitFeedback(GameFeedbackEvent.ILLEGAL_MOVE)
            }
        }
        persistState()
        scheduleComputerTurn()
    }

    fun onPromotePending(pieceType: PieceType) {
        refreshClock()
        if (!canPlayerMove() || uiState.clockState.flaggedSide != null) return
        val pending = engine.pendingPromotion() ?: return
        val pawn = engine.pieceAt(pending.from)
        val capturedPiece = engine.pieceAt(pending.to)
        val beforeCount = engine.getUciHistory().size
        val mover = clockController.state().activeSide ?: return
        if (engine.promotePending(pieceType)) {
            if (completeClockMoveIfNeeded(beforeCount, mover)) {
                emitCompletedMoveFeedback(
                    isCastle = false,
                    isCapture = capturedPiece != null,
                    isPromotion = true
                )
                recordMoveAnimation(
                    from = pending.from,
                    to = pending.to,
                    piece = pawn,
                    isUndo = false
                )
            }
        }
        persistState()
        scheduleComputerTurn()
    }

    private fun completeClockMoveIfNeeded(beforeCount: Int, mover: PieceColor): Boolean {
        if (engine.getUciHistory().size <= beforeCount) return false
        val moveCompleted = clockController.completeMove(
            mover = mover,
            gameEnded = engine.isGameOver(),
            moveTimeMillis = clockController.nowMillis()
        )
        if (!moveCompleted) {
            engine.undo()
            handleTimeout(clockController.state())
            return false
        }
        return true
    }

    fun onUndo() {
        stopComputerThinking()
        computerError = null
        val history = engine.getUciHistory()
        val lastMover = history.lastOrNull()?.let { opposite(engine.sideToMove()) }
        val undoCount = if (
            gameMode == GameMode.PLAYER_VS_COMPUTER &&
            lastMover == computerColor() &&
            history.size > 1
        ) 2 else 1
        var animation: Triple<ChessPosition, ChessPosition, ChessPiece>? = null
        repeat(undoCount) {
            val beforeUndo = engine.getUciHistory()
            val lastMove = beforeUndo.lastOrNull() ?: return@repeat
            val from = positionFromNotation(lastMove.substring(0, 2))
            val to = positionFromNotation(lastMove.substring(2, 4))
            engine.undo()
            if (engine.getUciHistory().size < beforeUndo.size && clockController.undoLastMove()) {
                engine.pieceAt(from)?.let { piece -> animation = Triple(from, to, piece) }
            }
        }
        if (animation != null) {
            terminalClockResult = null
            savedStateHandle.remove<String>(KEY_CLOCK_RESULT)
            val (from, to, piece) = animation!!
            recordMoveAnimation(from, to, piece, isUndo = true)
            emitFeedback(GameFeedbackEvent.MOVE)
        }
        persistState()
        scheduleComputerTurn()
    }

    fun onRestart() {
        stopComputerThinking()
        engine.restart()
        boardMoveAnimation = null
        computerError = null
        terminalClockResult = null
        savedStateHandle.remove<String>(KEY_CLOCK_RESULT)
        clockController.reset()
        if (!hostPaused && !confirmationPaused) clockController.startOrResume()
        persistState()
        scheduleComputerTurn()
    }

    fun onHostPaused() {
        hostPaused = true
        stopComputerThinking(closeOpponent = true)
        pauseIfNeeded()
    }

    fun onHostResumed() {
        hostPaused = false
        resumeIfAllowed()
    }

    fun onConfirmationDialogChanged(isOpen: Boolean) {
        confirmationPaused = isOpen
        if (isOpen) {
            stopComputerThinking(closeOpponent = true)
            pauseIfNeeded()
        } else {
            resumeIfAllowed()
        }
    }

    fun onLeaveConfirmed() {
        stopComputerThinking(closeOpponent = true)
        clockController.stop()
        persistClockState()
        updateState(_uiState.value.isFlipped)
    }

    fun refreshClock() {
        val clockState = clockController.state()
        if (clockState.flaggedSide != null && terminalClockResult == null) {
            handleTimeout(clockState)
        } else {
            updateState(_uiState.value.isFlipped)
        }
    }

    private fun pauseIfNeeded() {
        stopComputerThinking()
        val current = clockController.state()
        if (current.flaggedSide != null && terminalClockResult == null) {
            handleTimeout(current)
        } else if (current.isRunning) {
            clockController.pause()
            persistClockState()
            updateState(_uiState.value.isFlipped)
        }
    }

    private fun resumeIfAllowed() {
        if (!hostPaused && !confirmationPaused && uiState.gameResult == GameResult.IN_PROGRESS) {
            val resumed = clockController.startOrResume()
            if (resumed.flaggedSide != null && terminalClockResult == null) {
                handleTimeout(resumed)
            } else {
                persistClockState()
                updateState(_uiState.value.isFlipped)
                scheduleComputerTurn()
            }
        }
    }

    private fun handleTimeout(clockState: com.magnuskotlin.chess.domain.model.ClockState) {
        stopComputerThinking(closeOpponent = true)
        val flaggedSide = clockState.flaggedSide ?: return
        if (engine.pendingPromotion() != null) engine.undo()
        val opponent = opposite(flaggedSide)
        terminalClockResult = if (engine.canPossiblyMate(opponent)) {
            if (opponent == PieceColor.WHITE) GameResult.WHITE_WON_ON_TIME else GameResult.BLACK_WON_ON_TIME
        } else {
            GameResult.DRAW_ON_TIME
        }
        emitFeedback(GameFeedbackEvent.GAME_END)
        savedStateHandle[KEY_CLOCK_RESULT] = terminalClockResult!!.name
        persistState()
    }

    private fun opposite(color: PieceColor): PieceColor =
        if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

    private fun computerColor(): PieceColor = opposite(playerColor)

    private fun canPlayerMove(): Boolean =
        uiState.gameResult == GameResult.IN_PROGRESS &&
            uiState.clockState.flaggedSide == null &&
            !hostPaused &&
            !confirmationPaused &&
            (gameMode != GameMode.PLAYER_VS_COMPUTER || engine.sideToMove() == playerColor)

    private fun scheduleComputerTurn() {
        if (gameMode != GameMode.PLAYER_VS_COMPUTER ||
            engine.sideToMove() != computerColor() ||
            engine.isGameOver() ||
            terminalClockResult != null ||
            hostPaused ||
            confirmationPaused ||
            engine.pendingPromotion() != null ||
            computerThinking
        ) return

        val clock = clockController.state()
        if (clock.flaggedSide != null) {
            handleTimeout(clock)
            return
        }
        if (!clock.isRunning || clock.activeSide != engine.sideToMove()) return
        val factory = computerOpponentFactory ?: return

        computerThinking = true
        computerError = null
        val generation = ++computerGeneration
        val position = UciPosition(engine.getUciHistory())
        val strength = computerStrength
        updateState(uiState.isFlipped)

        val task = FutureTask<Unit> {
            try {
                val opponent = getOrCreateComputerOpponent(factory)
                if (!isCurrentComputerTurn(generation)) {
                    if (computerOpponent === opponent) closeComputerOpponent()
                    return@FutureTask
                }
                val move = opponent.bestMove(position, strength)
                mainExecutor.execute { applyComputerMove(generation, move) }
            } catch (failure: Exception) {
                mainExecutor.execute { failComputerMove(generation, failure) }
            }
        }
        computerTask = task
        computerWorker.execute(task)
    }

    private fun getOrCreateComputerOpponent(factory: () -> ComputerOpponent): ComputerOpponent =
        computerOpponent ?: synchronized(this) {
            computerOpponent ?: factory().also { computerOpponent = it }
        }

    private fun isCurrentComputerTurn(generation: Long): Boolean =
        generation == computerGeneration &&
            computerThinking &&
            !hostPaused &&
            !confirmationPaused &&
            gameMode == GameMode.PLAYER_VS_COMPUTER &&
            engine.sideToMove() == computerColor() &&
            !engine.isGameOver() &&
            terminalClockResult == null &&
            engine.pendingPromotion() == null

    private fun applyComputerMove(generation: Long, move: UciMove) {
        if (generation != computerGeneration) return
        computerTask = null
        refreshClock()
        if (!isCurrentComputerTurn(generation)) {
            computerThinking = false
            updateState(uiState.isFlipped)
            return
        }
        val beforeCount = engine.getUciHistory().size
        val mover = engine.sideToMove()
        val source = positionFromNotation(move.notation.substring(0, 2))
        val destination = positionFromNotation(move.notation.substring(2, 4))
        val movedPiece = engine.pieceAt(source)
        val capturedPiece = engine.pieceAt(destination)
        if (!engine.playUci(move.notation)) {
            failComputerMove(
                generation,
                IllegalStateException("Stockfish returned an illegal move: ${move.notation}")
            )
            return
        }
        if (!completeClockMoveIfNeeded(beforeCount, mover)) {
            computerThinking = false
            return
        }

        val san = engine.moveHistory().lastOrNull().orEmpty()
        val isCastle = movedPiece?.type == PieceType.KING &&
            abs(destination.file - source.file) == 2
        computerThinking = false
        emitCompletedMoveFeedback(
            isCastle = isCastle,
            isCapture = capturedPiece != null || san.contains('x'),
            isPromotion = move.notation.length == 5
        )
        recordMoveAnimation(source, destination, movedPiece, isUndo = false)
        persistState()
        scheduleComputerTurn()
    }

    private fun failComputerMove(generation: Long, failure: Exception) {
        if (generation != computerGeneration) return
        computerTask = null
        computerThinking = false
        computerError = "Computer engine error: ${failure.message ?: failure.javaClass.simpleName}"
        updateState(uiState.isFlipped)
    }

    private fun stopComputerThinking(closeOpponent: Boolean = false) {
        val wasThinking = computerThinking
        computerGeneration += 1
        computerTask?.cancel(true)
        computerTask = null
        if (wasThinking) {
            try {
                computerOpponent?.stopSearch()
            } catch (failure: Exception) {
                computerError =
                    "Could not stop computer search: ${failure.message ?: failure.javaClass.simpleName}"
            }
        }
        if (closeOpponent || wasThinking) closeComputerOpponent()
        computerThinking = false
        if (wasThinking) updateState(uiState.isFlipped)
    }

    private fun closeComputerOpponent() {
        val activeOpponent = computerOpponent ?: return
        computerOpponent = null
        try {
            activeOpponent.close()
        } catch (failure: Exception) {
            computerError =
                "Could not close computer engine: ${failure.message ?: failure.javaClass.simpleName}"
        }
    }

    private fun emitCompletedMoveFeedback(
        isCastle: Boolean,
        isCapture: Boolean,
        isPromotion: Boolean
    ) {
        val event = GameFeedbackClassifier.forCompletedMove(
            gameEnded = engine.isGameOver(),
            givesCheck = engine.isInCheck(),
            isPromotion = isPromotion,
            isCastle = isCastle,
            isCapture = isCapture
        )
        emitFeedback(event)
    }

    private fun emitFeedback(event: GameFeedbackEvent) {
        feedbackEvent = event
        feedbackEventId += 1
    }

    private fun recordMoveAnimation(
        from: ChessPosition,
        to: ChessPosition,
        piece: ChessPiece?,
        isUndo: Boolean
    ) {
        if (piece == null) return
        nextAnimationId += 1
        boardMoveAnimation = BoardMoveAnimation(
            id = nextAnimationId,
            from = from,
            to = to,
            piece = piece,
            isUndo = isUndo,
            boardWasFlipped = uiState.isFlipped
        )
    }

    private fun persistState() {
        savedStateHandle[KEY_UCI_MOVES] = ArrayList(engine.getUciHistory())
        val pending = engine.pendingPromotion()
        if (pending != null) {
            savedStateHandle[KEY_PENDING_FROM] = pending.from.notation
            savedStateHandle[KEY_PENDING_TO] = pending.to.notation
        } else {
            savedStateHandle.remove<String>(KEY_PENDING_FROM)
            savedStateHandle.remove<String>(KEY_PENDING_TO)
        }
        persistClockState()
        updateState(_uiState.value.isFlipped)
    }

    private fun persistClockState() {
        savedStateHandle[KEY_CLOCK_SNAPSHOT] = clockController.state().snapshot()
        savedStateHandle[KEY_CLOCK_UNDO] = ArrayList(clockController.undoHistory())
    }

    private fun updateState(isFlipped: Boolean) {
        _uiState.value = createState(isFlipped)
    }

    private fun createState(isFlipped: Boolean): ChessboardUiState {
        return ChessboardUiState(
            pieces = buildPiecesMap(),
            selectedSquare = engine.selectedSquare(),
            destinationSquares = engine.legalDestinations(),
            sideToMove = engine.sideToMove(),
            pendingPromotion = engine.pendingPromotion(),
            gameResult = terminalClockResult ?: engine.gameResult(),
            isInCheck = engine.isInCheck(),
            moveHistory = engine.moveHistory(),
            isFlipped = isFlipped,
            uciHistory = engine.getUciHistory(),
            timeControl = timeControl,
            clockState = clockController.state(),
            boardMoveAnimation = boardMoveAnimation,
            feedbackEvent = feedbackEvent,
            feedbackEventId = feedbackEventId,
            gameMode = gameMode,
            playerColor = playerColor,
            computerStrength = computerStrength,
            computerThinking = computerThinking,
            computerError = computerError
        )
    }

    private fun buildPiecesMap(): Map<ChessPosition, ChessPiece> {
        val map = mutableMapOf<ChessPosition, ChessPiece>()
        for (file in 'a'..'h') {
            for (rank in 1..8) {
                val pos = ChessPosition(file, rank)
                val piece = engine.pieceAt(pos)
                if (piece != null) {
                    map[pos] = piece
                }
            }
        }
        return map
    }

    override fun onCleared() {
        stopComputerThinking(closeOpponent = true)
        computerWorker.shutdownNow()
    }

    companion object {
        private const val KEY_IS_FLIPPED = "saved_is_flipped"
        internal const val KEY_UCI_MOVES = "saved_uci_moves"
        private const val KEY_PENDING_FROM = "saved_pending_from"
        private const val KEY_PENDING_TO = "saved_pending_to"
        private const val KEY_CONTROL_START = "saved_clock_starting_time"
        private const val KEY_CONTROL_INCREMENT = "saved_clock_increment"
        private const val KEY_CLOCK_SNAPSHOT = "saved_clock_snapshot"
        private const val KEY_CLOCK_UNDO = "saved_clock_undo"
        private const val KEY_CLOCK_RESULT = "saved_clock_result"
        internal const val KEY_GAME_MODE = "saved_game_mode"
        internal const val KEY_PLAYER_COLOR = "saved_player_color"
        internal const val KEY_COMPUTER_STRENGTH = "saved_computer_strength"
    }
}
