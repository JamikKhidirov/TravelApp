package com.example.khlink.notifications

import com.example.khlink.core.domain.usecase.EndCallUseCase
import com.example.khlink.core.domain.usecase.MarkChatReadUseCase
import com.example.khlink.core.domain.usecase.SendMessageUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Точка доступа к use case-ам из BroadcastReceiver-ов и Compose-навигации. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationEntryPoint {
    fun sendMessageUseCase(): SendMessageUseCase
    fun markChatReadUseCase(): MarkChatReadUseCase
    fun endCallUseCase(): EndCallUseCase
    fun notificationRouter(): NotificationRouter
    fun notificationCenter(): NotificationCenter
}
