package com.example.khlink.core.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AddContactRequest(
    @SerializedName("user_id") val userId: String
)

data class SyncContactsRequest(
    @SerializedName("user_ids") val userIds: List<String>
)
