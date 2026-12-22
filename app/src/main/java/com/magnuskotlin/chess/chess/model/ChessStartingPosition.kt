package com.magnuskotlin.chess.chess.model

object ChessStartingPosition {
    private val backRank = listOf(
        PieceType.ROOK,
        PieceType.KNIGHT,
        PieceType.BISHOP,
        PieceType.QUEEN,
        PieceType.KING,
        PieceType.BISHOP,
        PieceType.KNIGHT,
        PieceType.ROOK
    )

    val pieces: Map<ChessPosition, ChessPiece> = buildMap {
        repeat(8) { fileIndex ->
            val file = ('a'.code + fileIndex).toChar()
            put(ChessPosition(file, 1), ChessPiece(backRank[fileIndex], PieceColor.WHITE))
            put(ChessPosition(file, 2), ChessPiece(PieceType.PAWN, PieceColor.WHITE))
            put(ChessPosition(file, 7), ChessPiece(PieceType.PAWN, PieceColor.BLACK))
            put(ChessPosition(file, 8), ChessPiece(backRank[fileIndex], PieceColor.BLACK))
        }
    }
}
