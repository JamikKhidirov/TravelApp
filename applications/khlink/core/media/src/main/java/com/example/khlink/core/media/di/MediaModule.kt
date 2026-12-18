package com.example.khlink.core.media.di

import com.example.khlink.core.media.metadata.AndroidVoiceMetadataResolver
import com.example.khlink.core.media.metadata.VoiceMetadataResolver
import com.example.khlink.core.media.player.MediaPlayerVoicePlayer
import com.example.khlink.core.media.player.VoicePlayer
import com.example.khlink.core.media.recorder.MediaRecorderVoiceRecorder
import com.example.khlink.core.media.recorder.VoiceRecorder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    @Singleton
    abstract fun bindVoiceRecorder(impl: MediaRecorderVoiceRecorder): VoiceRecorder

    @Binds
    @Singleton
    abstract fun bindVoicePlayer(impl: MediaPlayerVoicePlayer): VoicePlayer

    @Binds
    @Singleton
    abstract fun bindVoiceMetadataResolver(impl: AndroidVoiceMetadataResolver): VoiceMetadataResolver
}
