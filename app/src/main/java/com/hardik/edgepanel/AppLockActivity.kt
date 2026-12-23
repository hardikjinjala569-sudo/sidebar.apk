package com.hardik.edgepanel

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.hardik.edgepanel.databinding.ActivityAppLockBinding
import com.hardik.edgepanel.services.AppWatchService
import com.hardik.edgepanel.ui.AppPickAdapter

/**
 * Sets the PIN, chooses the locked apps and shows which permission is missing.
 */
class AppLockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppLockBinding
    private lateinit var adapter: AppPickAdapter

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AppPickAdapter { _, _ ->
            Prefs.setLockedApps(this, adapter.selected())
            updateStatus()
        }
        binding.rvApps.layoutManager = LinearLayoutManager(this)
        binding.rvApps.adapter = adapter
        adapter.submit(InstalledApps.load(this), Prefs.lockedApps(this).toSet())

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPin.setOnClickListener { askPin() }
        binding.btnAccessibility.setOnClickListener {
            runCatching { startActivity(PermissionHelper.accessibilityIntent()) }
        }
        binding.btnUsage.setOnClickListener {
            runCatching { startActivity(PermissionHelper.usageAccessIntent()) }
        }
        binding.btnLockAll.setOnClickListener {
            UnlockState.clear()
            Toast.makeText(this, R.string.lock_all_locked, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val hasPin = Prefs.hasPin(this)
        binding.tvPinState.text =
            if (hasPin) getString(R.string.status_pin_set) else getString(R.string.status_pin_not_set)
        binding.btnPin.text =
            if (hasPin) getString(R.string.btn_change_pin) else getString(R.string.btn_set_pin)

        binding.tvAccessibility.text = if (PermissionHelper.accessibilityEnabled(this)) {
            getString(R.string.lock_accessibility_on)
        } else {
            getString(R.string.lock_accessibility_off)
        }
        binding.tvUsage.text = if (PermissionHelper.hasUsageAccess(this)) {
            getString(R.string.lock_usage_on)
        } else {
            getString(R.string.lock_usage_off)
        }

        val needsWatcher = hasPin &&
            Prefs.lockedApps(this).isNotEmpty() &&
            !PermissionHelper.accessibilityEnabled(this) &&
            PermissionHelper.hasUsageAccess(this)
        val intent = Intent(this, AppWatchService::class.java)
        if (needsWatcher) {
            runCatching { ContextCompat.startForegroundService(this, intent) }
        } else {
            stopService(intent)
        }
    }

    private fun pinField(): EditText = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        filters = arrayOf(InputFilter.LengthFilter(6))
        setPadding(56, 32, 56, 32)
    }

    private fun askPin() {
        val first = pinField()
        AlertDialog.Builder(this)
            .setTitle(R.string.lock_pin_dialog_title)
            .setView(first)
            .setPositiveButton(R.string.btn_done) { _, _ ->
                val pin = first.text.toString()
                if (pin.length < 4) {
                    Toast.makeText(this, R.string.lock_pin_too_short, Toast.LENGTH_SHORT).show()
                } else {
                    confirmPin(pin)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmPin(pin: String) {
        val again = pinField()
        AlertDialog.Builder(this)
            .setTitle(R.string.lock_pin_confirm_title)
            .setView(again)
            .setPositiveButton(R.string.btn_done) { _, _ ->
                if (again.text.toString() != pin) {
                    Toast.makeText(this, R.string.lock_pin_mismatch, Toast.LENGTH_SHORT).show()
                } else {
                    Prefs.setPin(this, pin)
                    UnlockState.clear()
                    Toast.makeText(this, R.string.lock_pin_saved, Toast.LENGTH_SHORT).show()
                    updateStatus()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
