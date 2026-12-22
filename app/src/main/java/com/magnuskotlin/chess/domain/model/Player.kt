package com.magnuskotlin.chess.domain.model

import com.magnuskotlin.chess.chess.model.PieceColor

data class Player(
    val name: String,
    val color: PieceColor
)
