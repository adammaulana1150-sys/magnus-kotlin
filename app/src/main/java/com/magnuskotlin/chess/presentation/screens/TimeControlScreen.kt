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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.magnuskotlin.chess.R
import com.magnuskotlin.chess.domain.model.ComputerColorChoice
import com.magnuskotlin.chess.domain.model.ComputerStrength
import com.magnuskotlin.chess.domain.model.GameMode
import com.magnuskotlin.chess.domain.model.TimeControl
import com.magnuskotlin.chess.domain.model.TimeControlInputError
import com.magnuskotlin.chess.domain.model.GameSetup
import com.magnuskotlin.chess.chess.model.PieceColor
import kotlin.random.Random

@Composable
fun TimeControlScreen(
    onBack: () -> Unit,
    computerEngineAvailable: Boolean,
    onStartGame: (GameSetup) -> Unit
) {
    var selectedPresetLabel by rememberSaveable { mutableStateOf(TimeControl.DEFAULT.label) }
    var customSelected by rememberSaveable { mutableStateOf(false) }
    var startingMinutes by rememberSaveable { mutableStateOf("") }
    var incrementSeconds by rememberSaveable { mutableStateOf("") }
    var showValidation by rememberSaveable { mutableStateOf(false) }
    var gameMode by rememberSaveable { mutableStateOf(GameMode.LOCAL_TWO_PLAYER.name) }
    var computerColor by rememberSaveable { mutableStateOf(ComputerColorChoice.RANDOM.name) }
    var computerStrength by rememberSaveable { mutableStateOf(ComputerStrength.MEDIUM.name) }
    val isComputerMode = gameMode == GameMode.PLAYER_VS_COMPUTER.name
    val validation = remember(startingMinutes, incrementSeconds) {
        TimeControl.validateCustom(startingMinutes, incrementSeconds)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag("time-control-screen"),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.time_control_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.game_mode),
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isComputerMode,
                onClick = { gameMode = GameMode.LOCAL_TWO_PLAYER.name },
                label = { Text(stringResource(R.string.pass_and_play)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode-pass-and-play")
            )
            FilterChip(
                selected = isComputerMode,
                onClick = { gameMode = GameMode.PLAYER_VS_COMPUTER.name },
                label = { Text(stringResource(R.string.play_vs_computer)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode-vs-computer")
            )
        }

        if (isComputerMode) {
            Text(
                text = stringResource(R.string.computer_color),
                style = MaterialTheme.typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ComputerColorChoice.entries.forEach { choice ->
                    FilterChip(
                        selected = computerColor == choice.name,
                        onClick = { computerColor = choice.name },
                        label = {
                            Text(
                                stringResource(
                                    when (choice) {
                                        ComputerColorChoice.WHITE -> R.string.white
                                        ComputerColorChoice.BLACK -> R.string.black
                                        ComputerColorChoice.RANDOM -> R.string.random
                                    }
                                )
                            )
                        },
                        modifier = Modifier.testTag("computer-color-${choice.name.lowercase()}")
                    )
                }
            }
            Text(
                text = stringResource(R.string.computer_strength),
                style = MaterialTheme.typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ComputerStrength.entries.forEach { strength ->
                    FilterChip(
                        selected = computerStrength == strength.name,
                        onClick = { computerStrength = strength.name },
                        label = {
                            Text(
                                stringResource(
                                    when (strength) {
                                        ComputerStrength.EASY -> R.string.easy
                                        ComputerStrength.MEDIUM -> R.string.medium
                                        ComputerStrength.HARD -> R.string.hard
                                    }
                                )
                            )
                        },
                        modifier = Modifier.testTag("computer-strength-${strength.name.lowercase()}")
                    )
                }
            }
            if (!computerEngineAvailable) {
                Text(
                    text = stringResource(R.string.stockfish_unavailable),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("stockfish-unavailable")
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        TimeControl.PRESETS.chunked(2).forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowPresets.forEach { preset ->
                    FilterChip(
                        selected = !customSelected && selectedPresetLabel == preset.label,
                        onClick = {
                            customSelected = false
                            selectedPresetLabel = preset.label
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("time-control-${preset.label.replace('+', '-')}")
                    )
                }
            }
        }

        FilterChip(
            selected = customSelected,
            onClick = { customSelected = true },
            label = { Text(stringResource(R.string.custom_time_control)) },
            modifier = Modifier.testTag("custom-time-control")
        )

        if (customSelected) {
            OutlinedTextField(
                value = startingMinutes,
                onValueChange = { startingMinutes = it },
                label = { Text(stringResource(R.string.starting_minutes)) },
                supportingText = {
                    if (showValidation) {
                        TimeControlInputErrorText(validation.startingTimeError)
                    }
                },
                isError = showValidation && validation.startingTimeError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom-starting-time")
            )
            OutlinedTextField(
                value = incrementSeconds,
                onValueChange = { incrementSeconds = it },
                label = { Text(stringResource(R.string.increment_seconds)) },
                supportingText = {
                    if (showValidation) {
                        TimeControlInputErrorText(validation.incrementError)
                    }
                },
                isError = showValidation && validation.incrementError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom-increment")
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.back_to_home))
            }
            Button(
                enabled = !isComputerMode || computerEngineAvailable,
                onClick = {
                    val control = if (customSelected) {
                        showValidation = true
                        validation.control
                    } else {
                        TimeControl.PRESETS
                            .firstOrNull { it.label == selectedPresetLabel }
                    }
                    control?.let {
                        val selectedColor = when (ComputerColorChoice.valueOf(computerColor)) {
                            ComputerColorChoice.WHITE -> PieceColor.WHITE
                            ComputerColorChoice.BLACK -> PieceColor.BLACK
                            ComputerColorChoice.RANDOM -> if (Random.nextBoolean()) {
                                PieceColor.WHITE
                            } else {
                                PieceColor.BLACK
                            }
                        }
                        onStartGame(
                            GameSetup(
                                timeControl = it,
                                gameMode = GameMode.valueOf(gameMode),
                                playerColor = selectedColor,
                                computerStrength = ComputerStrength.valueOf(computerStrength)
                            )
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("start-timed-game")
            ) {
                Text(stringResource(R.string.start_game))
            }
        }
    }
}

@Composable
private fun TimeControlInputErrorText(error: TimeControlInputError?) {
    if (error == null) return
    Text(
        text = stringResource(
            when (error) {
                TimeControlInputError.REQUIRED -> R.string.time_control_required
                TimeControlInputError.NOT_NUMERIC -> R.string.time_control_numeric
                TimeControlInputError.OUT_OF_RANGE -> R.string.time_control_range
            }
        ),
        color = MaterialTheme.colorScheme.error
    )
}
