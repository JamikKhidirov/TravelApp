package com.example.khlink.core.designsystem.components

import android.content.res.ColorStateList
import android.widget.ProgressBar
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Места, где классический View реально удобнее Compose:
 *  - нативный ProgressBar (крутилка) для кнопок/сплэша.
 */

@Composable
fun KhProgressBar(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    color: Color = Color.White
) {
    AndroidView(
        factory = { context ->
            ProgressBar(context).apply {
                isIndeterminate = true
                indeterminateTintList = ColorStateList.valueOf(color.toArgb())
            }
        },
        update = { view ->
            view.indeterminateTintList = ColorStateList.valueOf(color.toArgb())
        },
        modifier = modifier.size(size)
    )
}

@Composable
fun KhProgressBarThemed(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    KhProgressBar(
        modifier = modifier,
        size = size,
        color = MaterialTheme.colorScheme.primary
    )
}
