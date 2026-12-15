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
import com.example.khlink.BuildConfig
import com.example.khlink.core.navigation.KhLinkRoutes
import com.example.khlink.core.network.KhLinkConfig
import com.example.khlink.feature.auth.AuthScreen
import com.example.khlink.feature.chat.ChatScreen
import com.example.khlink.feature.splash.SplashScreen
import com.example.khlink.presentation.main.MainScreen

/**
 * Граф приложения.
 *
 * Переходы сделаны мягкими: лёгкий сдвиг + смена прозрачности и градиента,
 * возврат — зеркально. Состояние вкладок сохраняется между переходами.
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
                versionName = BuildConfig.VERSION_NAME,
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
                versionName = BuildConfig.VERSION_NAME,
                serverUrl = KhLinkConfig.baseUrl,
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
