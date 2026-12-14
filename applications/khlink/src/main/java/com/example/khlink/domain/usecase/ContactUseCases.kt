package com.example.khlink.domain.usecase

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.Contact
import com.example.khlink.domain.repository.ContactRepository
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
