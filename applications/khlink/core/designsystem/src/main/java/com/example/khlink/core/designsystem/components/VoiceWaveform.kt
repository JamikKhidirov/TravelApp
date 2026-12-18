package com.example.khlink.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Волна голосового сообщения на Compose Canvas.
 *
 * [amplitudes] — нормализованные значения 0..1; если список пуст, рисуется
 * базовый ровный ряд. Полоски левее [progress] окрашиваются в [playedColor].
 */
@Composable
fun KhVoiceWaveform(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    playedColor: Color = Color.White,
    trackColor: Color = Color.White.copy(alpha = 0.38f),
    onSeek: ((Float) -> Unit)? = null
) {
    val bars = remember(amplitudes) {
        if (amplitudes.isEmpty()) List(32) { 0.28f } else amplitudes
    }
    val interactionModifier = if (onSeek != null) {
        Modifier.pointerInput(onSeek) {
            detectTapGestures { offset ->
                val fraction = if (size.width > 0) offset.x / size.width.toFloat() else 0f
                onSeek(fraction.coerceIn(0f, 1f))
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .then(interactionModifier)
            .width(156.dp)
            .height(30.dp)
    ) {
        val widthPx = size.width
        val heightPx = size.height
        if (widthPx <= 0f || heightPx <= 0f || bars.isEmpty()) return@Canvas

        val slot = widthPx / bars.size
        val barWidth = max(slot * 0.55f, 1.5f)
        val centerY = heightPx / 2f
        val playedWidth = widthPx * progress.coerceIn(0f, 1f)

        bars.forEachIndexed { index, raw ->
            val amplitude = raw.coerceIn(0f, 1f)
            val barHeight = heightPx * (0.16f + 0.82f * amplitude)
            val left = index * slot + (slot - barWidth) / 2f
            val barCenter = left + barWidth / 2f
            val color = if (barCenter <= playedWidth) playedColor else trackColor
            drawRoundRect(
                color = color,
                topLeft = Offset(left, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Live-волна во время записи: последние амплитуды прижаты к правому краю,
 * чтобы новые столбики «набегали» как в WhatsApp.
 */
@Composable
fun KhLiveVoiceWaveform(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = Color.White
) {
    val bars = remember(amplitudes) {
        val maxBars = 28
        val base = List(maxBars) { 0.14f }
        if (amplitudes.isEmpty()) {
            base
        } else {
            val tail = amplitudes.takeLast(maxBars)
            base.drop(tail.size) + tail
        }
    }
    KhVoiceWaveform(
        amplitudes = bars,
        modifier = modifier,
        progress = 1f,
        playedColor = color,
        trackColor = color.copy(alpha = 0.28f)
    )
}
