package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.TicketDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * БИЛЕТЫ (самолёт / поезд / автобус).
 *
 * Отдельно от каталога, потому что у билетов своя логика фильтров
 * (type, origin, destination, from) и свой экран с табами.
 */
@GotravelApi
interface GotravelTicketsApi {

    /**
     * @param type flight | train | bus
     * @param from ISO-дата, например 2027-01-01T00:00:00Z
     */
    @GET("api/v1/tickets")
    suspend fun getTickets(
        @Query("type") type: String? = null,
        @Query("origin") origin: String? = null,
        @Query("destination") destination: String? = null,
        @Query("from") from: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<TicketDto>>

    /** Поиск по городу или перевозчику. */
    @GET("api/v1/tickets/search")
    suspend fun searchTickets(
        @Query("q") query: String? = null,
        @Query("type") type: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<TicketDto>>

    @GET("api/v1/tickets/{id}")
    suspend fun getTicket(
        @Path("id") id: String
    ): GotravelResponse<TicketDto>
}
