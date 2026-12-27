package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.Screen
import com.example.ui.screens.AppLauncherScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodingAssistantScreen
import com.example.ui.screens.DeviceToolsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YouTubeMusicScreen
import com.example.ui.theme.RaniAiTheme
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.viewmodel.AppLauncherViewModel
import com.example.ui.viewmodel.CodingViewModel
import com.example.ui.viewmodel.RaniViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RaniAiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = RaniDarkBackground
                ) {
                    RaniAppNavigation()
                }
            }
        }
    }
}

@Composable
fun RaniAppNavigation() {
    val navController = rememberNavController()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    androidx.compose.runtime.DisposableEffect(navController) {
        val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, _, _ ->
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }

    val raniViewModel: RaniViewModel = viewModel()
    val codingViewModel: CodingViewModel = viewModel()
    val appLauncherViewModel: AppLauncherViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Screen.Chat.route,
        enterTransition = { fadeIn(animationSpec = tween(250)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(250)) },
        exitTransition = { fadeOut(animationSpec = tween(200)) },
        popEnterTransition = { fadeIn(animationSpec = tween(250)) },
        popExitTransition = { fadeOut(animationSpec = tween(200)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(250)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = raniViewModel,
                onNavigate = { screen -> navController.navigate(screen.route) }
            )
        }

        composable(Screen.Chat.route) {
            ChatScreen(
                viewModel = raniViewModel,
                onNavigate = { screen -> navController.navigate(screen.route) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AppLauncher.route) {
            AppLauncherScreen(
                viewModel = appLauncherViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.YouTubeMusic.route) {
            YouTubeMusicScreen(
                viewModel = raniViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.CodingAssistant.route) {
            CodingAssistantScreen(
                viewModel = codingViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.DeviceTools.route) {
            DeviceToolsScreen(
                viewModel = raniViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = raniViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.History.route) {
            HistoryScreen(
                raniViewModel = raniViewModel,
                codingViewModel = codingViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.SmartHome.route) {
            com.example.ui.screens.SmartHomeDevicesScreen(
                viewModel = raniViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
