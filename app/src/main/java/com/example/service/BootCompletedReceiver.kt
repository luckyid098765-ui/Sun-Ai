package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.SunPreferences

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val prefs = SunPreferences.get(context)
            if (prefs.protectionEnabled && prefs.bootAutoStart) {
                if (SystemStatusHelper.isVpnPermissionGranted(context)) {
                    try {
                        SunAiVpnService.start(context)
                        Log.i(TAG, "Auto-started SUN AI VPN shield after $action")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to auto-start VPN on boot", e)
                    }
                } else {
                    NotificationHelper.postBlockedAlert(
                        context,
                        "Open SUN AI to restore Local DNS VPN protection after restart.",
                        "Boot Check"
                    )
                }
            }
        }
    }

    companion object {
        private const val TAG = "SunAiBootReceiver"
    }
}
