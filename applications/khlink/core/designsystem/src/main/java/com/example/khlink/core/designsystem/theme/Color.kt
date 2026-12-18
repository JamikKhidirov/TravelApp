package com.example.khlink.core.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/*
 * Палитра khLink.
 *
 * Характер бренда: глубокий фиолетовый + электрический циан + тёплый розовый.
 * Градиенты используются в шапках, кнопках, баблах исходящих сообщений
 * и в анимированном сплэше.
 */

val Violet = Color(0xFF6C5CE7)
val VioletDeep = Color(0xFF4A3AFF)
val VioletSoft = Color(0xFFA99BFF)
val Cyan = Color(0xFF00C2C7)
val CyanBright = Color(0xFF00E5EA)
val Pink = Color(0xFFFF5C8A)
val Peach = Color(0xFFFF9A62)
val Blue = Color(0xFF3B82F6)

val Ink = Color(0xFF14122B)
val InkSoft = Color(0xFF6B6885)
val Paper = Color(0xFFF6F5FF)
val CardLight = Color(0xFFFFFFFF)
val LineLight = Color(0xFFE8E5FA)

val Night = Color(0xFF0B0A16)
val NightSurface = Color(0xFF141222)
val NightCard = Color(0xFF1B1830)
val NightLine = Color(0xFF2A2645)
val MoonText = Color(0xFFF1EFFF)
val MoonSoft = Color(0xFFA9A5C8)

/**
 * Градиенты бренда. Держим их в одном месте, чтобы экраны не разъезжались
 * по оттенкам.
 */
object KhLinkGradients {

    val aurora: List<Color> = listOf(VioletDeep, Color(0xFF7C4DFF), Cyan)

    val primary: List<Color> = listOf(Violet, Color(0xFF8B5CF6))

    val sunset: List<Color> = listOf(Pink, Peach)

    val ocean: List<Color> = listOf(Cyan, Blue)

    val bubbleOut: List<Color> = listOf(Violet, Color(0xFF8B5CF6))

    val bubbleOutAlt: List<Color> = listOf(Color(0xFF4A3AFF), Color(0xFF7C4DFF))

    fun auroraBrush() = Brush.linearGradient(aurora)

    fun primaryBrush() = Brush.linearGradient(primary)

    fun sunsetBrush() = Brush.linearGradient(sunset)

    fun oceanBrush() = Brush.linearGradient(ocean)

    fun bubbleOutBrush() = Brush.linearGradient(bubbleOut)
}
