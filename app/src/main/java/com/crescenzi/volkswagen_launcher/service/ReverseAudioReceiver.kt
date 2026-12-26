package com.crescenzi.volkswagen_launcher.service

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper

/**
 * On leaving reverse, the vendor backcar overlay has paused/muted media; resume it.
 * ACTION is the reverse-off broadcast the MCU sends (verified on the unit).
 */
class ReverseAudioReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: return
        if (intent?.action != ACTION_REVERSE_OFF) return
        // Resume once the overlay is torn down and audio focus is handed back,
        // otherwise play() is swallowed.
        Handler(Looper.getMainLooper()).postDelayed({ ctx.resumeActiveMedia() }, RESUME_DELAY_MS)
    }

    private fun Context.resumeActiveMedia() {
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val comp = ComponentName(this, MediaControlService::class.java)
        val controller = runCatching { msm.getActiveSessions(comp).firstOrNull() }.getOrNull()
        controller?.transportControls?.play()
    }

    companion object {
        const val ACTION_REVERSE_OFF = "android.backcar.action.FINISH"
        private const val RESUME_DELAY_MS = 500L
    }
}
