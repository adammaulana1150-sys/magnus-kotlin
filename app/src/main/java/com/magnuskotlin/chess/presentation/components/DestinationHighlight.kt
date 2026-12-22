package com.magnuskotlin.chess.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun DestinationHighlight(
    isOccupied: Boolean,
    modifier: Modifier = Modifier
) {
    val tag = if (isOccupied) "destination-highlight-occupied" else "destination-highlight-empty"
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (isOccupied) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .border(2.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(3.dp))
            )
        } else {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }
    }
}
