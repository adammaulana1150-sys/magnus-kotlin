package com.magnuskotlin.chess.presentation.theme

import androidx.compose.ui.graphics.Color
import com.magnuskotlin.chess.R

data class BoardPalette(
    val lightSquare: Color,
    val darkSquare: Color
)

enum class BoardTheme(
    val preferenceKey: String,
    val titleResource: Int,
    private val lightPalette: BoardPalette,
    private val darkPalette: BoardPalette
) {
    CLASSIC_GREEN(
        preferenceKey = "classic_green",
        titleResource = R.string.theme_classic_green,
        lightPalette = BoardPalette(BoardLight, BoardDark),
        darkPalette = BoardPalette(Color(0xFF405247), Color(0xFF263A2F))
    ),
    SLATE_BLUE(
        preferenceKey = "slate_blue",
        titleResource = R.string.theme_slate_blue,
        lightPalette = BoardPalette(Color(0xFFE0E8EE), Color(0xFF66839A)),
        darkPalette = BoardPalette(Color(0xFF465C6D), Color(0xFF263B4B))
    ),
    WARM_WALNUT(
        preferenceKey = "warm_walnut",
        titleResource = R.string.theme_warm_walnut,
        lightPalette = BoardPalette(Color(0xFFF0DDBB), Color(0xFF936447)),
        darkPalette = BoardPalette(Color(0xFF574231), Color(0xFF34261E))
    );

    fun palette(isDark: Boolean): BoardPalette = if (isDark) darkPalette else lightPalette

    companion object {
        fun fromPreferenceKey(key: String?): BoardTheme =
            entries.firstOrNull { it.preferenceKey == key } ?: CLASSIC_GREEN
    }
}
