package com.magnuskotlin.chess.domain.model

import com.magnuskotlin.chess.chess.model.ChessPosition

/**
 * A pawn move to the last rank has been made but the promotion piece has not
 * been chosen yet. [from] and [to] identify the pending move.
 */
data class PendingPromotion(val from: ChessPosition, val to: ChessPosition)
