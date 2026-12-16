package com.example.khlink.core.data.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.directory.UserDirectory
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.ContactApi
import com.example.khlink.core.data.remote.api.UserApi
import com.example.khlink.core.data.remote.dto.AddContactRequest
import com.example.khlink.core.data.remote.dto.SyncContactsRequest
import com.example.khlink.core.domain.model.Contact
import com.example.khlink.core.domain.repository.ContactRepository
import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.network.intAny
import com.example.khlink.core.network.normalized
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val contactApi: ContactApi,
    private val userApi: UserApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore,
    private val directory: UserDirectory
) : ContactRepository {

    override suspend fun contacts(): KhResult<List<Contact>> =
        enriched(block = { contactApi.contacts() })

    override suspend fun requests(): KhResult<List<Contact>> =
        enriched({ contactApi.requests() }) { list -> list.map { it.copy(isRequest = true) } }

    private suspend fun enriched(
        block: suspend () -> com.example.khlink.core.network.JsonEnvelope,
        map: (List<Contact>) -> List<Contact> = { it }
    ): KhResult<List<Contact>> {
        val result = executor.call(
            block = block,
            transform = { data -> mapper.contacts(data).let(map) }
        )
        return when (result) {
            is KhResult.Success -> KhResult.Success(withPresence(result.data))
            is KhResult.Failure -> result
        }
    }

    private suspend fun withPresence(list: List<Contact>): List<Contact> {
        val ids = list.map { it.user.id }.filter { it.isNotBlank() }.distinct()
        if (ids.isEmpty()) return list
        val online = try {
            val envelope = userApi.presence(ids.joinToString(","))
            if (envelope.success) mapper.presence(envelope.data) else emptyMap()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            emptyMap()
        }
        online.forEach { (id, isOnline) -> directory.setOnline(id, isOnline) }
        return list.map { contact ->
            contact.copy(user = contact.user.copy(isOnline = online[contact.user.id] == true))
        }
    }

    override suspend fun add(userId: String): KhResult<Unit> {
        if (userId == sessionStore.currentUserId.value) {
            return KhResult.Failure("Нельзя добавить самого себя в контакты")
        }
        return executor.unitCall { contactApi.add(AddContactRequest(userId)) }
    }

    override suspend fun accept(userId: String): KhResult<Unit> =
        executor.unitCall { contactApi.accept(userId) }

    override suspend fun remove(userId: String): KhResult<Unit> =
        executor.unitCall { contactApi.remove(userId) }

    override suspend fun block(userId: String): KhResult<Unit> {
        if (userId == sessionStore.currentUserId.value) {
            return KhResult.Failure("Нельзя заблокировать самого себя")
        }
        return executor.unitCall { contactApi.block(userId) }
    }

    override suspend fun unblock(userId: String): KhResult<Unit> =
        executor.unitCall { userApi.unblock(userId) }

    override suspend fun sync(userIds: List<String>): KhResult<Int> =
        executor.call(
            block = { contactApi.sync(SyncContactsRequest(userIds.filter { it.isNotBlank() })) },
            transform = { data -> data.normalized()?.let { it.intAnyValue() } ?: 0 }
        )

    private fun com.google.gson.JsonElement.intAnyValue(): Int? =
        when (this) {
            is com.google.gson.JsonPrimitive -> runCatching { asInt }.getOrNull()
            is com.google.gson.JsonObject -> intAny("added", "count", "total") ?: 0
            else -> null
        }
}
