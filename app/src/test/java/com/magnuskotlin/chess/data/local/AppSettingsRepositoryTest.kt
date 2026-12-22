package com.magnuskotlin.chess.data.local

import com.magnuskotlin.chess.core.settings.AppSettings
import com.magnuskotlin.chess.presentation.theme.BoardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AppSettingsRepositoryTest {

    @Test
    fun defaultsSelectClassicBoardAndEnableOptionalFeedback() {
        val repository = AppSettingsRepository(InMemorySettingsStorage())

        assertEquals(AppSettings(), repository.load())
    }

    @Test
    fun settingsPersistAcrossRepositoryInstances() {
        val storage = InMemorySettingsStorage()
        val repository = AppSettingsRepository(storage)
        val settings = AppSettings(
            boardTheme = BoardTheme.WARM_WALNUT,
            soundsEnabled = false,
            hapticsEnabled = true,
            animationsEnabled = false
        )

        repository.save(settings)

        assertEquals(settings, AppSettingsRepository(storage).load())
    }

    @Test
    fun unknownThemePreferenceFallsBackToClassic() {
        val storage = InMemorySettingsStorage().apply {
            putString("board_theme", "removed_theme")
        }

        assertEquals(BoardTheme.CLASSIC_GREEN, AppSettingsRepository(storage).load().boardTheme)
    }

    @Test
    fun allBoardThemesUseDistinctLightAndDarkPalettes() {
        val lightPalettes = BoardTheme.entries.map { it.palette(isDark = false) }.toSet()
        val darkPalettes = BoardTheme.entries.map { it.palette(isDark = true) }.toSet()

        assertEquals(3, lightPalettes.size)
        assertEquals(3, darkPalettes.size)
        assertNotEquals(BoardTheme.CLASSIC_GREEN.palette(false), BoardTheme.SLATE_BLUE.palette(false))
        assertNotEquals(BoardTheme.SLATE_BLUE.palette(true), BoardTheme.WARM_WALNUT.palette(true))
    }

    private class InMemorySettingsStorage : SettingsKeyValueStorage {
        private val values = mutableMapOf<String, Any>()

        override fun getString(key: String, defaultValue: String?): String? =
            values[key] as? String ?: defaultValue

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
            values[key] as? Boolean ?: defaultValue

        override fun putString(key: String, value: String) {
            values[key] = value
        }

        override fun putBoolean(key: String, value: Boolean) {
            values[key] = value
        }
    }
}
