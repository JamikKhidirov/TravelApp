package com.example.khlink.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.khlink.BuildConfig
import com.example.khlink.core.navigation.KhLinkRoutes
import com.example.khlink.core.network.KhLinkConfig
import com.example.khlink.feature.auth.AuthScreen
import com.example.khlink.feature.calls.CallScreen
import com.example.khlink.feature.chat.ChatScreen
import com.example.khlink.feature.profile.UserProfileScreen
import com.example.khlink.feature.splash.SplashScreen
import com.example.khlink.notifications.NotificationEntryPoint
import com.example.khlink.notifications.NotificationTarget
import com.example.khlink.presentation.main.MainScreen
import dagger.hilt.android.EntryPointAccessors

/**
 * Граф приложения.
 *
 * Переходы сделаны мягкими: лёгкий сдвиг + смена прозрачности и градиента,
 * возврат — зеркально. Состояние вкладок сохраняется между переходами.
 */
@Composable
fun KhLinkNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val notificationEntryPoint = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            NotificationEntryPoint::class.java
        )
    }
    val notificationRouter = remember { notificationEntryPoint.notificationRouter() }
    val notificationCenter = remember { notificationEntryPoint.notificationCenter() }
    val pendingTarget by notificationRouter.target.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(pendingTarget, currentRoute) {
        val target = pendingTarget ?: return@LaunchedEffect
        if (currentRoute == null ||
            currentRoute == KhLinkRoutes.SPLASH ||
            currentRoute == KhLinkRoutes.AUTH
        ) {
            return@LaunchedEffect
        }
        when (target) {
            is NotificationTarget.OpenChat -> {
                notificationCenter.onChatOpened(target.chatId)
                navController.navigate(
                    KhLinkRoutes.chat(
                        chatId = target.chatId,
                        title = target.title
                    )
                ) {
                    launchSingleTop = true
                }
            }

            is NotificationTarget.OpenCall -> {
                if (target.autoAnswer) {
                    notificationCenter.cancelCall(target.callId)
                }
                navController.navigate(
                    KhLinkRoutes.call(
                        callId = target.callId,
                        chatId = target.chatId,
                        video = target.video,
                        incoming = target.incoming,
                        autoAnswer = target.autoAnswer
                    )
                ) {
                    launchSingleTop = true
                }
            }
        }
        notificationRouter.consume(target)
    }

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
                // Входящий звонок из full-screen intent не ждёт анимацию сплэша.
                fastStart = pendingTarget is NotificationTarget.OpenCall,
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
                    notificationCenter.onChatOpened(chat.id)
                    navController.navigate(
                        KhLinkRoutes.chat(
                            chatId = chat.id,
                            title = title,
                            avatarUrl = avatar
                        )
                    )
                },
                onOpenCall = { launch ->
                    navController.navigate(
                        KhLinkRoutes.call(
                            callId = launch.callId,
                            chatId = launch.chatId,
                            video = launch.isVideo,
                            incoming = launch.isIncoming
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onOpenProfile = { userId ->
                    navController.navigate(KhLinkRoutes.userProfile(userId))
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
                onBack = { navController.popBackStack() },
                onOpenCall = { launch ->
                    navController.navigate(
                        KhLinkRoutes.call(
                            callId = launch.callId,
                            chatId = launch.chatId,
                            video = launch.isVideo,
                            incoming = launch.isIncoming
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onOpenProfile = { userId ->
                    navController.navigate(KhLinkRoutes.userProfile(userId))
                }
            )
        }

        composable(
            route = KhLinkRoutes.USER_PROFILE_PATTERN,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType }
            )
        ) {
            UserProfileScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = KhLinkRoutes.CALL_PATTERN,
            arguments = listOf(
                navArgument("callId") { type = NavType.StringType },
                navArgument("chatId") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("video") {
                    type = NavType.StringType
                    defaultValue = "false"
                },
                navArgument("incoming") {
                    type = NavType.StringType
                    defaultValue = "false"
                },
                navArgument("answer") {
                    type = NavType.StringType
                    defaultValue = "false"
                }
            )
        ) { entry ->
            val autoAnswer = entry.arguments?.getString("answer") == "true"
            val callIdArg = entry.arguments?.getString("callId").orEmpty()
            CallScreen(
                onClose = {
                    // Экран звонка закрыт (отклонили, завершили, ошибка) —
                    // снимаем уведомление и останавливаем рингтон.
                    if (callIdArg.isNotBlank()) notificationCenter.cancelCall(callIdArg)
                    navController.popBackStack()
                },
                autoAnswer = autoAnswer,
                onAnswered = {
                    if (callIdArg.isNotBlank()) notificationCenter.cancelCall(callIdArg)
                }
            )
        }
    }
}
