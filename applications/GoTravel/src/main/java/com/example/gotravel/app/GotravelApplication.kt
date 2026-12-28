package com.example.gotravel.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application самостоятельного приложения GoTravel.
 *
 * Инициализирует Hilt-граф, в который попадают модули из
 * `:applications:TravelApp:core:network` и `:applications:TravelApp:feature:gotravel`.
 */
@HiltAndroidApp
class GotravelApplication : Application()
