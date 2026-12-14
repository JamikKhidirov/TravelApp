package com.example.khlink.presentation.splash

import androidx.lifecycle.ViewModel
import com.example.khlink.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    authRepository: AuthRepository
) : ViewModel() {
    val isAuthorized = authRepository.isAuthorized
}
