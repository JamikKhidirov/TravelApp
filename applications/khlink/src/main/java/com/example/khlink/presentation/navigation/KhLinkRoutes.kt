package com.example.khlink.presentation.navigation

import android.net.Uri

object KhLinkRoutes {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val MAIN = "main"

    const val CHAT_PATTERN = "chat/{chatId}?title={title}&avatar={avatar}"

    fun chat(chatId: String, title: String? = null, avatarUrl: String? = null): String {
        val safeTitle = Uri.encode(title.orEmpty())
        val safeAvatar = Uri.encode(avatarUrl.orEmpty())
        return "chat/$chatId?title=$safeTitle&avatar=$safeAvatar"
    }
}
