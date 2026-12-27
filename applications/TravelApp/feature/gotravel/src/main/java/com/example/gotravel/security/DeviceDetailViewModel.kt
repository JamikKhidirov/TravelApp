package com.example.gotravel.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceDetailUiState(
    val isLoading: Boolean = true,
    val device: DeviceDto? = null,
    val error: String? = null,
    val busyAction: String? = null,
    val message: String? = null,
    val deleted: Boolean = false
)

/**
 * Детальная карточка устройства (GET /auth/devices/{id}):
 * доверие, блокировка и удаление.
 */
@HiltViewModel
class DeviceDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var startedId: String? = null

    fun start(deviceId: String) {
        if (startedId == deviceId && (_uiState.value.device != null || _uiState.value.isLoading)) return
        startedId = deviceId
        load(deviceId, initial = true)
    }

    fun retry() {
        startedId?.let { load(it, initial = _uiState.value.device == null) }
    }

    fun refresh() {
        startedId?.let { load(it, initial = false) }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun load(deviceId: String, initial: Boolean) {
        _uiState.update { it.copy(isLoading = initial, error = null) }
        viewModelScope.launch {
            when (val result = repository.getDevice(deviceId)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isLoading = false, device = result.data, error = null)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun toggleTrust() {
        val device = _uiState.value.device ?: return
        val id = device.id ?: return
        if (_uiState.value.busyAction != null) return
        val next = !(device.trusted == true)
        _uiState.update { it.copy(busyAction = "trust") }
        viewModelScope.launch {
            when (val result = repository.trustDevice(id, next)) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(
                            busyAction = null,
                            message = if (next) "Устройство отмечено доверенным" else "Доверие снято",
                            device = it.device?.copy(trusted = next)
                        )
                    }
                    load(id, initial = false)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(busyAction = null, message = result.message)
                }
            }
        }
    }

    fun toggleBlock() {
        val device = _uiState.value.device ?: return
        val id = device.id ?: return
        if (_uiState.value.busyAction != null) return
        val next = !(device.blocked == true)
        _uiState.update { it.copy(busyAction = "block") }
        viewModelScope.launch {
            when (val result = repository.blockDevice(id, next)) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(
                            busyAction = null,
                            message = if (next) "Устройство заблокировано" else "Блокировка снята",
                            device = it.device?.copy(blocked = next)
                        )
                    }
                    load(id, initial = false)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(busyAction = null, message = result.message)
                }
            }
        }
    }

    fun delete() {
        val id = _uiState.value.device?.id ?: return
        if (_uiState.value.busyAction != null) return
        _uiState.update { it.copy(busyAction = "delete") }
        viewModelScope.launch {
            when (val result = repository.deleteDevice(id)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        busyAction = null,
                        deleted = true,
                        message = "Устройство удалено"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(busyAction = null, message = result.message)
                }
            }
        }
    }
}
