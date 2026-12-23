package com.hardik.edgepanel

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.hardik.edgepanel.databinding.ActivityMainBinding

/**
 * Home screen: one card per feature, plus the language switch.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSidebar.setOnClickListener {
            startActivity(Intent(this, SidebarSettingsActivity::class.java))
        }
        binding.btnSplit.setOnClickListener {
            startActivity(Intent(this, SplitActivity::class.java))
        }
        binding.btnFloating.setOnClickListener {
            startActivity(Intent(this, FloatingSettingsActivity::class.java))
        }
        binding.btnLock.setOnClickListener {
            startActivity(Intent(this, AppLockActivity::class.java))
        }
        binding.btnLanguage.setOnClickListener { showLanguageDialog() }
        binding.btnDiagnostics.setOnClickListener {
            startActivity(Intent(this, DiagnosticsActivity::class.java))
        }

        askForNotifications()
    }

    override fun onResume() {
        super.onResume()
        // A phone update or a background kill leaves the switches On with no overlay.
        Services.startEnabled(this)
        refresh()
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun refresh() {
        val overlay = PermissionHelper.hasOverlay(this)
        val sidebarOn = Prefs.sidebarEnabled(this) && overlay
        val floatingOn = Prefs.floatingEnabled(this) && overlay

        binding.tvSidebarStatus.text =
            if (sidebarOn) getString(R.string.status_on) else getString(R.string.status_off)
        binding.tvFloatingStatus.text =
            if (floatingOn) getString(R.string.status_on) else getString(R.string.status_off)

        val locked = Prefs.lockedApps(this)
        val splitReady = Prefs.splitApp1(this) != null && Prefs.splitApp2(this) != null
        binding.tvSplitStatus.text =
            if (splitReady) getString(R.string.status_ready) else getString(R.string.status_not_set)

        binding.tvLockStatus.text = when {
            !Prefs.hasPin(this) -> getString(R.string.status_pin_not_set)
            locked.isEmpty() -> getString(R.string.status_no_apps)
            PermissionHelper.accessibilityEnabled(this) || PermissionHelper.hasUsageAccess(this) ->
                getString(R.string.status_active)
            else -> getString(R.string.status_needs_permission)
        }

        binding.tvLanguageValue.text =
            if (Prefs.language(this) == LocaleHelper.GU) {
                getString(R.string.language_gujarati)
            } else {
                getString(R.string.language_english)
            }
    }

    private fun showLanguageDialog() {
        val labels = arrayOf(
            getString(R.string.language_english),
            getString(R.string.language_gujarati)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.language)
            .setItems(labels) { _, which ->
                val code = if (which == 0) LocaleHelper.EN else LocaleHelper.GU
                if (code != Prefs.language(this)) {
                    Prefs.setLanguage(this, code)
                    recreate()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
