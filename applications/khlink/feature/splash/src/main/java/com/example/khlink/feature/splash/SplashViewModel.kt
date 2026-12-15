package com.example.khlink.feature.splash

import androidx.lifecycle.ViewModel
import com.example.khlink.core.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    authRepository: AuthRepository
) : ViewModel() {
    val isAuthorized = authRepository.isAuthorized
}
