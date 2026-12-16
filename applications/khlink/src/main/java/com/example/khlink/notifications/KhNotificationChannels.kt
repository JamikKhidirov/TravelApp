package com.example.khlink.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

/** Каналы уведомлений приложения (Android 8+). */
object KhNotificationChannels {
    const val MESSAGES = "khlink_messages"
    const val CALLS = "khlink_calls"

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
            description = "Входящие аудио- и видеозвонки"
            enableVibration(true)
            enableLights(true)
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
