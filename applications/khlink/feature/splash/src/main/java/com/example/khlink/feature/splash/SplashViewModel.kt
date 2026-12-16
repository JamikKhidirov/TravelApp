package com.example.khlink.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    val isAuthorized = authRepository.isAuthorized

    init {
        // При истёкшем/отозванном токене interceptor обновит его или очистит сессию.
        if (authRepository.isAuthorized.value) {
            viewModelScope.launch {
                runCatching { authRepository.me() }
            }
        }
    }
}
