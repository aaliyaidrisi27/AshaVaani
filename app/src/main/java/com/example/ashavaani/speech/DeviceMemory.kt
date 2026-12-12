package com.example.ashavaani.speech

import android.app.ActivityManager
import android.content.Context
import com.example.ashavaani.speech.whisper.isLowRamDevice

/** Total physical RAM reported by [ActivityManager.MemoryInfo]; 0 when unavailable. */
fun totalRamBytes(context: Context): Long {
    val manager = context.applicationContext
        .getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    return info.totalMem
}

/** True when this device should use the smaller ggml-base model (see WhisperModelPolicy). */
fun deviceIsLowRam(context: Context): Boolean = isLowRamDevice(totalRamBytes(context))
