package com.example.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.SunPreferences

class SunAiDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "SUN AI Device Admin enabled")
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val prefs = SunPreferences.get(context)
        return if (prefs.protectionEnabled) {
            "SUN AI content protection is currently active. Disabling Device Admin removes accidental-disable protection."
        } else {
            "Disable SUN AI Protection Guard?"
        }
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.i(TAG, "SUN AI Device Admin disabled")
    }

    companion object {
        private const val TAG = "SunAiDeviceAdmin"
    }
}
