package com.hardik.edgepanel.services

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.hardik.edgepanel.Notifications
import com.hardik.edgepanel.Prefs
import com.hardik.edgepanel.R
import com.hardik.edgepanel.UnlockState

/**
 * Fallback for phones where the accessibility service is not wanted: reads the recent
 * usage events to see which app is in front and locks it when needed.
 */
class AppWatchService : Service() {

    companion object {
        private const val TAG = "EdgePanel"
        private const val POLL_MS = 800L

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastPackage: String? = null
    private var lastShownAt: Long = 0L

    private val poller = object : Runnable {
        override fun run() {
            runCatching { checkForegroundApp() }
                .onFailure { Log.w(TAG, "foreground check failed", it) }
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isRunning = true
        startAsForeground()
        handler.removeCallbacks(poller)
        handler.post(poller)
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = Notifications.build(
            this,
            Notifications.ID_WATCH,
            getString(R.string.notif_watch_title),
            getString(R.string.notif_watch_text)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Notifications.ID_WATCH,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(Notifications.ID_WATCH, notification)
        }
    }

    private fun checkForegroundApp() {
        val locked = Prefs.lockedApps(this)
        if (locked.isEmpty() || !Prefs.hasPin(this)) return

        val manager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - 60_000L, now) ?: return
        val event = UsageEvents.Event()
        var current: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val type = event.eventType
            val resumed = type == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    type == UsageEvents.Event.ACTIVITY_RESUMED)
            if (resumed) current = event.packageName
        }
        val pkg = current ?: return
        if (pkg == packageName || pkg !in locked) return
        if (UnlockState.isUnlocked(pkg)) return

        val elapsed = System.currentTimeMillis()
        if (pkg == lastPackage && elapsed - lastShownAt < 3000) return
        lastPackage = pkg
        lastShownAt = elapsed
        LockScreen.show(this, pkg)
    }

    override fun onDestroy() {
        handler.removeCallbacks(poller)
        isRunning = false
        super.onDestroy()
    }
}
