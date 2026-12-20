package com.example.service

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.ContentFilterEngine
import com.example.data.SunDatabase
import com.example.data.SunPreferences
import com.example.data.SunRepository
import com.example.model.DetectionLayer
import com.example.model.IncognitoPolicy
import com.example.ui.BlockedActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Real Android AccessibilityService monitoring supported browsers and video/search apps.
 * - Blocks adult domains & explicit/inappropriate video search queries across ANY Gmail account.
 * - Suppresses suggestions by blocking queries directly as typed in address/search bars.
 * - Detects Incognito/Private browsing tabs and enforces user-configured Incognito Policy.
 * - Auto-redirects back to safe home via GLOBAL_ACTION_HOME + BlockedActivity.
 */
class SunAiAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefs: SunPreferences
    private lateinit var repository: SunRepository

    @Volatile
    private var lastTriggerMs = 0L
    @Volatile
    private var cachedDomains: Set<String> = emptySet()
    @Volatile
    private var cachedKeywords: Set<String> = emptySet()
    @Volatile
    private var cachedAllow: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = SunPreferences.get(this)
        repository = SunRepository(SunDatabase.get(this))
        scope.launch {
            repository.ensureSeeded()
            cachedDomains = repository.getEnabledCustomDomains()
            cachedKeywords = repository.getEnabledCustomKeywords()
            cachedAllow = repository.getEnabledAllowDomains()
        }
        Log.i(TAG, "SUN AI Accessibility Guard connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !::prefs.isInitialized || !prefs.protectionEnabled) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        // Anti-tamper guard for Settings / App Info accidental disable screen
        if (prefs.antiTamperEnabled && pkg == "com.android.settings") {
            checkAntiTamper(event)
            return
        }

        if (pkg !in ContentFilterEngine.supportedBrowserPackages) return

        // Throttle repeat triggers within 1.5s
        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 1500L) return

        // 1. Inspect typed text directly for zero-suggestion query interception
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            val typed = event.text.joinToString(" ").trim()
            if (typed.length >= 3) {
                val decision = ContentFilterEngine.checkSearchOrText(
                    rawText = typed,
                    customBlockedKeywords = cachedKeywords,
                    customBlockedDomains = cachedDomains,
                    allowDomains = cachedAllow,
                    suppressSuggestions = prefs.zeroSuggestionLock,
                    layer = DetectionLayer.ACCESSIBILITY
                )
                if (decision.blocked) {
                    triggerBlockAndRedirect(
                        target = decision.displayTarget,
                        sourceApp = pkg,
                        layer = DetectionLayer.ACCESSIBILITY,
                        category = decision.category.value
                    )
                    return
                }
            }
        }

        // 2. Scan active window nodes for URL bar, search boxes, and Incognito indicators
        val root = rootInActiveWindow ?: return
        try {
            val scanResult = inspectNodeTree(root, depth = 0, pkg = pkg)
            if (scanResult != null) {
                triggerBlockAndRedirect(
                    target = scanResult.first,
                    sourceApp = pkg,
                    layer = scanResult.second,
                    category = scanResult.third
                )
            }
        } finally {
            try {
                root.recycle()
            } catch (_: Exception) {
            }
        }
    }

    private fun inspectNodeTree(
        node: AccessibilityNodeInfo?,
        depth: Int,
        pkg: String
    ): Triple<String, DetectionLayer, String>? {
        if (node == null || depth > 14) return null

        val viewId = node.viewIdResourceName.orEmpty().lowercase()
        val text = node.text?.toString().orEmpty()
        val contentDesc = node.contentDescription?.toString().orEmpty()

        // Incognito / Private browsing check
        if (prefs.incognitoPolicy == IncognitoPolicy.STRICT_BLOCK_ALL) {
            val combined = "$text $contentDesc".lowercase()
            if (combined.isNotBlank() && ContentFilterEngine.incognitoIndicators.any { combined.contains(it) }) {
                return Triple("Incognito/Private Tab", DetectionLayer.INCOGNITO_GUARD, "incognito")
            }
        }

        // Inspect address bar & search boxes
        val isAddressOrSearch = viewId.contains("url_bar") ||
            viewId.contains("omnibox") ||
            viewId.contains("search_src_text") ||
            viewId.contains("search_box") ||
            viewId.contains("mozac_browser_toolbar_url_view") ||
            viewId.contains("location_bar") ||
            node.className == "android.widget.EditText"

        if (isAddressOrSearch && text.isNotBlank()) {
            val decision = ContentFilterEngine.checkSearchOrText(
                rawText = text,
                customBlockedKeywords = cachedKeywords,
                customBlockedDomains = cachedDomains,
                allowDomains = cachedAllow,
                suppressSuggestions = prefs.zeroSuggestionLock,
                layer = DetectionLayer.ACCESSIBILITY
            )
            if (decision.blocked) {
                return Triple(decision.displayTarget, decision.layer, decision.category.value)
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            try {
                val childHit = inspectNodeTree(child, depth + 1, pkg)
                if (childHit != null) return childHit
            } finally {
                try {
                    child.recycle()
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    private fun checkAntiTamper(event: AccessibilityEvent) {
        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 2500L) return
        val text = event.text.joinToString(" ").lowercase()
        val targetingSelf = text.contains("sun ai") &&
            (text.contains("force stop") || text.contains("deactivate") || text.contains("turn off"))
        if (targetingSelf && prefs.isPinEnabled) {
            lastTriggerMs = now
            performGlobalAction(GLOBAL_ACTION_HOME)
            BlockedActivity.launch(
                context = this,
                targetLabel = "Protection Settings",
                layerLabel = DetectionLayer.ACCESSIBILITY.value,
                categoryLabel = "tamper_guard"
            )
        }
    }

    private fun triggerBlockAndRedirect(
        target: String,
        sourceApp: String,
        layer: DetectionLayer,
        category: String
    ) {
        lastTriggerMs = System.currentTimeMillis()
        performGlobalAction(GLOBAL_ACTION_HOME)
        scope.launch {
            repository.recordBlockedEvent(
                targetLabel = target,
                sourceApp = readableAppName(sourceApp),
                detectionLayer = layer.value,
                category = category,
                redirectedHome = true
            )
        }
        BlockedActivity.launch(
            context = this,
            targetLabel = target,
            layerLabel = layer.value,
            categoryLabel = category
        )
    }

    private fun readableAppName(pkg: String): String = when {
        pkg.contains("chrome") -> "Google Chrome"
        pkg.contains("youtube") -> "YouTube"
        pkg.contains("googlequicksearchbox") -> "Google Search"
        pkg.contains("firefox") -> "Firefox"
        pkg.contains("brave") -> "Brave"
        pkg.contains("emmx") -> "Edge"
        pkg.contains("sbrowser") -> "Samsung Internet"
        pkg.contains("duckduckgo") -> "DuckDuckGo"
        else -> "Browser"
    }

    override fun onInterrupt() {
        Log.w(TAG, "SUN AI Accessibility Guard interrupted")
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SunAiAccessibility"
    }
}
