package com.example.ashavaani.data

import android.content.Context
import android.annotation.SuppressLint

/** Tracks whether the mic permission dialog has been shown, to tell "not asked" from "denied". */
class PermissionRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasAskedMic(): Boolean = prefs.getBoolean(KEY_MIC_ASKED, false)

    @SuppressLint("ApplySharedPref")
    fun setAskedMic() {
        prefs.edit().putBoolean(KEY_MIC_ASKED, true).apply()
    }

    private companion object {

        const val PREFS_NAME = "ashavaani_permissions"
        const val KEY_MIC_ASKED = "mic_asked"
    }
}
