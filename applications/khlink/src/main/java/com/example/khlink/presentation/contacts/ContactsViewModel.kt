package com.example.khlink.presentation.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.Chat
import com.example.khlink.domain.model.Contact
import com.example.khlink.domain.model.User
import com.example.khlink.domain.usecase.AcceptContactUseCase
import com.example.khlink.domain.usecase.AddContactUseCase
import com.example.khlink.domain.usecase.GetContactRequestsUseCase
import com.example.khlink.domain.usecase.GetContactsUseCase
import com.example.khlink.domain.usecase.SearchUsersUseCase
import com.example.khlink.domain.usecase.StartPrivateChatUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactsUiState(
    val contacts: List<Contact> = emptyList(),
    val requests: List<Contact> = emptyList(),
    val foundUsers: List<User> = emptyList(),
    val query: String = "",
    val onlyOnline: Boolean = false,
    val isLoading: Boolean = true,
    val isSearching: Boolean = false,
    val pendingUserId: String? = null,
    val error: String? = null,
    val notice: String? = null,
    val openedChat: Chat? = null
) {
    fun visibleContacts(): List<Contact> =
        contacts
            .filter { !onlyOnline || it.user.isOnline }
            .sortedWith(
                compareByDescending<Contact> { it.user.isOnline }
                    .thenBy { it.user.shownName.lowercase() }
            )

    fun visibleRequests(): List<Contact> = requests
}

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val getContactsUseCase: GetContactsUseCase,
    private val getContactRequestsUseCase: GetContactRequestsUseCase,
    private val addContactUseCase: AddContactUseCase,
    private val acceptContactUseCase: AcceptContactUseCase,
    private val searchUsersUseCase: SearchUsersUseCase,
    private val startPrivateChatUseCase: StartPrivateChatUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactsUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun refresh() {
        load(showLoading = _uiState.value.contacts.isEmpty())
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value, foundUsers = emptyList()) }

        searchJob?.cancel()
        val trimmed = value.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(isSearching = false) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(350)
            _uiState.update { it.copy(isSearching = true) }
            when (val result = searchUsersUseCase(trimmed)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(foundUsers = result.data, isSearching = false)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(isSearching = false, error = result.message)
                }
            }
        }
    }

    fun toggleOnline() {
        _uiState.update { it.copy(onlyOnline = !it.onlyOnline) }
    }

    fun addContact(userId: String) {
        if (_uiState.value.pendingUserId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingUserId = userId, error = null) }
            when (val result = addContactUseCase(userId)) {
                is KhResult.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingUserId = null,
                            notice = "Заявка в контакты отправлена"
                        )
                    }
                    load(showLoading = false)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(pendingUserId = null, error = result.message)
                }
            }
        }
    }

    fun acceptRequest(userId: String) {
        if (_uiState.value.pendingUserId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingUserId = userId, error = null) }
            when (val result = acceptContactUseCase(userId)) {
                is KhResult.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingUserId = null,
                            notice = "Контакт добавлен",
                            requests = it.requests.filterNot { request ->
                                request.user.id == userId
                            }
                        )
                    }
                    load(showLoading = false)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(pendingUserId = null, error = result.message)
                }
            }
        }
    }

    fun openChat(userId: String) {
        if (_uiState.value.pendingUserId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingUserId = userId, error = null) }
            when (val result = startPrivateChatUseCase(userId)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(pendingUserId = null, openedChat = result.data)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(pendingUserId = null, error = result.message)
                }
            }
        }
    }

    fun consumeOpenedChat() {
        _uiState.update { it.copy(openedChat = null) }
    }

    fun consumeNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun load(showLoading: Boolean) {
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = showLoading && it.contacts.isEmpty(),
                    error = null
                )
            }

            val contactsResult = getContactsUseCase()
            val requestsResult = getContactRequestsUseCase()

            val contacts = (contactsResult as? KhResult.Success)?.data
            val requests = (requestsResult as? KhResult.Success)?.data

            val error = when {
                contacts != null -> null
                contactsResult is KhResult.Failure -> contactsResult.message
                requestsResult is KhResult.Failure -> requestsResult.message
                else -> null
            }

            _uiState.update { current ->
                current.copy(
                    contacts = contacts ?: current.contacts,
                    requests = requests ?: current.requests,
                    isLoading = false,
                    error = error
                )
            }
        }
    }
}
