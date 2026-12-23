package com.hardik.edgepanel

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.hardik.edgepanel.databinding.ActivityDiagnosticsBinding
import com.hardik.edgepanel.services.AppWatchService
import com.hardik.edgepanel.services.FloatingService
import com.hardik.edgepanel.services.SidebarService

/**
 * Shows every permission and every service state in one list, so a feature that
 * does nothing can be traced to the exact thing that is off.
 */
class DiagnosticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDiagnosticsBinding

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnRestart.setOnClickListener {
            Services.restartEnabled(this)
            refresh()
        }
        binding.btnBattery.setOnClickListener {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        binding.btnAccessibilitySettings.setOnClickListener {
            runCatching { startActivity(PermissionHelper.accessibilityIntent()) }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        binding.containerRows.removeAllViews()
        addRow(getString(R.string.diag_overlay), PermissionHelper.hasOverlay(this))
        addRow(getString(R.string.diag_accessibility), PermissionHelper.accessibilityEnabled(this))
        addRow(getString(R.string.diag_usage), PermissionHelper.hasUsageAccess(this))
        addRow(getString(R.string.diag_sidebar), SidebarService.isRunning)
        addRow(getString(R.string.diag_floating), FloatingService.isRunning)
        addRow(getString(R.string.diag_watch), AppWatchService.isRunning)
        addRow(getString(R.string.diag_freeform), supportsFreeform())
        addRow(getString(R.string.diag_battery), ignoresBatteryOptimisation())
        addRow(getString(R.string.diag_stamp), true, BuildConfig.VERSION_NAME + " · " + getString(R.string.build_stamp))
    }

    private fun supportsFreeform(): Boolean =
        packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)

    private fun ignoresBatteryOptimisation(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val power = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return power.isIgnoringBatteryOptimizations(packageName)
    }

    private fun addRow(label: String, value: Boolean, suffix: String? = null) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 10, 0, 10)
        }
        val name = TextView(this).apply {
            text = label
            setTextColor(ContextCompat.getColor(context, R.color.text))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val state = TextView(this).apply {
            text = if (suffix != null) suffix else getString(
                if (value) R.string.status_on else R.string.status_off
            )
            setTextColor(
                ContextCompat.getColor(
                    context,
                    if (value) R.color.accent else R.color.danger
                )
            )
            textSize = 13f
        }
        row.addView(name)
        row.addView(state)
        binding.containerRows.addView(row)
    }
}
