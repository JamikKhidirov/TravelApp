package com.example.khlink.domain.usecase

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.NotificationItem
import com.example.khlink.domain.repository.NotificationRepository
import javax.inject.Inject

class GetNotificationsUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(): KhResult<List<NotificationItem>> = repository.notifications()
}

class GetUnreadNotificationsUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(): KhResult<Int> = repository.unreadCount()
}

class MarkNotificationsReadUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(ids: List<String>): KhResult<Unit> = repository.markRead(ids)
}
