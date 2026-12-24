package com.example.khlink.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import com.example.khlink.R
import com.example.khlink.core.common.CallNotificationPermissions
import com.example.khlink.core.common.dataOrNull
import com.example.khlink.core.domain.realtime.RealtimeEvent
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.GetCallUseCase
import com.example.khlink.core.domain.usecase.MarkChatReadUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Локальный центр уведомлений.
 *
 * Слушает глобальный [RealtimeService] (WebSocket) на уровне приложения и показывает:
 * - уведомление о новом сообщении с быстрым ответом (RemoteInput) и действием «Прочитано»;
 * - полноэкранное уведомление о входящем звонке (CallStyle + full-screen intent)
 *   с действиями «Ответить» / «Отклонить»;
 * - снимает уведомление звонка при `call.ended`, открытии экрана звонка или отклонении.
 *
 * Дедупликация: сервер может прислать и `message.new`, и `notification` для одного
 * и того же сообщения — уведомление показывается один раз по `messageId`.
 * Для звонков после закрытия/завершения id запоминается, чтобы повторный
 * `call.started` при переподключении WS не запускал звонок и рингтон заново.
 */
@Singleton
class NotificationCenter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val realtimeService: RealtimeService,
    private val authRepository: AuthRepository,
    private val markChatReadUseCase: MarkChatReadUseCase,
    private val getCallUseCase: GetCallUseCase
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)

    private val seenMessages = object : LinkedHashMap<String, Long>(128, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > MAX_SEEN_MESSAGES
    }
    private val seenLock = Any()

    private val suppressedCalls = object : LinkedHashMap<String, Long>(32, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > MAX_SUPPRESSED_CALLS
    }
    private val suppressedCallsLock = Any()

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

    /**
     * Снимает уведомление о звонке и подавляет повторный показ этого же звонка:
     * экран звонка открыт, пользователь ответил/отклонил или звонок завершился.
     */
    fun cancelCall(callId: String) {
        suppressCall(callId)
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
        if (selfId != null && (call.initiatorId == selfId || call.userId == selfId)) return
        if (isCallSuppressed(call.callId)) return
        if (!canPostNotifications()) return
        showCallNotification(call)
        if (call.callerName.isNullOrBlank()) {
            scope.launch { enrichCallNotification(call) }
        }
    }

    /**
     * В событии `call.started` сервер обычно не присылает имя звонящего.
     * Догружаем запись звонка (GET /calls/{id}) и обновляем уведомление с именем,
     * чтобы на экране блокировки было видно, кто звонит.
     */
    private suspend fun enrichCallNotification(call: ParsedNotification.CallStarted) {
        val record = runCatching { getCallUseCase(call.callId) }.getOrNull()?.dataOrNull() ?: return
        if (record.status.equals("ended", ignoreCase = true) ||
            record.status.equals("missed", ignoreCase = true)
        ) {
            cancelCall(call.callId)
            return
        }
        if (isCallSuppressed(call.callId)) return
        val name = record.peerName.trim()
            .takeIf { it.isNotEmpty() && it != "Собеседник" }
            ?: return
        showCallNotification(
            call.copy(
                callerName = name,
                video = call.video || record.isVideo
            )
        )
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

    private fun suppressCall(callId: String) = synchronized(suppressedCallsLock) {
        val now = SystemClock.elapsedRealtime()
        val iterator = suppressedCalls.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value > SUPPRESSED_CALL_TTL_MS) {
                iterator.remove()
            } else {
                break
            }
        }
        suppressedCalls.remove(callId)
        suppressedCalls[callId] = now
    }

    private fun isCallSuppressed(callId: String): Boolean = synchronized(suppressedCallsLock) {
        val timestamp = suppressedCalls[callId] ?: return@synchronized false
        if (SystemClock.elapsedRealtime() - timestamp > SUPPRESSED_CALL_TTL_MS) {
            suppressedCalls.remove(callId)
            false
        } else {
            true
        }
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
        val callerName = call.callerName?.trim()?.takeIf { it.isNotEmpty() } ?: "Входящий звонок"
        val kind = if (call.video) "Входящий видеозвонок" else "Входящий звонок"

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

        val caller = Person.Builder()
            .setName(callerName)
            .setImportant(true)
            .setKey(call.initiatorId ?: callId)
            .build()

        // CallStyle сам добавляет системные кнопки «Ответить»/«Отклонить»
        // (на Android 12+ — в стиле системного звонка, на старых версиях — обычными action).
        val callStyle = NotificationCompat.CallStyle
            .forIncomingCall(caller, declinePendingIntent, answerPendingIntent)
            .setIsVideo(call.video)

        val builder = NotificationCompat.Builder(context, KhNotificationChannels.CALLS)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setStyle(callStyle)
            .setContentTitle(callerName)
            .setContentText(kind)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(true)
            // Первый показ звонка будит и звонит, обновление (например, с именем
            // звонящего) не должно повторно запускать рингтон и full-screen intent.
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setContentIntent(contentPendingIntent)
            // Всегда выставляем full-screen intent: на Android 14+ без разрешения
            // система сама аккуратно заменит его на heads-up уведомление.
            .setFullScreenIntent(contentPendingIntent, true)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            if (ringtone != null) {
                builder.setSound(ringtone)
            }
            builder.setVibrate(KhNotificationChannels.CALL_VIBRATION_PATTERN)
        }

        notifySafe(tag, id, builder.build())
    }

    private fun notifySafe(tag: String, id: Int, notification: Notification) {
        if (!canPostNotifications()) return
        runCatching {
            NotificationManagerCompat.from(context).notify(tag, id, notification)
        }
    }

    private fun canPostNotifications(): Boolean =
        CallNotificationPermissions.canPostNotifications(context)

    private companion object {
        const val MAX_SEEN_MESSAGES = 300
        const val SEEN_TTL_MS = 3 * 60 * 1000L
        const val MAX_SUPPRESSED_CALLS = 64
        const val SUPPRESSED_CALL_TTL_MS = 5 * 60 * 1000L
    }
}
