package com.nmp90.mysimplediary.ai.impl.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts

class ThisPhone(private val context: Context) : PhoneFacts {
    override val memory get() = ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }.totalMem
    override val known get() = Build.SUPPORTED_64_BIT_ABIS.any { it == "arm64-v8a" || it == "x86_64" }
    override val language: String get() = context.resources.configuration.let { if (Build.VERSION.SDK_INT >= 24) it.locales[0] else java.util.Locale.getDefault() }.language
    override val hot get() = Build.VERSION.SDK_INT >= 29 && context.getSystemService(PowerManager::class.java).currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
}
