package com.hardik.edgepanel

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.accessibilityservice.AccessibilityService

/**
 * Opens two apps next to each other.
 *
 * Only phones that support free-form windows let an app place two windows itself.
 * Everywhere else the best an app can do is open the first app, open Recents and
 * tell the user the two taps that finish the split, so that is what happens here.
 */
object SplitLauncher {

    const val MODE_FREEFORM = 0
    const val MODE_GUIDED = 1
    const val MODE_FAILED = 2

    private const val TAG = "EdgePanel"

    fun launch(context: Context, firstPkg: String, secondPkg: String): Int {
        val pm = context.packageManager
        val first = pm.getLaunchIntentForPackage(firstPkg)
        val second = pm.getLaunchIntentForPackage(secondPkg)
        if (first == null || second == null) return MODE_FAILED

        val supportsFreeform = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        if (supportsFreeform && tryFreeform(context, first, second)) return MODE_FREEFORM

        first.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val opened = runCatching { context.startActivity(first) }
            .onFailure { Log.w(TAG, "could not open $firstPkg", it) }
            .isSuccess
        if (!opened) return MODE_FAILED

        val service = com.hardik.edgepanel.services.EdgeAccessibilityService.instance
        if (service != null) {
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS) }
            }, 1200)
        }
        return MODE_GUIDED
    }

    private fun tryFreeform(
        context: Context,
        first: Intent,
        second: Intent
    ): Boolean {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val left = ActivityOptions.makeBasic().apply { setLaunchBounds(Rect(0, 0, width / 2, height)) }
        val right = ActivityOptions.makeBasic().apply {
            setLaunchBounds(Rect(width / 2, 0, width, height))
        }
        first.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        second.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        return runCatching {
            context.startActivity(first, left.toBundle())
            context.startActivity(second, right.toBundle())
            true
        }.onFailure { Log.w(TAG, "free-form split failed", it) }.getOrDefault(false)
    }
}
