package com.example.gotravel.tours

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.asDate
import com.example.gotravel.common.asMoney
import com.example.gotravel.common.asStars
import com.example.uikit.uicomponents.buttons.MainButton

/**
 * Экран деталей тура.
 *
 * Содержит всё, что есть в API про тур: описание, даты, цену,
 * отзывы и форму отзыва. Кнопка «В корзину» дергает POST /cart/add.
 */
@Composable
fun TourDetailScreen(
    tourId: String,
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenCart: () -> Unit,
    viewModel: TourDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(tourId) { viewModel.start(tourId) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(uiState.requireLogin) {
        if (uiState.requireLogin) {
            snackbarHostState.showSnackbar("Сначала войдите в аккаунт")
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { GotravelTopBar(title = "Тур", onBack = onBack) }
    ) { padding ->

        when {
            uiState.isLoading -> GotravelListSkeleton(rows = 3)

            uiState.error != null -> ErrorState(
                message = uiState.error!!,
                onRetry = viewModel::retry
            )

            uiState.tour != null -> {
                val tour = uiState.tour!!

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                ) {
                    AsyncImage(
                        model = tour.imageUrl,
                        contentDescription = tour.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = tour.title ?: "Тур",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${tour.durationDays ?: 0} дн. · " +
                                "${tour.startDate.asDate()} — ${tour.endDate.asDate()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tour.price.asMoney(tour.currency),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )

                        val description = tour.description
                        if (!description.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        MainButton(
                            textButton = if (uiState.isAddingToCart) "Добавляем…" else "В корзину",
                            onClickButton = viewModel::addToCart,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (uiState.requireLogin) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                androidx.compose.material3.TextButton(onClick = onLoginClick) {
                                    Text("Войти в аккаунт")
                                }
                                androidx.compose.material3.TextButton(onClick = onOpenCart) {
                                    Text("Открыть корзину")
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                        Text(
                            text = "Отзывы (${uiState.reviews.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))

                        if (uiState.reviews.isEmpty()) {
                            Text(
                                text = "Пока никто не оставил отзыв",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            uiState.reviews.forEach { review ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = review.rating.asStars(),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = review.comment ?: "Без комментария",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = review.createdAt.asDate(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Форма отзыва
                        Text(
                            text = "Оставить отзыв",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row {
                            (1..5).forEach { star ->
                                IconButton(onClick = { viewModel.onRatingChange(star) }) {
                                    Icon(
                                        imageVector = if (star <= uiState.rating) {
                                            Icons.Default.Star
                                        } else {
                                            Icons.Default.StarBorder
                                        },
                                        contentDescription = "$star",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = uiState.comment,
                            onValueChange = viewModel::onCommentChange,
                            placeholder = { Text("Ваш отзыв") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        MainButton(
                            textButton = if (uiState.isSubmittingReview) "Отправляем…" else "Отправить отзыв",
                            onClickButton = { viewModel.submitReview {} },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
