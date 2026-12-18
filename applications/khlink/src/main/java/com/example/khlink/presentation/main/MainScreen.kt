package com.example.khlink.presentation.main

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.khlink.core.designsystem.components.KhBottomBar
import com.example.khlink.core.designsystem.components.KhTabItem
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.feature.calls.CallLaunch
import com.example.khlink.feature.calls.CallsScreen
import com.example.khlink.feature.chats.ChatsScreen
import com.example.khlink.feature.contacts.ContactsScreen
import com.example.khlink.feature.profile.ProfileScreen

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
}
