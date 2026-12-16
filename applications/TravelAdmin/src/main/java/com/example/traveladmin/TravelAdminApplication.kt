package com.example.traveladmin

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Приложение для операторов/спецслужб.
 *
 * Отдельный APK (applicationId = com.example.traveladmin), чтобы админский
 * контур нельзя было открыть из клиентского приложения для туристов.
 * Использует тот же сетевой слой GoTravel (core:network), но вкладки и UI —
 * только административные.
 */
@HiltAndroidApp
class TravelAdminApplication : Application()
