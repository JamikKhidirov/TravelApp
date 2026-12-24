package com.example.khlink.feature.calls

import com.example.khlink.core.domain.model.CallRecord

enum class CallFilter { ALL, MISSED }

data class CallsUiState(
    val calls: List<CallRecord> = emptyList(),
    val filter: CallFilter = CallFilter.ALL,
    val isLoading: Boolean = true,
    val isStartingCall: Boolean = false,
    val startingCallId: String? = null,
    val error: String? = null
) {
    fun visibleCalls(): List<CallRecord> = calls.filter { call ->
        filter == CallFilter.ALL || call.isMissed
    }
}

/** Намерения экрана истории звонков (MVI). */
sealed interface CallsIntent {
    data object Refresh : CallsIntent
    data class FilterChanged(val filter: CallFilter) : CallsIntent
    data class CallClicked(val call: CallRecord) : CallsIntent
    data object DismissError : CallsIntent
}

/** Одноразовые эффекты экрана звонков. */
sealed interface CallsEffect {
    data class OpenCall(val launch: CallLaunch) : CallsEffect
    data class ShowNotice(val message: String) : CallsEffect
}
