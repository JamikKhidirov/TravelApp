package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.NotificationItem

interface NotificationRepository {
    suspend fun notifications(): KhResult<List<NotificationItem>>
    suspend fun unreadCount(): KhResult<Int>
    suspend fun markRead(ids: List<String>): KhResult<Unit>
    suspend fun delete(id: String): KhResult<Unit>
    suspend fun deleteAll(): KhResult<Unit>
    suspend fun registerDevice(token: String): KhResult<Unit>
}
