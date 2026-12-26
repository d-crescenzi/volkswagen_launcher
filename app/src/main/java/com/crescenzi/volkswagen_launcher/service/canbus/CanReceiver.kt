// Reference, not used. See CAR.md.
package com.crescenzi.volkswagen_launcher.service.canbus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat

class CanReceiver(private val onEvent: (String) -> Unit) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent != null) onEvent(CanParser.format(intent))
    }

    fun register(ctx: Context) {
        val filter = IntentFilter().apply { CanParser.ACTIONS.forEach { addAction(it) } }
        // The broadcasts come from the vendor apps, so the receiver must be exported.
        ContextCompat.registerReceiver(ctx, this, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    fun unregister(ctx: Context) {
        runCatching { ctx.unregisterReceiver(this) }
    }
}
