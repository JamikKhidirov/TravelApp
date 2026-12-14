package com.example.khlink.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.KhResult
import com.example.khlink.data.mapper.KhLinkMapper
import com.example.khlink.data.remote.api.CallApi
import com.example.khlink.domain.model.CallRecord
import com.example.khlink.domain.repository.CallRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallRepositoryImpl @Inject constructor(
    private val callApi: CallApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper
) : CallRepository {

    override suspend fun history(limit: Int, offset: Int): KhResult<List<CallRecord>> =
        executor.call(
            block = { callApi.history(limit = limit, offset = offset) },
            transform = { data -> mapper.calls(data) }
        )
}
