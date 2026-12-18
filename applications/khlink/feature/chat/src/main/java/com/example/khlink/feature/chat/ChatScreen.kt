package com.example.khlink.feature.chat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.khlink.core.designsystem.components.GradientHeader
import com.example.khlink.core.designsystem.components.KhAvatar
import com.example.khlink.core.designsystem.components.KhEmptyState
import com.example.khlink.core.designsystem.components.KhErrorBanner
import com.example.khlink.core.designsystem.components.KhIconBubble
import com.example.khlink.core.designsystem.components.KhLiveVoiceWaveform
import com.example.khlink.core.designsystem.components.KhProgressBar
import com.example.khlink.core.designsystem.components.KhProgressBarThemed
import com.example.khlink.core.designsystem.components.KhVoiceWaveform
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.common.asClock
import com.example.khlink.core.common.asDayLabel
import com.example.khlink.core.common.asDuration
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageDeliveryState
import com.example.khlink.core.domain.model.MessageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

@Composable
fun ChatScreen(
    onBack: () -> Unit,
    onOpenCall: (ChatCallLaunch) -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ChatEffect.ShowNotice ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()

                is ChatEffect.OpenCall -> onOpenCall(effect.launch)
            }
        }
    }

    var startRecordingAfterGrant by remember { mutableStateOf(false) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = startRecordingAfterGrant
        startRecordingAfterGrant = false
        if (granted) {
            if (shouldStart) viewModel.onIntent(ChatIntent.StartVoiceRecording)
        } else {
            Toast.makeText(
                context,
                "Разрешите доступ к микрофону, чтобы записать голосовое",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    val requestStartVoice: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.onIntent(ChatIntent.StartVoiceRecording)
        } else {
            startRecordingAfterGrant = true
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.onIntent(ChatIntent.CancelVoiceRecording)
            viewModel.onIntent(ChatIntent.StopVoicePlayback)
        }
    }

    val attachmentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { readAttachment(context, uri) }
                }
                result.onSuccess { file ->
                    viewModel.onIntent(
                        ChatIntent.SendAttachment(
                            type = file.type,
                            fileName = file.name,
                            mimeType = file.mimeType,
                            bytes = file.bytes
                        )
                    )
                }.onFailure { error ->
                    Toast.makeText(
                        context,
                        error.message ?: "Не удалось прочитать файл",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { readImageAttachment(context, uri) }
                }
                result.onSuccess { file ->
                    viewModel.onIntent(
                        ChatIntent.SendAttachment(
                            type = MessageType.IMAGE,
                            fileName = file.name,
                            mimeType = file.mimeType,
                            bytes = file.bytes
                        )
                    )
                }.onFailure { error ->
                    Toast.makeText(
                        context,
                        error.message ?: "Не удалось прочитать изображение",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Автопрокрутка только если пользователь внизу ленты или это его новое сообщение.
    // Иначе чтение истории не сбивается при входящих сообщениях.
    val isNearBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
                ?: return@derivedStateOf true
            lastVisible.index >= layoutInfo.totalItemsCount - 1 &&
                lastVisible.offset + lastVisible.size <= layoutInfo.viewportEndOffset + 48
        }
    }

    var previousMessageCount by remember { mutableIntStateOf(0) }
    var previousLastMessageId by remember { mutableStateOf<String?>(null) }
    val extraItems = if (state.error != null && state.messages.isNotEmpty()) 1 else 0
    val lastItemIndex = {
        (extraItems + state.messages.size - 1 + if (state.peerTyping) 1 else 0)
            .coerceAtLeast(0)
    }

    LaunchedEffect(state.messages.size, state.peerTyping, state.error) {
        val lastMessage = state.messages.lastOrNull()
        val grew = state.messages.size > previousMessageCount
        val isNewLast = lastMessage != null && lastMessage.id != previousLastMessageId
        val ownNewMessage = grew && isNewLast &&
            lastMessage?.isMine(state.currentUserId) == true
        val shouldStickToBottom = (grew && (isNearBottom || ownNewMessage)) ||
            (state.peerTyping && isNearBottom)

        if (shouldStickToBottom && state.messages.isNotEmpty()) {
            if (previousMessageCount == 0) {
                listState.scrollToItem(lastItemIndex())
            } else {
                listState.animateScrollToItem(lastItemIndex())
            }
        }
        previousMessageCount = state.messages.size
        previousLastMessageId = lastMessage?.id
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val profileUserId = state.chat
                ?.takeUnless { it.isGroup() }
                ?.peer(state.currentUserId)
                ?.id
                ?.takeIf { it.isNotBlank() }
                ?: state.messages
                    .lastOrNull {
                        it.senderId.isNotBlank() && it.senderId != state.currentUserId
                    }
                    ?.senderId
            ChatHeader(
                title = state.headerTitle,
                avatarUrl = state.headerAvatar,
                status = state.headerStatus,
                online = state.peerOnline,
                isRealtimeOnline = state.isRealtimeOnline,
                onBack = onBack,
                onProfile = profileUserId
                    ?.takeIf { state.chat?.isGroup() != true }
                    ?.let { id -> { onOpenProfile(id) } },
                onCall = { viewModel.onIntent(ChatIntent.StartCall(video = false)) },
                onVideoCall = { viewModel.onIntent(ChatIntent.StartCall(video = true)) }
            )

            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoading && state.messages.isEmpty() -> ChatLoading()

                    state.error != null && state.messages.isEmpty() -> {
                        KhEmptyState(
                            icon = Icons.Default.ErrorOutline,
                            title = "Не удалось загрузить",
                            subtitle = state.error.orEmpty(),
                            actionText = "Повторить",
                            onAction = { viewModel.onIntent(ChatIntent.Refresh) },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    state.messages.isEmpty() -> {
                        KhEmptyState(
                            icon = Icons.Rounded.Forum,
                            title = "Начните разговор",
                            subtitle = "Напишите первое сообщение — оно появится здесь.",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 12.dp,
                                    bottom = 12.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (state.error != null) {
                                    item(key = "error") {
                                        KhErrorBanner(
                                            message = state.error.orEmpty(),
                                            onRetry = { viewModel.onIntent(ChatIntent.Refresh) }
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = state.messages,
                                    key = { _, message -> message.id }
                                ) { index, message ->
                                    val day = message.createdAt.asDayLabel()
                                    val previousDay = state.messages
                                        .getOrNull(index - 1)
                                        ?.createdAt
                                        ?.asDayLabel()

                                    if (index == 0 || day != previousDay) {
                                        DayChip(day)
                                    }

                                    MessageBubble(
                                        message = message,
                                        isMine = message.isMine(state.currentUserId),
                                        showSender = state.chat?.isGroup() == true,
                                        voiceMeta = state.voiceMeta[message.id],
                                        voicePlayback = state.voicePlayback.takeIf {
                                            it.isFor(message.id)
                                        },
                                        onToggleVoice = {
                                            viewModel.onIntent(ChatIntent.ToggleVoicePlayback(message))
                                        },
                                        onSeekVoice = { fraction ->
                                            viewModel.onIntent(
                                                ChatIntent.SeekVoicePlayback(message, fraction)
                                            )
                                        },
                                        senderFallback = if (message.senderId == state.currentUserId) {
                                            state.currentUserName
                                        } else {
                                            state.chat?.participants
                                                ?.firstOrNull { it.id == message.senderId }
                                                ?.shownName
                                                .orEmpty()
                                        },
                                        onReply = { viewModel.onIntent(ChatIntent.ReplyTo(message)) },
                                        onEdit = if (message.isMine(state.currentUserId) &&
                                            message.type == MessageType.TEXT && !message.isDeleted
                                        ) {
                                            { viewModel.onIntent(ChatIntent.EditMessage(message)) }
                                        } else null,
                                        onDelete = {
                                            viewModel.onIntent(
                                                ChatIntent.DeleteMessage(message, forAll = false)
                                            )
                                        },
                                        onDeleteForAll = {
                                            viewModel.onIntent(
                                                ChatIntent.DeleteMessage(message, forAll = true)
                                            )
                                        },
                                        onPin = { viewModel.onIntent(ChatIntent.TogglePin(message)) },
                                        onReact = { emoji ->
                                            viewModel.onIntent(ChatIntent.ToggleReaction(message, emoji))
                                        }
                                    )
                                }

                                if (state.peerTyping) {
                                    item(key = "typing") {
                                        TypingBubble(
                                            name = state.chat
                                                ?.peer(state.currentUserId)
                                                ?.shownName
                                                ?: state.headerTitle
                                        )
                                    }
                                }
                            }

                            ScrollToBottomButton(
                                visible = !isNearBottom,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 12.dp, bottom = 12.dp),
                                onClick = {
                                    scope.launch {
                                        listState.animateScrollToItem(lastItemIndex())
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (state.isRecording) {
                VoiceRecordingBar(
                    elapsedMs = state.recordingElapsedMs,
                    amplitudes = state.liveAmplitudes,
                    onCancel = { viewModel.onIntent(ChatIntent.CancelVoiceRecording) },
                    onSend = { viewModel.onIntent(ChatIntent.StopVoiceRecording) }
                )
            } else {
                ChatInputBar(
                    draft = state.draft,
                    replyTo = state.replyTo,
                    editing = state.editing,
                    isSending = state.isSending || state.isUploading,
                    isUploading = state.isUploading,
                    isUploadingVoice = state.isUploadingVoice,
                    uploadingFileName = state.uploadingFileName,
                    onDraftChange = { value ->
                        viewModel.onIntent(ChatIntent.DraftChanged(value))
                    },
                    onSend = { viewModel.onIntent(ChatIntent.Send) },
                    onCancelReply = { viewModel.onIntent(ChatIntent.CancelReply) },
                    onMicClick = requestStartVoice,
                    onPickImage = {
                        if (state.isUploading || state.isSending || state.isUploadingVoice) {
                            Toast.makeText(
                                context,
                                "Дождитесь завершения отправки",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            imagePicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }
                    },
                    onAttach = {
                        if (state.isUploading || state.isSending || state.isUploadingVoice) {
                            Toast.makeText(
                                context,
                                "Дождитесь завершения отправки",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            attachmentPicker.launch(arrayOf("*/*"))
                        }
                    }
                )
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(context, "Не удалось открыть файл", Toast.LENGTH_SHORT).show()
        }
}

private data class PickedAttachment(
    val type: MessageType,
    val name: String,
    val mimeType: String,
    val bytes: ByteArray
)

private fun readAttachment(context: Context, uri: Uri): PickedAttachment {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri)
        ?.takeIf { it.isNotBlank() }
        ?: "application/octet-stream"

    val fileName = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "file"

    val maxBytes = 25 * 1024 * 1024
    val stream = resolver.openInputStream(uri) ?: error("Не удалось открыть файл")
    val bytes = stream.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            check(total <= maxBytes) { "Файл слишком большой (максимум 25 МБ)" }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    check(bytes.isNotEmpty()) { "Файл пустой" }

    val type = when {
        mimeType.startsWith("image/", ignoreCase = true) -> MessageType.IMAGE
        mimeType.startsWith("video/", ignoreCase = true) -> MessageType.VIDEO
        else -> MessageType.DOCUMENT
    }
    return PickedAttachment(
        type = type,
        name = fileName,
        mimeType = mimeType,
        bytes = bytes
    )
}

/**
 * Читает выбранное изображение, уменьшает до 1600 px по длинной стороне
 * и сжимает в JPEG (качество 85), чтобы не отправлять многомегабайтные фото.
 */
private fun readImageAttachment(context: Context, uri: Uri): PickedAttachment {
    val resolver = context.contentResolver
    val originalName = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
    }
    check(bounds.outWidth > 0 && bounds.outHeight > 0) {
        "Не удалось прочитать изображение"
    }

    val maxDimension = 1600
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension * 2) {
        sampleSize *= 2
    }
    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = resolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, decodeOptions)
    } ?: error("Не удалось открыть изображение")

    val maxSide = maxOf(decoded.width, decoded.height)
    val scaled = if (maxSide > maxDimension) {
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * ratio).roundToInt().coerceAtLeast(1),
            (decoded.height * ratio).roundToInt().coerceAtLeast(1),
            true
        ).also { if (it !== decoded) decoded.recycle() }
    } else {
        decoded
    }

    val output = ByteArrayOutputStream()
    val compressed = runCatching {
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
    }.getOrElse {
        scaled.recycle()
        throw it
    }
    scaled.recycle()
    check(compressed) { "Не удалось сжать изображение" }
    val bytes = output.toByteArray()
    check(bytes.isNotEmpty()) { "Изображение пустое" }

    val name = (originalName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "photo") + ".jpg"
    return PickedAttachment(
        type = MessageType.IMAGE,
        name = name,
        mimeType = "image/jpeg",
        bytes = bytes
    )
}

@Composable
private fun ScrollToBottomButton(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(180)) + scaleIn(tween(180)),
        exit = fadeOut(tween(150)) + scaleOut(tween(150))
    ) {
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(KhLinkGradients.primary))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Вниз",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun ChatHeader(
    title: String,
    avatarUrl: String?,
    status: String,
    online: Boolean,
    isRealtimeOnline: Boolean,
    onBack: () -> Unit,
    onProfile: (() -> Unit)?,
    onCall: () -> Unit,
    onVideoCall: () -> Unit
) {
    GradientHeader(
        modifier = Modifier.fillMaxWidth(),
        gradient = KhLinkGradients.aurora,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp)
                .padding(top = 6.dp, bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KhIconBubble(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    onClick = onBack,
                    size = 42.dp
                )

                Spacer(Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (onProfile != null) {
                                Modifier.clickable(onClick = onProfile)
                            } else {
                                Modifier
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KhAvatar(
                        name = title,
                        url = avatarUrl,
                        size = 44.dp,
                        showOnline = true,
                        online = online,
                        gradient = KhLinkGradients.sunset,
                        borderColor = Color.White.copy(alpha = 0.35f)
                    )

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (online) Color(0xFF55F0B4)
                                        else Color.White.copy(alpha = 0.5f)
                                    )
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = status.ifBlank {
                                    if (isRealtimeOnline) "в сети" else "офлайн"
                                },
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                KhIconBubble(
                    icon = Icons.Default.Call,
                    contentDescription = "Позвонить",
                    onClick = onCall,
                    size = 40.dp
                )
                Spacer(Modifier.width(6.dp))
                KhIconBubble(
                    icon = Icons.Default.Videocam,
                    contentDescription = "Видеозвонок",
                    onClick = onVideoCall,
                    size = 40.dp
                )
            }
        }
    }
}

@Composable
private fun DayChip(day: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        ) {
            Text(
                text = day,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: Message,
    isMine: Boolean,
    showSender: Boolean,
    senderFallback: String,
    voiceMeta: VoiceMetadataUi?,
    voicePlayback: VoicePlaybackUi?,
    onToggleVoice: () -> Unit,
    onSeekVoice: (Float) -> Unit,
    onReply: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    onDeleteForAll: () -> Unit,
    onPin: () -> Unit,
    onReact: (String) -> Unit
) {
    var menuOpen by remember(message.id) { mutableStateOf(false) }
    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomStart = 22.dp,
            bottomEnd = 7.dp
        )
    } else {
        RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomStart = 7.dp,
            bottomEnd = 22.dp
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            KhAvatar(
                name = senderFallback.ifBlank { "K" },
                url = null,
                size = 28.dp,
                gradient = KhLinkGradients.ocean
            )
            Spacer(Modifier.width(6.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 328.dp)
        ) {
            if (!isMine && showSender && senderFallback.isNotBlank()) {
                Text(
                    text = senderFallback,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp, bottom = 3.dp)
                )
            }

            val background: Brush = if (isMine) {
                Brush.linearGradient(KhLinkGradients.bubbleOut)
            } else {
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surface
                    )
                )
            }

            val replyPreview = message.replyPreview
            if (!replyPreview.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
                ) {
                    Text(
                        text = replyPreview,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Box {
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Ответить") },
                        onClick = {
                            menuOpen = false
                            onReply()
                        }
                    )
                    if (onEdit != null) {
                        DropdownMenuItem(
                            text = { Text("Изменить") },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            }
                        )
                    }
                    if (!message.isDeleted) {
                        DropdownMenuItem(
                            text = { Text(if (message.isPinned) "Открепить" else "Закрепить") },
                            onClick = {
                                menuOpen = false
                                onPin()
                            }
                        )
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("👍", "❤️", "😂", "😮", "😢", "🔥").forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 20.sp,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            menuOpen = false
                                            onReact(emoji)
                                        }
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                    if (isMine && !message.isDeleted) {
                        DropdownMenuItem(
                            text = { Text("Удалить у себя") },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить у всех") },
                            onClick = {
                                menuOpen = false
                                onDeleteForAll()
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(background)
                    .combinedClickable(
                        onClick = { menuOpen = true },
                        onLongClick = { menuOpen = true }
                    )
                    .padding(
                        horizontal = if (message.type == MessageType.IMAGE) 5.dp else 13.dp,
                        vertical = if (message.type == MessageType.IMAGE) 5.dp else 9.dp
                    )
            ) {
                MessageContent(
                    message = message,
                    isMine = isMine,
                    voiceMeta = voiceMeta,
                    voicePlayback = voicePlayback,
                    onToggleVoice = onToggleVoice,
                    onSeekVoice = onSeekVoice
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(
                            horizontal = if (message.type == MessageType.IMAGE) 7.dp else 0.dp,
                            vertical = if (message.type == MessageType.IMAGE) 2.dp else 0.dp
                        )
                ) {
                    if (message.isPinned) {
                        Text(
                            text = "📌 ",
                            fontSize = 10.sp
                        )
                    }
                    if (message.isEdited) {
                        Text(
                            text = "изм. ",
                            fontSize = 10.sp,
                            color = if (isMine) {
                                Color.White.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Text(
                        text = message.createdAt.asClock(),
                        fontSize = 10.sp,
                        color = if (isMine) {
                            Color.White.copy(alpha = 0.76f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (isMine) {
                        Spacer(Modifier.width(4.dp))
                        val deliveryState = message.deliveryState
                        val receiptColor = when (deliveryState) {
                            MessageDeliveryState.READ -> Color(0xFF38BDF8)
                            else -> Color.White.copy(alpha = 0.76f)
                        }
                        val receiptLabel = when (deliveryState) {
                            MessageDeliveryState.SENDING -> "Отправляется"
                            MessageDeliveryState.SENT -> "Отправлено"
                            MessageDeliveryState.READ -> "Прочитано"
                        }
                        Icon(
                            imageVector = if (deliveryState == MessageDeliveryState.SENDING) {
                                Icons.Default.Done
                            } else {
                                Icons.Default.DoneAll
                            },
                            contentDescription = receiptLabel,
                            tint = receiptColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = receiptLabel,
                            fontSize = 10.sp,
                            color = receiptColor
                        )
                    }
                }
            }

            if (message.reactions.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    message.reactions.forEach { reaction ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { onReact(reaction.emoji) }
                        ) {
                            Text(
                                text = "${reaction.emoji} ${reaction.count}",
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageContent(
    message: Message,
    isMine: Boolean,
    voiceMeta: VoiceMetadataUi?,
    voicePlayback: VoicePlaybackUi?,
    onToggleVoice: () -> Unit,
    onSeekVoice: (Float) -> Unit
) {
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val context = LocalContext.current

    if (message.isDeleted) {
        Text(
            text = "Сообщение удалено",
            color = textColor.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic
        )
        return
    }

    when (message.type) {
        MessageType.IMAGE -> {
            val url = message.mediaUrl
            if (!url.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = url,
                    contentDescription = "Фото",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(236.dp)
                        .height(168.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { openExternalUrl(context, url) }
                ) {
                    when (painter.state) {
                        is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                        is AsyncImagePainter.State.Error -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Не удалось загрузить",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }

                        else -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            KhProgressBarThemed(size = 22.dp)
                        }
                    }
                }
                if (message.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message.text,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = message.text.ifBlank { "Фотография" },
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        MessageType.VIDEO -> {
            val url = message.mediaUrl
            Column(modifier = Modifier.width(236.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(KhLinkGradients.aurora))
                        .clickable(enabled = !url.isNullOrBlank()) {
                            url?.let { openExternalUrl(context, it) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Смотреть видео",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (!url.isNullOrBlank()) "Видео" else "Видео недоступно",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (message.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message.text,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        MessageType.VOICE -> VoiceMessageContent(
            message = message,
            isMine = isMine,
            meta = voiceMeta,
            playback = voicePlayback,
            onToggle = onToggleVoice,
            onSeek = onSeekVoice
        )

        MessageType.DOCUMENT -> {
            val url = message.mediaUrl
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .widthIn(max = 250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (!url.isNullOrBlank()) {
                            Modifier.clickable { openExternalUrl(context, url) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMine) Color.White.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = message.text.ifBlank { "Документ" },
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!url.isNullOrBlank()) {
                            "Нажмите, чтобы открыть"
                        } else {
                            "Файл недоступен"
                        },
                        color = textColor.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        else -> {
            Text(
                text = message.text.ifBlank { "…" },
                color = textColor,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun VoiceMessageContent(
    message: Message,
    isMine: Boolean,
    meta: VoiceMetadataUi?,
    playback: VoicePlaybackUi?,
    onToggle: () -> Unit,
    onSeek: (Float) -> Unit
) {
    val color = if (isMine) Color.White else MaterialTheme.colorScheme.primary
    val isActive = playback != null && playback.isFor(message.id)
    val durationMs = meta?.durationMs?.takeIf { it > 0 }
        ?: playback?.durationMs?.takeIf { it > 0 }
        ?: 0
    val positionMs = if (isActive) {
        playback?.positionMs?.coerceIn(0, durationMs.takeIf { it > 0 } ?: Int.MAX_VALUE) ?: 0
    } else {
        0
    }
    val progress = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isPlaying = isActive && playback?.isPlaying == true
    val isPreparing = isActive && playback?.isPreparing == true
    val labelSeconds = when {
        isActive && positionMs > 0 -> positionMs / 1000
        durationMs > 0 -> durationMs / 1000
        else -> 0
    }
    val durationLabel = when {
        durationMs > 0 || (isActive && positionMs > 0) ->
            labelSeconds.asDuration().ifBlank { "0:00" }
        else -> "…"
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (isMine) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.primaryContainer
                )
                .clickable(enabled = !isPreparing, onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (isPreparing) {
                KhProgressBar(size = 18.dp, color = color)
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        KhVoiceWaveform(
            amplitudes = meta?.amplitudes.orEmpty(),
            progress = progress,
            playedColor = color,
            trackColor = color.copy(alpha = 0.35f),
            onSeek = { fraction -> onSeek(fraction) },
            modifier = Modifier
                .width(148.dp)
                .height(28.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = durationLabel,
            color = color.copy(alpha = 0.8f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatRecordingTime(elapsedMs: Long): String {
    val totalSeconds = (elapsedMs / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

@Composable
private fun VoiceRecordingBar(
    elapsedMs: Long,
    amplitudes: List<Float>,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KhIconBubble(
                icon = Icons.Rounded.Close,
                contentDescription = "Отменить запись",
                onClick = onCancel,
                size = 44.dp,
                container = MaterialTheme.colorScheme.surfaceVariant,
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935))
            )
            Spacer(Modifier.width(8.dp))
            KhLiveVoiceWaveform(
                amplitudes = amplitudes,
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatRecordingTime(elapsedMs),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            KhIconBubble(
                icon = Icons.Default.Send,
                contentDescription = "Отправить голосовое",
                onClick = onSend,
                size = 44.dp,
                container = MaterialTheme.colorScheme.primary,
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun TypingBubble(name: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KhAvatar(
            name = name,
            url = null,
            size = 28.dp,
            gradient = KhLinkGradients.ocean
        )
        Spacer(Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Text(
                text = "$name печатает…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ChatLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KhProgressBarThemed(size = 34.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Загружаем сообщения…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChatInputBar(
    draft: String,
    replyTo: Message?,
    editing: Message?,
    isSending: Boolean,
    isUploading: Boolean,
    isUploadingVoice: Boolean,
    uploadingFileName: String?,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancelReply: () -> Unit,
    onMicClick: () -> Unit,
    onPickImage: () -> Unit,
    onAttach: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val previewText = editing?.let { "Редактирование: ${it.text.take(80)}" }
                ?: replyTo?.let { "Ответ: ${it.text.take(80)}" }
            if (!previewText.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Отмена",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(onClick = onCancelReply)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            KhIconBubble(
                icon = Icons.Rounded.AttachFile,
                contentDescription = "Прикрепить файл",
                onClick = onAttach,
                size = 44.dp,
                container = MaterialTheme.colorScheme.surfaceVariant,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(4.dp))

            KhIconBubble(
                icon = Icons.Rounded.Mic,
                contentDescription = "Записать голосовое",
                onClick = {
                    if (!isSending && !isUploading && !isUploadingVoice) onMicClick()
                },
                size = 44.dp,
                container = MaterialTheme.colorScheme.surfaceVariant,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(4.dp))

            KhIconBubble(
                icon = Icons.Default.Image,
                contentDescription = "Отправить изображение",
                onClick = onPickImage,
                size = 44.dp,
                container = MaterialTheme.colorScheme.surfaceVariant,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(7.dp))

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = when {
                            isUploadingVoice -> "Отправка голосового…"
                            isUploading -> "Загрузка ${uploadingFileName ?: "файла"}…"
                            else -> "Сообщение…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                shape = RoundedCornerShape(22.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(Modifier.width(7.dp))

            val sendScale by animateFloatAsState(
                targetValue = if (draft.isBlank()) 0.92f else 1f,
                animationSpec = tween(180),
                label = "sendScale"
            )
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .scale(sendScale)
                    .clip(CircleShape)
                    .background(
                        if (draft.isNotBlank() || isSending) {
                            Brush.linearGradient(KhLinkGradients.primary)
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    )
                    .clickable(
                        enabled = draft.isNotBlank() && !isSending && !isUploadingVoice,
                        onClick = onSend
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSending) {
                    KhProgressBar(size = 20.dp, color = Color.White)
                } else {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Отправить",
                        tint = if (draft.isNotBlank()) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        }
    }
}
