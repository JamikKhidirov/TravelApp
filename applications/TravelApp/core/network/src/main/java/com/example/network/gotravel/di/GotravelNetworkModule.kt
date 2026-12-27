package com.example.network.gotravel.di

import android.content.Context
import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.GotravelConfig
import com.example.network.gotravel.auth.GotravelTokenStore
import com.example.network.gotravel.auth.GotravelTokenStoreImpl
import com.example.network.gotravel.interceptors.GotravelAuthInterceptor
import com.example.network.gotravel.realtime.GotravelRealtimeClient
import com.example.network.gotravel.service.GotravelAuthApi
import com.example.network.gotravel.service.GotravelAdminApi
import com.example.network.gotravel.service.GotravelBookingApi
import com.example.network.gotravel.service.GotravelEventsApi
import com.example.network.gotravel.service.GotravelOAuthApi
import com.example.network.gotravel.service.GotravelPasskeysApi
import com.example.network.gotravel.service.GotravelReviewsApi
import com.example.network.gotravel.service.GotravelSecurityApi
import com.example.network.gotravel.service.GotravelSyncApi
import com.example.network.gotravel.service.GotravelSystemApi
import com.example.network.gotravel.service.GotravelTicketsApi
import com.example.network.gotravel.service.GotravelTravelApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Hilt-модуль GoTravel API.
 *
 * Один Retrofit + один OkHttpClient на все интерфейсы — это важно:
 * токен и логирование настраиваются в одном месте, а не в шести.
 * Каждый интерфейс (auth / travel / tickets / booking / security / reviews)
 * создаётся из этого же Retrofit.
 */
@Module
@InstallIn(SingletonComponent::class)
object GotravelNetworkModule {

    @Provides
    @Singleton
    fun provideGotravelTokenStore(
        @ApplicationContext context: Context
    ): GotravelTokenStore = GotravelTokenStoreImpl(context)

    @Provides
    @Singleton
    @GotravelApi
    fun provideGotravelOkHttpClient(
        tokenStore: GotravelTokenStore
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(GotravelAuthInterceptor(tokenStore, GotravelConfig.baseUrl))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
        )
        .connectTimeout(GotravelConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(GotravelConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    /**
     * baseUrl берётся из [GotravelConfig] (Gradle-свойство `gotravel.baseUrl`).
     * Значение обязано заканчиваться на "/", иначе Retrofit выбросит
     * IllegalArgumentException прямо на старте приложения.
     */
    @Provides
    @Singleton
    @GotravelApi
    fun provideGotravelRetrofit(
        @GotravelApi client: OkHttpClient
    ): Retrofit = Retrofit.Builder()
        .baseUrl(GotravelConfig.baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun provideGotravelRealtimeClient(
        @GotravelApi client: OkHttpClient
    ): GotravelRealtimeClient = GotravelRealtimeClient(client)

    // --- по одному провайдеру на каждый домен ---

    @Provides
    @Singleton
    fun provideGotravelAuthApi(@GotravelApi retrofit: Retrofit): GotravelAuthApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelTravelApi(@GotravelApi retrofit: Retrofit): GotravelTravelApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelTicketsApi(@GotravelApi retrofit: Retrofit): GotravelTicketsApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelBookingApi(@GotravelApi retrofit: Retrofit): GotravelBookingApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelSecurityApi(@GotravelApi retrofit: Retrofit): GotravelSecurityApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelReviewsApi(@GotravelApi retrofit: Retrofit): GotravelReviewsApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelSystemApi(@GotravelApi retrofit: Retrofit): GotravelSystemApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelAdminApi(@GotravelApi retrofit: Retrofit): GotravelAdminApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelEventsApi(@GotravelApi retrofit: Retrofit): GotravelEventsApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelPasskeysApi(@GotravelApi retrofit: Retrofit): GotravelPasskeysApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelOAuthApi(@GotravelApi retrofit: Retrofit): GotravelOAuthApi =
        retrofit.create()

    @Provides
    @Singleton
    fun provideGotravelSyncApi(@GotravelApi retrofit: Retrofit): GotravelSyncApi =
        retrofit.create()
}
