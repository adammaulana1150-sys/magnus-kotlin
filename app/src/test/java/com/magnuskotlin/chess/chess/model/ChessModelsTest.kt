package com.magnuskotlin.chess.chess.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessModelsTest {
    @Test
    fun positionAcceptsBoardCoordinates() {
        assertEquals(ChessPosition('a', 1), ChessPosition('a', 1))
        assertEquals(ChessPosition('h', 8), ChessPosition('h', 8))
        assertEquals("e4", ChessPosition('e', 4).notation)
    }

    @Test
    fun positionRejectsCoordinatesOutsideBoard() {
        assertThrows(IllegalArgumentException::class.java) {
            ChessPosition('i', 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChessPosition('a', 0)
        }
    }

    @Test
    fun squareColorsUseA1AsDark() {
        assertTrue(ChessPosition('a', 1).isDarkSquare)
        assertFalse(ChessPosition('b', 1).isDarkSquare)
        assertTrue(ChessPosition('h', 8).isDarkSquare)
    }

    @Test
    fun startingPositionHasAllThirtyTwoPiecesInStandardRanks() {
        val pieces = ChessStartingPosition.pieces

        assertEquals(32, pieces.size)
        assertEquals(16, pieces.values.count { it.color == PieceColor.WHITE })
        assertEquals(16, pieces.values.count { it.color == PieceColor.BLACK })
        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), pieces[ChessPosition('e', 1)])
        assertEquals(ChessPiece(PieceType.QUEEN, PieceColor.BLACK), pieces[ChessPosition('d', 8)])
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), pieces[ChessPosition('a', 2)])
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.BLACK), pieces[ChessPosition('h', 7)])
    }

    @Test
    fun moveAllowsOnlyValidPromotionPieces() {
        val from = ChessPosition('e', 7)
        val to = ChessPosition('e', 8)

        assertEquals(PieceType.QUEEN, ChessMove(from, to, PieceType.QUEEN).promotion)
        assertThrows(IllegalArgumentException::class.java) {
            ChessMove(from, to, PieceType.KING)
        }
    }
}
