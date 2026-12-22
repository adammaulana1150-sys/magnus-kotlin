package com.magnuskotlin.chess

import android.content.pm.ActivityInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.magnuskotlin.chess.data.computer.StockfishEngineProcess
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class GameScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bundledStockfishMakesItsFirstLegalMoveWhenPlayerChoosesBlack() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue(StockfishEngineProcess.isAvailable(context))

        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithTag("mode-vs-computer").performClick()
        composeRule.onNodeWithTag("computer-color-black").performClick()
        composeRule.onNodeWithTag("start-timed-game").performClick()

        composeRule.waitUntil(30_000) {
            composeRule.onAllNodesWithText("Black to move").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("computer-error").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("computer-error").assertCountEquals(0)
        composeRule.onNodeWithText("Black to move").assertIsDisplayed()
    }

    @Test
    fun gameBoardRendersPiecesAndSelectionSurvivesRotation() {
        startTimedGame()
        composeRule.onAllNodesWithTag("chess-square", useUnmergedTree = true)
            .assertCountEquals(64)
        composeRule.onAllNodesWithTag("chess-piece", useUnmergedTree = true)
            .assertCountEquals(32)

        val e2 = composeRule.onNodeWithContentDescription("e2, white pawn")
        e2.performClick().assertIsSelected()

        try {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            composeRule.waitForIdle()
            composeRule.onNodeWithContentDescription("e2, white pawn").assertIsSelected()
        } finally {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    @Test
    fun legalMoveUpdatesBoardAndTurnStatus() {
        startTimedGame()

        val e2 = composeRule.onNodeWithContentDescription("e2, white pawn")
        val e4 = composeRule.onNodeWithContentDescription("e4, empty square")

        e2.performClick()
        e4.performClick()

        composeRule.onNodeWithContentDescription("e4, white pawn").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("e2, empty square").assertIsDisplayed()
        composeRule.onNodeWithTag("status-text").assertIsDisplayed()
    }

    @Test
    fun illegalTapsDoNotSelectOrMove() {
        startTimedGame()

        val e7 = composeRule.onNodeWithContentDescription("e7, black pawn")
        e7.performClick().assertIsNotSelected()

        val e2 = composeRule.onNodeWithContentDescription("e2, white pawn")
        e2.performClick().assertIsSelected()

        val e5 = composeRule.onNodeWithContentDescription("e5, empty square")
        e5.performClick()

        e2.assertIsNotSelected()
        composeRule.onNodeWithContentDescription("e2, white pawn").assertIsDisplayed()
    }

    @Test
    fun restartConfirmationDialogTest() {
        startTimedGame()

        composeRule.onNodeWithContentDescription("e2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("e4, empty square").performClick()

        // Click restart with game in progress
        composeRule.onNodeWithTag("restart-button").performClick()
        composeRule.onNodeWithTag("confirm-restart-yes", useUnmergedTree = true).performClick()

        // Verify game restarted (e2 pawn back in place)
        composeRule.onNodeWithContentDescription("e2, white pawn").assertIsDisplayed()
    }

    @Test
    fun onScreenBackConfirmationTest() {
        startTimedGame()

        composeRule.onNodeWithContentDescription("e2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("e4, empty square").performClick()

        // Click on-screen Back button with game in progress
        composeRule.onNodeWithTag("back-button").performClick()
        composeRule.onNodeWithTag("confirm-exit-yes", useUnmergedTree = true).performClick()

        // Verify returned to Home screen
        composeRule.onNodeWithText("Play").assertIsDisplayed()
    }

    @Test
    fun systemBackConfirmationTest() {
        startTimedGame()

        composeRule.onNodeWithContentDescription("e2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("e4, empty square").performClick()

        // Trigger system back via shell keyevent 4
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input keyevent 4")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("confirm-exit-yes", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Play").assertIsDisplayed()
    }

    @Test
    fun gameResultDialogUndoActionTest() {
        startTimedGame()

        // Achieve Fool's Mate
        composeRule.onNodeWithContentDescription("f2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("f3, empty square").performClick()

        composeRule.onNodeWithContentDescription("e7, black pawn").performClick()
        composeRule.onNodeWithContentDescription("e5, empty square").performClick()

        composeRule.onNodeWithContentDescription("g2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("g4, empty square").performClick()

        composeRule.onNodeWithContentDescription("d8, black queen").performClick()
        composeRule.onNodeWithContentDescription("h4, empty square").performClick()

        // Result dialog is displayed
        composeRule.onNodeWithTag("game-result-message").assertIsDisplayed()

        // Test Undo action from result dialog
        composeRule.onNodeWithTag("result-dialog-undo", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("status-text").assertIsDisplayed()
    }

    @Test
    fun gameResultDialogCloseActionTest() {
        startTimedGame()

        // Achieve Fool's Mate
        composeRule.onNodeWithContentDescription("f2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("f3, empty square").performClick()

        composeRule.onNodeWithContentDescription("e7, black pawn").performClick()
        composeRule.onNodeWithContentDescription("e5, empty square").performClick()

        composeRule.onNodeWithContentDescription("g2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("g4, empty square").performClick()

        composeRule.onNodeWithContentDescription("d8, black queen").performClick()
        composeRule.onNodeWithContentDescription("h4, empty square").performClick()

        // Result dialog is displayed
        composeRule.onNodeWithTag("game-result-message").assertIsDisplayed()

        // Test Close action
        composeRule.onNodeWithTag("result-dialog-close", useUnmergedTree = true).performClick()
    }

    @Test
    fun gameResultDialogNewGameStartsFromInitialPosition() {
        startTimedGame()

        composeRule.onNodeWithContentDescription("f2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("f3, empty square").performClick()
        composeRule.onNodeWithContentDescription("e7, black pawn").performClick()
        composeRule.onNodeWithContentDescription("e5, empty square").performClick()
        composeRule.onNodeWithContentDescription("g2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("g4, empty square").performClick()
        composeRule.onNodeWithContentDescription("d8, black queen").performClick()
        composeRule.onNodeWithContentDescription("h4, empty square").performClick()

        composeRule.onNodeWithTag("game-result-message").assertIsDisplayed()
        composeRule.onNodeWithTag("result-dialog-new-game", useUnmergedTree = true).performClick()

        composeRule.onAllNodesWithTag("game-result-message", useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onAllNodesWithTag("chess-square", useUnmergedTree = true)
            .assertCountEquals(64)
        composeRule.onAllNodesWithTag("chess-piece", useUnmergedTree = true)
            .assertCountEquals(32)
        composeRule.onNodeWithContentDescription("e2, white pawn").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("e7, black pawn").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("e1, white king").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("e8, black king").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("e4, empty square").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("h4, empty square").assertIsDisplayed()
        composeRule.onNodeWithText("White to move").assertIsDisplayed()
        composeRule.onAllNodesWithTag("move-history-panel", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun moveHistoryPanelIsAbsentInPortraitAndLandscape() {
        startTimedGame()

        composeRule.onNodeWithContentDescription("e2, white pawn").performClick()
        composeRule.onNodeWithContentDescription("e4, empty square").performClick()
        composeRule.onNodeWithContentDescription("e7, black pawn").performClick()
        composeRule.onNodeWithContentDescription("e5, empty square").performClick()
        composeRule.onNodeWithContentDescription("g1, white knight").performClick()
        composeRule.onNodeWithContentDescription("f3, empty square").performClick()

        composeRule.onAllNodesWithTag("move-history-panel", useUnmergedTree = true)
            .assertCountEquals(0)

        composeRule.onNodeWithTag("restart-button").performClick()
        composeRule.onNodeWithTag("confirm-restart-yes", useUnmergedTree = true).performClick()
        composeRule.onAllNodesWithTag("move-history-panel", useUnmergedTree = true)
            .assertCountEquals(0)
        composeRule.onNodeWithContentDescription("e2, white pawn").assertIsDisplayed()

        try {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            composeRule.waitForIdle()
            composeRule.onAllNodesWithTag("move-history-panel", useUnmergedTree = true)
                .assertCountEquals(0)
        } finally {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            composeRule.waitForIdle()
        }
    }

    @Test
    fun promotionWhileFlippedTest() {
        startTimedGame()

        // Flip board first
        composeRule.onNodeWithTag("flip-board-button").performClick()

        // 1. e4 d5 2. e5 f6 3. exf6 e5 4. f7+ Ke7 5. fxg8=Q
        val moves = listOf(
            "e2, white pawn" to "e4, empty square",
            "d7, black pawn" to "d5, empty square",
            "e4, white pawn" to "e5, empty square",
            "f7, black pawn" to "f6, empty square",
            "e5, white pawn" to "f6, black pawn",
            "e7, black pawn" to "e5, empty square",
            "f6, white pawn" to "f7, empty square",
            "e8, black king" to "e7, empty square"
        )
        for ((from, to) in moves) {
            composeRule.onNodeWithContentDescription(from).performClick()
            composeRule.onNodeWithContentDescription(to).performClick()
        }

        // Tap f7 pawn to capture g8 knight and promote while flipped
        composeRule.onNodeWithContentDescription("f7, white pawn").performClick()
        composeRule.onNodeWithContentDescription("g8, black knight").performClick()

        // Promotion dialog appears
        composeRule.onNodeWithTag("promotion-dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("clock-white-active").assertIsDisplayed()
        composeRule.onNodeWithTag("promotion-queen").performClick()
        composeRule.onNodeWithTag("clock-black-active").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("g8, white queen").assertIsDisplayed()
    }

    @Test
    fun promotionDialogSurvivesRotationAndFinishes() {
        startTimedGame()

        val moves = listOf(
            "e2, white pawn" to "e4, empty square",
            "d7, black pawn" to "d5, empty square",
            "e4, white pawn" to "e5, empty square",
            "f7, black pawn" to "f6, empty square",
            "e5, white pawn" to "f6, black pawn",
            "e7, black pawn" to "e5, empty square",
            "f6, white pawn" to "f7, empty square",
            "e8, black king" to "e7, empty square"
        )
        for ((from, to) in moves) {
            composeRule.onNodeWithContentDescription(from).performClick()
            composeRule.onNodeWithContentDescription(to).performClick()
        }

        composeRule.onNodeWithContentDescription("f7, white pawn").performClick()
        composeRule.onNodeWithContentDescription("g8, black knight").performClick()

        composeRule.onNodeWithTag("promotion-dialog").assertIsDisplayed()

        try {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("promotion-dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("promotion-queen").performClick()
        } finally {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithContentDescription("g8, white queen").assertIsDisplayed()
    }

    @Test
    fun timeControlSelectorOffersPresetsAndShowsActiveClock() {
        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithTag("time-control-1-0").assertIsDisplayed()
        composeRule.onNodeWithTag("time-control-3-2").assertIsDisplayed()
        composeRule.onNodeWithTag("time-control-10-0").assertIsSelected()
        composeRule.onNodeWithTag("time-control-15-10").assertIsDisplayed()

        composeRule.onNodeWithTag("start-timed-game").performClick()

        composeRule.onNodeWithTag("clock-white-time").assertTextEquals("10:00")
        composeRule.onNodeWithTag("clock-white-active").assertIsDisplayed()
        composeRule.onNodeWithTag("clock-black-time").assertTextEquals("10:00")
    }

    @Test
    fun customTimeControlShowsRangeErrorsAndAcceptsValidValues() {
        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithTag("custom-time-control").performClick()
        composeRule.onNodeWithTag("custom-starting-time").performTextInput("181")
        composeRule.onNodeWithTag("custom-increment").performTextInput("61")
        composeRule.onNodeWithTag("start-timed-game").performClick()
        composeRule.onAllNodesWithText(
            "Starting time must be 1–180 minutes; increment must be 0–60 seconds."
        ).assertCountEquals(2)

        composeRule.onNodeWithTag("custom-starting-time").performTextClearance()
        composeRule.onNodeWithTag("custom-starting-time").performTextInput("2")
        composeRule.onNodeWithTag("custom-increment").performTextClearance()
        composeRule.onNodeWithTag("custom-increment").performTextInput("0")
        composeRule.onNodeWithTag("start-timed-game").performClick()
        composeRule.onNodeWithTag("clock-white-time").assertTextEquals("2:00")
    }

    private fun startTimedGame() {
        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithTag("start-timed-game").performClick()
    }
}
