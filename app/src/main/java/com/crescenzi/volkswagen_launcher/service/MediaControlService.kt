package com.crescenzi.volkswagen_launcher.service

import android.content.IntentFilter
import android.service.notification.NotificationListenerService
import androidx.core.content.ContextCompat

/**
 * Enables reading and controlling the system's active MediaSessions
 * (MediaSessionManager.getActiveSessions requires an enabled notification
 * listener). It only needs to exist and be granted notification access.
 *
 * It also hosts [ReverseAudioReceiver]: this service stays alive while the backcar
 * overlay covers the launcher, so it's the reliable place to catch reverse-off.
 */
class MediaControlService : NotificationListenerService() {

    private val reverse = ReverseAudioReceiver()

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter(ReverseAudioReceiver.ACTION_REVERSE_OFF)
        ContextCompat.registerReceiver(this, reverse, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(reverse) }
        super.onDestroy()
    }
}
