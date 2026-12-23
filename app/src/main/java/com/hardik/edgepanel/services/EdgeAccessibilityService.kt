package com.hardik.edgepanel.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.hardik.edgepanel.InstalledApps
import com.hardik.edgepanel.LockActivity
import com.hardik.edgepanel.Prefs
import com.hardik.edgepanel.UnlockState

/**
 * Watches which app comes to the front and asks for the PIN when it is a locked one.
 * The same service lets the split screen screen open Recents.
 */
class EdgeAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "EdgePanel"

        @Volatile
        var instance: EdgeAccessibilityService? = null
            private set

        private var lastPackage: String? = null
        private var lastShownAt: Long = 0L
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val item = event ?: return
        if (item.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = item.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg !in Prefs.lockedApps(this)) return
        if (UnlockState.isUnlocked(pkg)) return

        val now = SystemClock.elapsedRealtime()
        if (pkg == lastPackage && now - lastShownAt < 1500) return
        lastPackage = pkg
        lastShownAt = now
        LockScreen.show(this, pkg)
    }
}

/**
 * Starts the PIN screen for a package, from a service or an activity.
 */
object LockScreen {

    private const val TAG = "EdgePanel"

    fun show(context: Context, pkg: String) {
        if (LockActivity.isShowing) return
        val label = InstalledApps.label(context, pkg) ?: pkg
        val intent = Intent(context, LockActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            putExtra(LockActivity.EXTRA_PKG, pkg)
            putExtra(LockActivity.EXTRA_LABEL, label)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Log.w(TAG, "lock screen could not start for $pkg", it) }
    }
}
