package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.Contact

interface ContactRepository {
    suspend fun contacts(): KhResult<List<Contact>>
    suspend fun requests(): KhResult<List<Contact>>
    suspend fun add(userId: String): KhResult<Unit>
    suspend fun accept(userId: String): KhResult<Unit>
    suspend fun remove(userId: String): KhResult<Unit>
    suspend fun block(userId: String): KhResult<Unit>
    suspend fun unblock(userId: String): KhResult<Unit>
    suspend fun sync(userIds: List<String>): KhResult<Int>
}
