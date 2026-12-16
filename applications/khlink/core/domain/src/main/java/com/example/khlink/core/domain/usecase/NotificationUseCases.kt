package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.NotificationItem
import com.example.khlink.core.domain.repository.NotificationRepository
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

class DeleteNotificationUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(id: String): KhResult<Unit> = repository.delete(id)
}

class ClearNotificationsUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(): KhResult<Unit> = repository.deleteAll()
}

class RegisterPushDeviceUseCase @Inject constructor(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(token: String): KhResult<Unit> = repository.registerDevice(token)
}
