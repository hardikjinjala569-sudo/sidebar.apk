package com.hardik.edgepanel

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.util.Log

/**
 * One app that can be opened from a launcher intent.
 */
data class AppInfo(val label: String, val pkg: String)

/**
 * Reads the apps that have a launcher icon on this phone and opens them.
 */
object InstalledApps {

    private const val TAG = "EdgePanel"
    private val iconCache = HashMap<String, Drawable>()

    fun load(context: Context): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrNull() ?: emptyList()
        val seen = HashSet<String>()
        val apps = ArrayList<AppInfo>()
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            if (!seen.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString() ?: pkg
            apps.add(AppInfo(label, pkg))
        }
        apps.sortBy { it.label.lowercase() }
        return apps
    }

    fun icon(context: Context, pkg: String): Drawable? {
        iconCache[pkg]?.let { return it }
        val drawable = runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull()
        if (drawable != null) iconCache[pkg] = drawable
        return drawable
    }

    fun label(context: Context, pkg: String): String? = runCatching {
        val info = context.packageManager.getApplicationInfo(pkg, 0)
        context.packageManager.getApplicationLabel(info).toString()
    }.getOrNull()

    fun launch(context: Context, pkg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }
            .onFailure { Log.w(TAG, "could not open $pkg", it) }
            .isSuccess
    }
}
