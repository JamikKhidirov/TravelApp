package com.example.khlink

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
        handleNotificationIntent(intent)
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
        when (target) {
            is NotificationTarget.OpenChat -> notificationCenter.onChatOpened(target.chatId)
            is NotificationTarget.OpenCall -> notificationCenter.cancelCall(target.callId)
        }
        notificationRouter.publish(target)
    }
}
