package com.example.gotravel.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MoreUiState(
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = true,
    val role: String? = null,
    val email: String? = null,
    val userName: String? = null,
    val serverOk: Boolean? = null,
    val serverStatus: String? = null,
    val serverError: String? = null
) {
    val isAdmin: Boolean get() = role.equals("admin", ignoreCase = true)
}

/**
 * Хаб дополнительных разделов: показывает роль пользователя и доступность
 * сервера, чтобы сразу понимать, какие разделы откроются.
 */
@HiltViewModel
class MoreViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MoreUiState(isAuthorized = repository.isAuthorized)
    )
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() = load()

    fun syncAuth() {
        val authorized = repository.isAuthorized
        _uiState.update { it.copy(isAuthorized = authorized) }
        load()
    }

    private fun load() {
        val authorized = repository.isAuthorized
        _uiState.update { it.copy(isAuthorized = authorized, isLoading = true) }
        viewModelScope.launch {
            coroutineScope {
                val healthDeferred = async { repository.getHealth() }
                val meDeferred = async { if (authorized) repository.me() else null }

                val health = healthDeferred.await()
                val me = meDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        serverOk = when (health) {
                            is GotravelResult.Success -> health.data.status.equals("ok", ignoreCase = true) ||
                                health.data.status.equals("healthy", ignoreCase = true) ||
                                health.data.status.equals("up", ignoreCase = true)

                            is GotravelResult.Failure -> false
                        },
                        serverStatus = (health as? GotravelResult.Success)?.data?.status,
                        serverError = (health as? GotravelResult.Failure)?.message,
                        role = (me as? GotravelResult.Success)?.data?.role ?: state.role,
                        email = (me as? GotravelResult.Success)?.data?.user?.email ?: state.email,
                        userName = (me as? GotravelResult.Success)?.data?.user?.firstName ?: state.userName
                    )
                }
            }
        }
    }
}
