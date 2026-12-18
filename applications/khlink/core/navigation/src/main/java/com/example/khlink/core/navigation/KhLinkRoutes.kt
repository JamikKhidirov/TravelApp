package com.example.khlink.core.navigation

import android.net.Uri

object KhLinkRoutes {
    const val SPLASH = "splash"
    const val AUTH = "auth"
    const val MAIN = "main"

    const val CHAT_PATTERN = "chat/{chatId}?title={title}&avatar={avatar}"
    const val CALL_PATTERN = "call/{callId}?chatId={chatId}&video={video}&incoming={incoming}&answer={answer}"
    const val USER_PROFILE_PATTERN = "user/{userId}"

    fun userProfile(userId: String): String = "user/${Uri.encode(userId)}"

    fun chat(chatId: String, title: String? = null, avatarUrl: String? = null): String {
        val safeTitle = Uri.encode(title.orEmpty())
        val safeAvatar = Uri.encode(avatarUrl.orEmpty())
        return "chat/$chatId?title=$safeTitle&avatar=$safeAvatar"
    }

    fun call(
        callId: String,
        chatId: String? = null,
        video: Boolean = false,
        incoming: Boolean = false,
        autoAnswer: Boolean = false
    ): String {
        val safeChatId = Uri.encode(chatId.orEmpty())
        return "call/$callId?chatId=$safeChatId&video=$video&incoming=$incoming&answer=$autoAnswer"
    }
}
