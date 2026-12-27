package com.example.gotravel.tours

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.ReviewDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TourDetailUiState(
    val tour: TourDto? = null,
    val reviews: List<ReviewDto> = emptyList(),
    /** Карточка направления тура (/destinations/{id}). */
    val destination: DestinationDto? = null,
    /** Готовые предложения по направлению (/vouchers?destination_id=...). */
    val vouchers: List<VoucherDto> = emptyList(),
    /** Похожие туры: того же направления, а если их мало — из подборки /tours/featured. */
    val similarTours: List<TourDto> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isAddingToCart: Boolean = false,
    val isInCart: Boolean = false,
    val message: String? = null,
    /** Показываем подсказку «войдите в аккаунт» над панелью бронирования. */
    val requireLogin: Boolean = false,
    val rating: Int = 5,
    val comment: String = "",
    val isSubmittingReview: Boolean = false,
    val isReviewFormOpen: Boolean = false,
    /** id текущего пользователя — чтобы показать удаление только у своих отзывов. */
    val myUserId: String? = null,
    val deletingReviewId: String? = null
)

/**
 * Детали тура — полноценная карточка тура, а не просто описание:
 *
 *  - GET /tours/{id}            — сам тур;
 *  - GET /reviews/tour/{id}     — отзывы, сводка рейтинга;
 *  - GET /destinations/{id}     — карточка направления (описание, рейтинг, цена «от»);
 *  - GET /vouchers?destination_id=... — готовые предложения по направлению;
 *  - GET /tours?destination_id=... + GET /tours/featured — похожие туры;
 *  - GET /cart                  — уже ли тур в корзине;
 *  - POST /cart/add             — добавление в корзину;
 *  - POST /reviews              — публикация отзыва.
 *
 * Все запросы, кроме корзины и отзыва, публичные и не требуют токена.
 */
@HiltViewModel
class TourDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TourDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var tourId: String? = null
    private var wasAuthorized: Boolean = repository.isAuthorized

    fun start(id: String) {
        if (tourId == id) return
        tourId = id
        wasAuthorized = repository.isAuthorized
        _uiState.value = TourDetailUiState(isLoading = true)
        load()
    }

    fun retry() {
        if (tourId == null) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        load()
    }

    fun onRatingChange(value: Int) = _uiState.update { it.copy(rating = value.coerceIn(1, 5)) }

    fun onCommentChange(value: String) =
        _uiState.update { it.copy(comment = value.take(MAX_COMMENT_LENGTH)) }

    fun toggleReviewForm() =
        _uiState.update { it.copy(isReviewFormOpen = !it.isReviewFormOpen) }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun dismissLoginPrompt() = _uiState.update { it.copy(requireLogin = false) }

    /** Возврат на экран после входа: снимаем подсказку и обновляем корзину. */
    fun syncAuth() {
        val authorized = repository.isAuthorized
        if (authorized && _uiState.value.requireLogin) {
            _uiState.update { it.copy(requireLogin = false) }
        }
        if (authorized && !wasAuthorized) {
            refreshInCart()
            refreshMe()
        }
        wasAuthorized = authorized
    }

    private fun refreshMe() {
        if (!repository.isAuthorized) return
        viewModelScope.launch {
            val me = (repository.me() as? GotravelResult.Success)?.data ?: return@launch
            val myUserId = me.user?.id ?: me.userId
            if (myUserId != null) _uiState.update { it.copy(myUserId = myUserId) }
        }
    }

    fun addToCart() {
        val id = tourId ?: return
        val state = _uiState.value
        val price = state.tour?.price ?: return

        if (state.tour?.available == false) {
            _uiState.update { it.copy(message = "На этот тур пока нет свободных мест") }
            return
        }
        if (!repository.isAuthorized) {
            _uiState.update {
                it.copy(
                    requireLogin = true,
                    message = "Войдите в аккаунт, чтобы добавить тур в корзину"
                )
            }
            return
        }
        if (state.isAddingToCart || state.isInCart) return

        _uiState.update { it.copy(isAddingToCart = true) }
        viewModelScope.launch {
            when (val result = repository.addToCart(id, price)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isAddingToCart = false,
                        isInCart = true,
                        requireLogin = false,
                        message = "Тур добавлен в корзину"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isAddingToCart = false, message = result.message)
                }
            }
        }
    }

    fun submitReview() {
        val id = tourId ?: return
        val state = _uiState.value
        if (!repository.isAuthorized) {
            _uiState.update {
                it.copy(
                    requireLogin = true,
                    message = "Войдите в аккаунт, чтобы оставить отзыв"
                )
            }
            return
        }
        if (state.isSubmittingReview) return

        _uiState.update { it.copy(isSubmittingReview = true) }
        viewModelScope.launch {
            when (
                val result = repository.addReview(
                    tourId = id,
                    rating = state.rating,
                    comment = state.comment
                )
            ) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isSubmittingReview = false,
                        message = "Спасибо! Отзыв опубликован",
                        reviews = listOf(result.data) + it.reviews,
                        comment = "",
                        rating = 5,
                        isReviewFormOpen = false
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSubmittingReview = false, message = result.message)
                }
            }
        }
    }

    /** Удаление собственного отзыва (DELETE /reviews/{id}). */
    fun deleteReview(reviewId: String) {
        val state = _uiState.value
        if (state.deletingReviewId != null || reviewId.isBlank()) return
        _uiState.update { it.copy(deletingReviewId = reviewId) }
        viewModelScope.launch {
            when (val result = repository.deleteReview(reviewId)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        deletingReviewId = null,
                        reviews = it.reviews.filterNot { review -> review.id == reviewId },
                        message = "Отзыв удалён"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(deletingReviewId = null, message = result.message)
                }
            }
        }
    }

    private fun load() {
        val id = tourId ?: return
        viewModelScope.launch {
            when (val tourResult = repository.getTour(id)) {
                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = tourResult.message)
                }

                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(
                            tour = tourResult.data,
                            isLoading = false,
                            error = null
                        )
                    }
                    loadExtras(id, tourResult.data)
                }
            }
        }
    }

    /** Второстепенные блоки грузим параллельно и не блокируем ими показ тура. */
    private suspend fun loadExtras(id: String, tour: TourDto) {
        coroutineScope {
            val destinationId = tour.destinationId?.takeIf { it.isNotBlank() }

            val reviewsDeferred = async { repository.getTourReviews(id) }
            val destinationDeferred = destinationId?.let { async { repository.getDestination(it) } }
            val vouchersDeferred = destinationId?.let {
                async { repository.getVouchers(destinationId = it, page = 1, pageSize = 8) }
            }
            val destinationToursDeferred = destinationId?.let {
                async { repository.getTours(page = 1, destinationId = it) }
            }
            val featuredDeferred = async { repository.getFeaturedTours(limit = 12) }
            val cartDeferred = if (repository.isAuthorized) {
                async { repository.getCart() }
            } else {
                null
            }
            val meDeferred = if (repository.isAuthorized) {
                async { repository.me() }
            } else {
                null
            }

            val reviews = reviewsDeferred.await().dataOrNull().orEmpty()
            val me = meDeferred?.await()?.dataOrNull()
            val myUserId = me?.user?.id ?: me?.userId
            val destination = destinationDeferred?.await()?.dataOrNull()
            val vouchers = vouchersDeferred?.await()?.dataOrNull()?.items.orEmpty()
                .filter { it.isActive != false }
            val destinationTours =
                destinationToursDeferred?.await()?.dataOrNull()?.items.orEmpty()
            val featured = featuredDeferred.await().dataOrNull().orEmpty()
            val cart = cartDeferred?.await()?.dataOrNull()

            val similar = buildList {
                destinationTours
                    .filter { it.id != null && it.id != id }
                    .forEach { add(it) }
                if (size < SIMILAR_LIMIT) {
                    featured
                        .filter { item ->
                            item.id != null && item.id != id && none { it.id == item.id }
                        }
                        .forEach { if (size < SIMILAR_LIMIT) add(it) }
                }
            }

            val inCart = cart?.items?.any { it.tourId == id } == true

            _uiState.update { state ->
                state.copy(
                    reviews = reviews.sortedByDescending { it.createdAt.orEmpty() },
                    destination = destination,
                    vouchers = vouchers.take(6),
                    similarTours = similar,
                    isInCart = state.isInCart || inCart,
                    myUserId = myUserId,
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    private fun refreshInCart() {
        val id = tourId ?: return
        if (!repository.isAuthorized) return
        viewModelScope.launch {
            val cart = repository.getCart().dataOrNull() ?: return@launch
            val inCart = cart.items?.any { it.tourId == id } == true
            if (inCart) _uiState.update { it.copy(isInCart = true) }
        }
    }

    private companion object {
        const val SIMILAR_LIMIT = 8
        const val MAX_COMMENT_LENGTH = 1000
    }
}

private fun <T> GotravelResult<T>.dataOrNull(): T? = when (this) {
    is GotravelResult.Success -> data
    is GotravelResult.Failure -> null
}
