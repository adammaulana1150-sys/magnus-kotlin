package com.magnuskotlin.chess

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.presentation.components.Chessboard
import com.magnuskotlin.chess.presentation.theme.MagnusKotlinTheme
import com.magnuskotlin.chess.presentation.viewmodel.ChessboardUiState
import org.junit.Rule
import org.junit.Test

class ChessboardComponentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sampleDestinationsRenderDistinctEmptyAndOccupiedHighlights() {
        val sampleState = ChessboardUiState(
            destinationSquares = setOf(
                ChessPosition('e', 4),
                ChessPosition('d', 7)
            )
        )
        composeRule.setContent {
            MagnusKotlinTheme {
                Chessboard(state = sampleState, modifier = Modifier)
            }
        }

        composeRule.onAllNodesWithTag(
            "destination-highlight-empty",
            useUnmergedTree = true
        ).assertCountEquals(1)
        composeRule.onAllNodesWithTag(
            "destination-highlight-occupied",
            useUnmergedTree = true
        ).assertCountEquals(1)
    }
}
