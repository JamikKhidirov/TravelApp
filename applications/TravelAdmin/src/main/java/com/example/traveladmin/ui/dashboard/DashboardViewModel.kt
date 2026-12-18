package com.example.traveladmin.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.result.GotravelResult
import com.example.traveladmin.data.AdminRepository
import com.example.traveladmin.ui.blankToNull
import com.example.traveladmin.ui.dataOrNull
import com.example.traveladmin.ui.failureMessage
import com.google.gson.JsonObject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Обзор сервиса: сводная статистика, журнал синхронизаций и push-рассылка.
 *
 * Статистика намеренно принимается как JsonObject: сервер пока не описал
 * схему /admin/stats, а админка не должна падать, если поле добавят/уберут.
 */
data class DashboardUiState(
    val isLoading: Boolean = true,
    val stats: JsonObject? = null,
    val statsError: String? = null,
    val provider: JsonObject? = null,
    val jobs: List<SyncJobDto> = emptyList(),
    val jobsError: String? = null,
    val isSyncing: Boolean = false,
    val pushUserId: String = "",
    val pushPlatform: String = "all",
    val pushTitle: String = "",
    val pushBody: String = "",
    val isSendingPush: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, statsError = null, jobsError = null)
            }
            coroutineScope {
                val statsDeferred = async { repository.getStats() }
                val jobsDeferred = async { repository.getSyncJobs() }
                val providerDeferred = async { repository.getPushProvider() }

                val statsResult = statsDeferred.await()
                val jobsResult = jobsDeferred.await()
                val providerResult = providerDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        stats = statsResult.dataOrNull() ?: state.stats,
                        statsError = statsResult.failureMessage(),
                        jobs = jobsResult.dataOrNull() ?: state.jobs,
                        jobsError = jobsResult.failureMessage(),
                        provider = providerResult.dataOrNull() ?: state.provider
                    )
                }
            }
        }
    }

    fun triggerSync() {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, error = null) }
            when (val result = repository.triggerSync()) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(isSyncing = false, message = "Синхронизация запущена")
                    }
                    refreshJobs()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSyncing = false, error = result.message)
                }
            }
        }
    }

    private fun refreshJobs() {
        viewModelScope.launch {
            when (val result = repository.getSyncJobs()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(jobs = result.data, jobsError = null)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(jobsError = result.message)
                }
            }
        }
    }

    fun onPushUserChange(value: String) {
        _uiState.update { it.copy(pushUserId = value) }
    }

    fun onPushPlatformChange(value: String) {
        _uiState.update { it.copy(pushPlatform = value) }
    }

    fun onPushTitleChange(value: String) {
        _uiState.update { it.copy(pushTitle = value) }
    }

    fun onPushBodyChange(value: String) {
        _uiState.update { it.copy(pushBody = value) }
    }

    fun sendPush() {
        val state = _uiState.value
        if (state.isSendingPush) return
        if (state.pushTitle.isBlank() || state.pushBody.isBlank()) {
            _uiState.update {
                it.copy(error = "Заполните заголовок и текст уведомления")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingPush = true, error = null) }
            when (
                val result = repository.sendPush(
                    userId = state.pushUserId.blankToNull(),
                    platform = state.pushPlatform.takeIf { it != "all" },
                    title = state.pushTitle.trim(),
                    body = state.pushBody.trim()
                )
            ) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isSendingPush = false,
                        message = "Push-уведомление отправлено",
                        pushTitle = "",
                        pushBody = ""
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSendingPush = false, error = result.message)
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }
}
