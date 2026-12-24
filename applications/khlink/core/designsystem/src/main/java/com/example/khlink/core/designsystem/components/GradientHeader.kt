package com.example.khlink.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.khlink.core.designsystem.theme.KhLinkGradients

/**
 * Градиентная шапка с декоративными кругами. Используется на главной,
 * в профиле и на экране входа, чтобы приложение не выглядело плоским.
 */
@Composable
fun GradientHeader(
    modifier: Modifier = Modifier,
    gradient: List<Color> = KhLinkGradients.aurora,
    shape: Shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(gradient))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.minDimension * 0.46f,
                center = Offset(size.width * 0.94f, size.height * 0.05f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.minDimension * 0.30f,
                center = Offset(size.width * 0.05f, size.height * 0.92f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.minDimension * 0.18f,
                center = Offset(size.width * 0.72f, size.height * 0.78f)
            )
        }
        content()
    }
}
