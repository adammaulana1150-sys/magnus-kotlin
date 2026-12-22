package com.magnuskotlin.chess.presentation.screens

import android.animation.ValueAnimator
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.magnuskotlin.chess.R
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.core.settings.AppSettings
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.domain.model.GameMode
import com.magnuskotlin.chess.domain.computer.ComputerOpponent
import com.magnuskotlin.chess.presentation.components.Chessboard
import com.magnuskotlin.chess.presentation.feedback.ToneCuePlayer
import com.magnuskotlin.chess.presentation.theme.BoardTheme
import com.magnuskotlin.chess.presentation.viewmodel.ChessboardUiState
import com.magnuskotlin.chess.presentation.viewmodel.GameFeedbackEvent
import com.magnuskotlin.chess.presentation.viewmodel.GameViewModel

@Composable
fun GameScreen(
    onBack: () -> Unit,
    appSettings: AppSettings = AppSettings(),
    computerOpponentFactory: (() -> ComputerOpponent)? = null,
    viewModel: GameViewModel = viewModel()
) {
    val state = viewModel.uiState
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val view = LocalView.current
    val soundCuePlayer = remember(context) { ToneCuePlayer(context) }
    val animationsAllowed = appSettings.animationsEnabled && ValueAnimator.areAnimatorsEnabled()
    var showExitConfirmation by remember { mutableStateOf(false) }
    var showRestartConfirmation by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(state.gameResult != GameResult.IN_PROGRESS) }

    LaunchedEffect(state.gameResult) {
        showResultDialog = state.gameResult != GameResult.IN_PROGRESS
    }

    LaunchedEffect(viewModel, computerOpponentFactory) {
        computerOpponentFactory?.let(viewModel::setComputerOpponentFactory)
    }

    DisposableEffect(lifecycleOwner, viewModel, soundCuePlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.onHostPaused()
                Lifecycle.Event.ON_RESUME -> viewModel.onHostResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundCuePlayer.stop()
            soundCuePlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, soundCuePlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) soundCuePlayer.stop()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.feedbackEventId) {
        val event = state.feedbackEvent ?: return@LaunchedEffect
        if (appSettings.soundsEnabled) soundCuePlayer.play(event)
        if (appSettings.hapticsEnabled) {
            val haptic = when (event) {
                GameFeedbackEvent.PIECE_SELECTED,
                GameFeedbackEvent.MOVE,
                GameFeedbackEvent.CASTLE ->
                    HapticFeedbackConstants.KEYBOARD_TAP
                GameFeedbackEvent.CAPTURE,
                GameFeedbackEvent.CHECK,
                GameFeedbackEvent.PROMOTION,
                GameFeedbackEvent.GAME_END ->
                    HapticFeedbackConstants.LONG_PRESS
                GameFeedbackEvent.ILLEGAL_MOVE ->
                    HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(haptic)
        }
    }

    LaunchedEffect(state.clockState.isRunning) {
        while (state.clockState.isRunning) {
            delay(250)
            viewModel.refreshClock()
        }
    }

    LaunchedEffect(showExitConfirmation, showRestartConfirmation, showResultDialog) {
        viewModel.onConfirmationDialogChanged(
            showExitConfirmation || showRestartConfirmation || showResultDialog
        )
    }

    val isInProgressGame = state.gameResult == GameResult.IN_PROGRESS && state.moveHistory.isNotEmpty()

    BackHandler {
        if (isInProgressGame) {
            showExitConfirmation = true
        } else {
            viewModel.onLeaveConfirmed()
            onBack()
        }
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text(stringResource(R.string.confirm_exit_title)) },
            text = { Text(stringResource(R.string.confirm_exit_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirmation = false
                        viewModel.onLeaveConfirmed()
                        onBack()
                    },
                    modifier = Modifier.testTag("confirm-exit-yes")
                ) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitConfirmation = false },
                    modifier = Modifier.testTag("confirm-exit-cancel")
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showRestartConfirmation) {
        AlertDialog(
            onDismissRequest = { showRestartConfirmation = false },
            title = { Text(stringResource(R.string.confirm_restart_title)) },
            text = { Text(stringResource(R.string.confirm_restart_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartConfirmation = false
                        viewModel.onRestart()
                    },
                    modifier = Modifier.testTag("confirm-restart-yes")
                ) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestartConfirmation = false },
                    modifier = Modifier.testTag("confirm-restart-cancel")
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showResultDialog) {
        GameResultDialog(
            gameResult = state.gameResult,
            onNewGame = {
                showResultDialog = false
                viewModel.onRestart()
            },
            onUndo = {
                showResultDialog = false
                viewModel.onUndo()
            },
            onClose = {
                showResultDialog = false
            }
        )
    }

    if (state.pendingPromotion != null) {
        PromotionChooserDialog(
            onPieceSelected = viewModel::onPromotePending
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (maxWidth > maxHeight) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Chessboard(
                    state = state,
                    onSquareTapped = viewModel::onSquareTapped,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    boardTheme = appSettings.boardTheme,
                    animationsEnabled = animationsAllowed
                )
                Spacer(Modifier.size(24.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ClockPanel(
                        state = state,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GameDetails(
                        state = state,
                        onBack = {
                            if (isInProgressGame) {
                                showExitConfirmation = true
                            } else {
                                viewModel.onLeaveConfirmed()
                                onBack()
                            }
                        },
                        onUndo = viewModel::onUndo,
                        onRestart = {
                            if (isInProgressGame) showRestartConfirmation = true else viewModel.onRestart()
                        },
                        onFlipBoard = viewModel::toggleBoardFlip,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GameDetails(
                    state = state,
                    onBack = {
                        if (isInProgressGame) {
                            showExitConfirmation = true
                        } else {
                            viewModel.onLeaveConfirmed()
                            onBack()
                        }
                    },
                    onUndo = viewModel::onUndo,
                    onRestart = {
                        if (isInProgressGame) showRestartConfirmation = true else viewModel.onRestart()
                    },
                    onFlipBoard = viewModel::toggleBoardFlip,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                ClockPanel(
                    state = state,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Chessboard(
                    state = state,
                    onSquareTapped = viewModel::onSquareTapped,
                    modifier = Modifier.fillMaxWidth(),
                    boardTheme = appSettings.boardTheme,
                    animationsEnabled = animationsAllowed
                )
            }
        }
    }
}

@Composable
private fun ClockPanel(
    state: ChessboardUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag("clock-panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ClockCard(
            label = stringResource(R.string.white_clock),
            remainingMillis = state.clockState.whiteRemainingMillis,
            isActive = state.clockState.activeSide == PieceColor.WHITE,
            isFlagged = state.clockState.flaggedSide == PieceColor.WHITE,
            tag = "clock-white"
        )
        ClockCard(
            label = stringResource(R.string.black_clock),
            remainingMillis = state.clockState.blackRemainingMillis,
            isActive = state.clockState.activeSide == PieceColor.BLACK,
            isFlagged = state.clockState.flaggedSide == PieceColor.BLACK,
            tag = "clock-black"
        )
    }
}

@Composable
private fun ClockCard(
    label: String,
    remainingMillis: Long,
    isActive: Boolean,
    isFlagged: Boolean,
    tag: String
) {
    val formatted = formatClock(remainingMillis)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .semantics {
                contentDescription = "$label clock, $formatted"
                stateDescription = when {
                    isFlagged -> "Time expired"
                    isActive -> "Active clock"
                    else -> "Waiting"
                }
            },
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall)
                if (isActive) {
                    Text(
                        stringResource(R.string.active_clock),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("$tag-active")
                    )
                } else if (isFlagged) {
                    Text(
                        stringResource(R.string.time_expired),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(stringResource(R.string.waiting_clock), style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                formatted,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("$tag-time")
            )
        }
    }
}

private fun formatClock(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis.coerceAtLeast(0) + 999) / 1000
    val seconds = totalSeconds % 60
    val totalMinutes = totalSeconds / 60
    val minutes = totalMinutes % 60
    val hours = totalMinutes / 60
    return if (hours > 0) {
        "${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${totalMinutes}:${seconds.toString().padStart(2, '0')}"
    }
}

@Composable
private fun GameDetails(
    state: ChessboardUiState,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onFlipBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TextButton(onClick = onBack, modifier = Modifier.testTag("back-button")) {
            Text(stringResource(R.string.back_to_home))
        }
        Text(
            text = stringResource(
                if (state.gameMode == GameMode.PLAYER_VS_COMPUTER) {
                    R.string.computer_game_title
                } else {
                    R.string.game_title
                }
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = formatStatusText(state),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("status-text")
        )
        if (state.computerThinking) {
            Text(
                text = stringResource(R.string.computer_thinking),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("computer-thinking")
            )
        }
        state.computerError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("computer-error")
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUndo,
                modifier = Modifier.testTag("undo-button")
            ) {
                Text(stringResource(R.string.undo))
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.testTag("restart-button")
            ) {
                Text(stringResource(R.string.restart))
            }
            Button(
                onClick = onFlipBoard,
                modifier = Modifier.testTag("flip-board-button")
            ) {
                Text(stringResource(R.string.flip_board))
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GameResultDialog(
    gameResult: GameResult,
    onNewGame: () -> Unit,
    onUndo: () -> Unit,
    onClose: () -> Unit
) {
    val message = when (gameResult) {
        GameResult.WHITE_WON_BY_CHECKMATE -> stringResource(R.string.status_white_won_checkmate)
        GameResult.BLACK_WON_BY_CHECKMATE -> stringResource(R.string.status_black_won_checkmate)
        GameResult.STALEMATE -> stringResource(R.string.status_stalemate)
        GameResult.DRAW_INSUFFICIENT_MATERIAL -> stringResource(R.string.status_insufficient_material)
        GameResult.DRAW_THREEFOLD_REPETITION -> stringResource(R.string.status_threefold_repetition)
        GameResult.DRAW_FIFTY_MOVE_RULE -> stringResource(R.string.status_fifty_move)
        GameResult.WHITE_WON_ON_TIME -> stringResource(R.string.status_white_won_on_time)
        GameResult.BLACK_WON_ON_TIME -> stringResource(R.string.status_black_won_on_time)
        GameResult.DRAW_ON_TIME -> stringResource(R.string.status_draw_on_time)
        GameResult.IN_PROGRESS -> ""
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Text(
                text = stringResource(R.string.game_over_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.testTag("game-result-message")
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(
                        onClick = onUndo,
                        modifier = Modifier.testTag("result-dialog-undo")
                    ) {
                        Text(stringResource(R.string.undo))
                    }
                    TextButton(
                        onClick = onNewGame,
                        modifier = Modifier.testTag("result-dialog-new-game")
                    ) {
                        Text(stringResource(R.string.new_game))
                    }
                    TextButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("result-dialog-close")
                    ) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun PromotionChooserDialog(
    onPieceSelected: (PieceType) -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* Promotion choice is mandatory */ },
        title = {
            Text(
                text = stringResource(R.string.promote_pawn),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("promotion-dialog")
            ) {
                Text(stringResource(R.string.choose_promotion_piece))
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onPieceSelected(PieceType.QUEEN) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promotion-queen")
                ) {
                    Text(stringResource(R.string.queen))
                }
                Button(
                    onClick = { onPieceSelected(PieceType.ROOK) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promotion-rook")
                ) {
                    Text(stringResource(R.string.rook))
                }
                Button(
                    onClick = { onPieceSelected(PieceType.BISHOP) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promotion-bishop")
                ) {
                    Text(stringResource(R.string.bishop))
                }
                Button(
                    onClick = { onPieceSelected(PieceType.KNIGHT) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promotion-knight")
                ) {
                    Text(stringResource(R.string.knight))
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun formatStatusText(state: ChessboardUiState): String {
    return when (state.gameResult) {
        GameResult.IN_PROGRESS -> {
            if (state.isInCheck) {
                if (state.sideToMove == PieceColor.WHITE) {
                    stringResource(R.string.status_white_to_move_check)
                } else {
                    stringResource(R.string.status_black_to_move_check)
                }
            } else {
                if (state.sideToMove == PieceColor.WHITE) {
                    stringResource(R.string.status_white_to_move)
                } else {
                    stringResource(R.string.status_black_to_move)
                }
            }
        }
        GameResult.WHITE_WON_BY_CHECKMATE -> stringResource(R.string.status_white_won_checkmate)
        GameResult.BLACK_WON_BY_CHECKMATE -> stringResource(R.string.status_black_won_checkmate)
        GameResult.STALEMATE -> stringResource(R.string.status_stalemate)
        GameResult.DRAW_INSUFFICIENT_MATERIAL -> stringResource(R.string.status_insufficient_material)
        GameResult.DRAW_THREEFOLD_REPETITION -> stringResource(R.string.status_threefold_repetition)
        GameResult.DRAW_FIFTY_MOVE_RULE -> stringResource(R.string.status_fifty_move)
        GameResult.WHITE_WON_ON_TIME -> stringResource(R.string.status_white_won_on_time)
        GameResult.BLACK_WON_ON_TIME -> stringResource(R.string.status_black_won_on_time)
        GameResult.DRAW_ON_TIME -> stringResource(R.string.status_draw_on_time)
    }
}
