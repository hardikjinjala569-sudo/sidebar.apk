package com.hardik.edgepanel.ui

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import com.hardik.edgepanel.AppInfo

/**
 * Single-choice app picker used by the split screen screen.
 */
object AppPickerDialog {

    fun show(activity: Activity, apps: List<AppInfo>, title: String, onPick: (AppInfo) -> Unit) {
        if (apps.isEmpty()) return
        val labels = apps.map { it.label }.toTypedArray()
        AlertDialog.Builder(activity)
            .setTitle(title)
            .setItems(labels) { _, which -> onPick(apps[which]) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
