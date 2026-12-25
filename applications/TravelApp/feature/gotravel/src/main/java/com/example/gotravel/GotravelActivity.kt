package com.example.gotravel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.gotravel.common.GotravelTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * ОТДЕЛЬНАЯ АКТИВИТИ мини-приложения GoTravel.
 *
 * Доступна из лончера как самостоятельное приложение (своя иконка и splash)
 * и открывается из TravelApp. Внутри — своя тема, свой NavHost и нижняя
 * навигация. Крестик X на главном экране фичи вызывает finish() и возвращает
 * пользователя в основное приложение.
 */
@AndroidEntryPoint
class GotravelActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GotravelTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GotravelNavGraph(onClose = { finish() })
                }
            }
        }
    }
}
