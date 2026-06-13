package com.antiscroll.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.antiscroll.app.ui.screens.*
import com.antiscroll.app.viewmodel.MainViewModel

sealed class Screen(val route: String) {
    object Splash    : Screen("splash")
    object Home      : Screen("home")
    object Motivation: Screen("motivation")
    object Analytics : Screen("analytics")
    object Settings  : Screen("settings")
    object Feedback  : Screen("feedback")
}

@Composable
fun AntiScrollNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController  = navController,
        startDestination = Screen.Splash.route,
        enterTransition  = { fadeIn(tween(350)) },
        exitTransition   = { fadeOut(tween(350)) }
    ) {
        composable(Screen.Splash.route) {
            SplashScreen {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            }
        }
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel             = viewModel,
                onNavigateToMotivation = { navController.navigate(Screen.Motivation.route) },
                onNavigateToAnalytics  = { navController.navigate(Screen.Analytics.route) },
                onNavigateToSettings   = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.Motivation.route) {
            MotivationScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Analytics.route) {
            AnalyticsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel            = viewModel,
                onBack               = { navController.popBackStack() },
                onNavigateToFeedback = { navController.navigate(Screen.Feedback.route) }
            )
        }
        composable(Screen.Feedback.route) {
            FeedbackScreen(onBack = { navController.popBackStack() })
        }
    }
}
