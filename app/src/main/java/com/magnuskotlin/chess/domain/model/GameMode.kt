package com.magnuskotlin.chess.domain.model

import com.magnuskotlin.chess.chess.model.PieceColor

enum class GameMode {
    LOCAL_TWO_PLAYER,
    PLAYER_VS_COMPUTER
}

enum class ComputerColorChoice {
    WHITE,
    BLACK,
    RANDOM
}

enum class ComputerStrength(
    val uciSkillLevel: Int,
    val searchTimeMillis: Long
) {
    EASY(2, 250),
    MEDIUM(10, 700),
    HARD(20, 1_500)
}

data class GameSetup(
    val timeControl: TimeControl,
    val gameMode: GameMode = GameMode.LOCAL_TWO_PLAYER,
    val playerColor: PieceColor = PieceColor.WHITE,
    val computerStrength: ComputerStrength = ComputerStrength.MEDIUM
)
