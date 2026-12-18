package com.example.khlink.core.media.waveform

import java.util.Random

/**
 * Преобразование амплитуд записи в набор столбиков для отрисовки волны
 * и детерминированная fallback-волна для чужих сообщений (бэкенд не хранит waveform).
 */
object VoiceWaveformGenerator {

    const val DEFAULT_BARS = 48

    fun normalize(samples: List<Float>, bars: Int = DEFAULT_BARS): List<Float> {
        if (bars <= 0) return emptyList()
        if (samples.isEmpty()) return List(bars) { MIN_AMPLITUDE }

        val cleaned = samples.map { it.coerceIn(0f, 1f) }
        val result = List(bars) { index ->
            val start = ((index.toFloat() / bars) * cleaned.size)
                .toInt()
                .coerceIn(0, cleaned.lastIndex)
            val end = (((index + 1).toFloat() / bars) * cleaned.size)
                .toInt()
                .coerceIn(start + 1, cleaned.size)
            val slice = cleaned.subList(start, end)
            val average = slice.average().toFloat()
            val peak = slice.maxOrNull() ?: average
            peak * 0.55f + average * 0.45f
        }
        val max = result.maxOrNull() ?: 0f
        if (max <= 0.01f) return List(bars) { MIN_AMPLITUDE }
        return result.map { (it / max).coerceIn(MIN_AMPLITUDE, 1f) }
    }

    fun fallback(seed: String, bars: Int = DEFAULT_BARS): List<Float> {
        if (bars <= 0) return emptyList()
        val random = Random(seed.hashCode().toLong() * 31L + bars)
        val values = ArrayList<Float>(bars)
        var previous = 0.45f
        repeat(bars) {
            val target = 0.22f + random.nextFloat() * 0.78f
            previous = (previous * 0.42f + target * 0.58f).coerceIn(MIN_AMPLITUDE, 1f)
            values += previous
        }
        return values
    }

    private const val MIN_AMPLITUDE = 0.12f
}
