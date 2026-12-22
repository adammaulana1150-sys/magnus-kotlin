package com.magnuskotlin.chess.domain.model

/**
 * The result of a game. [IN_PROGRESS] while the game is still being played;
 * the remaining values describe a terminal position.
 */
enum class GameResult {
    IN_PROGRESS,
    WHITE_WON_BY_CHECKMATE,
    BLACK_WON_BY_CHECKMATE,
    STALEMATE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_THREEFOLD_REPETITION,
    DRAW_FIFTY_MOVE_RULE,
    WHITE_WON_ON_TIME,
    BLACK_WON_ON_TIME,
    DRAW_ON_TIME
}
