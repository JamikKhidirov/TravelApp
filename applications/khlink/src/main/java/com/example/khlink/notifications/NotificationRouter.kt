package com.example.khlink.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Цель навигации после нажатия на уведомление или действие звонка. */
sealed interface NotificationTarget {
    data class OpenChat(
        val chatId: String,
        val title: String?
    ) : NotificationTarget

    data class OpenCall(
        val callId: String,
        val chatId: String?,
        val video: Boolean,
        val incoming: Boolean,
        val autoAnswer: Boolean
    ) : NotificationTarget
}

/**
 * Одноразовый «почтовый ящик» переходов из уведомлений.
 * MainActivity публикует цель, NavHost забирает её, когда граф готов к навигации.
 */
@Singleton
class NotificationRouter @Inject constructor() {
    private val _target = MutableStateFlow<NotificationTarget?>(null)
    val target: StateFlow<NotificationTarget?> = _target.asStateFlow()

    fun publish(target: NotificationTarget) {
        _target.value = target
    }

    fun consume(target: NotificationTarget) {
        if (_target.value == target) {
            _target.value = null
        }
    }
}
