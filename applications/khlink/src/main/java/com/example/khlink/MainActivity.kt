package com.example.khlink

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.khlink.feature.calls.CallWindowController
import com.example.khlink.notifications.NotificationCenter
import com.example.khlink.notifications.NotificationDeepLinks
import com.example.khlink.notifications.NotificationRouter
import com.example.khlink.notifications.NotificationTarget
import com.example.khlink.presentation.root.KhLinkRoot
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var notificationRouter: NotificationRouter

    @Inject
    lateinit var notificationCenter: NotificationCenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // При пересоздании (поворот экрана и т. п.) не публикуем цель повторно:
        // навигация уже восстановлена, а флаги окна для звонка восстановит CallScreen.
        if (savedInstanceState == null) {
            handleNotificationIntent(intent)
        }
        setContent {
            KhLinkRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val target = NotificationDeepLinks.parse(intent) ?: return
        applyWindowMode(target)
        when (target) {
            is NotificationTarget.OpenChat -> notificationCenter.onChatOpened(target.chatId)
            // Нажали «Ответить» — звонок принят, рингтон и уведомление больше не нужны.
            // При обычном открытии экрана входящего звонка уведомление оставляем,
            // чтобы продолжал играть рингтон, пока пользователь не ответит/отклонит.
            is NotificationTarget.OpenCall -> if (target.autoAnswer) {
                notificationCenter.cancelCall(target.callId)
            }
        }
        notificationRouter.publish(target)
    }

    /**
     * Входящий звонок из полноэкранного уведомления открывается поверх блокировки
     * и будит экран. Для исходящего звонка и обычных экранов флаги блокировки снимаем.
     */
    private fun applyWindowMode(target: NotificationTarget) {
        when (target) {
            is NotificationTarget.OpenCall -> {
                CallWindowController.keepScreenOn(this)
                if (target.incoming) {
                    CallWindowController.showOverLockScreen(this)
                    if (target.autoAnswer) {
                        CallWindowController.dismissKeyguard(this)
                    }
                } else {
                    CallWindowController.clearOverLockScreen(this)
                }
            }

            is NotificationTarget.OpenChat -> CallWindowController.clear(this)
        }
    }
}
