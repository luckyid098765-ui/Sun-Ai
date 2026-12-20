package com.example.service

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.example.model.BrowserProtectionLevel
import com.example.model.BrowserSupportInfo

object SystemStatusHelper {

    fun isVpnPermissionGranted(context: Context): Boolean {
        return VpnService.prepare(context) == null
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expectedComponent = ComponentName(context, SunAiAccessibilityService::class.java)
        return enabled.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            serviceInfo.packageName == expectedComponent.packageName &&
                serviceInfo.name == expectedComponent.className
        }
    }

    fun isDeviceAdminEnabled(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isAdminActive(ComponentName(context, SunAiDeviceAdminReceiver::class.java))
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun createDeviceAdminIntent(context: Context): Intent {
        val component = ComponentName(context, SunAiDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Helps prevent accidental disabling of SUN AI content protection."
            )
        }
    }

    fun getBrowserCompatibilityList(context: Context): List<BrowserSupportInfo> {
        val pm = context.packageManager
        val list = listOf(
            BrowserSupportInfo("Google Chrome", "com.android.chrome", BrowserProtectionLevel.FULL_GUARD, "Incognito"),
            BrowserSupportInfo("YouTube", "com.google.android.youtube", BrowserProtectionLevel.FULL_GUARD, "Incognito"),
            BrowserSupportInfo("Google Search", "com.google.android.googlequicksearchbox", BrowserProtectionLevel.FULL_GUARD, "N/A"),
            BrowserSupportInfo("Brave Browser", "com.brave.browser", BrowserProtectionLevel.FULL_GUARD, "Private"),
            BrowserSupportInfo("Microsoft Edge", "com.microsoft.emmx", BrowserProtectionLevel.FULL_GUARD, "InPrivate"),
            BrowserSupportInfo("Samsung Internet", "com.sec.android.app.sbrowser", BrowserProtectionLevel.FULL_GUARD, "Secret"),
            BrowserSupportInfo("Mozilla Firefox", "org.mozilla.firefox", BrowserProtectionLevel.LIMITED_GUARD, "Private"),
            BrowserSupportInfo("DuckDuckGo", "com.duckduckgo.mobile.android", BrowserProtectionLevel.LIMITED_GUARD, "Private"),
            BrowserSupportInfo("Tor Browser", "org.torproject.torbrowser", BrowserProtectionLevel.UNSUPPORTED, "Onion")
        )
        return list.map { info ->
            val installed = try {
                pm.getPackageInfo(info.packageName, 0)
                true
            } catch (_: Exception) {
                false
            }
            info.copy(isInstalled = installed)
        }
    }
}
