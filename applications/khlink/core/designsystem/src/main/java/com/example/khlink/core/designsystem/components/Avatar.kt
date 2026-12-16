package com.example.khlink.core.designsystem.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.common.initials

/**
 * Аватар с градиентной подложкой и инициалами. Если картинка не загрузилась —
 * остаётся красивый цветной кружок, а не серая дыра.
 */
@Composable
fun KhAvatar(
    name: String,
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    online: Boolean = false,
    showOnline: Boolean = false,
    gradient: List<Color> = KhLinkGradients.primary,
    borderColor: Color? = null
) {
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(gradient))
                .then(
                    if (borderColor != null) {
                        Modifier.border(2.dp, borderColor, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.initials(),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value / 2.9f).sp
            )

            if (!url.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = url,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (painter.state) {
                        is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                        else -> Unit
                    }
                }
            }
        }

        if (showOnline && online) {
            OnlineDot(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp),
                ringColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
fun OnlineDot(
    modifier: Modifier = Modifier,
    ringColor: Color = MaterialTheme.colorScheme.surface,
    color: Color = Color(0xFF22C55E)
) {
    val transition = rememberInfiniteTransition(label = "online")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onlinePulse"
    )

    Box(
        modifier = modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(ringColor)
            .padding(3.dp)
            .background(color, CircleShape)
            .scale(pulse)
    )
}
