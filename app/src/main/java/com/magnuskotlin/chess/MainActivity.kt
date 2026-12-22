package com.magnuskotlin.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.magnuskotlin.chess.presentation.navigation.AppRoute
import com.magnuskotlin.chess.presentation.components.DeveloperAttribution
import com.magnuskotlin.chess.data.computer.StockfishEngineProcess
import com.magnuskotlin.chess.presentation.screens.GameScreen
import com.magnuskotlin.chess.presentation.screens.HomeScreen
import com.magnuskotlin.chess.presentation.screens.SettingsScreen
import com.magnuskotlin.chess.presentation.screens.TimeControlScreen
import com.magnuskotlin.chess.presentation.theme.MagnusKotlinTheme
import com.magnuskotlin.chess.core.settings.AppSettings
import com.magnuskotlin.chess.domain.computer.ComputerOpponent
import com.magnuskotlin.chess.data.local.AppSettingsRepository
import com.magnuskotlin.chess.data.local.SharedPreferencesSettingsStorage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsRepository = AppSettingsRepository(
            SharedPreferencesSettingsStorage(applicationContext)
        )
        setContent {
            var appSettings by remember { mutableStateOf(settingsRepository.load()) }
            MagnusKotlinTheme {
                MagnusKotlinApp(
                    appSettings = appSettings,
                    onSettingsChanged = { updated ->
                        settingsRepository.save(updated)
                        appSettings = updated
                    }
                )
            }
        }
    }
}

@Composable
private fun MagnusKotlinApp(
    appSettings: AppSettings,
    onSettingsChanged: (AppSettings) -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current.applicationContext
    val computerEngineAvailable = remember(context) {
        StockfishEngineProcess.isAvailable(context)
    }
    val computerOpponentFactory: () -> ComputerOpponent = remember(context) {
        { StockfishEngineProcess.open(context) }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = { DeveloperAttribution() }
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Home.route,
            modifier = Modifier.padding(contentPadding)
        ) {
            composable(AppRoute.Home.route) {
                HomeScreen(
                    onPlay = { navController.navigate(AppRoute.TimeControl.route) },
                    onSettings = { navController.navigate(AppRoute.Settings.route) }
                )
            }
            composable(AppRoute.TimeControl.route) {
                TimeControlScreen(
                    onBack = { navController.popBackStack() },
                    computerEngineAvailable = computerEngineAvailable,
                    onStartGame = { setup ->
                        navController.navigate(AppRoute.playRoute(setup))
                    }
                )
            }
            composable(
                route = AppRoute.Play.route,
                arguments = listOf(
                    navArgument(AppRoute.ARG_STARTING_TIME_MILLIS) { type = NavType.LongType },
                    navArgument(AppRoute.ARG_INCREMENT_MILLIS) { type = NavType.LongType },
                    navArgument(AppRoute.ARG_GAME_MODE) { type = NavType.StringType },
                    navArgument(AppRoute.ARG_PLAYER_COLOR) { type = NavType.StringType },
                    navArgument(AppRoute.ARG_COMPUTER_STRENGTH) { type = NavType.StringType }
                )
            ) {
                GameScreen(
                    onBack = {
                        navController.popBackStack(AppRoute.Home.route, inclusive = false)
                    },
                    appSettings = appSettings,
                    computerOpponentFactory = computerOpponentFactory
                )
            }
            composable(AppRoute.Settings.route) {
                SettingsScreen(
                    settings = appSettings,
                    onSettingsChanged = onSettingsChanged,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
