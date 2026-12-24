package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/** Загрузка медиа и вложений: POST /media/upload (multipart/form-data). */
interface MediaApi {

    @Multipart
    @POST("media/upload")
    suspend fun upload(
        @Part("type") type: RequestBody,
        @Part file: MultipartBody.Part
    ): JsonEnvelope
}
