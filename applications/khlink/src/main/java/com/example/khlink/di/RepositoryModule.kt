package com.example.khlink.di

import com.example.khlink.data.repository.AuthRepositoryImpl
import com.example.khlink.data.repository.CallRepositoryImpl
import com.example.khlink.data.repository.ChatRepositoryImpl
import com.example.khlink.data.repository.ContactRepositoryImpl
import com.example.khlink.data.repository.NotificationRepositoryImpl
import com.example.khlink.data.repository.UserRepositoryImpl
import com.example.khlink.domain.repository.AuthRepository
import com.example.khlink.domain.repository.CallRepository
import com.example.khlink.domain.repository.ChatRepository
import com.example.khlink.domain.repository.ContactRepository
import com.example.khlink.domain.repository.NotificationRepository
import com.example.khlink.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    @Binds
    @Singleton
    abstract fun bindCallRepository(impl: CallRepositoryImpl): CallRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository
}
