package com.example.khlink.core.domain.usecase

import com.example.khlink.core.domain.model.UserPresence
import com.example.khlink.core.domain.repository.PresenceRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObservePresenceUseCase @Inject constructor(
    private val repository: PresenceRepository
) {
    operator fun invoke(): StateFlow<Map<String, UserPresence>> = repository.presences
}

class RefreshPresenceUseCase @Inject constructor(
    private val repository: PresenceRepository
) {
    suspend operator fun invoke(ids: List<String>) {
        repository.refresh(ids)
    }
}
