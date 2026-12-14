package com.example.khlink.domain.repository

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.NotificationItem

interface NotificationRepository {
    suspend fun notifications(): KhResult<List<NotificationItem>>
    suspend fun unreadCount(): KhResult<Int>
    suspend fun markRead(ids: List<String>): KhResult<Unit>
}
