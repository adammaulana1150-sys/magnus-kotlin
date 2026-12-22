package com.magnuskotlin.chess.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.domain.model.GameMode
import com.magnuskotlin.chess.domain.model.ComputerStrength
import com.magnuskotlin.chess.domain.model.PendingPromotion
import com.magnuskotlin.chess.domain.model.TimeControl
import com.magnuskotlin.chess.domain.computer.ComputerOpponent
import com.magnuskotlin.chess.domain.computer.UciMove
import com.magnuskotlin.chess.domain.computer.UciPosition
import com.magnuskotlin.chess.presentation.navigation.AppRoute
import com.magnuskotlin.chess.testutil.FakeMonotonicTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

class GameViewModelTest {

    @Test
    fun tappingSamePieceSelectsThenClearsIt() {
        val viewModel = newViewModel()
        val e2 = ChessPosition('e', 2)

        viewModel.onSquareTapped(e2)
        assertEquals(e2, viewModel.uiState.selectedSquare)
        assertEquals(GameFeedbackEvent.PIECE_SELECTED, viewModel.uiState.feedbackEvent)

        viewModel.onSquareTapped(e2)
        assertNull(viewModel.uiState.selectedSquare)
    }

    @Test
    fun tappingAnotherPieceSwitchesSelection() {
        val viewModel = newViewModel()
        val e2 = ChessPosition('e', 2)
        val a2 = ChessPosition('a', 2)

        viewModel.onSquareTapped(e2)
        viewModel.onSquareTapped(a2)

        assertEquals(a2, viewModel.uiState.selectedSquare)
    }

    @Test
    fun tappingAnIllegalEmptySquareClearsSelectionWithoutMovingPieces() {
        val viewModel = newViewModel()
        val e2 = ChessPosition('e', 2)
        val e5 = ChessPosition('e', 5) // Not a legal move for e2 pawn initially

        viewModel.onSquareTapped(e2)
        viewModel.onSquareTapped(e5)

        assertNull(viewModel.uiState.selectedSquare)
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), viewModel.uiState.pieces[e2])
        assertNull(viewModel.uiState.pieces[e5])
    }

    @Test
    fun tappingLegalDestinationExecutesMoveAndUpdatesState() {
        val viewModel = newViewModel()
        val e2 = ChessPosition('e', 2)
        val e4 = ChessPosition('e', 4)

        viewModel.onSquareTapped(e2)
        viewModel.onSquareTapped(e4)

        assertNull(viewModel.uiState.selectedSquare)
        assertNull(viewModel.uiState.pieces[e2])
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), viewModel.uiState.pieces[e4])
        assertEquals(PieceColor.BLACK, viewModel.uiState.sideToMove)
        assertEquals(1, viewModel.uiState.moveHistory.size)
        assertEquals(GameFeedbackEvent.MOVE, viewModel.uiState.feedbackEvent)
        assertEquals(e2, viewModel.uiState.boardMoveAnimation?.from)
        assertEquals(e4, viewModel.uiState.boardMoveAnimation?.to)
        assertFalse(viewModel.uiState.boardMoveAnimation?.isUndo ?: true)
    }

    @Test
    fun captureMoveProducesCaptureFeedback() {
        val viewModel = newViewModel()
        val moves = listOf(
            ChessPosition('e', 2) to ChessPosition('e', 4),
            ChessPosition('d', 7) to ChessPosition('d', 5)
        )
        moves.forEach { (from, to) ->
            viewModel.onSquareTapped(from)
            viewModel.onSquareTapped(to)
        }

        viewModel.onSquareTapped(ChessPosition('e', 4))
        viewModel.onSquareTapped(ChessPosition('d', 5))

        assertEquals(GameFeedbackEvent.CAPTURE, viewModel.uiState.feedbackEvent)
        assertEquals(ChessPosition('e', 4), viewModel.uiState.boardMoveAnimation?.from)
        assertEquals(ChessPosition('d', 5), viewModel.uiState.boardMoveAnimation?.to)
    }

    @Test
    fun undoAndRestartWorkFromViewModel() {
        val viewModel = newViewModel()
        viewModel.onSquareTapped(ChessPosition('e', 2))
        viewModel.onSquareTapped(ChessPosition('e', 4))

        viewModel.onUndo()
        assertTrue(viewModel.uiState.boardMoveAnimation?.isUndo == true)
        assertEquals(PieceColor.WHITE, viewModel.uiState.sideToMove)
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), viewModel.uiState.pieces[ChessPosition('e', 2)])
        assertNull(viewModel.uiState.pieces[ChessPosition('e', 4)])

        viewModel.onSquareTapped(ChessPosition('e', 2))
        viewModel.onSquareTapped(ChessPosition('e', 4))
        viewModel.onRestart()

        assertEquals(0, viewModel.uiState.moveHistory.size)
        assertEquals(PieceColor.WHITE, viewModel.uiState.sideToMove)
        assertEquals(GameResult.IN_PROGRESS, viewModel.uiState.gameResult)
    }

    @Test
    fun restoreAfterRecreatingViewModelPreservesHistoryAndFlip() {
        val handle = SavedStateHandle()
        val source = FakeMonotonicTimeSource()
        val vm1 = GameViewModel(handle, source)
        vm1.toggleBoardFlip()
        vm1.onSquareTapped(ChessPosition('e', 2))
        vm1.onSquareTapped(ChessPosition('e', 4))

        assertTrue(vm1.uiState.isFlipped)
        assertEquals(1, vm1.uiState.uciHistory.size)

        val vm2 = GameViewModel(handle, source)
        assertTrue(vm2.uiState.isFlipped)
        assertEquals(1, vm2.uiState.uciHistory.size)
        assertEquals("e2e4", vm2.uiState.uciHistory[0])
    }

    @Test
    fun restoreAfterRecreatingViewModelPreservesPendingPromotion() {
        val handle = SavedStateHandle()
        val vm1 = newViewModel(handle)
        val moves = listOf(
            ChessPosition('e', 2) to ChessPosition('e', 4),
            ChessPosition('d', 7) to ChessPosition('d', 5),
            ChessPosition('e', 4) to ChessPosition('e', 5),
            ChessPosition('f', 7) to ChessPosition('f', 6),
            ChessPosition('e', 5) to ChessPosition('f', 6),
            ChessPosition('e', 7) to ChessPosition('e', 5),
            ChessPosition('f', 6) to ChessPosition('f', 7),
            ChessPosition('e', 8) to ChessPosition('e', 7),
            ChessPosition('f', 7) to ChessPosition('g', 8)
        )
        for ((from, to) in moves) {
            vm1.onSquareTapped(from)
            vm1.onSquareTapped(to)
        }

        val expectedPending = PendingPromotion(
            from = ChessPosition('f', 7),
            to = ChessPosition('g', 8)
        )
        assertEquals(expectedPending, vm1.uiState.pendingPromotion)

        val vm2 = newViewModel(handle)

        assertEquals(expectedPending, vm2.uiState.pendingPromotion)
        assertEquals(
            ChessPiece(PieceType.PAWN, PieceColor.WHITE),
            vm2.uiState.pieces[expectedPending.from]
        )
        assertEquals(
            ChessPiece(PieceType.KNIGHT, PieceColor.BLACK),
            vm2.uiState.pieces[expectedPending.to]
        )

        vm2.onPromotePending(PieceType.QUEEN)

        assertNull(vm2.uiState.pendingPromotion)
        assertEquals(
            ChessPiece(PieceType.QUEEN, PieceColor.WHITE),
            vm2.uiState.pieces[expectedPending.to]
        )
    }

    @Test
    fun illegalMoveDoesNotSwitchClockOrAwardIncrement() {
        val source = FakeMonotonicTimeSource()
        val handle = SavedStateHandle(
            mapOf(
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_INCREMENT_MILLIS to 2_000L
            )
        )
        val viewModel = GameViewModel(handle, source)
        source.advanceBy(3_000)

        viewModel.onSquareTapped(ChessPosition('e', 2))
        viewModel.onSquareTapped(ChessPosition('e', 5))

        assertEquals(PieceColor.WHITE, viewModel.uiState.clockState.activeSide)
        assertEquals(GameFeedbackEvent.ILLEGAL_MOVE, viewModel.uiState.feedbackEvent)
        assertEquals(57_000L, viewModel.uiState.clockState.whiteRemainingMillis)
        assertEquals(60_000L, viewModel.uiState.clockState.blackRemainingMillis)
    }

    @Test
    fun promotionKeepsMoverClockRunningUntilPieceIsChosen() {
        val source = FakeMonotonicTimeSource()
        val handle = SavedStateHandle(
            mapOf(
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_INCREMENT_MILLIS to 2_000L
            )
        )
        val viewModel = GameViewModel(handle, source)
        val moves = listOf(
            ChessPosition('e', 2) to ChessPosition('e', 4),
            ChessPosition('d', 7) to ChessPosition('d', 5),
            ChessPosition('e', 4) to ChessPosition('e', 5),
            ChessPosition('f', 7) to ChessPosition('f', 6),
            ChessPosition('e', 5) to ChessPosition('f', 6),
            ChessPosition('e', 7) to ChessPosition('e', 5),
            ChessPosition('f', 6) to ChessPosition('f', 7),
            ChessPosition('e', 8) to ChessPosition('e', 7)
        )
        moves.forEach { (from, to) ->
            viewModel.onSquareTapped(from)
            viewModel.onSquareTapped(to)
        }
        viewModel.onSquareTapped(ChessPosition('f', 7))
        viewModel.onSquareTapped(ChessPosition('g', 8))

        assertEquals(PieceColor.WHITE, viewModel.uiState.clockState.activeSide)
        source.advanceBy(5_000)
        viewModel.refreshClock()
        assertEquals(63_000L, viewModel.uiState.clockState.whiteRemainingMillis)

        viewModel.onPromotePending(PieceType.QUEEN)

        assertEquals(PieceColor.BLACK, viewModel.uiState.clockState.activeSide)
        assertEquals(GameFeedbackEvent.PROMOTION, viewModel.uiState.feedbackEvent)
        assertEquals(65_000L, viewModel.uiState.clockState.whiteRemainingMillis)
    }

    @Test
    fun promotionCompletesWhenBoardIsFlipped() {
        val viewModel = newViewModel()
        viewModel.toggleBoardFlip()
        val moves = listOf(
            ChessPosition('e', 2) to ChessPosition('e', 4),
            ChessPosition('d', 7) to ChessPosition('d', 5),
            ChessPosition('e', 4) to ChessPosition('e', 5),
            ChessPosition('f', 7) to ChessPosition('f', 6),
            ChessPosition('e', 5) to ChessPosition('f', 6),
            ChessPosition('e', 7) to ChessPosition('e', 5),
            ChessPosition('f', 6) to ChessPosition('f', 7),
            ChessPosition('e', 8) to ChessPosition('e', 7)
        )
        moves.forEach { (from, to) ->
            viewModel.onSquareTapped(from)
            viewModel.onSquareTapped(to)
        }
        viewModel.onSquareTapped(ChessPosition('f', 7))
        viewModel.onSquareTapped(ChessPosition('g', 8))

        assertEquals(ChessPosition('f', 7), viewModel.uiState.pendingPromotion?.from)
        viewModel.onPromotePending(PieceType.QUEEN)

        assertEquals(
            ChessPiece(PieceType.QUEEN, PieceColor.WHITE),
            viewModel.uiState.pieces[ChessPosition('g', 8)]
        )
    }

    @Test
    fun savedClockRestoresControlAndRemainingTimeWithFreshMonotonicAnchor() {
        val source1 = FakeMonotonicTimeSource(10_000)
        val handle = SavedStateHandle(
            mapOf(
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_INCREMENT_MILLIS to 2_000L
            )
        )
        val first = GameViewModel(handle, source1)
        source1.advanceBy(3_000)
        first.onSquareTapped(ChessPosition('e', 2))
        first.onSquareTapped(ChessPosition('e', 4))

        val source2 = FakeMonotonicTimeSource(1_000_000)
        val restored = GameViewModel(handle, source2)
        assertEquals(59_000L, restored.uiState.clockState.whiteRemainingMillis)
        assertEquals(60_000L, restored.uiState.clockState.blackRemainingMillis)
        assertEquals(PieceColor.BLACK, restored.uiState.clockState.activeSide)
        source2.advanceBy(1_000)
        restored.refreshClock()
        assertEquals(59_000L, restored.uiState.clockState.blackRemainingMillis)
        assertEquals(60_000L, restored.uiState.timeControl.startingTimeMillis)
        assertEquals(2_000L, restored.uiState.timeControl.incrementMillis)
    }

    @Test
    fun timeoutCreatesWinnerResultAndStopsBothClocks() {
        val source = FakeMonotonicTimeSource()
        val handle = SavedStateHandle(
            mapOf(
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_INCREMENT_MILLIS to 0L
            )
        )
        val viewModel = GameViewModel(handle, source)
        source.advanceBy(60_000)

        viewModel.refreshClock()

        assertEquals(GameResult.BLACK_WON_ON_TIME, viewModel.uiState.gameResult)
        assertEquals(PieceColor.WHITE, viewModel.uiState.clockState.flaggedSide)
        assertNull(viewModel.uiState.clockState.activeSide)
        assertTrue(!viewModel.uiState.clockState.isRunning)
    }

    @Test
    fun confirmationPauseAndActivityPauseExcludeElapsedBackgroundTime() {
        val source = FakeMonotonicTimeSource()
        val viewModel = newViewModel(timeSource = source)
        source.advanceBy(2_000)
        viewModel.onConfirmationDialogChanged(true)
        assertEquals(598_000L, viewModel.uiState.clockState.whiteRemainingMillis)

        source.advanceBy(30_000)
        viewModel.onConfirmationDialogChanged(false)
        source.advanceBy(1_000)
        viewModel.onHostPaused()
        assertEquals(597_000L, viewModel.uiState.clockState.whiteRemainingMillis)

        source.advanceBy(20_000)
        viewModel.onHostResumed()
        source.advanceBy(1_000)
        viewModel.refreshClock()
        assertEquals(596_000L, viewModel.uiState.clockState.whiteRemainingMillis)
    }

    @Test
    fun undoRestoresClockSnapshotBeforeCompletedMove() {
        val source = FakeMonotonicTimeSource()
        val handle = SavedStateHandle(
            mapOf(
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_INCREMENT_MILLIS to 2_000L
            )
        )
        val viewModel = GameViewModel(handle, source)
        source.advanceBy(3_000)
        viewModel.onSquareTapped(ChessPosition('e', 2))
        viewModel.onSquareTapped(ChessPosition('e', 4))
        source.advanceBy(4_000)
        viewModel.onSquareTapped(ChessPosition('e', 7))
        viewModel.onSquareTapped(ChessPosition('e', 5))

        viewModel.onUndo()

        assertEquals(PieceColor.BLACK, viewModel.uiState.clockState.activeSide)
        assertEquals(59_000L, viewModel.uiState.clockState.whiteRemainingMillis)
        assertEquals(56_000L, viewModel.uiState.clockState.blackRemainingMillis)
        assertTrue(viewModel.uiState.clockState.isRunning)
    }

    @Test
    fun checkmateAwardsIncrementThenStopsClockAndRestartResetsSelectedControl() {
        val source = FakeMonotonicTimeSource()
        val handle = SavedStateHandle(
            mapOf(
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
                com.magnuskotlin.chess.presentation.navigation.AppRoute.ARG_INCREMENT_MILLIS to 2_000L
            )
        )
        val viewModel = GameViewModel(handle, source)
        val moves = listOf(
            ChessPosition('f', 2) to ChessPosition('f', 3),
            ChessPosition('e', 7) to ChessPosition('e', 5),
            ChessPosition('g', 2) to ChessPosition('g', 4),
            ChessPosition('d', 8) to ChessPosition('h', 4)
        )
        moves.forEach { (from, to) ->
            viewModel.onSquareTapped(from)
            viewModel.onSquareTapped(to)
        }

        assertEquals(GameResult.BLACK_WON_BY_CHECKMATE, viewModel.uiState.gameResult)
        assertEquals(GameFeedbackEvent.GAME_END, viewModel.uiState.feedbackEvent)
        assertEquals(64_000L, viewModel.uiState.clockState.blackRemainingMillis)
        assertFalse(viewModel.uiState.clockState.isRunning)
        assertNull(viewModel.uiState.clockState.activeSide)

        viewModel.onRestart()
        assertEquals(60_000L, viewModel.uiState.clockState.whiteRemainingMillis)
        assertEquals(60_000L, viewModel.uiState.clockState.blackRemainingMillis)
        assertEquals(PieceColor.WHITE, viewModel.uiState.clockState.activeSide)
        assertTrue(viewModel.uiState.clockState.isRunning)
    }

    @Test
    fun computerMovesAutomaticallyAsWhiteAndCompletesClockTurn() {
        val opponent = FakeComputerOpponent("e2e4")
        val handle = computerGameHandle(playerColor = PieceColor.BLACK)
        val viewModel = computerViewModel(handle, opponent)

        assertEquals(listOf("e2e4"), viewModel.uiState.uciHistory)
        assertEquals(PieceColor.BLACK, viewModel.uiState.sideToMove)
        assertEquals(PieceColor.BLACK, viewModel.uiState.clockState.activeSide)
        assertEquals(1, opponent.searches.size)
        assertFalse(viewModel.uiState.computerThinking)
    }

    @Test
    fun computerMovesAutomaticallyAsBlackAfterHumanMove() {
        val opponent = FakeComputerOpponent("e7e5")
        val viewModel = computerViewModel(
            computerGameHandle(playerColor = PieceColor.WHITE),
            opponent
        )
        assertTrue(opponent.searches.isEmpty())

        viewModel.onSquareTapped(ChessPosition('e', 2))
        viewModel.onSquareTapped(ChessPosition('e', 4))

        assertEquals(listOf("e2e4", "e7e5"), viewModel.uiState.uciHistory)
        assertEquals(PieceColor.WHITE, viewModel.uiState.sideToMove)
        assertEquals(PieceColor.WHITE, viewModel.uiState.clockState.activeSide)
        assertEquals(1, opponent.searches.size)
    }

    @Test
    fun computerPromotionIsAppliedThroughChessRules() {
        val opening = arrayListOf(
            "e2e4", "d7d5", "e4e5", "f7f6", "e5f6", "e7e5", "f6f7", "e8e7"
        )
        val opponent = FakeComputerOpponent("f7g8q")
        val viewModel = computerViewModel(
            computerGameHandle(PieceColor.BLACK, opening),
            opponent
        )

        assertEquals("f7g8q", viewModel.uiState.uciHistory.last())
        assertEquals(
            ChessPiece(PieceType.QUEEN, PieceColor.WHITE),
            viewModel.uiState.pieces[ChessPosition('g', 8)]
        )
        assertEquals(GameFeedbackEvent.PROMOTION, viewModel.uiState.feedbackEvent)
    }

    @Test
    fun undoRemovesComputerReplyAndPlayersMoveTogether() {
        val opponent = FakeComputerOpponent("e7e5")
        val viewModel = computerViewModel(
            computerGameHandle(PieceColor.WHITE),
            opponent
        )
        viewModel.onSquareTapped(ChessPosition('e', 2))
        viewModel.onSquareTapped(ChessPosition('e', 4))

        viewModel.onUndo()

        assertTrue(viewModel.uiState.uciHistory.isEmpty())
        assertEquals(PieceColor.WHITE, viewModel.uiState.sideToMove)
        assertEquals(PieceColor.WHITE, viewModel.uiState.clockState.activeSide)
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), viewModel.uiState.pieces[ChessPosition('e', 2)])
    }

    @Test
    fun pausedComputerTurnIsCancelledBeforeApplyingItsMove() {
        val executor = QueuedExecutorService()
        val opponent = FakeComputerOpponent("e2e4")
        val viewModel = computerViewModel(
            computerGameHandle(PieceColor.BLACK),
            opponent,
            executor
        )

        viewModel.onHostPaused()
        executor.runPending()

        assertTrue(viewModel.uiState.uciHistory.isEmpty())
        assertTrue(opponent.searches.isEmpty())
        assertFalse(viewModel.uiState.computerThinking)
    }

    @Test
    fun computerDoesNotThinkAfterRestoredCheckmate() {
        val opponent = FakeComputerOpponent("a2a3")
        val moves = arrayListOf("f2f3", "e7e5", "g2g4", "d8h4")
        val viewModel = computerViewModel(
            computerGameHandle(PieceColor.BLACK, moves),
            opponent
        )

        assertEquals(GameResult.BLACK_WON_BY_CHECKMATE, viewModel.uiState.gameResult)
        assertTrue(opponent.searches.isEmpty())
        assertFalse(viewModel.uiState.clockState.isRunning)
    }

    @Test
    fun savedStateRestoresComputerGameSettings() {
        val handle = computerGameHandle(PieceColor.BLACK)
        computerViewModel(handle, FakeComputerOpponent("e2e4"))

        assertEquals(GameMode.PLAYER_VS_COMPUTER.name, handle.get<String>(GameViewModel.KEY_GAME_MODE))
        assertEquals(PieceColor.BLACK.name, handle.get<String>(GameViewModel.KEY_PLAYER_COLOR))
        assertEquals(ComputerStrength.HARD.name, handle.get<String>(GameViewModel.KEY_COMPUTER_STRENGTH))

        val restored = computerViewModel(handle, FakeComputerOpponent("e7e5"))
        assertEquals(GameMode.PLAYER_VS_COMPUTER, restored.uiState.gameMode)
        assertEquals(PieceColor.BLACK, restored.uiState.playerColor)
        assertEquals(ComputerStrength.HARD, restored.uiState.computerStrength)
    }

    private fun newViewModel(
        handle: SavedStateHandle = SavedStateHandle(),
        timeSource: FakeMonotonicTimeSource = FakeMonotonicTimeSource()
    ): GameViewModel = GameViewModel(handle, timeSource)

    private fun computerGameHandle(
        playerColor: PieceColor,
        moves: ArrayList<String> = arrayListOf()
    ) = SavedStateHandle(
        mapOf(
            AppRoute.ARG_STARTING_TIME_MILLIS to 60_000L,
            AppRoute.ARG_INCREMENT_MILLIS to 2_000L,
            AppRoute.ARG_GAME_MODE to GameMode.PLAYER_VS_COMPUTER.name,
            AppRoute.ARG_PLAYER_COLOR to playerColor.name,
            AppRoute.ARG_COMPUTER_STRENGTH to ComputerStrength.HARD.name,
            GameViewModel.KEY_UCI_MOVES to moves
        )
    )

    private fun computerViewModel(
        handle: SavedStateHandle,
        opponent: FakeComputerOpponent,
        executor: AbstractExecutorService = DirectExecutorService()
    ) = GameViewModel(
        handle,
        FakeMonotonicTimeSource(),
        { opponent },
        executor,
        Executor { it.run() }
    )

    private class FakeComputerOpponent(vararg moves: String) : ComputerOpponent {
        private val responses = ArrayDeque(moves.toList())
        val searches = mutableListOf<UciPosition>()
        var closed = false

        override fun bestMove(position: UciPosition, strength: ComputerStrength): UciMove {
            searches += position
            return UciMove.parse(responses.removeFirst())
        }

        override fun stopSearch() = Unit

        override fun close() {
            closed = true
        }
    }

    private open class DirectExecutorService : AbstractExecutorService() {
        private var stopped = false
        override fun execute(command: Runnable) {
            check(!stopped)
            command.run()
        }
        override fun shutdown() {
            stopped = true
        }
        override fun shutdownNow(): MutableList<Runnable> {
            stopped = true
            return mutableListOf()
        }
        override fun isShutdown(): Boolean = stopped
        override fun isTerminated(): Boolean = stopped
        override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = stopped
    }

    private class QueuedExecutorService : DirectExecutorService() {
        private val commands = ArrayDeque<Runnable>()
        override fun execute(command: Runnable) {
            commands.addLast(command)
        }
        fun runPending() {
            while (commands.isNotEmpty()) commands.removeFirst().run()
        }
    }
}
