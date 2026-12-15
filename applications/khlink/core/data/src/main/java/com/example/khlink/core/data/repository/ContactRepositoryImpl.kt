package com.example.khlink.core.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.ContactApi
import com.example.khlink.core.data.remote.dto.AddContactRequest
import com.example.khlink.core.domain.model.Contact
import com.example.khlink.core.domain.repository.ContactRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val contactApi: ContactApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper
) : ContactRepository {

    override suspend fun contacts(): KhResult<List<Contact>> =
        executor.call(
            block = { contactApi.contacts() },
            transform = { data -> mapper.contacts(data) }
        )

    override suspend fun requests(): KhResult<List<Contact>> =
        executor.call(
            block = { contactApi.requests() },
            transform = { data ->
                mapper.contacts(data).map { it.copy(isRequest = true) }
            }
        )

    override suspend fun add(userId: String): KhResult<Unit> =
        executor.unitCall { contactApi.add(AddContactRequest(userId)) }

    override suspend fun accept(userId: String): KhResult<Unit> =
        executor.unitCall { contactApi.accept(userId) }

    override suspend fun remove(userId: String): KhResult<Unit> =
        executor.unitCall { contactApi.remove(userId) }

    override suspend fun block(userId: String): KhResult<Unit> =
        executor.unitCall { contactApi.block(userId) }
}
