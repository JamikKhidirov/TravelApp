package com.example.khlink.feature.calls

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.usecase.GetCallHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CallFilter { ALL, MISSED }

data class CallsUiState(
    val calls: List<CallRecord> = emptyList(),
    val filter: CallFilter = CallFilter.ALL,
    val isLoading: Boolean = true,
    val error: String? = null
) {
    fun visibleCalls(): List<CallRecord> = calls.filter { call ->
        filter == CallFilter.ALL || call.isMissed
    }
}

@HiltViewModel
class CallsViewModel @Inject constructor(
    private val getCallHistoryUseCase: GetCallHistoryUseCase,
    realtimeService: RealtimeService
) : ViewModel() {

    private val _uiState = MutableStateFlow(CallsUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var realtimeJob: Job? = null

    init {
        load(showLoading = true)

        viewModelScope.launch {
            realtimeService.events.collect { event ->
                if (!event.type.contains("call", ignoreCase = true)) return@collect
                realtimeJob?.cancel()
                realtimeJob = viewModelScope.launch {
                    delay(600)
                    load(showLoading = false)
                }
            }
        }
    }

    fun refresh() {
        load(showLoading = _uiState.value.calls.isEmpty())
    }

    fun onFilterChange(filter: CallFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun load(showLoading: Boolean) {
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = showLoading && it.calls.isEmpty(),
                    error = null
                )
            }

            when (val result = getCallHistoryUseCase(limit = 100)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(
                        calls = result.data,
                        isLoading = false,
                        error = null
                    )
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }
}
