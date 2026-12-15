package com.example.khlink.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.khlink.presentation.auth.AuthScreen
import com.example.khlink.presentation.chat.ChatScreen
import com.example.khlink.presentation.main.MainScreen
import com.example.khlink.presentation.splash.SplashScreen

/**
 * Карта приложения.
 *
 * Переходы сделаны мягкими: новые экраны въезжают справа с лёгким fade,
 * возврат — обратным движением. Это даёт ощущение нативного мессенджера.
 */
@Composable
fun KhLinkNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = KhLinkRoutes.SPLASH,
        enterTransition = {
            fadeIn(tween(260)) + slideInHorizontally(tween(320)) { it / 8 }
        },
        exitTransition = {
            fadeOut(tween(180))
        },
        popEnterTransition = {
            fadeIn(tween(240)) + slideInHorizontally(tween(300)) { -it / 8 }
        },
        popExitTransition = {
            fadeOut(tween(180)) + slideOutHorizontally(tween(300)) { it / 8 }
        }
    ) {
        composable(KhLinkRoutes.SPLASH) {
            SplashScreen(
                onFinished = { authorized ->
                    val destination = if (authorized) {
                        KhLinkRoutes.MAIN
                    } else {
                        KhLinkRoutes.AUTH
                    }
                    navController.navigate(destination) {
                        popUpTo(KhLinkRoutes.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(KhLinkRoutes.AUTH) {
            AuthScreen(
                onAuthorized = {
                    navController.navigate(KhLinkRoutes.MAIN) {
                        popUpTo(KhLinkRoutes.AUTH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(KhLinkRoutes.MAIN) {
            MainScreen(
                onOpenChat = { chat ->
                    val title = chat.title.ifBlank {
                        chat.participants.firstOrNull()?.shownName.orEmpty()
                    }
                    val avatar = chat.avatarUrl
                        ?: chat.participants.firstOrNull()?.avatarUrl
                    navController.navigate(
                        KhLinkRoutes.chat(
                            chatId = chat.id,
                            title = title,
                            avatarUrl = avatar
                        )
                    )
                },
                onLoggedOut = {
                    navController.navigate(KhLinkRoutes.AUTH) {
                        popUpTo(KhLinkRoutes.MAIN) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = KhLinkRoutes.CHAT_PATTERN,
            arguments = listOf(
                navArgument("chatId") { type = NavType.StringType },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("avatar") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) {
            ChatScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
