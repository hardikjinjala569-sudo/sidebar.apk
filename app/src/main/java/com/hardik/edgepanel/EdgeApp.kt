package com.hardik.edgepanel

import android.app.Application
import android.content.Context

/**
 * Applies the saved UI language before any activity or service is created.
 */
class EdgeApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrap(base))
    }
}
