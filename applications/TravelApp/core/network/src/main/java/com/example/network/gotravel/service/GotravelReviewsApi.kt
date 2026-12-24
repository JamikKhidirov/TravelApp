package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.CreateReviewRequest
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
import com.example.network.gotravel.dto.ReviewDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * ОТЗЫВЫ К ТУРАМ.
 * Чтение публичное, создание/удаление — только со своим токеном.
 */
@GotravelApi
interface GotravelReviewsApi {

    @GET("api/v1/reviews/tour/{tour_id}")
    suspend fun getTourReviews(@Path("tour_id") tourId: String): GotravelResponse<List<ReviewDto>>

    @POST("api/v1/reviews")
    suspend fun createReview(@Body request: CreateReviewRequest): GotravelResponse<ReviewDto>

    @DELETE("api/v1/reviews/{id}")
    suspend fun deleteReview(@Path("id") id: String): GotravelResponse<MessageDto>
}
