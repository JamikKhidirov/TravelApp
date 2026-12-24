package com.example.khlink.core.common

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/** Чего не хватает приложению, чтобы входящий звонок открывался на весь экран. */
enum class CallNotificationIssue {
    /** Выключены уведомления приложения (или не выдано разрешение POST_NOTIFICATIONS). */
    NOTIFICATIONS_DISABLED,

    /** Канал «Звонки» приглушён/выключен — система не поднимет уведомление на весь экран. */
    CALL_CHANNEL_DISABLED,

    /** Android 14+: не выдано разрешение «Полноэкранные уведомления». */
    FULL_SCREEN_DENIED
}

/**
 * Проверки и переходы в системные настройки для полноэкранных входящих звонков.
 *
 * Почему это нужно:
 * - с Android 13 без POST_NOTIFICATIONS уведомление о звонке вообще не показывается;
 * - полноэкранный intent срабатывает только для канала высокой важности (IMPORTANCE_HIGH);
 * - с Android 14 приложению нужно отдельное разрешение «Полноэкранные уведомления»
 *   (USE_FULL_SCREEN_INTENT), иначе система заменит его обычным heads-up уведомлением.
 */
object CallNotificationPermissions {

    /** Идентификатор канала уведомлений о звонках (android: NotificationChannel). */
    const val CALL_CHANNEL_ID = "khlink_calls"

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = notificationManager(context) ?: return false
        return manager.areNotificationsEnabled()
    }

    fun isCallChannelHigh(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = notificationManager(context) ?: return false
        val channel = manager.getNotificationChannel(CALL_CHANNEL_ID) ?: return true
        return channel.importance >= NotificationManager.IMPORTANCE_HIGH
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = notificationManager(context) ?: return false
        return manager.canUseFullScreenIntent()
    }

    /** Первая по важности проблема, из-за которой звонок не откроется на весь экран. */
    fun firstIssue(context: Context): CallNotificationIssue? = when {
        !canPostNotifications(context) -> CallNotificationIssue.NOTIFICATIONS_DISABLED
        !isCallChannelHigh(context) -> CallNotificationIssue.CALL_CHANNEL_DISABLED
        !canUseFullScreenIntent(context) -> CallNotificationIssue.FULL_SCREEN_DENIED
        else -> null
    }

    fun title(issue: CallNotificationIssue): String = when (issue) {
        CallNotificationIssue.NOTIFICATIONS_DISABLED -> "Уведомления о звонках выключены"
        CallNotificationIssue.CALL_CHANNEL_DISABLED -> "Канал «Звонки» приглушён"
        CallNotificationIssue.FULL_SCREEN_DENIED -> "Разрешите полноэкранные звонки"
    }

    fun description(issue: CallNotificationIssue): String = when (issue) {
        CallNotificationIssue.NOTIFICATIONS_DISABLED ->
            "Разрешите уведомления, иначе входящий звонок не покажется."

        CallNotificationIssue.CALL_CHANNEL_DISABLED ->
            "Включите канал «Звонки» и высокую важность, чтобы звонок будил экран."

        CallNotificationIssue.FULL_SCREEN_DENIED ->
            "Разрешите полноэкранные уведомления, чтобы звонок открывался поверх блокировки, как в WhatsApp."
    }

    /**
     * Открывает нужный системный экран настроек. Возвращает false, если ни один
     * из вариантов не удалось запустить на этом устройстве/OEM-прошивке.
     */
    fun openSettings(context: Context, issue: CallNotificationIssue): Boolean {
        for (intent in settingsIntents(context, issue)) {
            val started = runCatching { context.startActivity(intent) }.isSuccess
            if (started) return true
        }
        return false
    }

    private fun notificationManager(context: Context): NotificationManager? =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private fun settingsIntents(context: Context, issue: CallNotificationIssue): List<Intent> {
        val packageUri = Uri.parse("package:${context.packageName}")
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val appNotifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return when (issue) {
            CallNotificationIssue.NOTIFICATIONS_DISABLED -> listOf(appNotifications, appDetails)

            CallNotificationIssue.CALL_CHANNEL_DISABLED -> listOf(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, CALL_CHANNEL_ID)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                appNotifications,
                appDetails
            )

            CallNotificationIssue.FULL_SCREEN_DENIED -> buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    add(
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                add(appNotifications)
                add(appDetails)
            }
        }
    }
}
