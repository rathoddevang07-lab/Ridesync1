package com.ridesync.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class RideSyncApplication : Application() {
    companion object {
        const val CHANNEL_RIDE_SERVICE = "ride_sync_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_RIDE_SERVICE,
                "Active Ride Intercom & Music",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps group voice chat and synced music active during your bike ride."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
