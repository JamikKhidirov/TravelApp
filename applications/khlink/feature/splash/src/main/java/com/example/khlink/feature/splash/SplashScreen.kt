package com.example.khlink.feature.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.designsystem.components.KhProgressBar
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import kotlinx.coroutines.delay

/**
 * Живой сплэш: градиент, плавающие частицы, пружинная анимация логотипа
 * и нативный ProgressBar внизу (View-интероп).
 */
@Composable
fun SplashScreen(
    versionName: String,
    onFinished: (Boolean) -> Unit,
    fastStart: Boolean = false,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val isAuthorized by viewModel.isAuthorized.collectAsStateWithLifecycle()
    val currentAuthorized by rememberUpdatedState(isAuthorized)
    val currentFastStart by rememberUpdatedState(fastStart)

    var revealed by remember { mutableStateOf(false) }
    val logoScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.55f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logoScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(500),
        label = "logoAlpha"
    )
    val letterSpacing by animateFloatAsState(
        targetValue = if (revealed) (-1f) else 10f,
        animationSpec = tween(900),
        label = "letterSpacing"
    )

    LaunchedEffect(Unit) {
        revealed = true
        // Запуск из уведомления о входящем звонке не должен ждать анимацию сплэша.
        if (!currentFastStart) {
            delay(2_100)
        }
        onFinished(currentAuthorized)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(KhLinkGradients.aurora))
    ) {
        SplashParticles()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1.1f))

            Box(
                modifier = Modifier
                    .size(106.dp)
                    .alpha(logoAlpha)
                    .scale(logoScale)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.17f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "khLink",
                color = Color.White,
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = letterSpacing.sp
            )

            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(700, delayMillis = 350))
            ) {
                Text(
                    text = "Общение без границ",
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            KhProgressBar(size = 26.dp, color = Color.White)

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Безопасно подключаемся…",
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.labelMedium
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "v$versionName",
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun SplashParticles() {
    val transition = rememberInfiniteTransition(label = "splashParticles")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particlePhase"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val seeds = listOf(
            0.12f, 0.28f, 0.41f, 0.57f, 0.66f, 0.73f,
            0.88f, 0.95f, 0.34f, 0.52f, 0.79f, 0.18f
        )
        seeds.forEachIndexed { index, seed ->
            val speed = 0.10f + index * 0.006f
            val x = size.width * ((seed + phase * speed) % 1f)
            val y = size.height * ((seed * 0.73f + (1f - phase) * 0.22f) % 1f)
            val radius = size.minDimension * (0.0035f + (index % 4) * 0.0018f)
            drawCircle(
                color = Color.White.copy(alpha = 0.06f + (index % 5) * 0.018f),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}
