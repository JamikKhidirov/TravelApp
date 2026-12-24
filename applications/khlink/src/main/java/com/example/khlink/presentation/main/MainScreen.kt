package com.example.khlink.presentation.main

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.khlink.core.designsystem.components.KhBottomBar
import com.example.khlink.core.designsystem.components.KhTabItem
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.feature.calls.CallLaunch
import com.example.khlink.feature.calls.CallsScreen
import com.example.khlink.feature.chats.ChatsScreen
import com.example.khlink.feature.contacts.ContactsScreen
import com.example.khlink.feature.profile.ProfileScreen
import com.example.khlink.core.common.CallNotificationIssue
import com.example.khlink.core.common.CallNotificationPermissions

private const val TAB_CHATS = "chats"
private const val TAB_CONTACTS = "contacts"
private const val TAB_CALLS = "calls"
private const val TAB_PROFILE = "profile"

@Composable
fun MainScreen(
    versionName: String,
    serverUrl: String,
    onOpenChat: (Chat) -> Unit,
    onOpenCall: (CallLaunch) -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    onLoggedOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(TAB_CHATS) }
    var unreadTotal by rememberSaveable { mutableIntStateOf(0) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var callIssue by remember { mutableStateOf<CallNotificationIssue?>(null) }
    var callPromptDismissed by rememberSaveable { mutableStateOf(false) }

    // Проверяем готовность полноэкранных звонков при входе на главный экран
    // и при каждом возвращении из настроек (ON_RESUME).
    DisposableEffect(lifecycleOwner, context) {
        fun refresh() {
            callIssue = CallNotificationPermissions.firstIssue(context)
        }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tabs = listOf(
        KhTabItem(
            key = TAB_CHATS,
            label = "Чаты",
            icon = Icons.Rounded.Forum,
            badge = unreadTotal
        ),
        KhTabItem(
            key = TAB_CONTACTS,
            label = "Контакты",
            icon = Icons.Rounded.Group
        ),
        KhTabItem(
            key = TAB_CALLS,
            label = "Звонки",
            icon = Icons.Rounded.Call
        ),
        KhTabItem(
            key = TAB_PROFILE,
            label = "Профиль",
            icon = Icons.Rounded.Person
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 0.dp)
    ) {
        Crossfade(
            targetState = selectedTab,
            animationSpec = tween(260),
            label = "mainTabs"
        ) { tab ->
            when (tab) {
                TAB_CONTACTS -> ContactsScreen(
                    onOpenChat = onOpenChat,
                    onOpenProfile = onOpenProfile
                )

                TAB_CALLS -> CallsScreen(onOpenCall = onOpenCall)

                TAB_PROFILE -> ProfileScreen(
                    versionName = versionName,
                    serverUrl = serverUrl,
                    onLoggedOut = onLoggedOut
                )

                else -> ChatsScreen(
                    onOpenChat = onOpenChat,
                    onNewChat = { selectedTab = TAB_CONTACTS },
                    onUnreadChanged = { unreadTotal = it }
                )
            }
        }

        KhBottomBar(
            items = tabs,
            selectedKey = selectedTab,
            onSelect = { item -> selectedTab = item.key },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 0.dp)
        )
    }

    val issue = callIssue
    if (issue != null && !callPromptDismissed) {
        IncomingCallPermissionDialog(
            issue = issue,
            onOpenSettings = {
                if (!CallNotificationPermissions.openSettings(context, issue)) {
                    Toast.makeText(context, "Не удалось открыть настройки", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { callPromptDismissed = true }
        )
    }
}

@Composable
private fun IncomingCallPermissionDialog(
    issue: CallNotificationIssue,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Входящие звонки на весь экран",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = CallNotificationPermissions.description(issue) +
                    "\n\nТак входящий звонок откроется сразу, даже если приложение свёрнуто " +
                    "или телефон заблокирован."
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenSettings) {
                Text("Открыть настройки")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Позже")
            }
        }
    )
}
