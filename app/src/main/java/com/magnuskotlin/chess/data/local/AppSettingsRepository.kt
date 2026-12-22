package com.magnuskotlin.chess.data.local

import android.content.Context
import android.content.SharedPreferences
import com.magnuskotlin.chess.core.settings.AppSettings
import com.magnuskotlin.chess.presentation.theme.BoardTheme

interface SettingsKeyValueStorage {
    fun getString(key: String, defaultValue: String?): String?
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putString(key: String, value: String)
    fun putBoolean(key: String, value: Boolean)
}

class SharedPreferencesSettingsStorage(context: Context) : SettingsKeyValueStorage {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun getString(key: String, defaultValue: String?): String? =
        preferences.getString(key, defaultValue)

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        preferences.getBoolean(key, defaultValue)

    override fun putString(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun putBoolean(key: String, value: Boolean) {
        preferences.edit().putBoolean(key, value).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "magnus_kotlin_settings"
    }
}

class AppSettingsRepository(private val storage: SettingsKeyValueStorage) {
    fun load(): AppSettings = AppSettings(
        boardTheme = BoardTheme.fromPreferenceKey(storage.getString(KEY_BOARD_THEME, null)),
        soundsEnabled = storage.getBoolean(KEY_SOUNDS, DEFAULT_ENABLED),
        hapticsEnabled = storage.getBoolean(KEY_HAPTICS, DEFAULT_ENABLED),
        animationsEnabled = storage.getBoolean(KEY_ANIMATIONS, DEFAULT_ENABLED)
    )

    fun save(settings: AppSettings) {
        storage.putString(KEY_BOARD_THEME, settings.boardTheme.preferenceKey)
        storage.putBoolean(KEY_SOUNDS, settings.soundsEnabled)
        storage.putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
        storage.putBoolean(KEY_ANIMATIONS, settings.animationsEnabled)
    }

    private companion object {
        const val KEY_BOARD_THEME = "board_theme"
        const val KEY_SOUNDS = "sounds_enabled"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_ANIMATIONS = "animations_enabled"
        const val DEFAULT_ENABLED = true
    }
}
