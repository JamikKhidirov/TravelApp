package com.example.khlink.core.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.NotificationApi
import com.example.khlink.core.data.remote.dto.MarkNotificationsReadRequest
import com.example.khlink.core.domain.model.NotificationItem
import com.example.khlink.core.domain.repository.NotificationRepository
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
