package com.example.khlink.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.designsystem.components.GradientHeader
import com.example.khlink.core.designsystem.components.KhAvatar
import com.example.khlink.core.designsystem.components.KhErrorBanner
import com.example.khlink.core.designsystem.components.KhIconBubble
import com.example.khlink.core.designsystem.components.KhProgressBarThemed
import com.example.khlink.core.designsystem.components.KhSectionHeader
import com.example.khlink.core.designsystem.theme.KhLinkGradients

/** Профиль другого пользователя (открывается из чата или контактов). */
@Composable
fun UserProfileScreen(
    onBack: () -> Unit,
    viewModel: UserProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        GradientHeader(
            modifier = Modifier.fillMaxWidth(),
            gradient = KhLinkGradients.aurora,
            shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KhIconBubble(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Назад",
                        onClick = onBack,
                        size = 42.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Профиль",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    KhIconBubble(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Обновить",
                        onClick = viewModel::refresh,
                        size = 42.dp
                    )
                }

                Spacer(Modifier.height(16.dp))

                Box(contentAlignment = Alignment.BottomEnd) {
                    KhAvatar(
                        name = state.displayName,
                        url = state.avatarUrl,
                        size = 104.dp,
                        showOnline = true,
                        online = state.isOnline,
                        gradient = KhLinkGradients.sunset,
                        borderColor = Color.White.copy(alpha = 0.55f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = state.displayName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.username.isNotBlank()) {
                    Text(
                        text = "@${state.username}",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = state.presenceText,
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            KhErrorBanner(
                message = state.error.orEmpty(),
                onRetry = viewModel::refresh
            )
        }

        if (state.isLoading && state.user == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                KhProgressBarThemed(size = 28.dp)
            }
        } else {
            Spacer(Modifier.height(14.dp))
            KhSectionHeader(title = "О пользователе")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    if (state.username.isNotBlank()) {
                        UserProfileInfoRow(
                            icon = Icons.Default.Person,
                            label = "Username",
                            value = "@${state.username}"
                        )
                    }
                    if (state.email.isNotBlank()) {
                        UserProfileInfoRow(
                            icon = Icons.Default.Email,
                            label = "Email",
                            value = state.email
                        )
                    }
                    if (state.bio.isNotBlank()) {
                        UserProfileInfoRow(
                            icon = Icons.Default.Info,
                            label = "О себе",
                            value = state.bio
                        )
                    }
                    if (state.user == null || state.username.isBlank()) {
                        UserProfileInfoRow(
                            icon = Icons.Default.Info,
                            label = "ID",
                            value = state.userId
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun UserProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(
                    MaterialTheme.colorScheme.primaryContainer,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
