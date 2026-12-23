package com.hardik.edgepanel

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.appcompat.app.AppCompatActivity
import com.hardik.edgepanel.databinding.ActivityLockBinding

/**
 * Full screen PIN gate shown in front of a locked app.
 */
class LockActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PKG = "extra_pkg"
        const val EXTRA_LABEL = "extra_label"

        @Volatile
        var isShowing: Boolean = false
            private set
    }

    private lateinit var binding: ActivityLockBinding
    private val entered = StringBuilder()
    private var pkg: String = ""

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        pkg = intent.getStringExtra(EXTRA_PKG) ?: ""
        val label = intent.getStringExtra(EXTRA_LABEL)
            ?: InstalledApps.label(this, pkg)
            ?: getString(R.string.lock_screen_title)
        binding.tvAppName.text = label
        InstalledApps.icon(this, pkg)?.let { binding.ivIcon.setImageDrawable(it) }

        val keys = listOf(
            binding.btnKey0 to "0", binding.btnKey1 to "1", binding.btnKey2 to "2",
            binding.btnKey3 to "3", binding.btnKey4 to "4", binding.btnKey5 to "5",
            binding.btnKey6 to "6", binding.btnKey7 to "7", binding.btnKey8 to "8",
            binding.btnKey9 to "9"
        )
        for ((key, digit) in keys) {
            key.setOnClickListener { append(digit) }
        }
        binding.btnKeyDel.setOnClickListener {
            if (entered.isNotEmpty()) {
                entered.deleteCharAt(entered.length - 1)
                binding.tvPinError.text = ""
                showDots()
            }
        }
        showDots()
    }

    override fun onResume() {
        super.onResume()
        isShowing = true
    }

    override fun onPause() {
        isShowing = false
        super.onPause()
    }

    @Deprecated("The lock screen must not be dismissed with back")
    override fun onBackPressed() {
        // Deliberately ignored so the locked app cannot be reached with the back key.
    }

    private fun append(digit: String) {
        if (entered.length >= 12) return
        entered.append(digit)
        binding.tvPinError.text = ""
        showDots()
        if (entered.length == Prefs.pinLength(this)) check()
    }

    private fun showDots() {
        binding.tvPinDots.text = "●".repeat(entered.length)
    }

    private fun check() {
        if (Prefs.checkPin(this, entered.toString())) {
            if (pkg.isNotEmpty()) UnlockState.mark(pkg)
            finish()
        } else {
            binding.tvPinError.text = getString(R.string.lock_wrong_pin)
            entered.setLength(0)
            showDots()
            vibrate()
        }
    }

    private fun vibrate() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        runCatching { vibrator.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }
}
