package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.GameViewModel
import com.example.ui.board.GameScreen
import com.example.ui.customization.CustomizationScreen
import com.example.ui.menu.HomeMenuScreen
import com.example.ui.multiplayer.BluetoothLobbyScreen
import com.example.ui.music.MusicScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.stats.StatsProfileScreen
import com.example.ui.theme.BackgammonTheme

object Routes {
    const val HOME = "home"
    const val GAME = "game"
    const val BLUETOOTH = "bluetooth"
    const val CUSTOMIZATION = "customization"
    const val MUSIC = "music"
    const val STATS = "stats"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = AppContainer(applicationContext)
        enableEdgeToEdge()

        setContent {
            BackgammonTheme(darkTheme = true) {
                val vm: GameViewModel = viewModel(factory = remember { GameViewModel.Factory(appContainer) })
                val navController = rememberNavController()
                val haptics = LocalHapticFeedback.current

                LaunchedEffect(Unit) {
                    vm.hapticTrigger.collect { level ->
                        val type = if (level >= 2) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        haptics.performHapticFeedback(type)
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() }
                ) {
                    composable(Routes.HOME) {
                        HomeMenuScreen(
                            viewModel = vm,
                            onStartGame = { navController.navigate(Routes.GAME) },
                            onOpenBluetooth = { navController.navigate(Routes.BLUETOOTH) },
                            onOpenCustomization = { navController.navigate(Routes.CUSTOMIZATION) },
                            onOpenMusic = { navController.navigate(Routes.MUSIC) },
                            onOpenStats = { navController.navigate(Routes.STATS) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                        )
                    }
                    composable(Routes.GAME) {
                        GameScreen(
                            viewModel = vm,
                            onBackToMenu = { navController.popBackStack(Routes.HOME, inclusive = false) },
                            onOpenMusicLounge = { navController.navigate(Routes.MUSIC) }
                        )
                    }
                    composable(Routes.BLUETOOTH) {
                        BluetoothLobbyScreen(
                            viewModel = vm,
                            container = appContainer,
                            onMatchStarted = { navController.navigate(Routes.GAME) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.CUSTOMIZATION) {
                        CustomizationScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.MUSIC) {
                        MusicScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.STATS) {
                        StatsProfileScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            appContainer.release()
        }
    }
}
