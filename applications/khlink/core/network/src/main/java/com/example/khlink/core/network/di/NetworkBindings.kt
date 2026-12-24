package com.example.khlink.core.network.di

import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.network.KhLinkRealtimeService
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.network.SessionStoreImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkBindings {

    @Binds
    @Singleton
    abstract fun bindSessionStore(impl: SessionStoreImpl): SessionStore

    @Binds
    @Singleton
    abstract fun bindRealtimeService(impl: KhLinkRealtimeService): RealtimeService
}
