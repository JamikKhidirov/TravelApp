package com.example.gotravel.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.HealthDto
import com.example.network.gotravel.dto.SourceDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.result.GotravelResult
import com.google.gson.JsonObject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiagnosticsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,

    val health: HealthDto? = null,
    val healthError: String? = null,
    val versionedHealth: HealthDto? = null,
    val versionedError: String? = null,

    val sources: List<SourceDto> = emptyList(),
    val sourcesError: String? = null,

    val syncJobs: List<SyncJobDto> = emptyList(),
    val syncJobsError: String? = null,

    val isSyncing: Boolean = false,
    val syncReport: JsonObject? = null,
    val syncError: String? = null
)

/**
 * Диагностика: GET /health, GET /api/v1/health, GET /api/v1/sources,
 * GET /api/v1/sync/jobs и POST /api/v1/sync (запуск синхронизации).
 */
@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load(initial = true)
    }

    fun refresh() = load(initial = false)

    private fun load(initial: Boolean) {
        _uiState.update {
            if (initial) it.copy(isLoading = true) else it.copy(isRefreshing = true)
        }
        viewModelScope.launch {
            coroutineScope {
                val healthDeferred = async { repository.getHealth() }
                val versionedDeferred = async { repository.getHealthVersioned() }
                val sourcesDeferred = async { repository.getSources() }
                val jobsDeferred = async { repository.syncJobs() }

                val health = healthDeferred.await()
                val versioned = versionedDeferred.await()
                val sources = sourcesDeferred.await()
                val jobs = jobsDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        health = (health as? GotravelResult.Success)?.data ?: state.health,
                        healthError = (health as? GotravelResult.Failure)?.message,
                        versionedHealth = (versioned as? GotravelResult.Success)?.data
                            ?: state.versionedHealth,
                        versionedError = (versioned as? GotravelResult.Failure)?.message,
                        sources = (sources as? GotravelResult.Success)?.data ?: state.sources,
                        sourcesError = (sources as? GotravelResult.Failure)?.message,
                        syncJobs = (jobs as? GotravelResult.Success)?.data ?: state.syncJobs,
                        syncJobsError = (jobs as? GotravelResult.Failure)?.message
                    )
                }
            }
        }
    }

    fun triggerSync() {
        if (_uiState.value.isSyncing) return
        _uiState.update { it.copy(isSyncing = true, syncError = null, syncReport = null) }
        viewModelScope.launch {
            when (val result = repository.syncTrigger()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isSyncing = false, syncReport = result.data)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSyncing = false, syncError = result.message)
                }
            }
        }
    }
}
