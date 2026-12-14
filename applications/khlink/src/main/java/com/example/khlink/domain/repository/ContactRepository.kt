package com.example.khlink.domain.repository

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.Contact

interface ContactRepository {
    suspend fun contacts(): KhResult<List<Contact>>
    suspend fun requests(): KhResult<List<Contact>>
    suspend fun add(userId: String): KhResult<Unit>
    suspend fun accept(userId: String): KhResult<Unit>
    suspend fun remove(userId: String): KhResult<Unit>
    suspend fun block(userId: String): KhResult<Unit>
}
