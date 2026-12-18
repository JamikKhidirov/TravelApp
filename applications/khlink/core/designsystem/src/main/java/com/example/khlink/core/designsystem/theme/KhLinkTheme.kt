package com.example.khlink.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val KhLinkLight = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E5FF),
    onPrimaryContainer = Color(0xFF21156B),
    secondary = Cyan,
    onSecondary = Color(0xFF00282A),
    secondaryContainer = Color(0xFFC9FBFD),
    onSecondaryContainer = Color(0xFF00383A),
    tertiary = Pink,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE1E9),
    onTertiaryContainer = Color(0xFF5B0F26),
    background = Paper,
    onBackground = Ink,
    surface = CardLight,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFEDFF),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFB9B5D6),
    outlineVariant = LineLight,
    error = Color(0xFFD92D4B),
    onError = Color.White,
    errorContainer = Color(0xFFFFDDE3),
    onErrorContainer = Color(0xFF5C0014)
)

private val KhLinkDark = darkColorScheme(
    primary = VioletSoft,
    onPrimary = Color(0xFF22136E),
    primaryContainer = Color(0xFF332A73),
    onPrimaryContainer = Color(0xFFE5E1FF),
    secondary = CyanBright,
    onSecondary = Color(0xFF00363A),
    secondaryContainer = Color(0xFF00545A),
    onSecondaryContainer = Color(0xFFC9FBFD),
    tertiary = Color(0xFFFF9DB8),
    onTertiary = Color(0xFF5B0F26),
    tertiaryContainer = Color(0xFF7A2340),
    onTertiaryContainer = Color(0xFFFFE1E9),
    background = Night,
    onBackground = MoonText,
    surface = NightSurface,
    onSurface = MoonText,
    surfaceVariant = NightCard,
    onSurfaceVariant = MoonSoft,
    outline = Color(0xFF4A456B),
    outlineVariant = NightLine,
    error = Color(0xFFFF8FA3),
    onError = Color(0xFF5C0014),
    errorContainer = Color(0xFF8A1B33),
    onErrorContainer = Color(0xFFFFDDE3)
)

private val KhLinkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun KhLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KhLinkDark else KhLinkLight
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KhLinkTypography,
        shapes = KhLinkShapes,
        content = content
    )
}
