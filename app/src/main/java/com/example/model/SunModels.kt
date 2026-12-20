package com.example.model

enum class AppLanguage(val code: String, val nativeLabel: String, val shortCode: String) {
    ENGLISH("en", "English", "EN"),
    BENGALI("bn", "বাংলা", "বাং"),
    HINDI("hi", "हिन्दी", "हिं");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class RuleType(val value: String) {
    BLOCKED_DOMAIN("blocked_domain"),
    BLOCKED_KEYWORD("blocked_keyword"),
    ALLOW_DOMAIN("allow_domain");

    companion object {
        fun fromValue(value: String): RuleType =
            entries.firstOrNull { it.value == value } ?: BLOCKED_DOMAIN
    }
}

enum class RuleCategory(val value: String) {
    ADULT("adult"),
    VIDEO("video"),
    SEARCH("search"),
    PROXY("proxy"),
    CUSTOM("custom"),
    SAFE("safe");

    companion object {
        fun fromValue(value: String): RuleCategory =
            entries.firstOrNull { it.value == value } ?: CUSTOM
    }
}

enum class DetectionLayer(val value: String) {
    DNS_VPN("DNS_VPN"),
    ACCESSIBILITY("ACCESSIBILITY"),
    INCOGNITO_GUARD("INCOGNITO_GUARD"),
    SAFE_SEARCH("SAFE_SEARCH"),
    AI_CLASSIFIER("AI_CLASSIFIER");

    companion object {
        fun fromValue(value: String): DetectionLayer =
            entries.firstOrNull { it.value == value } ?: ACCESSIBILITY
    }
}

enum class IncognitoPolicy(val value: String) {
    MONITOR_AND_BLOCK("monitor"),
    STRICT_BLOCK_ALL("strict_block");

    companion object {
        fun fromValue(value: String?): IncognitoPolicy =
            entries.firstOrNull { it.value == value } ?: STRICT_BLOCK_ALL
    }
}

enum class BrowserProtectionLevel {
    FULL_GUARD,
    LIMITED_GUARD,
    UNSUPPORTED
}

data class BrowserSupportInfo(
    val name: String,
    val packageName: String,
    val level: BrowserProtectionLevel,
    val incognitoLabel: String,
    val isInstalled: Boolean = false
)

data class ProtectionHealth(
    val protectionEnabled: Boolean,
    val vpnPermissionGranted: Boolean,
    val vpnRunning: Boolean,
    val accessibilityEnabled: Boolean,
    val deviceAdminEnabled: Boolean,
    val notificationsEnabled: Boolean,
    val safeSearchEnforced: Boolean,
    val bootAutoStart: Boolean,
    val pinLockEnabled: Boolean,
    val antiTamperEnabled: Boolean,
    val incognitoPolicy: IncognitoPolicy
) {
    val activeLayerCount: Int
        get() = listOf(
            vpnRunning,
            accessibilityEnabled,
            deviceAdminEnabled,
            safeSearchEnforced,
            bootAutoStart,
            pinLockEnabled
        ).count { it }

    val totalLayerCount: Int = 6
}

data class FilterDecision(
    val blocked: Boolean,
    val matchedRule: String? = null,
    val category: RuleCategory = RuleCategory.SAFE,
    val layer: DetectionLayer = DetectionLayer.SAFE_SEARCH,
    val isSuggestionSuppressed: Boolean = false,
    val displayTarget: String = ""
)

data class AiRiskResult(
    val input: String,
    val isBlocked: Boolean,
    val riskScore: Int,
    val category: String,
    val reason: String,
    val focusTip: String,
    val modelUsed: String
)

enum class SunTab {
    HOME,
    SCANNER,
    RULES,
    SETTINGS
}
