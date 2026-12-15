package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class CallDto(
    val id: String? = null,
    @SerializedName("chat_id") val chatId: String? = null,
    /** audio | video */
    val type: String? = null,
    val mode: String? = null,
    val status: String? = null,
    @SerializedName("initiator_id") val initiatorId: String? = null,
    @SerializedName("peer_id") val peerId: String? = null,
    @SerializedName("peer_name") val peerName: String? = null,
    @SerializedName("peer_avatar") val peerAvatar: String? = null,
    @SerializedName("started_at") val startedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("ended_at") val endedAt: String? = null,
    @SerializedName("duration_sec") val durationSec: Int? = null,
    /** incoming | outgoing | missed */
    val direction: String? = null,
    val participants: JsonElement? = null,
    @SerializedName("is_missed") val isMissed: Boolean? = null
)
