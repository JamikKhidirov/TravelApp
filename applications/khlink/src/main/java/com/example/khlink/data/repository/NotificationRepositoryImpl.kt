package com.example.khlink.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.KhResult
import com.example.khlink.data.mapper.KhLinkMapper
import com.example.khlink.data.remote.api.NotificationApi
import com.example.khlink.data.remote.dto.MarkNotificationsReadRequest
import com.example.khlink.domain.model.NotificationItem
import com.example.khlink.domain.repository.NotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val notificationApi: NotificationApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper
) : NotificationRepository {

    override suspend fun notifications(): KhResult<List<NotificationItem>> =
        executor.call(
            block = { notificationApi.notifications() },
            transform = { data -> mapper.notifications(data) }
        )

    override suspend fun unreadCount(): KhResult<Int> =
        executor.call(
            block = { notificationApi.unreadCount() },
            transform = { data -> mapper.unreadCount(data) }
        )

    override suspend fun markRead(ids: List<String>): KhResult<Unit> =
        executor.unitCall { notificationApi.markRead(MarkNotificationsReadRequest(ids)) }
}
