package com.magnuskotlin.chess

import android.content.pm.ActivityInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.magnuskotlin.chess.data.computer.StockfishEngineProcess
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun developerAttributionIsVisibleOnHomeSettingsAndGame() {
        val attribution = "Developed by Adam Maulana Hakim"
        composeRule.onNodeWithText(attribution).assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText(attribution).assertIsDisplayed()
        composeRule.onNodeWithText("Back to home").performClick()

        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithText(attribution).assertIsDisplayed()
        composeRule.onNodeWithTag("start-timed-game").performClick()
        composeRule.onNodeWithText(attribution).assertIsDisplayed()

        try {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            composeRule.waitForIdle()
            composeRule.onNodeWithText(attribution).assertIsDisplayed()
        } finally {
            composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            composeRule.waitForIdle()
        }
    }

    @Test
    fun computerModeShowsConfigurationAndTracksEngineAvailability() {
        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithTag("mode-vs-computer").performClick()

        composeRule.onNodeWithTag("computer-color-white").performClick().assertIsSelected()
        composeRule.onNodeWithTag("computer-color-black").assertIsDisplayed()
        composeRule.onNodeWithTag("computer-color-random").assertIsDisplayed()
        composeRule.onNodeWithTag("computer-strength-easy").assertIsDisplayed()
        composeRule.onNodeWithTag("computer-strength-medium").assertIsDisplayed()
        composeRule.onNodeWithTag("computer-strength-hard").performClick().assertIsSelected()
        val available = StockfishEngineProcess.isAvailable(
            InstrumentationRegistry.getInstrumentation().targetContext
        )
        if (available) {
            composeRule.onAllNodesWithTag("stockfish-unavailable").assertCountEquals(0)
            composeRule.onNodeWithTag("start-timed-game").assertIsEnabled()
        } else {
            composeRule.onNodeWithTag("stockfish-unavailable").assertIsDisplayed()
            composeRule.onNodeWithTag("start-timed-game").assertIsNotEnabled()
        }

        composeRule.onNodeWithTag("mode-pass-and-play").performClick()
        composeRule.onNodeWithTag("start-timed-game").assertIsEnabled()
    }

    @Test
    fun homeScreenShowsAndNavigatesFromPrimaryActions() {
        composeRule.onNodeWithText("Magnus Kotlin").assertIsDisplayed()
        composeRule.onNodeWithText("Play").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Developed by Adam Maulana Hakim").assertIsDisplayed()

        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithText("Choose time control").assertIsDisplayed()
        composeRule.onNodeWithTag("start-timed-game").performClick()
        composeRule.onNodeWithText("Local game").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("e2, white pawn").assertIsDisplayed()
        composeRule.onNodeWithText("Back to home").performClick()

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Magnus Kotlin").assertIsDisplayed()
        composeRule.onNodeWithText("Play").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    @Test
    fun settingsPersistThemeAndFeedbackTogglesAcrossNavigation() {
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Board appearance").assertIsDisplayed()
        composeRule.onNodeWithTag("board-theme-slate_blue").performClick()

        val preferences = InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("magnus_kotlin_settings", 0)
        val soundsEnabled = !preferences.getBoolean("sounds_enabled", true)
        val hapticsEnabled = !preferences.getBoolean("haptics_enabled", true)
        val animationsEnabled = !preferences.getBoolean("animations_enabled", true)

        composeRule.onNodeWithTag("setting-sounds").performClick()
        composeRule.onNodeWithTag("setting-haptics").performClick()
        composeRule.onNodeWithTag("setting-animations").performClick()
        composeRule.onNodeWithText("Back to home").performClick()
        composeRule.onNodeWithText("Settings").performClick()

        composeRule.onNodeWithTag("board-theme-slate_blue").assertIsSelected()
        assertSwitch("setting-sounds", soundsEnabled)
        assertSwitch("setting-haptics", hapticsEnabled)
        assertSwitch("setting-animations", animationsEnabled)
        composeRule.onNodeWithText("Back to home").performClick()
        composeRule.onNodeWithText("Play").performClick()
        composeRule.onNodeWithTag("start-timed-game").performClick()
        composeRule.onNodeWithContentDescription("Slate Blue chessboard").assertIsDisplayed()
    }

    private fun assertSwitch(tag: String, isEnabled: Boolean) {
        val switch = composeRule.onNodeWithTag(tag)
        if (isEnabled) switch.assertIsOn() else switch.assertIsOff()
    }
}
