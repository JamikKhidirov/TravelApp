package com.example.network

import android.health.connect.datatypes.ExerciseRoute
import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.location.domain.LocationClient
import com.example.telegram.sender.LocationSender
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch


@HiltViewModel
class LocationViewModel @Inject constructor(
    private val locationClient: LocationClient,
    private val locationSender: LocationSender,
    ) : ViewModel(){


    private var collectJob: Job? = null

    private val _lastLocation = MutableStateFlow<Location?>(null)
    val lastLocation: StateFlow<Location?> = _lastLocation.asStateFlow()


    private val _sendResult = MutableSharedFlow<Result<Unit>>(extraBufferCapacity = 1)
    val sendResult: SharedFlow<Result<Unit>> = _sendResult.asSharedFlow()


    fun startTracking(chatId: String = "1819756249") {
        if (collectJob?.isActive == true) return
        collectJob = viewModelScope.launch {
            locationClient.getLocationUpdates(5000L)
                .catch { e ->
                    Log.e("LocationVM", "Ошибка получения локации: ${e.message}", e)
                }
                .collect { location ->
                    if (location == null) return@collect
                    _lastLocation.value = location
                    Log.d("LocationVM", "Новая локация: ${location.latitude}, ${location.longitude}")

                    // Отправляем в бот
                    val result: Result<Unit> = runCatching {
                        locationSender.sendLocationToBot(
                            lat = location.latitude,
                            lon = location.longitude,
                            chatId = chatId
                        )
                    }
                    _sendResult.tryEmit(result)
                }
        }
    }

    fun stopTracking() {
        collectJob?.cancel()
        collectJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTracking()
    }
}