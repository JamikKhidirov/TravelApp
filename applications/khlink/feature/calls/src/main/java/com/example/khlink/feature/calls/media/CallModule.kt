package com.example.khlink.feature.calls.media

import com.example.khlink.feature.calls.CallMediaClient
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CallModule {
    @Binds
    @Singleton
    abstract fun bindCallMediaClient(impl: LiveKitCallMediaClient): CallMediaClient
}
