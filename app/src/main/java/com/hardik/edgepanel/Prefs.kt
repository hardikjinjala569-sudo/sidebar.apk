package com.hardik.edgepanel

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Every setting the app keeps, in one place.
 */
object Prefs {

    private const val FILE = "edgepanel_prefs"

    const val SIDE_LEFT = 0
    const val SIDE_RIGHT = 1

    private fun sp(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // ---- language ----------------------------------------------------------

    fun language(context: Context): String = sp(context).getString("language", LocaleHelper.EN) ?: LocaleHelper.EN

    fun setLanguage(context: Context, value: String) {
        sp(context).edit().putString("language", value).apply()
    }

    // ---- sidebar -----------------------------------------------------------

    fun sidebarEnabled(context: Context): Boolean = sp(context).getBoolean("sidebar_enabled", false)

    fun setSidebarEnabled(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("sidebar_enabled", value).apply()
    }

    fun sidebarSide(context: Context): Int = sp(context).getInt("sidebar_side", SIDE_RIGHT)

    fun setSidebarSide(context: Context, value: Int) {
        sp(context).edit().putInt("sidebar_side", value).apply()
    }

    fun sidebarApps(context: Context): List<String> =
        (sp(context).getStringSet("sidebar_apps", null) ?: emptySet<String>()).toList()

    fun setSidebarApps(context: Context, value: Collection<String>) {
        sp(context).edit().putStringSet("sidebar_apps", HashSet(value)).apply()
    }

    // ---- floating window ---------------------------------------------------

    fun floatingEnabled(context: Context): Boolean = sp(context).getBoolean("floating_enabled", false)

    fun setFloatingEnabled(context: Context, value: Boolean) {
        sp(context).edit().putBoolean("floating_enabled", value).apply()
    }

    fun floatingApps(context: Context): List<String> =
        (sp(context).getStringSet("floating_apps", null) ?: emptySet<String>()).toList()

    fun setFloatingApps(context: Context, value: Collection<String>) {
        sp(context).edit().putStringSet("floating_apps", HashSet(value)).apply()
    }

    fun floatingScale(context: Context): Int = sp(context).getInt("floating_scale", 100)

    fun setFloatingScale(context: Context, value: Int) {
        sp(context).edit().putInt("floating_scale", value).apply()
    }

    fun floatingX(context: Context, fallback: Int): Int = sp(context).getInt("floating_x", fallback)

    fun floatingY(context: Context, fallback: Int): Int = sp(context).getInt("floating_y", fallback)

    fun setFloatingPosition(context: Context, x: Int, y: Int) {
        sp(context).edit().putInt("floating_x", x).putInt("floating_y", y).apply()
    }

    // ---- app lock ----------------------------------------------------------

    fun hasPin(context: Context): Boolean = sp(context).getString("pin_hash", null) != null

    fun pinLength(context: Context): Int = sp(context).getInt("pin_len", 4)

    fun setPin(context: Context, pin: String) {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        sp(context).edit()
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", hash(pin, salt))
            .putInt("pin_len", pin.length)
            .apply()
    }

    fun checkPin(context: Context, pin: String): Boolean {
        val saltText = sp(context).getString("pin_salt", null) ?: return false
        val stored = sp(context).getString("pin_hash", null) ?: return false
        val salt = runCatching { Base64.decode(saltText, Base64.NO_WRAP) }.getOrNull() ?: return false
        return hash(pin, salt) == stored
    }

    fun lockedApps(context: Context): List<String> =
        (sp(context).getStringSet("locked_apps", null) ?: emptySet<String>()).toList()

    fun setLockedApps(context: Context, value: Collection<String>) {
        sp(context).edit().putStringSet("locked_apps", HashSet(value)).apply()
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray())
        return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
    }

    // ---- split screen ------------------------------------------------------

    fun splitApp1(context: Context): String? = sp(context).getString("split_app1", null)

    fun splitApp2(context: Context): String? = sp(context).getString("split_app2", null)

    fun setSplitApps(context: Context, first: String?, second: String?) {
        sp(context).edit().putString("split_app1", first).putString("split_app2", second).apply()
    }
}
