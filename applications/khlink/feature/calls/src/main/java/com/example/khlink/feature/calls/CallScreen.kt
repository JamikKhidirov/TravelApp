package com.example.khlink.feature.calls

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.common.asDuration
import com.example.khlink.core.designsystem.components.KhAvatar
import com.example.khlink.core.designsystem.components.KhProgressBar
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import livekit.org.webrtc.EglBase
import livekit.org.webrtc.RendererCommon

private val CallBackground = Brush.verticalGradient(
    listOf(Color(0xFF0E1224), Color(0xFF1A2042), Color(0xFF10142A))
)

@Composable
fun CallScreen(
    onClose: () -> Unit,
    autoAnswer: Boolean = false,
    onAnswered: () -> Unit = {},
    viewModel: CallViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val latestState by rememberUpdatedState(state)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val eglBase = remember { EglBase.create() }
    DisposableEffect(eglBase) {
        onDispose { runCatching { eglBase.release() } }
    }

    // Окно звонка: экран не гаснет, входящий звонок показывается поверх блокировки
    // и будит экран, а при уходе с экрана звонка флаги снимаются.
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity, state.isIncoming) {
        if (activity != null) {
            CallWindowController.onCallScreenEntered(activity, state.isIncoming)
        }
        onDispose {
            if (activity != null) {
                CallWindowController.onCallScreenLeft(activity)
            }
        }
    }
    LaunchedEffect(activity, state.phase) {
        if (state.phase == CallPhase.CONNECTING || state.phase == CallPhase.CONNECTED) {
            activity?.let(CallWindowController::dismissKeyguard)
            onAnswered()
        }
    }

    var hasRequestedPermissions by rememberSaveable { mutableStateOf(false) }
    var pendingForAnswer by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val required = callPermissions(latestState.isVideo)
        val granted = required.all { permission ->
            result[permission] == true ||
                ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        }
        if (granted) {
            viewModel.onIntent(CallIntent.PermissionsGranted(forAnswer = pendingForAnswer))
        } else {
            val activity = context.findActivity()
            val permanentlyDenied = hasRequestedPermissions &&
                activity != null &&
                required.any { permission ->
                    ContextCompat.checkSelfPermission(context, permission) !=
                        PackageManager.PERMISSION_GRANTED &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(
                            activity,
                            permission
                        )
                }
            hasRequestedPermissions = true
            viewModel.onIntent(
                CallIntent.PermissionsDenied(
                    forAnswer = pendingForAnswer,
                    permanentlyDenied = permanentlyDenied
                )
            )
        }
    }

    // Запрашивает разрешения или сразу продолжает звонок, если они уже выданы.
    val requestPermissions: (Boolean) -> Unit = { forAnswer ->
        pendingForAnswer = forAnswer
        val required = callPermissions(latestState.isVideo)
        if (hasCallPermissions(context, required)) {
            viewModel.onIntent(CallIntent.PermissionsGranted(forAnswer = forAnswer))
        } else {
            permissionLauncher.launch(required)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                CallEffect.Close -> onClose()
                CallEffect.OpenSettings -> {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                        if (context !is Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    runCatching { context.startActivity(intent) }
                }
                is CallEffect.ShowNotice ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!state.isIncoming &&
            state.phase == CallPhase.PREPARING &&
            !state.permissionsDenied
        ) {
            requestPermissions(false)
        }
    }

    // Действие «Ответить» из уведомления о входящем звонке: сразу запрашиваем
    // разрешения и подключаемся без дополнительного нажатия на экране звонка.
    LaunchedEffect(autoAnswer, state.isIncoming, state.phase, state.permissionsDenied) {
        if (autoAnswer &&
            state.isIncoming &&
            state.phase == CallPhase.INCOMING &&
            !state.permissionsDenied
        ) {
            requestPermissions(true)
        }
    }

    // После возврата из системных настроек повторно проверяем разрешения.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val current = latestState
                if (current.permissionsDenied &&
                    hasCallPermissions(context, callPermissions(current.isVideo))
                ) {
                    viewModel.onIntent(
                        CallIntent.PermissionsGranted(
                            forAnswer = current.permissionsForAnswer
                        )
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        if (state.permissionsDenied) {
            if (state.isIncoming) {
                viewModel.onIntent(CallIntent.Decline)
            } else {
                viewModel.onIntent(CallIntent.End)
            }
            return@BackHandler
        }
        when (state.phase) {
            CallPhase.CONNECTED, CallPhase.CONNECTING, CallPhase.PREPARING -> {
                if (state.isIncoming && state.phase == CallPhase.PREPARING) {
                    viewModel.onIntent(CallIntent.Decline)
                } else {
                    viewModel.onIntent(CallIntent.End)
                }
            }

            CallPhase.INCOMING -> viewModel.onIntent(CallIntent.Decline)
            CallPhase.ENDED, CallPhase.ERROR -> onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CallBackground)
    ) {
        if (state.permissionsDenied) {
            CallPermissionsContent(
                state = state,
                onAllow = { requestPermissions(state.permissionsForAnswer) },
                onCheck = {
                    val required = callPermissions(state.isVideo)
                    if (hasCallPermissions(context, required)) {
                        viewModel.onIntent(
                            CallIntent.PermissionsGranted(
                                forAnswer = state.permissionsForAnswer
                            )
                        )
                    } else {
                        Toast.makeText(
                            context,
                            "Разрешение ещё не выдано",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onOpenSettings = { viewModel.onIntent(CallIntent.OpenSettings) },
                onCancel = {
                    if (state.isIncoming) {
                        viewModel.onIntent(CallIntent.Decline)
                    } else {
                        viewModel.onIntent(CallIntent.End)
                    }
                }
            )
        } else {
            when (state.phase) {
                CallPhase.INCOMING -> IncomingCallContent(
                    state = state,
                    onAnswer = { requestPermissions(true) },
                    onDecline = { viewModel.onIntent(CallIntent.Decline) }
                )

                CallPhase.PREPARING, CallPhase.CONNECTING -> ConnectingCallContent(
                    state = state,
                    onCancel = { viewModel.onIntent(CallIntent.End) }
                )

                CallPhase.CONNECTED -> ConnectedCallContent(
                    state = state,
                    eglBase = eglBase,
                    onIntent = viewModel::onIntent
                )

                CallPhase.ENDED -> EndedCallContent(
                    state = state,
                    onClose = onClose
                )

                CallPhase.ERROR -> ErrorCallContent(
                    state = state,
                    onRetry = {
                        viewModel.onIntent(CallIntent.Retry)
                        requestPermissions(state.isIncoming)
                    },
                    onClose = {
                        viewModel.onIntent(CallIntent.End)
                        onClose()
                    }
                )
            }
        }
    }
}

private fun callPermissions(video: Boolean): Array<String> =
    if (video) {
        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
    } else {
        arrayOf(Manifest.permission.RECORD_AUDIO)
    }

private fun hasCallPermissions(context: Context, permissions: Array<String>): Boolean =
    permissions.all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun CallPermissionsContent(
    state: CallUiState,
    onAllow: () -> Unit,
    onCheck: () -> Unit,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit
) {
    val access = if (state.isVideo) "микрофону и камере" else "микрофону"
    val reason = if (state.permissionsForAnswer) {
        "Чтобы ответить на звонок, разрешите доступ к $access."
    } else {
        "Чтобы позвонить, разрешите доступ к $access."
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KhAvatar(
            name = state.title,
            url = state.avatarUrl,
            size = 104.dp,
            gradient = KhLinkGradients.aurora,
            borderColor = Color.White.copy(alpha = 0.25f)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Нужны разрешения",
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = reason,
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        if (state.permissionsPermanentlyDenied) {
            Text(
                text = "Доступ отключён в настройках приложения. Откройте настройки, " +
                    "включите разрешения и вернитесь на этот экран.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            PermissionActionButton(
                text = "Открыть настройки",
                primary = true,
                onClick = onOpenSettings
            )
            Spacer(Modifier.height(10.dp))
            PermissionActionButton(
                text = "Проверить разрешения",
                primary = false,
                onClick = onCheck
            )
        } else {
            PermissionActionButton(
                text = "Разрешить",
                primary = true,
                onClick = onAllow
            )
            Spacer(Modifier.height(10.dp))
            PermissionActionButton(
                text = "Открыть настройки",
                primary = false,
                onClick = onOpenSettings
            )
        }
        Spacer(Modifier.height(10.dp))
        PermissionActionButton(
            text = if (state.isIncoming) "Отклонить" else "Отменить",
            primary = false,
            danger = true,
            onClick = onCancel
        )
    }
}

@Composable
private fun PermissionActionButton(
    text: String,
    primary: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val background = when {
        danger -> Color(0xFFE11D48)
        primary -> Color(0xFF4A3AFF)
        else -> Color.White.copy(alpha = 0.16f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun IncomingCallContent(
    state: CallUiState,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        KhAvatar(
            name = state.title,
            url = state.avatarUrl,
            size = 128.dp,
            gradient = KhLinkGradients.aurora,
            borderColor = Color.White.copy(alpha = 0.28f)
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = state.title,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (state.isGroup) "Входящий групповой звонок" else if (state.isVideo) {
                "Входящий видеозвонок"
            } else {
                "Входящий звонок"
            },
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RoundCallButton(
                    icon = Icons.Default.CallEnd,
                    contentDescription = "Отклонить",
                    background = Color(0xFFE11D48),
                    onClick = onDecline,
                    size = 68.dp
                )
                Spacer(Modifier.height(8.dp))
                Text("Отклонить", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RoundCallButton(
                    icon = if (state.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                    contentDescription = "Ответить",
                    background = Color(0xFF16A34A),
                    onClick = onAnswer,
                    size = 68.dp
                )
                Spacer(Modifier.height(8.dp))
                Text("Ответить", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ConnectingCallContent(
    state: CallUiState,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        KhAvatar(
            name = state.title,
            url = state.avatarUrl,
            size = 120.dp,
            gradient = KhLinkGradients.sunset,
            borderColor = Color.White.copy(alpha = 0.25f)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = state.title,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (state.phase == CallPhase.PREPARING) "Подготовка…" else "Соединение…",
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(20.dp))
        KhProgressBar(size = 28.dp, color = Color.White)
        Spacer(Modifier.weight(1f))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RoundCallButton(
                icon = Icons.Default.CallEnd,
                contentDescription = "Отменить звонок",
                background = Color(0xFFE11D48),
                onClick = onCancel,
                size = 68.dp
            )
            Spacer(Modifier.height(8.dp))
            Text("Отменить", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun ConnectedCallContent(
    state: CallUiState,
    eglBase: EglBase,
    onIntent: (CallIntent) -> Unit
) {
    val remoteParticipants = state.participants.filter { !it.isLocal }
    val remoteWithVideo = remoteParticipants.firstOrNull { it.videoTrack != null }
    val timer = state.durationSec.asDuration().ifBlank { "0:00" }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.isVideo) {
            // Основной видеопоток собеседника (или первого участника с видео).
            CallVideoSurface(
                track = remoteWithVideo?.videoTrack,
                eglContext = eglBase.eglBaseContext,
                mirrored = false,
                modifier = Modifier.fillMaxSize(),
                placeholder = {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        KhAvatar(
                            name = remoteWithVideo?.name ?: state.title,
                            url = state.avatarUrl,
                            size = 128.dp,
                            gradient = KhLinkGradients.aurora,
                            borderColor = Color.White.copy(alpha = 0.25f)
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = remoteWithVideo?.name ?: state.title,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = timer,
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = 190.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val speakingRemote = remoteParticipants.firstOrNull { it.isSpeaking }
                KhAvatar(
                    name = state.title,
                    url = state.avatarUrl,
                    size = 140.dp,
                    gradient = KhLinkGradients.aurora,
                    borderColor = if (speakingRemote != null) {
                        Color(0xFF55F0B4)
                    } else {
                        Color.White.copy(alpha = 0.25f)
                    }
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = state.title,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = timer,
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.titleMedium
                )
                if (state.isGroup && remoteParticipants.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = remoteParticipants.joinToString(", ") { it.name },
                        color = Color.White.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }

        // Верхняя панель: имя/таймер (в видеозвонке) или индикатор.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.isGroup) {
                        "${state.participants.size} участников • $timer"
                    } else {
                        timer
                    },
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Локальное превью камеры.
        if (state.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 54.dp, end = 14.dp)
                    .size(width = 104.dp, height = 150.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                if (!state.isCameraOff && state.localVideoTrack != null) {
                    CallVideoSurface(
                        track = state.localVideoTrack,
                        eglContext = eglBase.eglBaseContext,
                        mirrored = true,
                        modifier = Modifier.fillMaxSize(),
                        placeholder = {}
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = "Камера выключена",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Нижняя панель управления.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallControl(
                    icon = if (state.isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    label = if (state.isMicMuted) "Вкл. микрофон" else "Без звука",
                    active = !state.isMicMuted,
                    onClick = { onIntent(CallIntent.ToggleMic) }
                )
                CallControl(
                    icon = if (state.isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    label = "Динамик",
                    active = state.isSpeakerOn,
                    onClick = { onIntent(CallIntent.ToggleSpeaker) }
                )
                if (state.isVideo) {
                    CallControl(
                        icon = if (state.isCameraOff) Icons.Default.VideocamOff else Icons.Default.Videocam,
                        label = if (state.isCameraOff) "Вкл. камеру" else "Камера",
                        active = !state.isCameraOff,
                        onClick = { onIntent(CallIntent.ToggleCamera) }
                    )
                    CallControl(
                        icon = Icons.Rounded.Cameraswitch,
                        label = "Сменить",
                        active = true,
                        onClick = { onIntent(CallIntent.SwitchCamera) }
                    )
                }
                CallControl(
                    icon = Icons.Default.CallEnd,
                    label = "Завершить",
                    active = false,
                    danger = true,
                    onClick = { onIntent(CallIntent.End) }
                )
            }
        }
    }
}

@Composable
private fun EndedCallContent(
    state: CallUiState,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KhAvatar(
            name = state.title,
            url = state.avatarUrl,
            size = 112.dp,
            gradient = KhLinkGradients.ocean,
            borderColor = Color.White.copy(alpha = 0.25f)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = state.title,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Звонок завершён",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium
        )
        val duration = state.durationSec.asDuration()
        if (duration.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Длительность: $duration",
                color = Color.White.copy(alpha = 0.62f),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(26.dp))
        RoundCallButton(
            icon = Icons.Default.Close,
            contentDescription = "Закрыть",
            background = Color.White.copy(alpha = 0.16f),
            onClick = onClose,
            size = 64.dp
        )
        Spacer(Modifier.height(8.dp))
        Text("Закрыть", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
    }
}

@Composable
private fun ErrorCallContent(
    state: CallUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KhAvatar(
            name = state.title,
            url = state.avatarUrl,
            size = 100.dp,
            gradient = KhLinkGradients.sunset,
            borderColor = Color.White.copy(alpha = 0.25f)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Не удалось выполнить звонок",
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = state.error ?: "Проверьте подключение и попробуйте снова",
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            if (!state.isIncoming) {
                RoundCallButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Повторить",
                    background = Color(0xFF4A3AFF),
                    onClick = onRetry,
                    size = 60.dp
                )
            }
            RoundCallButton(
                icon = Icons.Default.Close,
                contentDescription = "Закрыть",
                background = Color.White.copy(alpha = 0.16f),
                onClick = onClose,
                size = 60.dp
            )
        }
    }
}

@Composable
private fun RoundCallButton(
    icon: ImageVector,
    contentDescription: String,
    background: Color,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

@Composable
private fun CallControl(
    icon: ImageVector,
    label: String,
    active: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val background = when {
        danger -> Color(0xFFE11D48)
        active -> Color.White.copy(alpha = 0.2f)
        else -> Color.White.copy(alpha = 0.1f)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(background)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.82f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CallVideoSurface(
    track: CallVideoTrack?,
    eglContext: EglBase.Context,
    mirrored: Boolean,
    modifier: Modifier = Modifier,
    placeholder: @Composable () -> Unit
) {
    if (track == null) {
        Box(modifier = modifier) { placeholder() }
        return
    }
    key(track.native) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                TextureViewRenderer(context).apply {
                    init(eglContext, null)
                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    setEnableHardwareScaler(true)
                    setMirror(mirrored)
                    (track.native as? VideoTrack)?.addRenderer(this)
                }
            },
            onRelease = { view ->
                (track.native as? VideoTrack)?.removeRenderer(view)
                runCatching { view.release() }
            }
        )
    }
}
