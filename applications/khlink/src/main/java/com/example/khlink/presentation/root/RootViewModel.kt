package com.example.khlink.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.designsystem.theme.ThemeController
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    themeController: ThemeController,
    authRepository: AuthRepository,
    private val realtimeService: RealtimeService
) : ViewModel() {

    val themeMode = themeController.mode
    val isAuthorized = authRepository.isAuthorized

    init {
        viewModelScope.launch {
            isAuthorized.collect { authorized ->
                if (authorized) {
                    realtimeService.connect()
                } else {
                    realtimeService.disconnect()
                }
            }
        }
    }

    override fun onCleared() {
        realtimeService.disconnect()
        super.onCleared()
    }
}
