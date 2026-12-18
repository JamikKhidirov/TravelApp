package com.example.khlink.feature.calls

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.usecase.GetCallHistoryUseCase
import com.example.khlink.core.domain.usecase.StartCallUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** ViewModel истории звонков (MVI): загрузка истории, фильтр, повторный звонок. */
@HiltViewModel
class CallsViewModel @Inject constructor(
    private val getCallHistoryUseCase: GetCallHistoryUseCase,
    private val startCallUseCase: StartCallUseCase,
    realtimeService: RealtimeService
) : ViewModel() {

    private val _uiState = MutableStateFlow(CallsUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<CallsEffect>(extraBufferCapacity = 4)
    val effects = _effects.asSharedFlow()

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

    fun onIntent(intent: CallsIntent) {
        when (intent) {
            CallsIntent.Refresh -> load(showLoading = _uiState.value.calls.isEmpty())
            is CallsIntent.FilterChanged ->
                _uiState.update { it.copy(filter = intent.filter) }

            is CallsIntent.CallClicked -> onCallClicked(intent.call)
            CallsIntent.DismissError -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun onCallClicked(call: CallRecord) {
        val state = _uiState.value
        if (state.isStartingCall) return
        val chatId = call.chatId?.takeIf { it.isNotBlank() }
        if (chatId == null) {
            viewModelScope.launch {
                _effects.emit(CallsEffect.ShowNotice("Не удалось определить чат для звонка"))
            }
            return
        }
        if (call.isActive) {
            viewModelScope.launch {
                _effects.emit(
                    CallsEffect.OpenCall(
                        CallLaunch(
                            callId = call.id,
                            chatId = chatId,
                            isVideo = call.isVideo,
                            isIncoming = call.isIncoming
                        )
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isStartingCall = true, startingCallId = call.id) }
            when (
                val result = startCallUseCase(
                    chatId = chatId,
                    video = call.isVideo,
                    group = call.isGroup
                )
            ) {
                is KhResult.Success -> {
                    _uiState.update { it.copy(isStartingCall = false, startingCallId = null) }
                    _effects.emit(
                        CallsEffect.OpenCall(
                            CallLaunch(
                                callId = result.data.call.id,
                                chatId = chatId,
                                isVideo = call.isVideo,
                                isIncoming = false
                            )
                        )
                    )
                }

                is KhResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isStartingCall = false,
                            startingCallId = null,
                            error = result.message
                        )
                    }
                    _effects.emit(CallsEffect.ShowNotice(result.message))
                }
            }
        }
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
