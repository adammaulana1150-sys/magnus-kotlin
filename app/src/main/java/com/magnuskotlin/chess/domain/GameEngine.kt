package com.magnuskotlin.chess.domain

import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.domain.model.PendingPromotion

/**
 * Domain interface for chess game logic. The only implementation allowed to
 * import chesslib is [ChesslibGameEngine]; the UI and ViewModel depend solely
 * on this interface and on the app's own models.
 */
interface GameEngine {

    /** The piece on [position], or null if the square is empty. */
    fun pieceAt(position: ChessPosition): ChessPiece?

    /** The colour of the side to move. */
    fun sideToMove(): PieceColor

    /** The currently selected square, or null if nothing is selected. */
    fun selectedSquare(): ChessPosition?

    /**
     * The legal destination squares for the piece on the selected square.
     * Empty when nothing is selected (or while a promotion is pending).
     */
    fun legalDestinations(): Set<ChessPosition>

    /** A promotion awaiting the player's piece choice, or null. */
    fun pendingPromotion(): PendingPromotion?

    /** Select or deselect [position]. Only the side to move may select its own pieces. */
    fun selectSquare(position: ChessPosition)

    /**
     * Move the selected piece to [to]. Returns true when a move (or the start of
     * a promotion) was registered; false for illegal taps. After the game ends
     * this returns false until [undo] or [restart].
     */
    fun moveSelectedTo(to: ChessPosition): Boolean

    /** Complete a pending promotion with [pieceType]. Returns false when no promotion is pending. */
    fun promotePending(pieceType: PieceType): Boolean

    /** Revert the last move. Cancels a pending promotion when one is open. */
    fun undo()

    /** Reset the game to the starting position. */
    fun restart()

    /** True once the game has reached a terminal position. */
    fun isGameOver(): Boolean

    /** The current [GameResult], [IN_PROGRESS][GameResult.IN_PROGRESS] while playing. */
    fun gameResult(): GameResult

    /** True when the side to move's king is currently under attack. */
    fun isInCheck(): Boolean

    /** True when [color] can deliver checkmate with the current material. */
    fun canPossiblyMate(color: PieceColor): Boolean

    /** Move history in SAN notation, oldest first. */
    fun moveHistory(): List<String>

    /** Move history in UCI notation, oldest first. */
    fun getUciHistory(): List<String>

    /** Applies a legal UCI move through this engine's rules. */
    fun playUci(uci: String): Boolean
}
