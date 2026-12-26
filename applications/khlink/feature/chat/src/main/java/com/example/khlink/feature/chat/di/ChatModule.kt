package com.example.khlink.feature.chat.di

import com.example.khlink.feature.chat.data.VoiceMetadataRepositoryImpl
import com.example.khlink.feature.chat.domain.VoiceMetadataRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ChatModule {
    @Binds
    @Singleton
    abstract fun bindVoiceMetadataRepository(
        impl: VoiceMetadataRepositoryImpl
    ): VoiceMetadataRepository
}
