package com.example.khlink

import android.app.Application
import com.example.khlink.core.domain.repository.PresenceRepository
import com.example.khlink.notifications.KhNotificationChannels
import com.example.khlink.notifications.NotificationCenter
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class KhLinkApplication : Application() {

    @Inject
    lateinit var notificationCenter: NotificationCenter

    @Inject
    lateinit var presenceRepository: PresenceRepository

    override fun onCreate() {
        super.onCreate()
        KhNotificationChannels.ensureCreated(this)
        notificationCenter.start()
        presenceRepository.start()
    }
}
