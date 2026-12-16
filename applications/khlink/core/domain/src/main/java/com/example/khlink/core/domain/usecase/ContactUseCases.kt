package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.Contact
import com.example.khlink.core.domain.repository.ContactRepository
import javax.inject.Inject

class GetContactsUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(): KhResult<List<Contact>> = repository.contacts()
}

class GetContactRequestsUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(): KhResult<List<Contact>> = repository.requests()
}

class AddContactUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.add(userId)
}

class AcceptContactUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.accept(userId)
}

class RemoveContactUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.remove(userId)
}

class BlockContactUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.block(userId)
}

class UnblockContactUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.unblock(userId)
}

class SyncContactsUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(userIds: List<String>): KhResult<Int> = repository.sync(userIds)
}
