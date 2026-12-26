package com.example.gotravel.common

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer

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
    shape: Shape? = null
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
        onClick = onClick
    )
}
