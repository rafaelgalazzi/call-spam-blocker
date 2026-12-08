package com.callspamblocker.app.data

import android.content.Context
import android.annotation.SuppressLint

class ProtectionSettings(context: Context) {
    private val preferences = context.getSharedPreferences("protection", Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = preferences.getBoolean("enabled", false)

    // Call on a worker: the UI only reports success after the setting reaches disk.
    @SuppressLint("ApplySharedPref")
    fun setEnabled(enabled: Boolean): Boolean {
        val previous = isEnabled()
        val saved = preferences.edit().putBoolean("enabled", enabled).commit()
        if (!saved) preferences.edit().putBoolean("enabled", previous).commit()
        return saved
    }
}
