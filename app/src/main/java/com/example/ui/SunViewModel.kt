package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiContentClassifier
import com.example.data.BlockRuleEntity
import com.example.data.BlockedEventEntity
import com.example.data.ContentFilterEngine
import com.example.data.SunDatabase
import com.example.data.SunPreferences
import com.example.data.SunRepository
import com.example.data.SunSettingsSnapshot
import com.example.model.AiRiskResult
import com.example.model.AppLanguage
import com.example.model.BrowserSupportInfo
import com.example.model.DetectionLayer
import com.example.model.FilterDecision
import com.example.model.IncognitoPolicy
import com.example.model.ProtectionHealth
import com.example.model.RuleCategory
import com.example.model.RuleType
import com.example.service.SunAiVpnService
import com.example.service.SystemStatusHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiScanUiState {
    data object Idle : AiScanUiState
    data object Loading : AiScanUiState
    data class Success(val result: AiRiskResult) : AiScanUiState
    data class Error(val message: String) : AiScanUiState
}

data class SafeSearchUiState(
    val query: String = "",
    val suggestions: List<String> = emptyList(),
    val lastDecision: FilterDecision? = null,
    val safeResults: List<String> = emptyList(),
    val hasSearched: Boolean = false
)

class SunViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = SunPreferences.get(application)
    private val repository = SunRepository(SunDatabase.get(application))
    private val aiClassifier = AiContentClassifier()

    val settings: StateFlow<SunSettingsSnapshot> = prefs.settings

    val rules: StateFlow<List<BlockRuleEntity>> = repository.allRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val enabledRuleCount: StateFlow<Int> = repository.enabledRuleCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val blockedTodayCount: StateFlow<Int> = repository.observeBlockedToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentEvents: StateFlow<List<BlockedEventEntity>> = repository.recentEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _health = MutableStateFlow(computeHealth())
    val health: StateFlow<ProtectionHealth> = _health.asStateFlow()

    private val _browsers = MutableStateFlow(SystemStatusHelper.getBrowserCompatibilityList(application))
    val browsers: StateFlow<List<BrowserSupportInfo>> = _browsers.asStateFlow()

    private val _aiState = MutableStateFlow<AiScanUiState>(AiScanUiState.Idle)
    val aiState: StateFlow<AiScanUiState> = _aiState.asStateFlow()

    private val _searchState = MutableStateFlow(SafeSearchUiState())
    val searchState: StateFlow<SafeSearchUiState> = _searchState.asStateFlow()

    private val _redirectBannerVisible = MutableStateFlow(false)
    val redirectBannerVisible: StateFlow<Boolean> = _redirectBannerVisible.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        refreshSystemHealth()
    }

    fun refreshSystemHealth() {
        _health.value = computeHealth()
        _browsers.value = SystemStatusHelper.getBrowserCompatibilityList(getApplication())
    }

    private fun computeHealth(): ProtectionHealth {
        val ctx = getApplication<Application>()
        val snap = prefs.settings.value
        val vpnPerm = SystemStatusHelper.isVpnPermissionGranted(ctx)
        return ProtectionHealth(
            protectionEnabled = snap.protectionEnabled,
            vpnPermissionGranted = vpnPerm,
            vpnRunning = snap.vpnRunning && snap.protectionEnabled,
            accessibilityEnabled = SystemStatusHelper.isAccessibilityEnabled(ctx),
            deviceAdminEnabled = SystemStatusHelper.isDeviceAdminEnabled(ctx),
            notificationsEnabled = SystemStatusHelper.areNotificationsEnabled(ctx),
            safeSearchEnforced = snap.safeSearchEnforced,
            bootAutoStart = snap.bootAutoStart,
            pinLockEnabled = snap.pinEnabled,
            antiTamperEnabled = snap.antiTamperEnabled,
            incognitoPolicy = snap.incognitoPolicy
        )
    }

    fun setRedirectBannerVisible(visible: Boolean) {
        _redirectBannerVisible.value = visible
    }

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.protectionEnabled = enabled
        val ctx = getApplication<Application>()
        if (enabled && SystemStatusHelper.isVpnPermissionGranted(ctx)) {
            SunAiVpnService.start(ctx)
        } else if (!enabled && prefs.vpnRunning) {
            SunAiVpnService.stop(ctx)
        }
        refreshSystemHealth()
    }

    fun onVpnPermissionGranted() {
        prefs.protectionEnabled = true
        SunAiVpnService.start(getApplication())
        refreshSystemHealth()
    }

    fun setLanguage(language: AppLanguage) {
        prefs.language = language
    }

    fun setIncognitoPolicy(policy: IncognitoPolicy) {
        prefs.incognitoPolicy = policy
        refreshSystemHealth()
    }

    fun setRedirectSeconds(seconds: Int) {
        prefs.autoRedirectSeconds = seconds
    }

    fun setSafeSearchEnforced(enabled: Boolean) {
        prefs.safeSearchEnforced = enabled
        SunAiVpnService.refreshRules(getApplication())
        refreshSystemHealth()
    }

    fun setZeroSuggestionLock(enabled: Boolean) {
        prefs.zeroSuggestionLock = enabled
    }

    fun setAntiTamperEnabled(enabled: Boolean) {
        prefs.antiTamperEnabled = enabled
        refreshSystemHealth()
    }

    fun setBootAutoStart(enabled: Boolean) {
        prefs.bootAutoStart = enabled
        refreshSystemHealth()
    }

    fun setGuardianPin(pin: String) {
        prefs.setGuardianPin(pin)
        refreshSystemHealth()
    }

    fun clearGuardianPin() {
        prefs.clearGuardianPin()
        refreshSystemHealth()
    }

    fun verifyPin(pin: String): Boolean = prefs.verifyGuardianPin(pin)

    fun isPinLocked(): Boolean = prefs.isPinEnabled

    fun addRule(pattern: String, type: RuleType, category: RuleCategory) {
        viewModelScope.launch {
            repository.addRule(pattern, type, category)
            SunAiVpnService.refreshRules(getApplication())
        }
    }

    fun toggleRule(id: Int, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRule(id, enabled)
            SunAiVpnService.refreshRules(getApplication())
        }
    }

    fun deleteRule(id: Int) {
        viewModelScope.launch {
            repository.deleteRule(id)
            SunAiVpnService.refreshRules(getApplication())
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearEvents()
        }
    }

    fun updateSearchQuery(query: String) {
        val currentRules = rules.value
        val customKw = currentRules
            .filter { it.enabled && it.ruleType == RuleType.BLOCKED_KEYWORD.value }
            .map { it.pattern }
            .toSet()

        val suggestions = if (prefs.protectionEnabled && prefs.zeroSuggestionLock) {
            ContentFilterEngine.buildSafeSearchSuggestions(query, customKw)
        } else if (query.trim().isNotEmpty()) {
            ContentFilterEngine.buildSafeSearchSuggestions(query, emptySet())
        } else {
            emptyList()
        }

        _searchState.value = _searchState.value.copy(
            query = query,
            suggestions = suggestions,
            hasSearched = false,
            lastDecision = null,
            safeResults = emptyList()
        )
    }

    fun executeSafeSearch(onBlockedTrigger: (FilterDecision) -> Unit) {
        val raw = _searchState.value.query.trim()
        if (raw.isEmpty()) return

        viewModelScope.launch {
            val customDomains = repository.getEnabledCustomDomains()
            val customKeywords = repository.getEnabledCustomKeywords()
            val allowDomains = repository.getEnabledAllowDomains()

            val decision = ContentFilterEngine.checkSearchOrText(
                rawText = raw,
                customBlockedKeywords = customKeywords,
                customBlockedDomains = customDomains,
                allowDomains = allowDomains,
                suppressSuggestions = prefs.zeroSuggestionLock,
                layer = DetectionLayer.SAFE_SEARCH
            )

            if (decision.blocked && prefs.protectionEnabled) {
                _searchState.value = _searchState.value.copy(
                    suggestions = emptyList(),
                    safeResults = emptyList(),
                    lastDecision = decision,
                    hasSearched = true
                )
                repository.recordBlockedEvent(
                    targetLabel = decision.displayTarget,
                    sourceApp = "SUN AI Safe Search",
                    detectionLayer = DetectionLayer.SAFE_SEARCH.value,
                    category = decision.category.value,
                    redirectedHome = true
                )
                onBlockedTrigger(decision)
            } else {
                val cleanResults = listOf(
                    "Focus Guide: \"${raw}\" — Verified safe educational overview",
                    "Study Notes & Learning Resources for \"${raw}\"",
                    "Safe Video Channel Recommendations (Restricted Mode ON)"
                )
                _searchState.value = _searchState.value.copy(
                    suggestions = emptyList(),
                    safeResults = cleanResults,
                    lastDecision = decision,
                    hasSearched = true
                )
            }
        }
    }

    fun analyzeWithAi(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return

        _aiState.value = AiScanUiState.Loading
        viewModelScope.launch {
            try {
                val result = aiClassifier.classify(trimmed, prefs.language)
                _aiState.value = AiScanUiState.Success(result)
                if (result.isBlocked) {
                    repository.recordBlockedEvent(
                        targetLabel = ContentFilterEngine.maskTarget(trimmed),
                        sourceApp = "Gemini AI Analyzer",
                        detectionLayer = DetectionLayer.AI_CLASSIFIER.value,
                        category = result.category.lowercase(),
                        redirectedHome = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI content analysis timed out", e)
                _aiState.value = AiScanUiState.Error("AI analysis timed out. Check your connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI content analysis failed", e)
                _aiState.value = AiScanUiState.Error(
                    e.localizedMessage ?: "Unable to reach AI risk analyzer. Please try again."
                )
            }
        }
    }

    fun recordSimulatedBlock() {
        viewModelScope.launch {
            repository.recordBlockedEvent(
                targetLabel = "ex***eo (test)",
                sourceApp = "Guard Verification",
                detectionLayer = DetectionLayer.INCOGNITO_GUARD.value,
                category = "video",
                redirectedHome = true
            )
        }
    }

    companion object {
        private const val TAG = "SunViewModel"
    }
}
