package com.magnuskotlin.chess.presentation.viewmodel

object GameFeedbackClassifier {
    fun forCompletedMove(
        gameEnded: Boolean,
        givesCheck: Boolean,
        isPromotion: Boolean,
        isCastle: Boolean,
        isCapture: Boolean
    ): GameFeedbackEvent = when {
        gameEnded -> GameFeedbackEvent.GAME_END
        givesCheck -> GameFeedbackEvent.CHECK
        isPromotion -> GameFeedbackEvent.PROMOTION
        isCastle -> GameFeedbackEvent.CASTLE
        isCapture -> GameFeedbackEvent.CAPTURE
        else -> GameFeedbackEvent.MOVE
    }
}
