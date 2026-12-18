package com.example.khlink.feature.calls

/** Событие открытия экрана звонка из списка звонков. */
data class CallLaunch(
    val callId: String,
    val chatId: String?,
    val isVideo: Boolean,
    val isIncoming: Boolean
)

/** Фаза жизненного цикла звонка. */
enum class CallPhase {
    PREPARING,
    CONNECTING,
    INCOMING,
    CONNECTED,
    ENDED,
    ERROR
}

/** Участник звонка для отображения в UI. */
data class CallParticipantUi(
    val id: String,
    val name: String,
    val isSpeaking: Boolean = false,
    val isLocal: Boolean = false,
    val videoTrack: CallVideoTrack? = null
)

data class CallUiState(
    val callId: String = "",
    val chatId: String = "",
    val title: String = "Звонок",
    val avatarUrl: String? = null,
    val isVideo: Boolean = false,
    val isIncoming: Boolean = false,
    val isGroup: Boolean = false,
    val phase: CallPhase = CallPhase.PREPARING,
    val durationSec: Int = 0,
    val isMicMuted: Boolean = false,
    val isCameraOff: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val participants: List<CallParticipantUi> = emptyList(),
    val localVideoTrack: CallVideoTrack? = null,
    val error: String? = null,
    /** Показан экран запроса разрешений (микрофон/камера) вместо ошибки звонка. */
    val permissionsDenied: Boolean = false,
    /** Пользователь отметил «Больше не спрашивать» — нужны настройки приложения. */
    val permissionsPermanentlyDenied: Boolean = false,
    /** Запрошенные разрешения нужны для ответа на входящий звонок. */
    val permissionsForAnswer: Boolean = false
) {
    val isConnecting: Boolean
        get() = phase == CallPhase.PREPARING || phase == CallPhase.CONNECTING

    val hasVideo: Boolean
        get() = isVideo && !isCameraOff
}

/** Намерения пользователя на экране звонка (MVI). */
sealed interface CallIntent {
    /** Разрешения получены — можно подключаться (для исходящего звонка). */
    data object Ready : CallIntent
    data object Answer : CallIntent
    data object Decline : CallIntent
    data object End : CallIntent
    data object ToggleMic : CallIntent
    data object ToggleCamera : CallIntent
    data object ToggleSpeaker : CallIntent
    data object SwitchCamera : CallIntent
    data object Retry : CallIntent

    /** Пользователь отказал в разрешениях — показываем объяснение, а не ERROR. */
    data class PermissionsDenied(
        val forAnswer: Boolean,
        val permanentlyDenied: Boolean
    ) : CallIntent

    /** Разрешения выданы — продолжаем ответ/подключение. */
    data class PermissionsGranted(val forAnswer: Boolean) : CallIntent

    /** Открыть системные настройки приложения для выдачи разрешений. */
    data object OpenSettings : CallIntent
}

/** Одноразовые эффекты экрана звонка. */
sealed interface CallEffect {
    data object Close : CallEffect
    data object OpenSettings : CallEffect
    data class ShowNotice(val message: String) : CallEffect
}
