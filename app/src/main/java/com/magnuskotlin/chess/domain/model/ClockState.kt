package com.magnuskotlin.chess.domain.model

import com.magnuskotlin.chess.chess.model.PieceColor
import java.io.Serializable

data class ClockSnapshot(
    val whiteRemainingMillis: Long,
    val blackRemainingMillis: Long,
    val activeSide: PieceColor?,
    val hasStarted: Boolean,
    val isRunning: Boolean,
    val flaggedSide: PieceColor?
) : Serializable

data class ClockState(
    val whiteRemainingMillis: Long,
    val blackRemainingMillis: Long,
    val activeSide: PieceColor?,
    val hasStarted: Boolean,
    val isRunning: Boolean,
    val flaggedSide: PieceColor?
) {
    fun snapshot(): ClockSnapshot = ClockSnapshot(
        whiteRemainingMillis = whiteRemainingMillis,
        blackRemainingMillis = blackRemainingMillis,
        activeSide = activeSide,
        hasStarted = hasStarted,
        isRunning = isRunning,
        flaggedSide = flaggedSide
    )
}
