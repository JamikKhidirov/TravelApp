package com.example.gotravel.common

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * Тема мини-приложения GoTravel.
 *
 * Отдельная от основного TravelApp: у фичи своя активити и свой характер —
 * «морской» бирюзовый + тёплый коралловый градиент.
 */
private val GotravelLight = lightColorScheme(
    primary = Color(0xFF0F8F8B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F1EE),
    onPrimaryContainer = Color(0xFF063B39),
    secondary = Color(0xFFFF6B5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD5),
    onSecondaryContainer = Color(0xFF5C1510),
    tertiary = Color(0xFF3B6FE0),
    background = Color(0xFFF7FAFA),
    onBackground = Color(0xFF101A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101A1A),
    surfaceVariant = Color(0xFFE6EFEE),
    onSurfaceVariant = Color(0xFF51605F),
    outline = Color(0xFF8FA3A1),
    outlineVariant = Color(0xFFD3E0DF),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val GotravelDark = darkColorScheme(
    primary = Color(0xFF6FE0DA),
    onPrimary = Color(0xFF00312F),
    primaryContainer = Color(0xFF0B4B48),
    onPrimaryContainer = Color(0xFFB8F1EE),
    secondary = Color(0xFFFFB4AB),
    onSecondary = Color(0xFF561E18),
    secondaryContainer = Color(0xFF7A2A22),
    onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFFA8C4FF),
    background = Color(0xFF0B1212),
    onBackground = Color(0xFFE3EDEC),
    surface = Color(0xFF121B1B),
    onSurface = Color(0xFFE3EDEC),
    surfaceVariant = Color(0xFF203030),
    onSurfaceVariant = Color(0xFFA7BAB8),
    outline = Color(0xFF4E6362),
    outlineVariant = Color(0xFF2C3D3C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun GotravelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) GotravelDark else GotravelLight,
        content = content
    )
}
