package com.example.khlink.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.khlink.core.common.CallNotificationPermissions

/** Каналы уведомлений приложения (Android 8+). */
object KhNotificationChannels {
    const val MESSAGES = "khlink_messages"
    const val CALLS = CallNotificationPermissions.CALL_CHANNEL_ID

    /** Паттерн вибрации звонка для Android 7 (на 8+ вибрацией управляет канал). */
    val CALL_VIBRATION_PATTERN = longArrayOf(0L, 1000L, 1000L, 1000L)

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val messages = NotificationChannel(
            MESSAGES,
            "Сообщения",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления о новых сообщениях и быстрый ответ"
            enableVibration(true)
            setShowBadge(true)
        }

        val calls = NotificationChannel(
            CALLS,
            "Звонки",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Входящие аудио- и видеозвонки на весь экран"
            enableVibration(true)
            vibrationPattern = CALL_VIBRATION_PATTERN
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            val ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            if (ringtone != null) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                setSound(ringtone, attrs)
            }
        }

        manager.createNotificationChannels(listOf(messages, calls))
    }
}
