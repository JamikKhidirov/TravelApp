package com.example.khlink.domain.usecase

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.CallRecord
import com.example.khlink.domain.repository.CallRepository
import javax.inject.Inject

class GetCallHistoryUseCase @Inject constructor(
    private val repository: CallRepository
) {
    suspend operator fun invoke(limit: Int = 50, offset: Int = 0): KhResult<List<CallRecord>> =
        repository.history(limit, offset)
}
