package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.CallRecord

interface CallRepository {
    suspend fun history(limit: Int = 50, offset: Int = 0): KhResult<List<CallRecord>>
}
