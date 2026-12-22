package com.magnuskotlin.chess.domain.time

import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.domain.model.TimeControl
import com.magnuskotlin.chess.domain.model.TimeControlInputError
import com.magnuskotlin.chess.testutil.FakeMonotonicTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessClockControllerTest {

    @Test
    fun presetsAndCustomValuesEnforceAgreedLimits() {
        assertEquals(listOf("1+0", "3+2", "10+0", "15+10"), TimeControl.PRESETS.map { it.label })
        assertEquals(TimeControl.TEN_PLUS_ZERO, TimeControl.DEFAULT)
        assertEquals(
            TimeControl(180 * TimeControl.MILLIS_PER_MINUTE, TimeControl.MAX_INCREMENT_MILLIS),
            TimeControl.validateCustom("180", "60").control
        )
        assertEquals(TimeControlInputError.REQUIRED, TimeControl.validateCustom("", "0").startingTimeError)
        assertEquals(TimeControlInputError.NOT_NUMERIC, TimeControl.validateCustom("1.5", "0").startingTimeError)
        assertEquals(TimeControlInputError.OUT_OF_RANGE, TimeControl.validateCustom("181", "0").startingTimeError)
        assertEquals(TimeControlInputError.OUT_OF_RANGE, TimeControl.validateCustom("1", "61").incrementError)
        assertEquals(TimeControlInputError.OUT_OF_RANGE, TimeControl.validateCustom("0", "-1").startingTimeError)
    }

    @Test
    fun whiteClockStartsAndPauseResumeDoesNotChargePausedTime() {
        val source = FakeMonotonicTimeSource()
        val controller = ChessClockController(TimeControl.ONE_PLUS_ZERO, source)

        assertEquals(60_000L, controller.state().whiteRemainingMillis)
        controller.startOrResume()
        source.advanceBy(5_000)
        assertEquals(55_000L, controller.state().whiteRemainingMillis)

        controller.pause()
        source.advanceBy(30_000)
        assertEquals(55_000L, controller.state().whiteRemainingMillis)
        controller.startOrResume()
        source.advanceBy(2_000)
        assertEquals(53_000L, controller.state().whiteRemainingMillis)
        assertEquals(PieceColor.WHITE, controller.state().activeSide)
    }

    @Test
    fun completedMoveAddsIncrementAndSwitchesClockButWrongMoverDoesNot() {
        val source = FakeMonotonicTimeSource()
        val controller = ChessClockController(TimeControl.THREE_PLUS_TWO, source)
        controller.startOrResume()
        source.advanceBy(4_000)

        assertFalse(controller.completeMove(PieceColor.BLACK, gameEnded = false))
        assertEquals(PieceColor.WHITE, controller.state().activeSide)
        assertEquals(176_000L, controller.state().whiteRemainingMillis)

        assertTrue(controller.completeMove(PieceColor.WHITE, gameEnded = false))
        assertEquals(178_000L, controller.state().whiteRemainingMillis)
        assertEquals(PieceColor.BLACK, controller.state().activeSide)
        assertTrue(controller.state().isRunning)
    }

    @Test
    fun completedTerminalMoveAwardsIncrementThenStopsBothClocks() {
        val source = FakeMonotonicTimeSource()
        val controller = ChessClockController(TimeControl.ONE_PLUS_ZERO.copy(incrementMillis = 2_000), source)
        controller.startOrResume()
        source.advanceBy(1_000)

        assertTrue(controller.completeMove(PieceColor.WHITE, gameEnded = true))
        assertEquals(61_000L, controller.state().whiteRemainingMillis)
        assertNull(controller.state().activeSide)
        assertFalse(controller.state().isRunning)
    }

    @Test
    fun timeoutFlagsActiveSideAndStopsTheClock() {
        val source = FakeMonotonicTimeSource()
        val controller = ChessClockController(TimeControl.ONE_PLUS_ZERO, source)
        controller.startOrResume()
        source.advanceBy(60_000)

        val state = controller.state()
        assertEquals(PieceColor.WHITE, state.flaggedSide)
        assertNull(state.activeSide)
        assertFalse(state.isRunning)
        assertEquals(0L, state.whiteRemainingMillis)
    }

    @Test
    fun undoRestoresPreMoveClockSnapshotAndRestartResetsSnapshots() {
        val source = FakeMonotonicTimeSource()
        val controller = ChessClockController(TimeControl.THREE_PLUS_TWO, source)
        controller.startOrResume()
        source.advanceBy(1_000)
        assertTrue(controller.completeMove(PieceColor.WHITE, gameEnded = false))
        source.advanceBy(2_000)

        assertTrue(controller.undoLastMove())
        assertEquals(PieceColor.WHITE, controller.state().activeSide)
        assertEquals(179_000L, controller.state().whiteRemainingMillis)
        assertEquals(180_000L, controller.state().blackRemainingMillis)
        source.advanceBy(1_000)
        assertEquals(178_000L, controller.state().whiteRemainingMillis)

        controller.reset()
        assertTrue(controller.undoHistory().isEmpty())
        assertEquals(180_000L, controller.state().whiteRemainingMillis)
        assertEquals(PieceColor.WHITE, controller.state().activeSide)
        assertFalse(controller.state().isRunning)
    }
}
