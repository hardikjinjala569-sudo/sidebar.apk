package com.hardik.edgepanel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Brings the overlays back after a reboot when they were switched on.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        Services.startEnabled(context)
    }
}
