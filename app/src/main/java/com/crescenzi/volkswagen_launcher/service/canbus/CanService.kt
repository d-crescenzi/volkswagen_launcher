// Reference, not used: nothing starts it. See CAR.md.
package com.crescenzi.volkswagen_launcher.service.canbus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.crescenzi.volkswagen_launcher.R

class CanService : Service() {

    private var receiver: CanReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()
        receiver = CanReceiver { event -> Log.i(TAG, event) }.also { it.register(this) }
        running = true
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        running = false
        receiver?.unregister(this)
    }

    private fun startForegroundNotification() {
        val channelId = "canbus"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, getString(R.string.canbus_channel), NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, channelId) else @Suppress("DEPRECATION") Notification.Builder(this)
        val notif = builder
            .setContentTitle(getString(R.string.canbus_listening))
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .build()
        startForeground(1, notif)
    }

    companion object {
        private const val TAG = "CanService"

        @Volatile var running = false
            private set
    }
}
