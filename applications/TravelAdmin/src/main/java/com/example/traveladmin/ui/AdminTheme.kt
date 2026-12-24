package com.example.traveladmin.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * Тёмная «операторская» тема админ-приложения:
 * высокий контраст, зелёный акцент для статусов, красный — для ошибок.
 */
private val AdminColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF04140A),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF04121A),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF1A1300),
    background = Color(0xFF0B0F14),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF111821),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF1B2430),
    onSurfaceVariant = Color(0xFF9AA7B4),
    error = Color(0xFFF87171),
    onError = Color(0xFF1A0505),
    errorContainer = Color(0xFF3F1414),
    onErrorContainer = Color(0xFFFECACA),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1F2A37)
)

@Composable
fun AdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminColorScheme,
        typography = Typography(),
        content = content
    )
}
