package com.example.gotravel.tours

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.ReviewDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TourDetailUiState(
    val tour: TourDto? = null,
    val reviews: List<ReviewDto> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isAddingToCart: Boolean = false,
    val message: String? = null,
    val requireLogin: Boolean = false,
    val rating: Int = 5,
    val comment: String = "",
    val isSubmittingReview: Boolean = false
)

/**
 * Детали тура: сам тур + отзывы + добавление в корзину.
 *
 * Добавление в корзину требует токен, поэтому при его отсутствии
 * поднимаем флаг [TourDetailUiState.requireLogin] и экран предлагает войти.
 */
@HiltViewModel
class TourDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TourDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var tourId: String? = null

    fun start(id: String) {
        if (tourId == id) return
        tourId = id
        _uiState.update { it.copy(isLoading = true, error = null) }
        load()
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        load()
    }

    fun onRatingChange(value: Int) = _uiState.update { it.copy(rating = value) }

    fun onCommentChange(value: String) = _uiState.update { it.copy(comment = value) }

    fun consumeMessage() = _uiState.update { it.copy(message = null, requireLogin = false) }

    /** После возврата со входа прячем подсказку «войдите в аккаунт». */
    fun syncAuth() {
        if (repository.isAuthorized && _uiState.value.requireLogin) {
            _uiState.update { it.copy(requireLogin = false) }
        }
    }

    fun addToCart() {
        val id = tourId ?: return
        val price = _uiState.value.tour?.price ?: return

        if (!repository.isAuthorized) {
            _uiState.update { it.copy(requireLogin = true) }
            return
        }

        _uiState.update { it.copy(isAddingToCart = true) }
        viewModelScope.launch {
            when (val result = repository.addToCart(id, price)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isAddingToCart = false, message = "Тур добавлен в корзину")
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isAddingToCart = false, message = result.message)
                }
            }
        }
    }

    fun submitReview(onDone: () -> Unit) {
        val id = tourId ?: return
        val state = _uiState.value
        if (!repository.isAuthorized) {
            _uiState.update { it.copy(requireLogin = true) }
            return
        }

        _uiState.update { it.copy(isSubmittingReview = true) }
        viewModelScope.launch {
            when (
                val result = repository.addReview(
                    tourId = id,
                    rating = state.rating,
                    comment = state.comment
                )
            ) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingReview = false,
                            message = "Отзыв сохранён",
                            reviews = listOf(result.data) + it.reviews,
                            comment = ""
                        )
                    }
                    onDone()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSubmittingReview = false, message = result.message)
                }
            }
        }
    }

    private fun load() {
        val id = tourId ?: return
        viewModelScope.launch {
            val tourResult = repository.getTour(id)
            val reviewsResult = repository.getTourReviews(id)

            _uiState.update { state ->
                when (tourResult) {
                    is GotravelResult.Success -> state.copy(
                        tour = tourResult.data,
                        reviews = (reviewsResult as? GotravelResult.Success)?.data.orEmpty(),
                        isLoading = false,
                        error = null
                    )

                    is GotravelResult.Failure -> state.copy(
                        isLoading = false,
                        error = tourResult.message
                    )
                }
            }
        }
    }
}
