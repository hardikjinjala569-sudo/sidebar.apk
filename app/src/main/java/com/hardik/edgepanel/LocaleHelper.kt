package com.hardik.edgepanel

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Wraps a context with the language picked on the home screen (English or Gujarati).
 */
object LocaleHelper {

    const val EN = "en"
    const val GU = "gu"

    fun wrap(context: Context): Context {
        val locale = Locale(Prefs.language(context))
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }
}
