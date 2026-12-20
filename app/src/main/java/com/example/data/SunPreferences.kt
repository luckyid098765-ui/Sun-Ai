package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppLanguage
import com.example.model.IncognitoPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

data class SunSettingsSnapshot(
    val protectionEnabled: Boolean = true,
    val vpnRunning: Boolean = false,
    val safeSearchEnforced: Boolean = true,
    val zeroSuggestionLock: Boolean = true,
    val bootAutoStart: Boolean = true,
    val antiTamperEnabled: Boolean = true,
    val incognitoPolicy: IncognitoPolicy = IncognitoPolicy.STRICT_BLOCK_ALL,
    val autoRedirectSeconds: Int = 4,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val pinEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false
)

/**
 * Device-level preferences independent of any signed-in Gmail / Google account.
 * Changing or removing accounts on the device never resets or weakens these policies.
 */
class SunPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(readSnapshot())
    val settings: StateFlow<SunSettingsSnapshot> = _settings.asStateFlow()

    private fun readSnapshot(): SunSettingsSnapshot = SunSettingsSnapshot(
        protectionEnabled = prefs.getBoolean(KEY_PROTECTION_ENABLED, true),
        vpnRunning = prefs.getBoolean(KEY_VPN_RUNNING, false),
        safeSearchEnforced = prefs.getBoolean(KEY_SAFE_SEARCH, true),
        zeroSuggestionLock = prefs.getBoolean(KEY_ZERO_SUGGESTION, true),
        bootAutoStart = prefs.getBoolean(KEY_BOOT_AUTO_START, true),
        antiTamperEnabled = prefs.getBoolean(KEY_ANTI_TAMPER, true),
        incognitoPolicy = IncognitoPolicy.fromValue(prefs.getString(KEY_INCOGNITO_POLICY, null)),
        autoRedirectSeconds = prefs.getInt(KEY_REDIRECT_SECONDS, 4).coerceIn(2, 10),
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)),
        pinEnabled = prefs.getString(KEY_PIN_HASH, null).isNullOrBlank().not(),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
    )

    private fun refresh() {
        _settings.value = readSnapshot()
    }

    var protectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_PROTECTION_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, value).apply()
            refresh()
        }

    var vpnRunning: Boolean
        get() = prefs.getBoolean(KEY_VPN_RUNNING, false)
        set(value) {
            prefs.edit().putBoolean(KEY_VPN_RUNNING, value).apply()
            refresh()
        }

    var safeSearchEnforced: Boolean
        get() = prefs.getBoolean(KEY_SAFE_SEARCH, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SAFE_SEARCH, value).apply()
            refresh()
        }

    var zeroSuggestionLock: Boolean
        get() = prefs.getBoolean(KEY_ZERO_SUGGESTION, true)
        set(value) {
            prefs.edit().putBoolean(KEY_ZERO_SUGGESTION, value).apply()
            refresh()
        }

    var bootAutoStart: Boolean
        get() = prefs.getBoolean(KEY_BOOT_AUTO_START, true)
        set(value) {
            prefs.edit().putBoolean(KEY_BOOT_AUTO_START, value).apply()
            refresh()
        }

    var antiTamperEnabled: Boolean
        get() = prefs.getBoolean(KEY_ANTI_TAMPER, true)
        set(value) {
            prefs.edit().putBoolean(KEY_ANTI_TAMPER, value).apply()
            refresh()
        }

    var incognitoPolicy: IncognitoPolicy
        get() = IncognitoPolicy.fromValue(prefs.getString(KEY_INCOGNITO_POLICY, null))
        set(value) {
            prefs.edit().putString(KEY_INCOGNITO_POLICY, value.value).apply()
            refresh()
        }

    var autoRedirectSeconds: Int
        get() = prefs.getInt(KEY_REDIRECT_SECONDS, 4).coerceIn(2, 10)
        set(value) {
            prefs.edit().putInt(KEY_REDIRECT_SECONDS, value.coerceIn(2, 10)).apply()
            refresh()
        }

    var language: AppLanguage
        get() = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code))
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value.code).apply()
            refresh()
        }

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()
            refresh()
        }

    val isPinEnabled: Boolean
        get() = prefs.getString(KEY_PIN_HASH, null).isNullOrBlank().not()

    fun setGuardianPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltStr = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashStr = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, saltStr)
            .putString(KEY_PIN_HASH, hashStr)
            .apply()
        refresh()
    }

    fun clearGuardianPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .apply()
        refresh()
    }

    fun verifyGuardianPin(pin: String): Boolean {
        val saltStr = prefs.getString(KEY_PIN_SALT, null) ?: return true
        val expectedHash = prefs.getString(KEY_PIN_HASH, null) ?: return true
        val salt = Base64.decode(saltStr, Base64.NO_WRAP)
        val actualHash = hashPin(pin, salt)
        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.trim().toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
    }

    companion object {
        private const val PREFS_NAME = "sun_ai_device_policy_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_VPN_RUNNING = "vpn_running"
        private const val KEY_SAFE_SEARCH = "safe_search_enforced"
        private const val KEY_ZERO_SUGGESTION = "zero_suggestion_lock"
        private const val KEY_BOOT_AUTO_START = "boot_auto_start"
        private const val KEY_ANTI_TAMPER = "anti_tamper_enabled"
        private const val KEY_INCOGNITO_POLICY = "incognito_policy"
        private const val KEY_REDIRECT_SECONDS = "auto_redirect_seconds"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_PIN_SALT = "guardian_pin_salt"
        private const val KEY_PIN_HASH = "guardian_pin_hash"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"

        @Volatile
        private var instance: SunPreferences? = null

        fun get(context: Context): SunPreferences {
            return instance ?: synchronized(this) {
                instance ?: SunPreferences(context).also { instance = it }
            }
        }
    }
}
