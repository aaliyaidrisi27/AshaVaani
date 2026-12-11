package com.example.ashavaani.speech

import android.content.Context

/**
 * Debug-only engine override. Stored in its own preference file so release builds never read it
 * (the controller gates it behind BuildConfig.DEBUG). Default: AUTO.
 */
class DebugSttOverride(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SttEngineKind {
        val saved = prefs.getString(KEY_ENGINE, null) ?: return SttEngineKind.AUTO
        return SttEngineKind.entries.firstOrNull { it.name == saved } ?: SttEngineKind.AUTO
    }

    fun save(kind: SttEngineKind) {
        prefs.edit().putString(KEY_ENGINE, kind.name).apply()
    }

    private companion object {
        const val PREFS_NAME = "ashavaani_debug"
        const val KEY_ENGINE = "stt_engine"
    }
}
