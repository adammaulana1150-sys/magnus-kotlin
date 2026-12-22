package com.magnuskotlin.chess.chess.model

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
)

enum class PieceType {
    KING,
    QUEEN,
    ROOK,
    BISHOP,
    KNIGHT,
    PAWN
}

enum class PieceColor {
    WHITE,
    BLACK
}
