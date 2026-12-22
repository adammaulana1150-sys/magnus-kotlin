package com.magnuskotlin.chess.domain.time

import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.domain.model.ClockSnapshot
import com.magnuskotlin.chess.domain.model.ClockState
import com.magnuskotlin.chess.domain.model.TimeControl
import java.util.ArrayDeque

class ChessClockController(
    private val timeControl: TimeControl,
    private val timeSource: MonotonicTimeSource,
    restoredState: ClockSnapshot? = null,
    restoredUndoSnapshots: List<ClockSnapshot> = emptyList()
) {
    private var whiteRemainingMillis = restoredState?.whiteRemainingMillis
        ?: timeControl.startingTimeMillis
    private var blackRemainingMillis = restoredState?.blackRemainingMillis
        ?: timeControl.startingTimeMillis
    private var activeSide: PieceColor? = restoredState?.activeSide ?: PieceColor.WHITE
    private var hasStarted = restoredState?.hasStarted ?: false
    private var isRunning = restoredState?.isRunning ?: false
    private var flaggedSide = restoredState?.flaggedSide
    private var activeSinceMillis: Long? =
        if (isRunning) timeSource.nowMillis() else null
    private val undoSnapshots = ArrayDeque<ClockSnapshot>().apply {
        restoredUndoSnapshots.forEach(::addLast)
    }

    fun nowMillis(): Long = timeSource.nowMillis()

    fun state(): ClockState = stateAt(timeSource.nowMillis())

    fun stateAt(nowMillis: Long): ClockState {
        val side = activeSide
        val startedAt = activeSinceMillis
        if (!isRunning || side == null || startedAt == null || flaggedSide != null) {
            return currentState()
        }

        val elapsed = (nowMillis - startedAt).coerceAtLeast(0)
        val remaining = remainingFor(side) - elapsed
        if (remaining <= 0) {
            setRemaining(side, 0)
            isRunning = false
            activeSinceMillis = null
            flaggedSide = side
            activeSide = null
            return currentState()
        }
        return currentState(side, remaining)
    }

    fun startOrResume(nowMillis: Long = timeSource.nowMillis()): ClockState {
        if (flaggedSide != null || isRunning) return stateAt(nowMillis)
        if (!hasStarted) {
            hasStarted = true
            activeSide = PieceColor.WHITE
        } else if (activeSide == null) {
            return currentState()
        }
        isRunning = true
        activeSinceMillis = nowMillis
        return stateAt(nowMillis)
    }

    fun pause(nowMillis: Long = timeSource.nowMillis()): ClockState {
        val state = stateAt(nowMillis)
        if (!isRunning || state.flaggedSide != null) return state
        storeDisplayedRemaining(state)
        isRunning = false
        activeSinceMillis = null
        return currentState()
    }

    fun completeMove(
        mover: PieceColor,
        gameEnded: Boolean,
        moveTimeMillis: Long = timeSource.nowMillis()
    ): Boolean {
        val beforeMove = stateAt(moveTimeMillis)
        if (!beforeMove.isRunning ||
            beforeMove.flaggedSide != null ||
            beforeMove.activeSide != mover
        ) {
            return false
        }

        undoSnapshots.addLast(beforeMove.snapshot())
        storeDisplayedRemaining(beforeMove)
        setRemaining(mover, remainingFor(mover) + timeControl.incrementMillis)
        activeSinceMillis = null
        if (gameEnded) {
            isRunning = false
            activeSide = null
        } else {
            activeSide = opposite(mover)
            isRunning = true
            activeSinceMillis = moveTimeMillis
        }
        return true
    }

    fun undoLastMove(nowMillis: Long = timeSource.nowMillis()): Boolean {
        if (undoSnapshots.isEmpty()) return false
        val snapshot = undoSnapshots.removeLast()
        whiteRemainingMillis = snapshot.whiteRemainingMillis
        blackRemainingMillis = snapshot.blackRemainingMillis
        activeSide = snapshot.activeSide
        hasStarted = snapshot.hasStarted
        flaggedSide = snapshot.flaggedSide
        isRunning = snapshot.isRunning && flaggedSide == null
        activeSinceMillis = if (isRunning) nowMillis else null
        return true
    }

    fun reset(): ClockState {
        whiteRemainingMillis = timeControl.startingTimeMillis
        blackRemainingMillis = timeControl.startingTimeMillis
        activeSide = PieceColor.WHITE
        hasStarted = false
        isRunning = false
        flaggedSide = null
        activeSinceMillis = null
        undoSnapshots.clear()
        return currentState()
    }

    fun stop(): ClockState {
        val state = state()
        if (state.flaggedSide != null) return state
        storeDisplayedRemaining(state)
        isRunning = false
        activeSide = null
        activeSinceMillis = null
        return currentState()
    }

    fun undoHistory(): List<ClockSnapshot> = undoSnapshots.toList()

    private fun currentState(
        displayedSide: PieceColor? = null,
        displayedRemaining: Long? = null
    ): ClockState {
        val white = if (displayedSide == PieceColor.WHITE && displayedRemaining != null) {
            displayedRemaining
        } else {
            whiteRemainingMillis
        }
        val black = if (displayedSide == PieceColor.BLACK && displayedRemaining != null) {
            displayedRemaining
        } else {
            blackRemainingMillis
        }
        return ClockState(
            whiteRemainingMillis = white,
            blackRemainingMillis = black,
            activeSide = activeSide,
            hasStarted = hasStarted,
            isRunning = isRunning,
            flaggedSide = flaggedSide
        )
    }

    private fun storeDisplayedRemaining(state: ClockState) {
        whiteRemainingMillis = state.whiteRemainingMillis
        blackRemainingMillis = state.blackRemainingMillis
    }

    private fun remainingFor(side: PieceColor): Long =
        if (side == PieceColor.WHITE) whiteRemainingMillis else blackRemainingMillis

    private fun setRemaining(side: PieceColor, remainingMillis: Long) {
        if (side == PieceColor.WHITE) {
            whiteRemainingMillis = remainingMillis
        } else {
            blackRemainingMillis = remainingMillis
        }
    }

    private fun opposite(side: PieceColor): PieceColor =
        if (side == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
}
