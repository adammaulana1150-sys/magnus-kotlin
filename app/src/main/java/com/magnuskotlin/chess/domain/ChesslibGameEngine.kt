package com.magnuskotlin.chess.domain

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move
import com.github.bhlangonijr.chesslib.move.MoveList
import com.magnuskotlin.chess.chess.model.ChessPiece
import com.magnuskotlin.chess.chess.model.ChessPosition
import com.magnuskotlin.chess.chess.model.PieceColor
import com.magnuskotlin.chess.chess.model.PieceType
import com.magnuskotlin.chess.domain.model.GameResult
import com.magnuskotlin.chess.domain.model.PendingPromotion

/**
 * chesslib-backed implementation of [GameEngine]. It is the only class in the
 * app that imports chesslib; UI and ViewModel depend on [GameEngine] and the
 * app's own models only.
 */
class ChesslibGameEngine : GameEngine {

    private var board = Board()
    private var selectedSquare: Square? = null
    private var pending: PendingPromotion? = null
    private var moves = MoveList()
    private val repetitionKeys = mutableListOf<Long>()

    init {
        repetitionKeys.add(board.zobristKey)
    }

    override fun pieceAt(position: ChessPosition): ChessPiece? {
        val piece = board.getPiece(squareOf(position))
        return if (piece == Piece.NONE) null else toAppPiece(piece)
    }

    override fun sideToMove(): PieceColor = when (board.sideToMove) {
        Side.WHITE -> PieceColor.WHITE
        Side.BLACK -> PieceColor.BLACK
        else -> PieceColor.WHITE
    }

    override fun selectedSquare(): ChessPosition? = selectedSquare?.let { positionOf(it) }

    override fun legalDestinations(): Set<ChessPosition> {
        if (pending != null || selectedSquare == null) return emptySet()
        val from = selectedSquare!!
        return board.legalMoves()
            .filter { it.from == from }
            .map { positionOf(it.to) }
            .toSet()
    }

    override fun pendingPromotion(): PendingPromotion? = pending

    override fun isInCheck(): Boolean = board.isKingAttacked

    override fun canPossiblyMate(color: PieceColor): Boolean {
        val attackingSide = sideOf(color)
        val defendingSide = if (attackingSide == Side.WHITE) Side.BLACK else Side.WHITE
        val attackingBishops = pieceLocations(attackingSide, com.github.bhlangonijr.chesslib.PieceType.BISHOP)
        val attackingKnights = pieceLocations(attackingSide, com.github.bhlangonijr.chesslib.PieceType.KNIGHT)
        val attackingMinorCount = attackingBishops.size + attackingKnights.size

        if (hasPieceType(attackingSide, com.github.bhlangonijr.chesslib.PieceType.PAWN) ||
            hasPieceType(attackingSide, com.github.bhlangonijr.chesslib.PieceType.ROOK) ||
            hasPieceType(attackingSide, com.github.bhlangonijr.chesslib.PieceType.QUEEN)
        ) {
            return true
        }
        if (attackingMinorCount == 0) return false
        if (attackingKnights.size >= 2 ||
            (attackingBishops.isNotEmpty() && attackingKnights.isNotEmpty()) ||
            attackingBishops.map { it.isLightSquare }.toSet().size > 1
        ) {
            return true
        }

        val defendingNonKingCount = listOf(
            com.github.bhlangonijr.chesslib.PieceType.PAWN,
            com.github.bhlangonijr.chesslib.PieceType.KNIGHT,
            com.github.bhlangonijr.chesslib.PieceType.BISHOP,
            com.github.bhlangonijr.chesslib.PieceType.ROOK,
            com.github.bhlangonijr.chesslib.PieceType.QUEEN
        ).sumOf { type -> pieceLocations(defendingSide, type).size }
        if (defendingNonKingCount == 0) return false

        val allBishops = pieceLocations(Side.WHITE, com.github.bhlangonijr.chesslib.PieceType.BISHOP) +
            pieceLocations(Side.BLACK, com.github.bhlangonijr.chesslib.PieceType.BISHOP)
        val onlyBishopsOnOneColor = allBishops.isNotEmpty() &&
            allBishops.map { it.isLightSquare }.toSet().size == 1 &&
            listOf(Side.WHITE, Side.BLACK).all { side ->
                !hasPieceType(side, com.github.bhlangonijr.chesslib.PieceType.PAWN) &&
                    !hasPieceType(side, com.github.bhlangonijr.chesslib.PieceType.KNIGHT) &&
                    !hasPieceType(side, com.github.bhlangonijr.chesslib.PieceType.ROOK) &&
                    !hasPieceType(side, com.github.bhlangonijr.chesslib.PieceType.QUEEN)
            }
        return !onlyBishopsOnOneColor
    }

    override fun isGameOver(): Boolean = gameResult() != GameResult.IN_PROGRESS

    override fun gameResult(): GameResult {
        if (board.isMated) {
            return if (board.sideToMove == Side.WHITE) {
                GameResult.BLACK_WON_BY_CHECKMATE
            } else {
                GameResult.WHITE_WON_BY_CHECKMATE
            }
        }
        if (board.isStaleMate) return GameResult.STALEMATE
        if (isThreefoldRepetition() || board.isRepetition) return GameResult.DRAW_THREEFOLD_REPETITION
        if (isFiftyMoveRule()) return GameResult.DRAW_FIFTY_MOVE_RULE
        if (board.isInsufficientMaterial) return GameResult.DRAW_INSUFFICIENT_MATERIAL

        return GameResult.IN_PROGRESS
    }

    override fun moveHistory(): List<String> {
        return if (moves.isEmpty()) emptyList() else moves.toSanArray().toList()
    }

    override fun getUciHistory(): List<String> = moves.map { it.toString() }

    override fun playUci(uci: String): Boolean {
        if (uci.length < 4) return false
        val from = Square.valueOf(uci.substring(0, 2).uppercase())
        val to = Square.valueOf(uci.substring(2, 4).uppercase())
        val promotionChar = if (uci.length >= 5) uci[4].uppercaseChar() else null
        val promotion = promotionChar?.let {
            val side = board.sideToMove
            val pt = when (it) {
                'Q' -> com.github.bhlangonijr.chesslib.PieceType.QUEEN
                'R' -> com.github.bhlangonijr.chesslib.PieceType.ROOK
                'B' -> com.github.bhlangonijr.chesslib.PieceType.BISHOP
                'N' -> com.github.bhlangonijr.chesslib.PieceType.KNIGHT
                else -> com.github.bhlangonijr.chesslib.PieceType.QUEEN
            }
            Piece.make(side, pt)
        } ?: Piece.NONE

        val legal = board.legalMoves().firstOrNull { candidate ->
            candidate.from == from && candidate.to == to && (promotion == Piece.NONE || candidate.promotion == promotion)
        } ?: return false

        return execute(legal)
    }

    override fun selectSquare(position: ChessPosition) {
        if (isGameOver() || pending != null) return
        val square = squareOf(position)
        if (selectedSquare == square) {
            selectedSquare = null
            return
        }
        val piece = board.getPiece(square)
        if (piece == Piece.NONE || piece.pieceSide != board.sideToMove) {
            selectedSquare = null
            return
        }
        selectedSquare = square
    }

    override fun moveSelectedTo(to: ChessPosition): Boolean {
        val currentSelected = selectedSquare
        if (isGameOver() || currentSelected == null || pending != null) return false
        val toSquare = squareOf(to)
        val legalMoves = board.legalMoves()
        val legal = legalMoves.firstOrNull { candidate ->
            candidate.from == currentSelected && candidate.to == toSquare
        } ?: return false

        if (isPromotion(currentSelected, toSquare)) {
            pending = PendingPromotion(positionOf(currentSelected), positionOf(toSquare))
            return true
        }
        return execute(legal)
    }

    override fun promotePending(pieceType: PieceType): Boolean {
        val pendingMove = pending ?: return false
        val side = board.sideToMove
        val promotionPiece = Piece.make(side, toLibraryPieceType(pieceType))
        val fromSquare = squareOf(pendingMove.from)
        val toSquare = squareOf(pendingMove.to)

        val legal = board.legalMoves().firstOrNull { candidate ->
            candidate.from == fromSquare && candidate.to == toSquare && candidate.promotion == promotionPiece
        } ?: return false

        return execute(legal)
    }

    override fun undo() {
        if (pending != null) {
            pending = null
            return
        }
        if (moves.isEmpty()) return
        board.undoMove()
        moves.removeAt(moves.size - 1)
        repetitionKeys.removeAt(repetitionKeys.size - 1)
        selectedSquare = null
        pending = null
    }

    override fun restart() {
        board = Board()
        selectedSquare = null
        pending = null
        moves = MoveList()
        repetitionKeys.clear()
        repetitionKeys.add(board.zobristKey)
    }

    /**
     * Test-only helper to load a FEN position into the board.
     */
    fun loadFen(fen: String) {
        board = Board()
        board.loadFromFen(fen)
        selectedSquare = null
        pending = null
        moves = MoveList(fen)
        repetitionKeys.clear()
        repetitionKeys.add(board.zobristKey)
    }

    private fun execute(move: Move): Boolean {
        board.doMove(move)
        moves.add(move)
        repetitionKeys.add(board.zobristKey)
        selectedSquare = null
        pending = null
        return true
    }

    private fun isPromotion(from: Square, to: Square): Boolean {
        val piece = board.getPiece(from)
        if (piece.pieceType != com.github.bhlangonijr.chesslib.PieceType.PAWN) return false
        val rank = rankOf(to)
        return if (piece.pieceSide == Side.WHITE) rank == 8 else rank == 1
    }

    private fun isFiftyMoveRule(): Boolean = board.halfMoveCounter >= 100

    private fun isThreefoldRepetition(): Boolean {
        val key = board.zobristKey
        return repetitionKeys.count { it == key } >= 3
    }

    private fun squareOf(position: ChessPosition): Square =
        Square.valueOf("${position.file.uppercaseChar()}${position.rank}")

    private fun pieceLocations(
        side: Side,
        pieceType: com.github.bhlangonijr.chesslib.PieceType
    ): List<Square> = board.getPieceLocation(Piece.make(side, pieceType))

    private fun hasPieceType(side: Side, pieceType: com.github.bhlangonijr.chesslib.PieceType): Boolean =
        pieceLocations(side, pieceType).isNotEmpty()

    private fun sideOf(color: PieceColor): Side =
        if (color == PieceColor.WHITE) Side.WHITE else Side.BLACK

    private fun positionOf(square: Square): ChessPosition {
        val name = square.value()
        return ChessPosition(name[0].lowercaseChar(), name.substring(1).toInt())
    }

    private fun rankOf(square: Square): Int = positionOf(square).rank

    private fun toAppPiece(piece: Piece): ChessPiece =
        ChessPiece(toAppPieceType(piece.pieceType), toAppColor(piece.pieceSide))

    private fun toAppColor(side: Side): PieceColor = when (side) {
        Side.WHITE -> PieceColor.WHITE
        Side.BLACK -> PieceColor.BLACK
        else -> PieceColor.WHITE
    }

    private fun toAppPieceType(type: com.github.bhlangonijr.chesslib.PieceType): PieceType =
        when (type) {
            com.github.bhlangonijr.chesslib.PieceType.KING -> PieceType.KING
            com.github.bhlangonijr.chesslib.PieceType.QUEEN -> PieceType.QUEEN
            com.github.bhlangonijr.chesslib.PieceType.ROOK -> PieceType.ROOK
            com.github.bhlangonijr.chesslib.PieceType.BISHOP -> PieceType.BISHOP
            com.github.bhlangonijr.chesslib.PieceType.KNIGHT -> PieceType.KNIGHT
            com.github.bhlangonijr.chesslib.PieceType.PAWN -> PieceType.PAWN
            else -> PieceType.PAWN
        }

    private fun toLibraryPieceType(type: PieceType): com.github.bhlangonijr.chesslib.PieceType =
        when (type) {
            PieceType.KING -> com.github.bhlangonijr.chesslib.PieceType.KING
            PieceType.QUEEN -> com.github.bhlangonijr.chesslib.PieceType.QUEEN
            PieceType.ROOK -> com.github.bhlangonijr.chesslib.PieceType.ROOK
            PieceType.BISHOP -> com.github.bhlangonijr.chesslib.PieceType.BISHOP
            PieceType.KNIGHT -> com.github.bhlangonijr.chesslib.PieceType.KNIGHT
            PieceType.PAWN -> com.github.bhlangonijr.chesslib.PieceType.PAWN
        }
}
