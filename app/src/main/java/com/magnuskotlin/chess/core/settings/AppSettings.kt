package com.magnuskotlin.chess.core.settings

import com.magnuskotlin.chess.presentation.theme.BoardTheme

data class AppSettings(
    val boardTheme: BoardTheme = BoardTheme.CLASSIC_GREEN,
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true
)
