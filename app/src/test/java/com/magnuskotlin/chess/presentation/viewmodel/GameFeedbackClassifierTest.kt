package com.magnuskotlin.chess.presentation.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class GameFeedbackClassifierTest {
    @Test
    fun classifiesMoveCaptureCheckCastlePromotionAndGameEnd() {
        assertEquals(
            GameFeedbackEvent.MOVE,
            GameFeedbackClassifier.forCompletedMove(false, false, false, false, false)
        )
        assertEquals(
            GameFeedbackEvent.CAPTURE,
            GameFeedbackClassifier.forCompletedMove(false, false, false, false, true)
        )
        assertEquals(
            GameFeedbackEvent.CHECK,
            GameFeedbackClassifier.forCompletedMove(false, true, false, false, false)
        )
        assertEquals(
            GameFeedbackEvent.CASTLE,
            GameFeedbackClassifier.forCompletedMove(false, false, false, true, false)
        )
        assertEquals(
            GameFeedbackEvent.PROMOTION,
            GameFeedbackClassifier.forCompletedMove(false, false, true, false, false)
        )
        assertEquals(
            GameFeedbackEvent.GAME_END,
            GameFeedbackClassifier.forCompletedMove(true, true, false, false, false)
        )
    }
}
