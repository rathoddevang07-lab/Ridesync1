package com.ridesync.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ridesync.app.MainActivity
import com.ridesync.app.RideSyncApplication

/**
 * Foreground service keeping voice intercom and synchronized music active
 * even when the rider's phone screen is off inside a pocket or tank bag.
 */
class RideForegroundService : Service() {

    companion object {
        const val EXTRA_ROOM_CODE = "extra_room_code"
        private const val NOTIFICATION_ID = 1001
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val roomCode = intent?.getStringExtra(EXTRA_ROOM_CODE) ?: "Active"
        startForeground(NOTIFICATION_ID, buildNotification(roomCode))
        return START_STICKY
    }

    private fun buildNotification(roomCode: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, RideSyncApplication.CHANNEL_RIDE_SERVICE)
            .setContentTitle("RideSync Active • Room $roomCode")
            .setContentText("Group intercom & synced music running")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
