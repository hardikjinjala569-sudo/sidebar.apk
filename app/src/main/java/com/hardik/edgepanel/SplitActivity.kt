package com.hardik.edgepanel

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.hardik.edgepanel.databinding.ActivitySplitBinding
import com.hardik.edgepanel.ui.AppPickerDialog
import android.accessibilityservice.AccessibilityService
import com.hardik.edgepanel.services.EdgeAccessibilityService
import com.hardik.edgepanel.ui.SplitGuideOverlay

/**
 * Picks two apps and asks [SplitLauncher] to open them together.
 */
class SplitActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplitBinding
    private var apps: List<AppInfo> = emptyList()
    private var firstPkg: String? = null
    private var secondPkg: String? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplitBinding.inflate(layoutInflater)
        setContentView(binding.root)

        apps = InstalledApps.load(this)
        firstPkg = Prefs.splitApp1(this)
        secondPkg = Prefs.splitApp2(this)
        render()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPick1.setOnClickListener {
            AppPickerDialog.show(this, apps, getString(R.string.pick_app_title)) { app ->
                firstPkg = app.pkg
                save()
                render()
            }
        }
        binding.btnPick2.setOnClickListener {
            AppPickerDialog.show(this, apps, getString(R.string.pick_app_title)) { app ->
                secondPkg = app.pkg
                save()
                render()
            }
        }
        binding.btnSwap.setOnClickListener {
            val swap = firstPkg
            firstPkg = secondPkg
            secondPkg = swap
            save()
            render()
        }
        binding.btnSplit.setOnClickListener { startSplit() }
    }

    private fun render() {
        binding.tvApp1.text = label(firstPkg)
        binding.tvApp2.text = label(secondPkg)
    }

    private fun label(pkg: String?): String {
        if (pkg == null) return getString(R.string.status_not_set)
        return InstalledApps.label(this, pkg) ?: pkg
    }

    private fun save() {
        Prefs.setSplitApps(this, firstPkg, secondPkg)
    }

    private fun startSplit() {
        val first = firstPkg
        val second = secondPkg
        if (first == null || second == null) {
            Toast.makeText(this, R.string.split_need_apps, Toast.LENGTH_SHORT).show()
            return
        }
        val firstName = label(first)
        val secondName = label(second)
        when (SplitLauncher.launch(this, first, second)) {
            SplitLauncher.MODE_FREEFORM -> Toast.makeText(
                this, R.string.split_started_freeform, Toast.LENGTH_LONG
            ).show()

            SplitLauncher.MODE_GUIDED -> showGuide(firstName, secondName)

            else -> Toast.makeText(this, R.string.split_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun showGuide(firstName: String, secondName: String) {
        val canOpenRecents = PermissionHelper.accessibilityEnabled(this)
        val steps = getString(R.string.split_guide_body, firstName, secondName)
        val message = if (canOpenRecents) {
            steps
        } else {
            getString(R.string.split_no_accessibility) + "\n\n" + steps
        }
        val actionLabel = if (canOpenRecents) {
            getString(R.string.split_action_recents)
        } else {
            getString(R.string.split_action_accessibility)
        }
        SplitGuideOverlay.show(
            this,
            getString(R.string.split_guide_title),
            message,
            actionLabel
        ) {
            if (canOpenRecents) {
                EdgeAccessibilityService.instance?.performGlobalAction(
                    AccessibilityService.GLOBAL_ACTION_RECENTS
                )
            } else {
                runCatching { startActivity(PermissionHelper.accessibilityIntent()) }
            }
        }
    }
}
