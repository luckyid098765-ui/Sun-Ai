package com.example.data

import com.example.model.RuleCategory
import com.example.model.RuleType
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class SunRepository(private val database: SunDatabase) {
    private val ruleDao = database.blockRuleDao()
    private val eventDao = database.blockedEventDao()

    val allRules: Flow<List<BlockRuleEntity>> = ruleDao.observeAllRules()
    val enabledRuleCount: Flow<Int> = ruleDao.observeEnabledCount()
    val recentEvents: Flow<List<BlockedEventEntity>> = eventDao.observeRecentEvents()
    val totalBlockedCount: Flow<Int> = eventDao.observeTotalCount()

    fun observeBlockedToday(): Flow<Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return eventDao.observeCountSince(cal.timeInMillis)
    }

    suspend fun ensureSeeded() {
        ruleDao.insertRules(ContentFilterEngine.defaultSeedRules())
    }

    suspend fun getEnabledCustomDomains(): Set<String> =
        ruleDao.getEnabledRulesSync()
            .filter { it.ruleType == RuleType.BLOCKED_DOMAIN.value }
            .map { it.pattern }
            .toSet()

    suspend fun getEnabledCustomKeywords(): Set<String> =
        ruleDao.getEnabledRulesSync()
            .filter { it.ruleType == RuleType.BLOCKED_KEYWORD.value }
            .map { it.pattern }
            .toSet()

    suspend fun getEnabledAllowDomains(): Set<String> =
        ruleDao.getEnabledRulesSync()
            .filter { it.ruleType == RuleType.ALLOW_DOMAIN.value }
            .map { it.pattern }
            .toSet()

    suspend fun addRule(pattern: String, type: RuleType, category: RuleCategory) {
        val clean = when (type) {
            RuleType.BLOCKED_DOMAIN, RuleType.ALLOW_DOMAIN -> ContentFilterEngine.extractHost(pattern)
            RuleType.BLOCKED_KEYWORD -> pattern.trim().lowercase()
        }
        if (clean.isBlank()) return
        ruleDao.insertRule(
            BlockRuleEntity(
                pattern = clean,
                ruleType = type.value,
                category = category.value,
                enabled = true,
                isSystemRule = false
            )
        )
    }

    suspend fun toggleRule(id: Int, enabled: Boolean) {
        ruleDao.setRuleEnabled(id, enabled)
    }

    suspend fun deleteRule(id: Int) {
        ruleDao.deleteCustomRule(id)
    }

    suspend fun recordBlockedEvent(
        targetLabel: String,
        sourceApp: String,
        detectionLayer: String,
        category: String,
        redirectedHome: Boolean = true
    ) {
        eventDao.insertEvent(
            BlockedEventEntity(
                targetLabel = targetLabel,
                sourceApp = sourceApp,
                detectionLayer = detectionLayer,
                category = category,
                redirectedHome = redirectedHome
            )
        )
    }

    suspend fun clearEvents() {
        eventDao.clearAll()
    }
}
