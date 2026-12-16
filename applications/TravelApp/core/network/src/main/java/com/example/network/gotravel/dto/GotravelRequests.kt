package com.example.network.gotravel.dto

import com.google.gson.annotations.SerializedName

/*
 * Тела запросов. Имена полей в JSON — snake_case, поэтому используется
 * @SerializedName, а в Kotlin остаётся нормальный camelCase.
 * Gson по умолчанию НЕ отправляет null-поля — сервер получает только то,
 * что реально заполнил пользователь.
 */

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val email: String,
    val password: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    val phone: String? = null,
    /** user | guide | partner (admin создаётся только оператором). */
    val role: String = "user"
)

data class RefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class LoginMfaRequest(
    @SerializedName("mfa_token") val mfaToken: String,
    val code: String
)

data class MfaCodeRequest(
    val code: String
)

data class UpdateProfileRequest(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    val phone: String? = null
)

data class ChangePasswordRequest(
    @SerializedName("old_password") val oldPassword: String,
    @SerializedName("new_password") val newPassword: String
)

data class AddToCartRequest(
    @SerializedName("tour_id") val tourId: String,
    val quantity: Int = 1,
    val price: Double
)

data class UpdateCartItemRequest(
    val quantity: Int
)

data class CheckoutRequest(
    @SerializedName("tour_id") val tourId: String,
    @SerializedName("destination_id") val destinationId: String,
    @SerializedName("passenger_name") val passengerName: String,
    @SerializedName("passenger_email") val passengerEmail: String,
    @SerializedName("passenger_phone") val passengerPhone: String? = null,
    /** Обязательное поле! Без него сервер вернёт 400: TravelDate is required. */
    @SerializedName("travel_date") val travelDate: String,
    val nights: Int = 1,
    val adults: Int = 1,
    val children: Int = 0
)

data class CreateReviewRequest(
    @SerializedName("tour_id") val tourId: String,
    val rating: Int,
    val comment: String? = null
)

data class CreatePaymentRequest(
    @SerializedName("order_id") val orderId: String,
    val amount: Double,
    val currency: String = "USD",
    val provider: String = "stripe"
)

data class OrderStatusRequest(
    /** pending | paid | cancelled | completed */
    val status: String
)

data class TrustDeviceRequest(
    val trusted: Boolean = true
)

data class BlockDeviceRequest(
    val blocked: Boolean = true
)

data class RegisterDeviceTokenRequest(
    /** ios | android | web */
    val platform: String = "android",
    val token: String,
    @SerializedName("app_version") val appVersion: String? = null
)
