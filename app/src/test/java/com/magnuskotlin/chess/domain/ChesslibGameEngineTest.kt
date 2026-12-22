package com.magnuskotlin.chess.domain

import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.presentation.viewmodel.GameViewModel
import com.magnuskotlin.chess.testutil.FakeMonotonicTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ChesslibGameEngineTest {

    private lateinit var engine: ChesslibGameEngine

    @Before
    fun setUp() {
        engine = ChesslibGameEngine()
    }

    @Test
    fun initialBoardStateIsStandard() {
        assertEquals(PieceColor.WHITE, engine.sideToMove())
        assertEquals(GameResult.IN_PROGRESS, engine.gameResult())
        assertFalse(engine.isInCheck())
        assertFalse(engine.isGameOver())
        assertNull(engine.selectedSquare())
        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), engine.pieceAt(ChessPosition('e', 1)))
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(ChessPosition('e', 2)))
    }

    @Test
    fun sanMoveHistoryExactStringsAndUndoRestart() {
        // 1. e4 e5 2. Nf3 Nc6 3. Bb5 a6
        val e2 = ChessPosition('e', 2)
        val e4 = ChessPosition('e', 4)
        val e7 = ChessPosition('e', 7)
        val e5 = ChessPosition('e', 5)
        val g1 = ChessPosition('g', 1)
        val f3 = ChessPosition('f', 3)

        engine.selectSquare(e2)
        engine.moveSelectedTo(e4)
        assertEquals(listOf("e4"), engine.moveHistory())

        engine.selectSquare(e7)
        engine.moveSelectedTo(e5)
        assertEquals(listOf("e4", "e5"), engine.moveHistory())

        engine.selectSquare(g1)
        engine.moveSelectedTo(f3)
        assertEquals(listOf("e4", "e5", "Nf3"), engine.moveHistory())

        engine.undo()
        assertEquals(listOf("e4", "e5"), engine.moveHistory())

        engine.restart()
        assertTrue(engine.moveHistory().isEmpty())
    }

    @Test
    fun pawnCaptureAndCheckSanAssertions() {
        // 1. e4 d5 2. exd5
        engine.selectSquare(ChessPosition('e', 2))
        engine.moveSelectedTo(ChessPosition('e', 4))
        engine.selectSquare(ChessPosition('d', 7))
        engine.moveSelectedTo(ChessPosition('d', 5))
        engine.selectSquare(ChessPosition('e', 4))
        engine.moveSelectedTo(ChessPosition('d', 5))

        assertEquals(listOf("e4", "d5", "exd5"), engine.moveHistory())

        // Check (+) test: use FEN "4k3/8/8/8/8/8/8/3QK3 w - - 0 1", play d1-a4, and expect "Qa4+"
        engine.loadFen("4k3/8/8/8/8/8/8/3QK3 w - - 0 1")
        engine.selectSquare(ChessPosition('d', 1))
        engine.moveSelectedTo(ChessPosition('a', 4))

        assertTrue(engine.isInCheck())
        assertEquals("Qa4+", engine.moveHistory().last())
    }

    @Test
    fun sideToMoveCanSelectOnlyOwnPieces() {
        val e2 = ChessPosition('e', 2)
        val e7 = ChessPosition('e', 7) // Black pawn

        // White side to move - cannot select Black piece
        engine.selectSquare(e7)
        assertNull(engine.selectedSquare())

        // White side to move - can select White piece
        engine.selectSquare(e2)
        assertEquals(e2, engine.selectedSquare())
        assertTrue(engine.legalDestinations().contains(ChessPosition('e', 4)))
        assertTrue(engine.legalDestinations().contains(ChessPosition('e', 3)))

        // Tapping same square deselects
        engine.selectSquare(e2)
        assertNull(engine.selectedSquare())
    }

    @Test
    fun validMoveUpdatesBoardAndSideToMove() {
        val e2 = ChessPosition('e', 2)
        val e4 = ChessPosition('e', 4)

        engine.selectSquare(e2)
        val moved = engine.moveSelectedTo(e4)

        assertTrue(moved)
        assertNull(engine.pieceAt(e2))
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(e4))
        assertEquals(PieceColor.BLACK, engine.sideToMove())
        assertEquals(listOf("e4"), engine.moveHistory())
        assertNull(engine.selectedSquare())
    }

    @Test
    fun illegalMoveReturnsFalseAndDoesNotMove() {
        val e2 = ChessPosition('e', 2)
        val e5 = ChessPosition('e', 5) // Illegal for e2 pawn

        engine.selectSquare(e2)
        val moved = engine.moveSelectedTo(e5)

        assertFalse(moved)
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(e2))
        assertEquals(PieceColor.WHITE, engine.sideToMove())
    }

    @Test
    fun foolsMateTriggersCheckmateAndDisablesMovesUntilUndo() {
        // 1. f3 e5 2. g4 Qh4#
        engine.selectSquare(ChessPosition('f', 2))
        engine.moveSelectedTo(ChessPosition('f', 3))

        engine.selectSquare(ChessPosition('e', 7))
        engine.moveSelectedTo(ChessPosition('e', 5))

        engine.selectSquare(ChessPosition('g', 2))
        engine.moveSelectedTo(ChessPosition('g', 4))

        engine.selectSquare(ChessPosition('d', 8))
        engine.moveSelectedTo(ChessPosition('h', 4))

        assertEquals(listOf("f3", "e5", "g4", "Qh4#"), engine.moveHistory())
        assertEquals(GameResult.BLACK_WON_BY_CHECKMATE, engine.gameResult())
        assertTrue(engine.isGameOver())

        // Board moves should be disabled
        engine.selectSquare(ChessPosition('a', 2))
        assertNull(engine.selectedSquare())
        assertFalse(engine.moveSelectedTo(ChessPosition('a', 3)))

        // Undo reopens the game
        engine.undo()
        assertEquals(listOf("f3", "e5", "g4"), engine.moveHistory())
        assertEquals(GameResult.IN_PROGRESS, engine.gameResult())
        assertFalse(engine.isGameOver())
        assertEquals(PieceColor.BLACK, engine.sideToMove())
    }

    @Test
    fun stalemateDetection() {
        // FEN: Black King on a8, White Queen on b6, White King on a1, Black to move
        engine.loadFen("k7/8/1Q6/8/8/8/8/K7 b - - 0 1")

        assertEquals(GameResult.STALEMATE, engine.gameResult())
        assertTrue(engine.isGameOver())
    }

    @Test
    fun insufficientMaterialDetection() {
        // FEN: King vs King
        engine.loadFen("8/8/8/4k3/8/8/4K3/8 w - - 0 1")

        assertEquals(GameResult.DRAW_INSUFFICIENT_MATERIAL, engine.gameResult())
        assertTrue(engine.isGameOver())
    }

    @Test
    fun timeoutMatingPotentialUsesSideSpecificMaterial() {
        engine.loadFen("8/8/8/4k3/8/8/4K3/8 w - - 0 1")
        assertFalse(engine.canPossiblyMate(PieceColor.WHITE))
        assertFalse(engine.canPossiblyMate(PieceColor.BLACK))

        engine.loadFen("7k/8/8/8/8/8/8/K1B5 w - - 0 1")
        assertFalse(engine.canPossiblyMate(PieceColor.WHITE))

        engine.loadFen("7k/8/8/8/8/8/8/KN1N4 w - - 0 1")
        assertTrue(engine.canPossiblyMate(PieceColor.WHITE))

        engine.loadFen("7k/8/8/8/8/8/6n1/K1B5 w - - 0 1")
        assertTrue(engine.canPossiblyMate(PieceColor.WHITE))
    }

    @Test
    fun threefoldRepetitionDetection() {
        // 1. Nf3 Nf6 2. Ng1 Ng8 3. Nf3 Nf6 4. Ng1 Ng8
        val moves = listOf(
            ChessPosition('g', 1) to ChessPosition('f', 3),
            ChessPosition('g', 8) to ChessPosition('f', 6),
            ChessPosition('f', 3) to ChessPosition('g', 1),
            ChessPosition('f', 6) to ChessPosition('g', 8),
            ChessPosition('g', 1) to ChessPosition('f', 3),
            ChessPosition('g', 8) to ChessPosition('f', 6),
            ChessPosition('f', 3) to ChessPosition('g', 1),
            ChessPosition('f', 6) to ChessPosition('g', 8)
        )
        for ((from, to) in moves) {
            engine.selectSquare(from)
            engine.moveSelectedTo(to)
        }

        assertEquals(GameResult.DRAW_THREEFOLD_REPETITION, engine.gameResult())
        assertTrue(engine.isGameOver())
    }

    @Test
    fun fiftyMoveRuleDetection() {
        // FEN with halfMoveCounter = 99: White Rook on c1 moves to c2
        engine.loadFen("k7/8/8/8/8/8/8/K1R5 w - - 99 50")

        engine.selectSquare(ChessPosition('c', 1))
        engine.moveSelectedTo(ChessPosition('c', 2))

        assertEquals(GameResult.DRAW_FIFTY_MOVE_RULE, engine.gameResult())
        assertTrue(engine.isGameOver())
    }

    @Test
    fun pinnedPieceCannotLeavePinLine() {
        // FEN: White King e1, White Rook e2, Black Rook e8
        engine.loadFen("4r3/8/8/8/8/8/4R3/4K3 w - - 0 1")

        val e2 = ChessPosition('e', 2)
        engine.selectSquare(e2)

        // Rook on e2 can move along e-file (capturing e8 or moving e3/e4), but CANNOT move off e-file (d2, f2, etc.)
        val destinations = engine.legalDestinations()
        assertTrue(destinations.contains(ChessPosition('e', 8)))
        assertFalse(destinations.contains(ChessPosition('d', 2)))
        assertFalse(destinations.contains(ChessPosition('f', 2)))
    }

    @Test
    fun escapingCheckMustResolveCheck() {
        // FEN: White King e1 in check from Black Rook e8; White Rook on a2 can block on e2 or King can move
        engine.loadFen("4r3/8/8/8/8/8/R7/4K3 w - - 0 1")

        assertTrue(engine.isInCheck())

        val a2 = ChessPosition('a', 2)
        engine.selectSquare(a2)
        val destinations = engine.legalDestinations()

        // Rook on a2 can ONLY move to e2 to block check
        assertEquals(setOf(ChessPosition('e', 2)), destinations)
    }

    @Test
    fun kingsideCastlingAndUndo() {
        // Clear rank 1 for White kingside castling: e1 (King), h1 (Rook)
        engine.loadFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")

        val e1 = ChessPosition('e', 1)
        val g1 = ChessPosition('g', 1)

        engine.selectSquare(e1)
        assertTrue(engine.legalDestinations().contains(g1))

        val castled = engine.moveSelectedTo(g1)
        assertTrue(castled)
        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), engine.pieceAt(g1))
        assertEquals(ChessPiece(PieceType.ROOK, PieceColor.WHITE), engine.pieceAt(ChessPosition('f', 1)))
        assertEquals(listOf("O-O"), engine.moveHistory())

        // Undo kingside castling
        engine.undo()
        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), engine.pieceAt(e1))
        assertEquals(ChessPiece(PieceType.ROOK, PieceColor.WHITE), engine.pieceAt(ChessPosition('h', 1)))
        assertNull(engine.pieceAt(g1))
        assertNull(engine.pieceAt(ChessPosition('f', 1)))
        assertTrue(engine.moveHistory().isEmpty())
    }

    @Test
    fun queensideCastlingAndUndo() {
        // Clear rank 1 for White queenside castling: e1 (King), a1 (Rook)
        engine.loadFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")

        val e1 = ChessPosition('e', 1)
        val c1 = ChessPosition('c', 1)

        engine.selectSquare(e1)
        assertTrue(engine.legalDestinations().contains(c1))

        val castled = engine.moveSelectedTo(c1)
        assertTrue(castled)
        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), engine.pieceAt(c1))
        assertEquals(ChessPiece(PieceType.ROOK, PieceColor.WHITE), engine.pieceAt(ChessPosition('d', 1)))
        assertEquals(listOf("O-O-O"), engine.moveHistory())

        // Undo queenside castling
        engine.undo()
        assertEquals(ChessPiece(PieceType.KING, PieceColor.WHITE), engine.pieceAt(e1))
        assertEquals(ChessPiece(PieceType.ROOK, PieceColor.WHITE), engine.pieceAt(ChessPosition('a', 1)))
        assertNull(engine.pieceAt(c1))
        assertNull(engine.pieceAt(ChessPosition('d', 1)))
        assertTrue(engine.moveHistory().isEmpty())
    }

    @Test
    fun castlingOutOfThroughAndIntoCheckForbidden() {
        // 1. Castling out of check
        engine.loadFen("4r3/8/8/8/8/8/8/R3K2R w KQ - 0 1") // King e1 in check from e8
        engine.selectSquare(ChessPosition('e', 1))
        assertFalse(engine.legalDestinations().contains(ChessPosition('g', 1)))
        assertFalse(engine.legalDestinations().contains(ChessPosition('c', 1)))

        // 2. Castling through check (f1 attacked by Black Bishop on a6)
        engine.loadFen("r3k2r/8/b7/8/8/8/8/R3K2R w KQkq - 0 1")
        engine.selectSquare(ChessPosition('e', 1))
        assertFalse(engine.legalDestinations().contains(ChessPosition('g', 1))) // f1 attacked

        // 3. Castling into check (g1 attacked by Black Rook on g8)
        engine.loadFen("6r1/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        engine.selectSquare(ChessPosition('e', 1))
        assertFalse(engine.legalDestinations().contains(ChessPosition('g', 1))) // g1 attacked
    }

    @Test
    fun enPassantExpiryAndUndo() {
        // 1. e4 a6 2. e5 d5 3. a3 (does not capture e.p.) 4. c5
        engine.selectSquare(ChessPosition('e', 2))
        engine.moveSelectedTo(ChessPosition('e', 4))
        engine.selectSquare(ChessPosition('a', 7))
        engine.moveSelectedTo(ChessPosition('a', 6))
        engine.selectSquare(ChessPosition('e', 4))
        engine.moveSelectedTo(ChessPosition('e', 5))
        engine.selectSquare(ChessPosition('d', 7))
        engine.moveSelectedTo(ChessPosition('d', 5))

        val e5 = ChessPosition('e', 5)
        val d6 = ChessPosition('d', 6)

        // En passant is available immediately after d7-d5
        engine.selectSquare(e5)
        assertTrue(engine.legalDestinations().contains(d6))

        // White plays another move (a2-a3) instead of e.p.
        engine.selectSquare(ChessPosition('a', 2))
        engine.moveSelectedTo(ChessPosition('a', 3))

        // Black plays h7-h6
        engine.selectSquare(ChessPosition('h', 7))
        engine.moveSelectedTo(ChessPosition('h', 6))

        // En passant opportunity on d6 has expired
        engine.selectSquare(e5)
        assertFalse(engine.legalDestinations().contains(d6))

        // Test Undo of en passant capture from the valid e.p. state
        engine.undo() // undo h6
        engine.undo() // undo a3
        engine.selectSquare(e5)
        engine.moveSelectedTo(d6) // e.p. executed!
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(d6))
        assertNull(engine.pieceAt(ChessPosition('d', 5)))

        engine.undo() // undo e.p. capture
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(e5))
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.BLACK), engine.pieceAt(ChessPosition('d', 5)))
        assertNull(engine.pieceAt(d6))
    }

    @Test
    fun promotionWithCaptureAndPendingState() {
        // FEN with white pawn on e7 and black rook on d8
        engine.loadFen("3r4/4P3/8/8/8/8/8/k6K w - - 0 1")
        val e7 = ChessPosition('e', 7)
        val d8 = ChessPosition('d', 8)

        engine.selectSquare(e7)
        val triggered = engine.moveSelectedTo(d8)
        assertTrue(triggered)

        val pending = engine.pendingPromotion()
        assertNotNull(pending)
        assertEquals(e7, pending?.from)
        assertEquals(d8, pending?.to)

        // Board is unchanged until piece is chosen (pawn still on e7, black rook still on d8)
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(e7))
        assertEquals(ChessPiece(PieceType.ROOK, PieceColor.BLACK), engine.pieceAt(d8))

        // Choose Queen promotion
        val promoted = engine.promotePending(PieceType.QUEEN)
        assertTrue(promoted)

        // Pending clears afterwards
        assertNull(engine.pendingPromotion())
        assertEquals(ChessPiece(PieceType.QUEEN, PieceColor.WHITE), engine.pieceAt(d8))
        assertEquals(listOf("exd8=Q"), engine.moveHistory())
    }

    @Test
    fun underpromotionAndBlackPromotionAndUndo() {
        // White underpromotion to Knight
        engine.loadFen("8/4P3/8/8/8/8/8/k6K w - - 0 1")
        val e7 = ChessPosition('e', 7)
        val e8 = ChessPosition('e', 8)

        engine.selectSquare(e7)
        engine.moveSelectedTo(e8)
        engine.promotePending(PieceType.KNIGHT)

        assertEquals(ChessPiece(PieceType.KNIGHT, PieceColor.WHITE), engine.pieceAt(e8))
        assertEquals(listOf("e8=N"), engine.moveHistory())

        // Undo White underpromotion
        engine.undo()
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(e7))
        assertNull(engine.pieceAt(e8))
        assertTrue(engine.moveHistory().isEmpty())

        // Black promotion to Queen
        engine.loadFen("k6K/8/8/8/8/8/4p3/8 b - - 0 1")
        val e2 = ChessPosition('e', 2)
        val e1 = ChessPosition('e', 1)

        engine.selectSquare(e2)
        engine.moveSelectedTo(e1)
        engine.promotePending(PieceType.QUEEN)

        assertEquals(ChessPiece(PieceType.QUEEN, PieceColor.BLACK), engine.pieceAt(e1))
        assertEquals(listOf("e1=Q"), engine.moveHistory())
    }

    @Test
    fun restartResetsBoard() {
        engine.selectSquare(ChessPosition('e', 2))
        engine.moveSelectedTo(ChessPosition('e', 4))
        assertEquals(1, engine.moveHistory().size)

        engine.restart()

        assertEquals(0, engine.moveHistory().size)
        assertEquals(PieceColor.WHITE, engine.sideToMove())
        assertEquals(ChessPiece(PieceType.PAWN, PieceColor.WHITE), engine.pieceAt(ChessPosition('e', 2)))
        assertNull(engine.pieceAt(ChessPosition('e', 4)))
    }

    @Test
    fun restoreAfterRecreatingViewModelModelHistory() {
        val savedStateHandle = androidx.lifecycle.SavedStateHandle()
        val timeSource = FakeMonotonicTimeSource()
        val vm1 = GameViewModel(savedStateHandle, timeSource)
        vm1.onSquareTapped(ChessPosition('e', 2))
        vm1.onSquareTapped(ChessPosition('e', 4))

        assertEquals(1, vm1.uiState.uciHistory.size)
        assertEquals("e2e4", vm1.uiState.uciHistory[0])

        val vm2 = GameViewModel(savedStateHandle, timeSource)
        assertEquals(1, vm2.uiState.uciHistory.size)
        assertEquals("e2e4", vm2.uiState.uciHistory[0])
        assertEquals(PieceColor.BLACK, vm2.uiState.sideToMove)
    }
}
