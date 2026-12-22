package com.magnuskotlin.chess.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.magnuskotlin.chess.R
import com.magnuskotlin.chess.core.settings.AppSettings
import com.magnuskotlin.chess.presentation.theme.BoardTheme

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag("settings-screen"),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.settings),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.board_appearance),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        BoardTheme.entries.forEach { theme ->
            FilterChip(
                selected = settings.boardTheme == theme,
                onClick = { onSettingsChanged(settings.copy(boardTheme = theme)) },
                label = { Text(stringResource(theme.titleResource)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("board-theme-${theme.preferenceKey}")
            )
        }

        Spacer(Modifier.height(12.dp))
        SettingToggle(
            label = stringResource(R.string.sound_effects),
            checked = settings.soundsEnabled,
            onCheckedChange = { onSettingsChanged(settings.copy(soundsEnabled = it)) },
            testTag = "setting-sounds"
        )
        SettingToggle(
            label = stringResource(R.string.haptic_feedback),
            checked = settings.hapticsEnabled,
            onCheckedChange = { onSettingsChanged(settings.copy(hapticsEnabled = it)) },
            testTag = "setting-haptics"
        )
        SettingToggle(
            label = stringResource(R.string.piece_animations),
            checked = settings.animationsEnabled,
            onCheckedChange = { onSettingsChanged(settings.copy(animationsEnabled = it)) },
            testTag = "setting-animations"
        )

        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.back_to_home))
        }
    }
}

@Composable
private fun SettingToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
