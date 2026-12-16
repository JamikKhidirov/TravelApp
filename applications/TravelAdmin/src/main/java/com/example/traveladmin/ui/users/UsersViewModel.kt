package com.example.traveladmin.ui.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.result.GotravelResult
import com.example.traveladmin.data.AdminRepository
import com.example.traveladmin.ui.ListUiState
import com.example.traveladmin.ui.dataOrNull
import com.example.traveladmin.ui.failureMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserDetailsUi(
    val isLoading: Boolean = false,
    val sessions: List<SessionDto> = emptyList(),
    val devices: List<DeviceDto> = emptyList(),
    val events: List<AuthEventDto> = emptyList(),
    val error: String? = null
)

data class UsersUiState(
    val list: ListUiState<UserDto> = ListUiState(),
    val onlyBlocked: Boolean = false,
    val actionUserId: String? = null,
    val detailsUserId: String? = null,
    val details: UserDetailsUi = UserDetailsUi(),
    val message: String? = null,
    val error: String? = null
)

/**
 * Пользователи: постраничный список, блокировки и карточка сессий/устройств.
 */
@HiltViewModel
class UsersViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsersUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() = load(reset = true)

    fun loadMore() {
        val list = _uiState.value.list
        if (list.isLoading || list.isEndReached) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        loadJob?.cancel()
        val current = _uiState.value.list
        val nextPage = if (reset) 1 else current.page + 1

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    list = it.list.copy(
                        isLoading = true,
                        isRefreshing = !reset,
                        error = null
                    )
                )
            }

            when (val result = repository.getUsers(nextPage)) {
                is GotravelResult.Success -> {
                    val page = result.data
                    _uiState.update { state ->
                        val merged = if (reset) page.items else state.list.items + page.items
                        val total = page.total ?: state.list.total
                        val byTotal = total != null && merged.size >= total
                        val byPages = page.totalPages?.let { nextPage >= it } ?: false
                        val end = page.items.isEmpty() || byTotal || byPages

                        state.copy(
                            list = ListUiState(
                                items = merged,
                                isLoading = false,
                                isRefreshing = false,
                                error = null,
                                page = nextPage,
                                total = total,
                                isEndReached = end
                            )
                        )
                    }
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        list = it.list.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = result.message
                        )
                    )
                }
            }
        }
    }

    fun setBlockedFilter(onlyBlocked: Boolean) {
        _uiState.update { it.copy(onlyBlocked = onlyBlocked) }
    }

    fun block(userId: String, reason: String) = perform(userId) {
        repository.blockUser(userId, reason)
    }

    fun unblock(userId: String) = perform(userId) {
        repository.unblockUser(userId)
    }

    fun logoutAll(userId: String) = perform(userId) {
        repository.logoutAllUserSessions(userId)
    }

    private fun perform(userId: String, action: suspend () -> GotravelResult<Unit>) {
        if (_uiState.value.actionUserId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionUserId = userId, error = null) }
            when (val result = action()) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(actionUserId = null, message = "Операция выполнена")
                    }
                    refresh()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(actionUserId = null, error = result.message)
                }
            }
        }
    }

    fun openDetails(userId: String) {
        _uiState.update {
            it.copy(
                detailsUserId = userId,
                details = UserDetailsUi(isLoading = true)
            )
        }
        viewModelScope.launch {
            val sessions = repository.getUserSessions(userId)
            val devices = repository.getUserDevices(userId)
            val events = repository.getUserEvents(userId)

            val error = sessions.failureMessage()
                ?: devices.failureMessage()
                ?: events.failureMessage()

            _uiState.update {
                it.copy(
                    details = UserDetailsUi(
                        isLoading = false,
                        sessions = sessions.dataOrNull().orEmpty(),
                        devices = devices.dataOrNull().orEmpty(),
                        events = events.dataOrNull().orEmpty(),
                        error = error
                    )
                )
            }
        }
    }

    fun closeDetails() {
        _uiState.update {
            it.copy(detailsUserId = null, details = UserDetailsUi())
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }
}
