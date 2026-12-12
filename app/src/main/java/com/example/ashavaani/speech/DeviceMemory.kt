package com.example.ashavaani.speech

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/** Total physical RAM reported by [ActivityManager.MemoryInfo]; 0 when unavailable. */
fun totalRamBytes(context: Context): Long {
    val manager = context.applicationContext
        .getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    return info.totalMem
}

/** The packaged native library is arm64-v8a only. */
fun isArm64Device(): Boolean = Build.SUPPORTED_ABIS.contains("arm64-v8a")
