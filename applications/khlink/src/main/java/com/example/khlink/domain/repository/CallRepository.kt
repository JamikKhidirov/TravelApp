package com.example.khlink.domain.repository

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.CallRecord

interface CallRepository {
    suspend fun history(limit: Int = 50, offset: Int = 0): KhResult<List<CallRecord>>
}
