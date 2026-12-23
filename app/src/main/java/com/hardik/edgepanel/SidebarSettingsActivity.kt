package com.hardik.edgepanel

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.hardik.edgepanel.databinding.ActivitySidebarSettingsBinding
import com.hardik.edgepanel.services.SidebarService
import com.hardik.edgepanel.ui.AppPickAdapter

/**
 * Chooses the sidebar apps, the screen edge and switches the overlay on or off.
 */
class SidebarSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySidebarSettingsBinding
    private lateinit var adapter: AppPickAdapter

    private val overlayPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (PermissionHelper.hasOverlay(this)) {
                startSidebar()
                binding.swEnable.isChecked = true
            } else {
                binding.swEnable.isChecked = false
                Toast.makeText(this, R.string.toast_overlay_needed, Toast.LENGTH_LONG).show()
            }
            updateStatus()
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySidebarSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AppPickAdapter { _, _ -> Prefs.setSidebarApps(this, adapter.selected()) }
        binding.rvApps.layoutManager = LinearLayoutManager(this)
        binding.rvApps.adapter = adapter
        adapter.submit(InstalledApps.load(this), Prefs.sidebarApps(this).toSet())

        if (Prefs.sidebarSide(this) == Prefs.SIDE_LEFT) {
            binding.rbLeft.isChecked = true
        } else {
            binding.rbRight.isChecked = true
        }
        binding.rgSide.setOnCheckedChangeListener { _, checkedId ->
            val side = if (checkedId == R.id.rbLeft) Prefs.SIDE_LEFT else Prefs.SIDE_RIGHT
            Prefs.setSidebarSide(this, side)
            if (Prefs.sidebarEnabled(this)) restartSidebar()
        }

        binding.swEnable.isChecked = Prefs.sidebarEnabled(this)
        binding.swEnable.setOnCheckedChangeListener { _, isChecked -> onSwitch(isChecked) }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnDone.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun onSwitch(isChecked: Boolean) {
        if (!isChecked) {
            stopSidebar()
            updateStatus()
            return
        }
        if (!PermissionHelper.hasOverlay(this)) {
            binding.swEnable.isChecked = false
            overlayPermission.launch(PermissionHelper.overlayIntent(this))
            return
        }
        startSidebar()
        updateStatus()
    }

    private fun startSidebar() {
        Prefs.setSidebarEnabled(this, true)
        ContextCompat.startForegroundService(this, Intent(this, SidebarService::class.java))
    }

    private fun stopSidebar() {
        Prefs.setSidebarEnabled(this, false)
        stopService(Intent(this, SidebarService::class.java))
    }

    private fun restartSidebar() {
        stopService(Intent(this, SidebarService::class.java))
        ContextCompat.startForegroundService(this, Intent(this, SidebarService::class.java))
    }

    private fun updateStatus() {
        val text = when {
            Prefs.sidebarEnabled(this) && PermissionHelper.hasOverlay(this) ->
                getString(R.string.status_on)
            !PermissionHelper.hasOverlay(this) -> getString(R.string.sidebar_overlay_needed)
            else -> getString(R.string.status_off)
        }
        binding.tvStatus.text = text
    }
}
