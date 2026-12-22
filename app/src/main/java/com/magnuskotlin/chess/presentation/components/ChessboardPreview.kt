package com.magnuskotlin.chess.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.magnuskotlin.chess.R
import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.presentation.theme.BoardTheme
import com.magnuskotlin.chess.presentation.theme.MagnusKotlinTheme
import com.magnuskotlin.chess.presentation.viewmodel.ChessboardUiState
import kotlin.math.roundToInt

@Composable
fun Chessboard(
    state: ChessboardUiState = ChessboardUiState(),
    onSquareTapped: ((ChessPosition) -> Unit)? = null,
    modifier: Modifier = Modifier,
    boardTheme: BoardTheme = BoardTheme.CLASSIC_GREEN,
    animationsEnabled: Boolean = true
) {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = boardTheme.palette(darkTheme)
    val boardThemeDescription = stringResource(
        R.string.board_theme_description,
        stringResource(boardTheme.titleResource)
    )
    val moveAnimation = state.boardMoveAnimation?.takeIf {
        animationsEnabled && it.boardWasFlipped == state.isFlipped
    }
    val animationFrom = moveAnimation?.let { if (it.isUndo) it.to else it.from }
    val animationTo = moveAnimation?.let { if (it.isUndo) it.from else it.to }
    val progress = remember(moveAnimation?.id) {
        Animatable(if (moveAnimation == null) 1f else 0f)
    }
    var isAnimating by remember(moveAnimation?.id) {
        mutableStateOf(moveAnimation != null)
    }
    LaunchedEffect(moveAnimation?.id) {
        if (moveAnimation != null) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        }
        isAnimating = false
    }
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val boardSize = minOf(maxWidth, maxHeight)
        val squareSize = boardSize / 8
        val squareSizePx = with(density) { squareSize.toPx() }
        Box(
            modifier = Modifier
                .size(boardSize)
                .testTag("chess-board")
                .semantics {
                    contentDescription = boardThemeDescription
                }
        ) {
            Column(Modifier.fillMaxSize()) {
                repeat(8) { row ->
                    val rank = if (state.isFlipped) row + 1 else 8 - row
                    Row(Modifier.weight(1f)) {
                        repeat(8) { fileIndex ->
                            val fileChar = if (state.isFlipped) {
                                ('h'.code - fileIndex).toChar()
                            } else {
                                ('a'.code + fileIndex).toChar()
                            }
                            val position = ChessPosition(fileChar, rank)
                            val hiddenPosition = if (moveAnimation?.isUndo == true) {
                                moveAnimation.from
                            } else {
                                moveAnimation?.to
                            }
                            val piece = if (isAnimating && position == hiddenPosition) {
                                null
                            } else {
                                state.pieces[position]
                            }
                            val squareColor = if (position.isDarkSquare) {
                                palette.darkSquare
                            } else {
                                palette.lightSquare
                            }
                            val coordinateColor = if (squareColor.luminance() > 0.48f) {
                                Color(0xFF202923)
                            } else {
                                Color(0xFFF7F5EF)
                            }
                            ChessboardSquare(
                                position = position,
                                piece = piece,
                                isSelected = state.selectedSquare == position,
                                isHighlighted = position in state.destinationSquares,
                                onSquareTapped = onSquareTapped,
                                squareColor = squareColor,
                                coordinateColor = coordinateColor,
                                showFile = rank == 1,
                                showRank = if (state.isFlipped) fileIndex == 7 else fileIndex == 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
            if (moveAnimation != null && isAnimating && animationFrom != null && animationTo != null) {
                val fromColumn = columnOf(animationFrom, state.isFlipped)
                val fromRow = rowOf(animationFrom, state.isFlipped)
                val toColumn = columnOf(animationTo, state.isFlipped)
                val toRow = rowOf(animationTo, state.isFlipped)
                val column = fromColumn + (toColumn - fromColumn) * progress.value
                val row = fromRow + (toRow - fromRow) * progress.value
                ChessPieceIcon(
                    piece = moveAnimation.piece,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = ((column + 0.12f) * squareSizePx).roundToInt(),
                                y = ((row + 0.12f) * squareSizePx).roundToInt()
                            )
                        }
                        .size(squareSize * 0.76f)
                        .zIndex(1f)
                        .testTag("moving-chess-piece")
                )
            }
        }
    }
}

private fun columnOf(position: ChessPosition, isFlipped: Boolean): Int =
    if (isFlipped) 'h' - position.file else position.file - 'a'

private fun rowOf(position: ChessPosition, isFlipped: Boolean): Int =
    if (isFlipped) position.rank - 1 else 8 - position.rank

@Composable
private fun ChessboardSquare(
    position: ChessPosition,
    piece: ChessPiece?,
    isSelected: Boolean,
    isHighlighted: Boolean,
    onSquareTapped: ((ChessPosition) -> Unit)?,
    squareColor: Color,
    coordinateColor: Color,
    showFile: Boolean,
    showRank: Boolean,
    modifier: Modifier = Modifier
) {
    val description = if (piece == null) {
        stringResource(R.string.empty_square_description, position.notation)
    } else {
        val color = stringResource(
            if (piece.color == PieceColor.WHITE) R.string.white else R.string.black
        )
        val type = stringResource(
            when (piece.type) {
                PieceType.KING -> R.string.king
                PieceType.QUEEN -> R.string.queen
                PieceType.ROOK -> R.string.rook
                PieceType.BISHOP -> R.string.bishop
                PieceType.KNIGHT -> R.string.knight
                PieceType.PAWN -> R.string.pawn
            }
        )
        stringResource(R.string.piece_square_description, position.notation, color, type)
    }
    val selectedLabel = stringResource(R.string.selected)

    var squareModifier = modifier
        .background(squareColor)
        .testTag("chess-square")
    if (onSquareTapped != null) {
        squareModifier = squareModifier.clickable(role = Role.Button) {
            onSquareTapped(position)
        }
    }
    Box(
        modifier = squareModifier.semantics(mergeDescendants = true) {
            contentDescription = description
            selected = isSelected
            if (isSelected) stateDescription = selectedLabel
        },
        contentAlignment = Alignment.Center
    ) {
        if (piece != null) {
            ChessPieceIcon(
                piece = piece,
                modifier = Modifier
                    .fillMaxSize(0.76f)
                    .testTag("chess-piece")
            )
        }
        if (isHighlighted) {
            DestinationHighlight(
                isOccupied = piece != null,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (showRank) {
            Text(
                text = position.rank.toString(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 2.dp, top = 1.dp),
                color = coordinateColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (showFile) {
            Text(
                text = position.file.toString(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 1.dp),
                color = coordinateColor,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (isSelected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(1.dp)
                    .border(3.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
fun ChessboardPreview(modifier: Modifier = Modifier) {
    Chessboard(modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun ChessboardDestinationHighlightsPreview() {
    val sampleState = ChessboardUiState(
        destinationSquares = setOf(
            ChessPosition('e', 4),
            ChessPosition('d', 7)
        )
    )
    MagnusKotlinTheme {
        Chessboard(
            state = sampleState,
            onSquareTapped = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
