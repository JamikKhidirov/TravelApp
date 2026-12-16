package com.example.khlink.core.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Запись звонка (Call). */
data class CallDto(
    val id: String? = null,
    @SerializedName("chat_id") val chatId: String? = null,
    /** UUID инициатора. */
    val initiator: String? = null,
    /** audio | video */
    val type: String? = null,
    /** peer | group */
    val mode: String? = null,
    /** active | ended */
    val status: String? = null,
    val recording: Boolean? = null,
    @SerializedName("started_at") val startedAt: String? = null,
    @SerializedName("ended_at") val endedAt: String? = null,
    @SerializedName("recording_url") val recordingUrl: String? = null,
    @SerializedName("recorded_at") val recordedAt: String? = null
)

data class StartCallRequest(
    @SerializedName("chat_id") val chatId: String,
    /** audio | video */
    val type: String,
    /** peer | group */
    val mode: String = "peer"
)

data class MuteCallRequest(
    /** audio | video */
    val kind: String,
    val muted: Boolean
)

data class RecordCallRequest(
    /** start | stop */
    val action: String
)

data class SetRecordingRequest(
    val url: String
)

data class StartLiveKitCallRequest(
    @SerializedName("chat_id") val chatId: String,
    /** audio | video */
    val type: String,
    val group: Boolean = false
)

data class LiveKitMuteRequest(
    /** audio | video */
    val kind: String,
    val muted: Boolean
)

/** Ответы LiveKit-ручек: `{call, room_name, client_url}` / `{token, room_name, client_url}`. */
data class LiveKitTokenDto(
    val token: String? = null,
    @SerializedName("room_name") val roomName: String? = null,
    @SerializedName("client_url") val clientUrl: String? = null
)
