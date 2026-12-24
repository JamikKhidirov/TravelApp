package com.example.khlink.notifications

import android.content.Context
import android.content.Intent
import com.example.khlink.MainActivity

/** Создание и разбор Intent-ов, которыми уведомления открывают экраны приложения. */
object NotificationDeepLinks {

    fun chatIntent(
        context: Context,
        chatId: String,
        title: String?
    ): Intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(NotificationActions.EXTRA_TARGET, NotificationActions.TARGET_CHAT)
        putExtra(NotificationActions.EXTRA_CHAT_ID, chatId)
        putExtra(NotificationActions.EXTRA_TITLE, title)
    }

    fun callIntent(
        context: Context,
        callId: String,
        chatId: String?,
        video: Boolean,
        incoming: Boolean,
        autoAnswer: Boolean
    ): Intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(NotificationActions.EXTRA_TARGET, NotificationActions.TARGET_CALL)
        putExtra(NotificationActions.EXTRA_CALL_ID, callId)
        putExtra(NotificationActions.EXTRA_CHAT_ID, chatId)
        putExtra(NotificationActions.EXTRA_VIDEO, video)
        putExtra(NotificationActions.EXTRA_INCOMING, incoming)
        putExtra(NotificationActions.EXTRA_AUTO_ANSWER, autoAnswer)
    }

    fun parse(intent: Intent?): NotificationTarget? {
        if (intent == null) return null
        return when (intent.getStringExtra(NotificationActions.EXTRA_TARGET)) {
            NotificationActions.TARGET_CHAT -> {
                val chatId = intent.getStringExtra(NotificationActions.EXTRA_CHAT_ID)
                    ?.takeIf { it.isNotBlank() }
                    ?: return null
                NotificationTarget.OpenChat(
                    chatId = chatId,
                    title = intent.getStringExtra(NotificationActions.EXTRA_TITLE)
                )
            }

            NotificationActions.TARGET_CALL -> {
                val callId = intent.getStringExtra(NotificationActions.EXTRA_CALL_ID)
                    ?.takeIf { it.isNotBlank() }
                    ?: return null
                NotificationTarget.OpenCall(
                    callId = callId,
                    chatId = intent.getStringExtra(NotificationActions.EXTRA_CHAT_ID)
                        ?.takeIf { it.isNotBlank() },
                    video = intent.getBooleanExtra(NotificationActions.EXTRA_VIDEO, false),
                    incoming = intent.getBooleanExtra(NotificationActions.EXTRA_INCOMING, true),
                    autoAnswer = intent.getBooleanExtra(NotificationActions.EXTRA_AUTO_ANSWER, false)
                )
            }

            else -> null
        }
    }
}
