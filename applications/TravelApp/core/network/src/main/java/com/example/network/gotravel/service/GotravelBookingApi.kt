package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.AddToCartRequest
import com.example.network.gotravel.dto.CartDto
import com.example.network.gotravel.dto.CartItemDto
import com.example.network.gotravel.dto.CheckoutRequest
import com.example.network.gotravel.dto.CreatePaymentRequest
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.OrderStatusRequest
import com.example.network.gotravel.dto.PaymentDto
import com.example.network.gotravel.dto.UpdateCartItemRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * БРОНИРОВАНИЕ: корзина -> заказ -> оплата.
 *
 * Все ручки требуют авторизации (Bearer), поэтому экраны этой группы
 * показывают заглушку «войдите в аккаунт», если токена нет.
 */
@GotravelApi
interface GotravelBookingApi {

    // --- корзина ---

    @GET("api/v1/cart")
    suspend fun getCart(): GotravelResponse<CartDto>

    @POST("api/v1/cart/add")
    suspend fun addToCart(@Body request: AddToCartRequest): GotravelResponse<CartItemDto>

    @PUT("api/v1/cart/item/{item_id}")
    suspend fun updateCartItem(
        @Path("item_id") itemId: String,
        @Body request: UpdateCartItemRequest
    ): GotravelResponse<MessageDto>

    @DELETE("api/v1/cart/item/{item_id}")
    suspend fun removeCartItem(
        @Path("item_id") itemId: String
    ): GotravelResponse<MessageDto>

    @POST("api/v1/cart/clear")
    suspend fun clearCart(): GotravelResponse<MessageDto>

    // --- заказы ---

    /** Превращает корзину в заказ. travel_date обязателен. */
    @POST("api/v1/cart/checkout")
    suspend fun checkout(@Body request: CheckoutRequest): GotravelResponse<OrderDto>

    @GET("api/v1/orders")
    suspend fun getOrders(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<OrderDto>>

    @GET("api/v1/orders/{id}")
    suspend fun getOrder(@Path("id") id: String): GotravelResponse<OrderDto>

    @POST("api/v1/orders/{id}/cancel")
    suspend fun cancelOrder(@Path("id") id: String): GotravelResponse<MessageDto>

    @PUT("api/v1/orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: String,
        @Body request: OrderStatusRequest
    ): GotravelResponse<MessageDto>

    // --- оплата ---

    @POST("api/v1/payments")
    suspend fun createPayment(@Body request: CreatePaymentRequest): GotravelResponse<PaymentDto>

    @GET("api/v1/payments/{id}")
    suspend fun getPayment(@Path("id") id: String): GotravelResponse<PaymentDto>

    @GET("api/v1/payments/order/{order_id}")
    suspend fun getPaymentsByOrder(
        @Path("order_id") orderId: String
    ): GotravelResponse<List<PaymentDto>>

    @POST("api/v1/payments/{id}/confirm")
    suspend fun confirmPayment(@Path("id") id: String): GotravelResponse<MessageDto>
}
