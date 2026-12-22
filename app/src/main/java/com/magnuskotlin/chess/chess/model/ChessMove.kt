package com.magnuskotlin.chess.chess.model

data class ChessMove(
    val from: ChessPosition,
    val to: ChessPosition,
    val promotion: PieceType? = null
) {
    init {
        require(promotion == null || promotion in PROMOTION_PIECES) {
            "A pawn can only promote to a queen, rook, bishop, or knight."
        }
    }

    private companion object {
        val PROMOTION_PIECES = setOf(
            PieceType.QUEEN,
            PieceType.ROOK,
            PieceType.BISHOP,
            PieceType.KNIGHT
        )
    }
}
