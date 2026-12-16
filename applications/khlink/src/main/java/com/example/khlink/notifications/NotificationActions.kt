package com.example.khlink.notifications

/** Константы действий, extras и стабильных идентификаторов локальных уведомлений. */
object NotificationActions {
    const val ACTION_REPLY = "com.example.khlink.action.REPLY"
    const val ACTION_MARK_READ = "com.example.khlink.action.MARK_READ"
    const val ACTION_DECLINE_CALL = "com.example.khlink.action.DECLINE_CALL"

    const val KEY_REPLY = "khlink_quick_reply"

    const val EXTRA_CHAT_ID = "extra_chat_id"
    const val EXTRA_CALL_ID = "extra_call_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_NOTIFICATION_TAG = "extra_notification_tag"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    // Extras для перехода из уведомления в MainActivity.
    const val EXTRA_TARGET = "extra_target"
    const val TARGET_CHAT = "chat"
    const val TARGET_CALL = "call"
    const val EXTRA_VIDEO = "extra_video"
    const val EXTRA_INCOMING = "extra_incoming"
    const val EXTRA_AUTO_ANSWER = "extra_auto_answer"

    fun messageTag(chatId: String): String = "chat_$chatId"

    fun callTag(callId: String): String = "call_$callId"

    fun notificationId(tag: String): Int = tag.hashCode()
}
