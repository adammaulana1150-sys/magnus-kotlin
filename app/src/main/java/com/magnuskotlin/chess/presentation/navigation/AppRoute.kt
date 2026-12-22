package com.magnuskotlin.chess.presentation.navigation

import com.magnuskotlin.chess.domain.model.TimeControl
import com.magnuskotlin.chess.domain.model.GameSetup

enum class AppRoute(val route: String) {
    Home("home"),
    TimeControl("time-control"),
    Play("play/{startingTimeMillis}/{incrementMillis}/{gameMode}/{playerColor}/{computerStrength}"),
    Settings("settings")

    ;

    companion object {
        const val ARG_STARTING_TIME_MILLIS = "startingTimeMillis"
        const val ARG_INCREMENT_MILLIS = "incrementMillis"
        const val ARG_GAME_MODE = "gameMode"
        const val ARG_PLAYER_COLOR = "playerColor"
        const val ARG_COMPUTER_STRENGTH = "computerStrength"

        fun playRoute(timeControl: TimeControl): String =
            playRoute(GameSetup(timeControl))

        fun playRoute(setup: GameSetup): String =
            "play/${setup.timeControl.startingTimeMillis}/${setup.timeControl.incrementMillis}" +
                "/${setup.gameMode.name}/${setup.playerColor.name}/${setup.computerStrength.name}"
    }
}
