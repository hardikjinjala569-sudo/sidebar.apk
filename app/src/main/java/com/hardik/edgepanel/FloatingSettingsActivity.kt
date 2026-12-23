package com.hardik.edgepanel

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.hardik.edgepanel.databinding.ActivityFloatingSettingsBinding
import com.hardik.edgepanel.services.FloatingService
import com.hardik.edgepanel.ui.AppPickAdapter

/**
 * Chooses the floating window apps, its size and switches the bubble on or off.
 */
class FloatingSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFloatingSettingsBinding
    private lateinit var adapter: AppPickAdapter

    private val overlayPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (PermissionHelper.hasOverlay(this)) {
                startFloating()
                binding.swFloating.isChecked = true
            } else {
                binding.swFloating.isChecked = false
                Toast.makeText(this, R.string.toast_overlay_needed, Toast.LENGTH_LONG).show()
            }
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFloatingSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AppPickAdapter { _, _ -> Prefs.setFloatingApps(this, adapter.selected()) }
        binding.rvApps.layoutManager = LinearLayoutManager(this)
        binding.rvApps.adapter = adapter
        adapter.submit(InstalledApps.load(this), Prefs.floatingApps(this).toSet())

        binding.sbScale.progress = Prefs.floatingScale(this) - 70
        binding.tvScale.text = getString(R.string.floating_size) + " " + Prefs.floatingScale(this) + "%"
        binding.sbScale.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = 70 + progress
                binding.tvScale.text = value.toString() + "%"
                Prefs.setFloatingScale(this@FloatingSettingsActivity, value)
            }

            override fun onStartTrackingTouch(bar: SeekBar?) = Unit

            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })

        binding.swFloating.isChecked = Prefs.floatingEnabled(this)
        binding.swFloating.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked) {
                stopFloating()
                return@setOnCheckedChangeListener
            }
            if (!PermissionHelper.hasOverlay(this)) {
                binding.swFloating.isChecked = false
                overlayPermission.launch(PermissionHelper.overlayIntent(this))
                return@setOnCheckedChangeListener
            }
            startFloating()
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnDone.setOnClickListener { finish() }
    }

    private fun startFloating() {
        Prefs.setFloatingEnabled(this, true)
        ContextCompat.startForegroundService(this, Intent(this, FloatingService::class.java))
    }

    private fun stopFloating() {
        Prefs.setFloatingEnabled(this, false)
        stopService(Intent(this, FloatingService::class.java))
    }
}
