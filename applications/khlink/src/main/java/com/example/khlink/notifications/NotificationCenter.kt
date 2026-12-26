package com.example.khlink.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.khlink.R
import com.example.khlink.core.domain.realtime.RealtimeEvent
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.MarkChatReadUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Локальный центр уведомлений.
 *
 * Слушает глобальный [RealtimeService] (WebSocket) на уровне приложения и показывает:
 * - уведомление о новом сообщении с быстрым ответом (RemoteInput) и действием «Прочитано»;
 * - уведомление о входящем звонке с действиями «Ответить» / «Отклонить»;
 * - снимает уведомление звонка при `call.ended`.
 *
 * Дедупликация: сервер может прислать и `message.new`, и `notification` для одного
 * и того же сообщения — уведомление показывается один раз по `messageId`.
 */
@Singleton
class NotificationCenter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val realtimeService: RealtimeService,
    private val authRepository: AuthRepository,
    private val markChatReadUseCase: MarkChatReadUseCase
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)

    private val seenMessages = object : LinkedHashMap<String, Long>(128, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > MAX_SEEN_MESSAGES
    }
    private val seenLock = Any()

    /** Запускается один раз из [com.example.khlink.KhLinkApplication]. */
    fun start() {
        if (!started.compareAndSet(false, true)) return
        KhNotificationChannels.ensureCreated(context)
        scope.launch {
            realtimeService.events.collect { event ->
                runCatching { handleEvent(event) }
            }
        }
    }

    /** Пользователь открыл чат — снимаем уведомление и помечаем чат прочитанным. */
    fun onChatOpened(chatId: String) {
        cancelChat(chatId)
        scope.launch {
            runCatching { markChatReadUseCase(chatId) }
        }
    }

    /** Снимает уведомление о звонке (открыт экран звонка, ответили или отклонили). */
    fun cancelCall(callId: String) {
        val tag = NotificationActions.callTag(callId)
        NotificationManagerCompat.from(context).cancel(tag, NotificationActions.notificationId(tag))
    }

    fun cancelChat(chatId: String) {
        val tag = NotificationActions.messageTag(chatId)
        NotificationManagerCompat.from(context).cancel(tag, NotificationActions.notificationId(tag))
    }

    private fun handleEvent(event: RealtimeEvent) {
        val type = event.type.lowercase()
        if (type != "message.new" && type != "notification" &&
            type != "call.started" && type != "call.ended"
        ) {
            return
        }
        val parsed = NotificationPayloadParser.parse(
            type = type,
            payload = event.payload,
            fallbackChatId = event.chatId,
            fallbackMessageId = event.messageId,
            fallbackCallId = event.callId
        ) ?: return

        when (parsed) {
            is ParsedNotification.Message -> handleMessage(parsed)
            is ParsedNotification.CallStarted -> handleCallStarted(parsed)
            is ParsedNotification.CallEnded -> parsed.callId?.let(::cancelCall)
        }
    }

    private fun handleMessage(message: ParsedNotification.Message) {
        val selfId = authRepository.currentUserId.value
        if (message.senderId != null && selfId != null && message.senderId == selfId) return
        if (message.chatId.isBlank()) return
        val messageId = message.messageId
        if (!messageId.isNullOrBlank() && !markSeen(messageId)) return
        showMessageNotification(message)
    }

    private fun handleCallStarted(call: ParsedNotification.CallStarted) {
        val selfId = authRepository.currentUserId.value
        if (selfId != null &&
            (call.initiatorId == selfId || call.userId == selfId)
        ) {
            return
        }
        if (!canPostNotifications()) return
        showCallNotification(call)
    }

    private fun markSeen(messageId: String): Boolean = synchronized(seenLock) {
        val now = SystemClock.elapsedRealtime()
        val iterator = seenMessages.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value > SEEN_TTL_MS) {
                iterator.remove()
            } else {
                break
            }
        }
        if (seenMessages.containsKey(messageId)) return false
        seenMessages[messageId] = now
        true
    }

    private fun showMessageNotification(message: ParsedNotification.Message) {
        if (!canPostNotifications()) return
        val chatId = message.chatId
        val title = message.title?.takeIf { it.isNotBlank() } ?: "Новое сообщение"
        val body = message.body.takeIf { it.isNotBlank() } ?: "Новое сообщение"
        val tag = NotificationActions.messageTag(chatId)
        val id = NotificationActions.notificationId(tag)

        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            NotificationDeepLinks.chatIntent(context, chatId, title),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteInput = RemoteInput.Builder(NotificationActions.KEY_REPLY)
            .setLabel("Быстрый ответ")
            .build()
        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActions.ACTION_REPLY
            putExtra(NotificationActions.EXTRA_CHAT_ID, chatId)
            putExtra(NotificationActions.EXTRA_NOTIFICATION_TAG, tag)
            putExtra(NotificationActions.EXTRA_NOTIFICATION_ID, id)
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stat_send,
            "Ответить",
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActions.ACTION_MARK_READ
            putExtra(NotificationActions.EXTRA_CHAT_ID, chatId)
            putExtra(NotificationActions.EXTRA_NOTIFICATION_TAG, tag)
            putExtra(NotificationActions.EXTRA_NOTIFICATION_ID, id)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            id + 1,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stat_check,
            "Прочитано",
            markReadPendingIntent
        ).build()

        val notification = NotificationCompat.Builder(context, KhNotificationChannels.MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setContentIntent(contentIntent)
            .addAction(replyAction)
            .addAction(markReadAction)
            .build()

        notifySafe(tag, id, notification)
    }

    private fun showCallNotification(call: ParsedNotification.CallStarted) {
        val callId = call.callId
        val tag = NotificationActions.callTag(callId)
        val id = NotificationActions.notificationId(tag)
        val title = if (call.video) "Входящий видеозвонок" else "Входящий звонок"
        val text = "Нажмите, чтобы ответить"

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            id,
            NotificationDeepLinks.callIntent(
                context = context,
                callId = callId,
                chatId = call.chatId,
                video = call.video,
                incoming = true,
                autoAnswer = false
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerPendingIntent = PendingIntent.getActivity(
            context,
            id + 1,
            NotificationDeepLinks.callIntent(
                context = context,
                callId = callId,
                chatId = call.chatId,
                video = call.video,
                incoming = true,
                autoAnswer = true
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActions.ACTION_DECLINE_CALL
            putExtra(NotificationActions.EXTRA_CALL_ID, callId)
            putExtra(NotificationActions.EXTRA_NOTIFICATION_TAG, tag)
            putExtra(NotificationActions.EXTRA_NOTIFICATION_ID, id)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            id + 2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, KhNotificationChannels.CALLS)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(true)
            .setContentIntent(contentPendingIntent)
            .addAction(R.drawable.ic_stat_call, "Ответить", answerPendingIntent)
            .addAction(R.drawable.ic_stat_call_end, "Отклонить", declinePendingIntent)

        if (canUseFullScreenIntent()) {
            builder.setFullScreenIntent(contentPendingIntent, true)
        }

        notifySafe(tag, id, builder.build())
    }

    private fun notifySafe(tag: String, id: Int, notification: Notification) {
        if (!canPostNotifications()) return
        runCatching {
            NotificationManagerCompat.from(context).notify(tag, id, notification)
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun canUseFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return manager.canUseFullScreenIntent()
    }

    private companion object {
        const val MAX_SEEN_MESSAGES = 300
        const val SEEN_TTL_MS = 3 * 60 * 1000L
    }
}
