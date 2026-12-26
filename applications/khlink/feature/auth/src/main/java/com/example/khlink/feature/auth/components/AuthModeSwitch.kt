package com.example.khlink.feature.auth.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.khlink.feature.auth.AuthMode


@Composable
fun AuthModeSwitch(
    mode: AuthMode,
    onSwitch: (AuthMode) -> Unit
) {
    val isLogin = mode == AuthMode.LOGIN
    val accent by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = tween(200),
        label = "authSwitchAccent"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isLogin) "Нет аккаунта?" else "Уже есть аккаунт?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = if (isLogin) "Зарегистрироваться" else "Войти",
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable {
                    onSwitch(if (isLogin) AuthMode.REGISTER else AuthMode.LOGIN)
                }
                .padding(vertical = 4.dp)
        )
    }
}
