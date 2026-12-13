package com.example.gotravel.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HubUiState(
    val isCheckingServer: Boolean = false,
    val serverStatus: String? = null,
    val serverError: String? = null,
    val sourcesCount: Int? = null,
    val isAuthorized: Boolean = false
)

/**
 * Экран-меню. Заодно проверяет, что сервер реально доступен по текущему
 * baseUrl — это первое, что нужно чинить, если «ничего не грузится».
 */
@HiltViewModel
class HubViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HubUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    /** Вызывается при возврате на экран — обновляем статус авторизации. */
    fun onScreenShown() {
        _uiState.update { it.copy(isAuthorized = repository.isAuthorized) }
    }

    fun refresh() {
        _uiState.update {
            it.copy(
                isCheckingServer = true,
                serverError = null,
                isAuthorized = repository.isAuthorized
            )
        }
        viewModelScope.launch {
            val health = repository.checkHealth()
            val sources = repository.getSources()

            _uiState.update { state ->
                state.copy(
                    isCheckingServer = false,
                    serverStatus = (health as? GotravelResult.Success)?.data,
                    serverError = (health as? GotravelResult.Failure)?.message,
                    sourcesCount = (sources as? GotravelResult.Success)?.data?.size,
                    isAuthorized = repository.isAuthorized
                )
            }
        }
    }
}
