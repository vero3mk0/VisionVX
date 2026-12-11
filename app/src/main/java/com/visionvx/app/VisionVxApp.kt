package com.visionvx.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class VisionVxApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_OVERLAY,
            getString(R.string.overlay_title),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_OVERLAY = "vx_overlay"
    }
}
