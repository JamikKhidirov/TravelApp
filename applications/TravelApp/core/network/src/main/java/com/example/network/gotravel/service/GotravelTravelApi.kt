package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.CityPackagesDto
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * КАТАЛОГ ПУТЕШЕСТВИЙ (направления, туры, ваучеры, пакеты города).
 *
 * Это публичные ручки — ключ не нужен, Bearer-токен тоже,
 * поэтому экраны каталога работают даже до логина.
 */
@GotravelApi
interface GotravelTravelApi {

    @GET("api/v1/destinations")
    suspend fun getDestinations(
        @Query("country") country: String? = null,
        @Query("city") city: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<DestinationDto>>

    @GET("api/v1/destinations/search")
    suspend fun searchDestinations(
        @Query("q") query: String? = null,
        @Query("country") country: String? = null,
        @Query("city") city: String? = null,
        @Query("min_rating") minRating: Double? = null,
        @Query("max_price") maxPrice: Double? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<DestinationDto>>

    @GET("api/v1/destinations/top")
    suspend fun getTopDestinations(
        @Query("limit") limit: Int = 10
    ): GotravelResponse<List<DestinationDto>>

    @GET("api/v1/destinations/countries")
    suspend fun getCountries(): GotravelResponse<List<String>>

    @GET("api/v1/destinations/{id}")
    suspend fun getDestination(
        @Path("id") id: String
    ): GotravelResponse<DestinationDto>

    @GET("api/v1/tours")
    suspend fun getTours(
        @Query("destination_id") destinationId: String? = null,
        @Query("available") available: Boolean? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<TourDto>>

    @GET("api/v1/tours/search")
    suspend fun searchTours(
        @Query("q") query: String? = null,
        @Query("destination_id") destinationId: String? = null,
        @Query("available") available: Boolean? = null,
        @Query("min_price") minPrice: Double? = null,
        @Query("max_price") maxPrice: Double? = null,
        @Query("min_duration") minDuration: Int? = null,
        @Query("max_duration") maxDuration: Int? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<TourDto>>

    @GET("api/v1/tours/featured")
    suspend fun getFeaturedTours(
        @Query("limit") limit: Int = 10
    ): GotravelResponse<List<TourDto>>

    @GET("api/v1/tours/{id}")
    suspend fun getTour(
        @Path("id") id: String
    ): GotravelResponse<TourDto>

    @GET("api/v1/vouchers")
    suspend fun getVouchers(
        @Query("destination_id") destinationId: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<VoucherDto>>

    @GET("api/v1/vouchers/{id}")
    suspend fun getVoucher(
        @Path("id") id: String
    ): GotravelResponse<VoucherDto>

    /** Всё про один город: направления + туры + ваучеры + билеты. */
    @GET("api/v1/cities/{city}/packages")
    suspend fun getCityPackages(
        @Path("city") city: String
    ): GotravelResponse<CityPackagesDto>
}
