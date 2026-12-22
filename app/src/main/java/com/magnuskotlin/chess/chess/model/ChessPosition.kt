package com.magnuskotlin.chess.chess.model

data class ChessPosition(
    val file: Char,
    val rank: Int
) {
    init {
        require(file in 'a'..'h') { "File must be between 'a' and 'h'." }
        require(rank in 1..8) { "Rank must be between 1 and 8." }
    }

    val notation: String
        get() = "$file$rank"

    val isDarkSquare: Boolean
        get() = (file - 'a' + rank) % 2 == 1
}
