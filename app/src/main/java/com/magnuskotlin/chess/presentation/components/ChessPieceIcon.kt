package com.magnuskotlin.chess.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.magnuskotlin.chess.R
import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType

@Composable
fun ChessPieceIcon(piece: ChessPiece, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(pieceDrawable(piece)),
        contentDescription = null,
        modifier = modifier
    )
}

private fun pieceDrawable(piece: ChessPiece): Int = when (piece.color) {
    PieceColor.WHITE -> when (piece.type) {
        PieceType.KING -> R.drawable.piece_white_king
        PieceType.QUEEN -> R.drawable.piece_white_queen
        PieceType.ROOK -> R.drawable.piece_white_rook
        PieceType.BISHOP -> R.drawable.piece_white_bishop
        PieceType.KNIGHT -> R.drawable.piece_white_knight
        PieceType.PAWN -> R.drawable.piece_white_pawn
    }
    PieceColor.BLACK -> when (piece.type) {
        PieceType.KING -> R.drawable.piece_black_king
        PieceType.QUEEN -> R.drawable.piece_black_queen
        PieceType.ROOK -> R.drawable.piece_black_rook
        PieceType.BISHOP -> R.drawable.piece_black_bishop
        PieceType.KNIGHT -> R.drawable.piece_black_knight
        PieceType.PAWN -> R.drawable.piece_black_pawn
    }
}
