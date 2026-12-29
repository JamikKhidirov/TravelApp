package com.example.gotravel.common

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/*
 * Единая «моторика» GoTravel: кривые, пружины и тактильный отклик карточек.
 * Используется во всех экранах, чтобы анимации ощущались как одна система.
 */

object GotravelMotion {
    /** Плавный «эмфазед»-разгон и мягкое торможение — для переходов и появлений. */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Быстрый выход для исчезновения. */
    val Exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    const val DURATION_FAST = 180
    const val DURATION_MEDIUM = 300
    const val DURATION_SLOW = 420
}

/**
 * Пружинный масштаб для уже кликабельных поверхностей (Surface(onClick = ...)):
 * передайте один и тот же interactionSource в Surface и получите лёгкое
 * «вдавливание» карточки без потери стандартного ripple.
 */
@Composable
fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "pressScale"
    )
    return scale
}

/**
 * Кликабельная поверхность с пружинным «вдавливанием» при нажатии
 * и аккуратным ripple внутри формы. Используется для карточек, плиток и чипов.
 */
@Composable
fun Modifier.pressScaleClickable(
    onClick: () -> Unit,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    shape: Shape? = null,
    role: Role? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "pressScale"
    )
    var result = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    if (shape != null) {
        result = result.clip(shape)
    }
    return result.clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        enabled = enabled,
        role = role,
        onClick = onClick
    )
}

/**
 * Мягкое появление блока при первом показе: fade + короткий подъём.
 * [index] задаёт каскадную задержку (stagger), чтобы списки и плитки
 * раскрывались «волной», а не появлялись все разом.
 */
@Composable
fun Modifier.revealOnAppear(
    index: Int = 0,
    key: Any? = null,
    distanceDp: Int = 16,
    initialScale: Float = 0.985f
): Modifier {
    var visible by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { visible = true }
    val delay = (index.coerceIn(0, 8)) * 45
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 360,
            delayMillis = delay,
            easing = GotravelMotion.Emphasized
        ),
        label = "revealAlpha"
    )
    val offset by animateDpAsState(
        targetValue = if (visible) 0.dp else distanceDp.dp,
        animationSpec = tween(
            durationMillis = 440,
            delayMillis = delay,
            easing = GotravelMotion.Emphasized
        ),
        label = "revealOffset"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else initialScale,
        animationSpec = tween(
            durationMillis = 440,
            delayMillis = delay,
            easing = GotravelMotion.Emphasized
        ),
        label = "revealScale"
    )
    return this.graphicsLayer {
        this.alpha = alpha
        translationY = offset.toPx()
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 0.35f)
    }
}

/**
 * Параллакс обложки в детальных экранах: при скролле вниз картинка
 * слегка замедляется и увеличивается, создавая глубину.
 */
fun Modifier.heroParallax(listState: LazyListState, maxShiftPx: Float = 220f): Modifier =
    graphicsLayer {
        val offset = if (listState.firstVisibleItemIndex == 0) {
            listState.firstVisibleItemScrollOffset
        } else {
            0
        }
        val progress = (offset / maxShiftPx).coerceIn(0f, 1f)
        translationY = offset * 0.42f
        scaleX = 1f + progress * 0.06f
        scaleY = 1f + progress * 0.06f
        transformOrigin = TransformOrigin(0.5f, 0.4f)
    }
