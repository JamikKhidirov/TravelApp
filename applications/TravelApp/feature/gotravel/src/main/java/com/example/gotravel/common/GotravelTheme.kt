package com.example.gotravel.common

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Визуальная система GoTravel в стиле современных travel-сервисов
 * (Ozon Travel): чистый белый/светло-серый фон, электрик-синий акцент,
 * мягкие пастельные плитки категорий, карточки с тонкой обводкой.
 */

/**
 * Акценты GoTravel. Значения зависят от темы: в светлой — насыщенные
 * оттенки на пастельных подложках, в тёмной — более светлые тона на
 * глубоких тонированных подложках, чтобы иконки, бейджи и плитки
 * оставались читаемыми.
 */
object GotravelAccents {
    val Blue: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF8AB4FF) else Color(0xFF005BFF)
    val BlueSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF14294D) else Color(0xFFE5EEFF)

    val Pink: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFFFF8CC4) else Color(0xFFF1117E)
    val PinkSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF3A1A30) else Color(0xFFFFE4F0)

    val Violet: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFFBCADFF) else Color(0xFF6B4EFF)
    val VioletSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF272152) else Color(0xFFECE8FF)

    val Green: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF4ADE9C) else Color(0xFF12B76A)
    val GreenSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF123328) else Color(0xFFE3F8EE)

    val Amber: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFFFFBE5C) else Color(0xFFF79009)
    val AmberSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF3A2B14) else Color(0xFFFFF2DC)

    val Teal: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF4FD8DC) else Color(0xFF0BA5A8)
    val TealSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF0F3136) else Color(0xFFDDF6F5)

    val Star: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFFFFC83D) else Color(0xFFFFB800)

    val SuccessSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF123328) else Color(0xFFE3F8EE)
    val WarningSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF3A2B14) else Color(0xFFFFF2DC)
    val DangerSoft: Color
        @Composable get() = if (isSystemInDarkTheme()) Color(0xFF3A1B1A) else Color(0xFFFEECEB)
}

private val GotravelLight = lightColorScheme(
    primary = Color(0xFF005BFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5EEFF),
    onPrimaryContainer = Color(0xFF003A9B),
    secondary = Color(0xFFF1117E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE4F0),
    onSecondaryContainer = Color(0xFF8A0B48),
    tertiary = Color(0xFF6B4EFF),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECE8FF),
    onTertiaryContainer = Color(0xFF33218C),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFEEF1F6),
    onSurfaceVariant = Color(0xFF667085),
    surfaceTint = Color(0xFF005BFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = Color(0xFFF5F6FA),
    surfaceContainerHigh = Color(0xFFEEF1F6),
    surfaceContainerHighest = Color(0xFFE4E8F0),
    outline = Color(0xFF98A2B3),
    outlineVariant = Color(0xFFE4E7EC),
    error = Color(0xFFD92D20),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEECEB),
    onErrorContainer = Color(0xFF7A1A12),
    inverseSurface = Color(0xFF1D2939),
    inverseOnSurface = Color(0xFFF2F4F7),
    inversePrimary = Color(0xFF9DBFFF),
    scrim = Color(0xFF000000)
)

private val GotravelDark = darkColorScheme(
    primary = Color(0xFF7AA7FF),
    onPrimary = Color(0xFF00276B),
    primaryContainer = Color(0xFF003A9B),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFFF7AB8),
    onSecondary = Color(0xFF5E0031),
    secondaryContainer = Color(0xFF8A0B48),
    onSecondaryContainer = Color(0xFFFFD9EA),
    tertiary = Color(0xFFB3A1FF),
    onTertiary = Color(0xFF2B1A75),
    tertiaryContainer = Color(0xFF3A2A8F),
    onTertiaryContainer = Color(0xFFE7E0FF),
    background = Color(0xFF0C111D),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF131A26),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF1D2635),
    onSurfaceVariant = Color(0xFF9AA4B5),
    surfaceTint = Color(0xFF7AA7FF),
    surfaceContainerLowest = Color(0xFF0C111D),
    surfaceContainerLow = Color(0xFF131A26),
    surfaceContainer = Color(0xFF161E2C),
    surfaceContainerHigh = Color(0xFF1D2635),
    surfaceContainerHighest = Color(0xFF263042),
    outline = Color(0xFF4A5568),
    outlineVariant = Color(0xFF2A3444),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFF2F4F7),
    inverseOnSurface = Color(0xFF1D2939),
    inversePrimary = Color(0xFF005BFF),
    scrim = Color(0xFF000000)
)

private val GotravelTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    ),
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 21.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

private val GotravelShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GotravelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) GotravelDark else GotravelLight,
        typography = GotravelTypography,
        shapes = GotravelShapes,
        content = content
    )
}
