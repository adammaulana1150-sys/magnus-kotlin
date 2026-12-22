package com.magnuskotlin.chess.presentation.viewmodel

import androidx.lifecycle.ViewModel

data class HomeUiState(
    val appName: String = "Magnus Kotlin"
)

class HomeViewModel : ViewModel() {
    val uiState = HomeUiState()
}
