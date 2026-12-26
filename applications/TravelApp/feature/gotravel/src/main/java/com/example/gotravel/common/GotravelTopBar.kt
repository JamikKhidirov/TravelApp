package com.example.gotravel.common

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Единый верхний бар экранов GoTravel в стиле Ozon Travel:
 * круглая кнопка «назад» на белой подложке с тонкой обводкой,
 * крупный заголовок и слот действий справа.
 *
 * При скролле вниз ([collapsed] = true) бар плавно ужимается по высоте,
 * заголовок уменьшается и становится жирнее, подзаголовок растворяется,
 * а под баром появляется мягкая тень и разделитель.
 *
 * Панель сама учитывает status bar, поэтому экраны могут класть её
 * в Scaffold(topBar = ...) без дополнительных отступов.
 */
@Composable
fun GotravelTopBar(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    collapsed: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val collapse by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = GotravelMotion.Emphasized),
        label = "topBarCollapse"
    )
    val elevation by animateDpAsState(
        targetValue = if (collapsed) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 220, easing = GotravelMotion.Emphasized),
        label = "topBarElevation"
    )

    val barHeight = (64f - 10f * collapse).dp
    val titleSize = (22f - 5f * collapse).sp
    val titleLineHeight = (28f - 6f * collapse).sp
    val subtitleHeight = (17f * (1f - collapse)).dp
    val backSize = (40f - 4f * collapse).dp
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f * collapse)

    Surface(
        color = MaterialTheme.colorScheme.background,
        shadowElevation = elevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    modifier = Modifier.size(backSize),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 8.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = titleSize,
                        lineHeight = titleLineHeight,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(subtitleHeight)
                                .clipToBounds()
                        ) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    alpha = (1f - collapse).coerceIn(0f, 1f)
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(dividerColor)
            )
        }
    }
}
