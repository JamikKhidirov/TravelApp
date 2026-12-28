package com.example.gotravel

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.gotravel.common.GotravelDeepLink
import com.example.gotravel.common.GotravelTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * ОТДЕЛЬНАЯ АКТИВИТИ мини-приложения GoTravel.
 *
 * Доступна из лончера как самостоятельное приложение (своя иконка и splash)
 * и открывается из TravelApp. Внутри — своя тема, свой NavHost и нижняя
 * навигация. Крестик X на главном экране фичи вызывает finish() и возвращает
 * пользователя в основное приложение.
 *
 * Ссылки-приглашения (https://gotravel.app/... и gotravel://...) открывают
 * нужный экран: маршрут разбирается из Intent и передаётся в NavGraph.
 */
@AndroidEntryPoint
class GotravelActivity : ComponentActivity() {

    private var pendingRoute by mutableStateOf<GotravelRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            pendingRoute = parseIncomingRoute(intent)
        }

        setContent {
            GotravelTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GotravelNavGraph(
                        onClose = { finish() },
                        deepLink = pendingRoute,
                        onDeepLinkConsumed = { pendingRoute = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIncomingRoute(intent)?.let { pendingRoute = it }
    }

    private fun parseIncomingRoute(intent: Intent?): GotravelRoute? {
        if (intent == null || intent.action != Intent.ACTION_VIEW) return null
        return GotravelDeepLink.parse(intent.data)
    }
}
