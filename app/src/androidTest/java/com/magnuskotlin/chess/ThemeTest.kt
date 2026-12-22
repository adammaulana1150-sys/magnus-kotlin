package com.magnuskotlin.chess

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import com.magnuskotlin.chess.presentation.theme.ForestGreen
import com.magnuskotlin.chess.presentation.theme.LightForestGreen
import com.magnuskotlin.chess.presentation.theme.MagnusKotlinTheme
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

class ThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightAndDarkThemesProvideTheirOwnColorSchemes() {
        val lightPrimary = AtomicReference<Color>()
        val darkPrimary = AtomicReference<Color>()

        composeRule.setContent {
            Column {
                MagnusKotlinTheme(darkTheme = false) {
                    val primary = MaterialTheme.colorScheme.primary
                    SideEffect { lightPrimary.set(primary) }
                    Box(
                        Modifier
                            .size(1.dp)
                            .background(primary)
                    )
                }
                MagnusKotlinTheme(darkTheme = true) {
                    val primary = MaterialTheme.colorScheme.primary
                    SideEffect { darkPrimary.set(primary) }
                    Box(
                        Modifier
                            .size(1.dp)
                            .background(primary)
                    )
                }
            }
        }
        composeRule.waitForIdle()

        assertEquals(ForestGreen, lightPrimary.get())
        assertEquals(LightForestGreen, darkPrimary.get())
        assertNotEquals(lightPrimary.get(), darkPrimary.get())
    }
}
