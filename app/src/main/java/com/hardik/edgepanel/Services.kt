package com.hardik.edgepanel

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.hardik.edgepanel.services.AppWatchService
import com.hardik.edgepanel.services.FloatingService
import com.hardik.edgepanel.services.SidebarService

/**
 * Starts and stops the overlay services according to the saved settings.
 * Used when the app opens, after a reboot and from the diagnostics screen.
 */
object Services {

    fun startEnabled(context: Context) {
        if (!PermissionHelper.hasOverlay(context)) return
        if (Prefs.sidebarEnabled(context) && !SidebarService.isRunning) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, SidebarService::class.java))
            }
        }
        if (Prefs.floatingEnabled(context) && !FloatingService.isRunning) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, FloatingService::class.java))
            }
        }
        val needsWatcher = Prefs.hasPin(context) &&
            Prefs.lockedApps(context).isNotEmpty() &&
            !PermissionHelper.accessibilityEnabled(context) &&
            PermissionHelper.hasUsageAccess(context)
        if (needsWatcher && !AppWatchService.isRunning) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, AppWatchService::class.java))
            }
        }
    }

    fun restartEnabled(context: Context) {
        context.stopService(Intent(context, SidebarService::class.java))
        context.stopService(Intent(context, FloatingService::class.java))
        context.stopService(Intent(context, AppWatchService::class.java))
        startEnabled(context)
    }
}
