package com.example.khlink.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.khlink.core.common.KhResult
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Обрабатывает действия из уведомлений:
 * - быстрый ответ на сообщение (RemoteInput) через SendMessageUseCase;
 * - «Прочитано» через MarkChatReadUseCase;
 * - «Отклонить» входящий звонок через EndCallUseCase (best-effort, сервер может вернуть 403).
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            NotificationEntryPoint::class.java
        )
        val pendingResult = goAsync()
        val tag = intent.getStringExtra(NotificationActions.EXTRA_NOTIFICATION_TAG)
        val id = intent.getIntExtra(NotificationActions.EXTRA_NOTIFICATION_ID, 0)
        val manager = NotificationManagerCompat.from(appContext)

        receiverScope.launch {
            try {
                when (intent.action) {
                    NotificationActions.ACTION_REPLY -> handleReply(
                        intent = intent,
                        entryPoint = entryPoint,
                        manager = manager,
                        tag = tag,
                        id = id
                    )

                    NotificationActions.ACTION_MARK_READ -> {
                        val chatId = intent.getStringExtra(NotificationActions.EXTRA_CHAT_ID)
                        if (!chatId.isNullOrBlank()) {
                            runCatching { entryPoint.markChatReadUseCase()(chatId) }
                        }
                        cancelNotification(manager, tag, id)
                    }

                    NotificationActions.ACTION_DECLINE_CALL -> {
                        val callId = intent.getStringExtra(NotificationActions.EXTRA_CALL_ID)
                        cancelNotification(manager, tag, id)
                        if (!callId.isNullOrBlank()) {
                            // cancelCall запоминает отклонённый звонок, чтобы повторный
                            // call.started (например, после переподключения WS) не звонил снова.
                            runCatching { entryPoint.notificationCenter().cancelCall(callId) }
                            // Серверный end разрешён только инициатору; для отклонения
                            // входящего ошибка 403 ожидаема и игнорируется.
                            runCatching { entryPoint.endCallUseCase()(callId) }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleReply(
        intent: Intent,
        entryPoint: NotificationEntryPoint,
        manager: NotificationManagerCompat,
        tag: String?,
        id: Int
    ) {
        val chatId = intent.getStringExtra(NotificationActions.EXTRA_CHAT_ID)
        val results = RemoteInput.getResultsFromIntent(intent)
        val text = results
            ?.getCharSequence(NotificationActions.KEY_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (chatId.isNullOrBlank() || text.isEmpty()) return

        val result = entryPoint.sendMessageUseCase()(chatId, text)
        if (result is KhResult.Success) {
            runCatching { entryPoint.markChatReadUseCase()(chatId) }
            cancelNotification(manager, tag, id)
        }
    }

    private fun cancelNotification(manager: NotificationManagerCompat, tag: String?, id: Int) {
        if (tag != null) {
            manager.cancel(tag, id)
        } else {
            manager.cancel(id)
        }
    }

    private companion object {
        val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
