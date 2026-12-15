package com.example.khlink.core.designsystem.components

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.widget.ProgressBar
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Места, где классический View реально удобнее Compose:
 *  - нативный ProgressBar (крутилка) для кнопок/сплэша;
 *  - кастомный waveform для голосовых сообщений.
 */

@Composable
fun KhProgressBar(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    color: Color = Color.White
) {
    AndroidView(
        factory = { context ->
            ProgressBar(context).apply {
                isIndeterminate = true
                indeterminateTintList = ColorStateList.valueOf(color.toArgb())
            }
        },
        update = { view ->
            view.indeterminateTintList = ColorStateList.valueOf(color.toArgb())
        },
        modifier = modifier.size(size)
    )
}

@Composable
fun KhProgressBarThemed(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    KhProgressBar(
        modifier = modifier,
        size = size,
        color = MaterialTheme.colorScheme.primary
    )
}

/**
 * Нативная волна для голосового сообщения: полоски, прогресс проигрывания.
 * Compose-версия того же требует Canvas на каждый кадр — View здесь проще
 * и дешевле.
 */
class VoiceWaveformView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = android.graphics.Color.WHITE
    }

    private val bars = floatArrayOf(
        0.35f, 0.60f, 0.90f, 0.50f, 0.75f, 1.00f, 0.55f, 0.80f,
        0.40f, 0.65f, 0.95f, 0.50f, 0.70f, 0.45f, 0.85f, 0.60f,
        0.35f, 0.90f, 0.55f, 0.75f, 0.40f, 0.65f
    )

    private var progress = 0f

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    fun setTint(color: Int) {
        paint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val widthPx = width.toFloat()
        val heightPx = height.toFloat()
        if (widthPx <= 0f || heightPx <= 0f) return

        val slot = widthPx / bars.size
        val barWidth = slot * 0.52f
        val centerY = heightPx / 2f

        bars.forEachIndexed { index, amplitude ->
            val x = index * slot + (slot - barWidth) / 2f
            val barHeight = heightPx * (0.18f + 0.78f * amplitude)
            val played = widthPx > 0 && x <= widthPx * progress
            paint.alpha = if (played) 255 else 95
            canvas.drawRoundRect(
                x,
                centerY - barHeight / 2f,
                x + barWidth,
                centerY + barHeight / 2f,
                barWidth / 2f,
                barWidth / 2f,
                paint
            )
        }
    }
}

@Composable
fun KhVoiceWaveform(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White
) {
    AndroidView(
        factory = { context -> VoiceWaveformView(context) },
        update = { view ->
            view.setTint(color.toArgb())
            view.setProgress(progress)
        },
        modifier = modifier
    )
}
