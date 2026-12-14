package com.example.khlink.core.config

import com.example.khlink.BuildConfig

/**
 * Единственное место, где живёт адрес khLink API.
 *
 * Переопределяется из Gradle:
 *   ./gradlew :applications:khlink:assembleDebug -Pkhlink.baseUrl=http://10.0.2.2:8080/
 */
object KhLinkConfig {
    val baseUrl: String = BuildConfig.KH_LINK_BASE_URL
}
