package com.example.data

import com.example.model.DetectionLayer
import com.example.model.FilterDecision
import com.example.model.RuleCategory
import com.example.model.RuleType
import java.text.Normalizer

/**
 * Zero-latency, account-independent content filtering engine.
 * Blocks adult websites, explicit video domains, obfuscated search terms,
 * and suppresses autocomplete suggestions regardless of the signed-in Gmail account.
 */
object ContentFilterEngine {

    // Core system blocked domains (adult, explicit video, and bypass proxies)
    val defaultBlockedDomains: Set<String> = setOf(
        "pornhub.com", "xvideos.com", "xnxx.com", "xhamster.com", "redtube.com",
        "youporn.com", "tube8.com", "spankbang.com", "beeg.com", "brazzers.com",
        "onlyfans.com", "chaturbate.com", "cam4.com", "stripchat.com", "camsoda.com",
        "bongacams.com", "livejasmin.com", "myfreecams.com", "eporner.com", "hqporner.com",
        "tnaflix.com", "txxx.com", "sunporno.com", "nuvid.com", "drtuber.com",
        "youjizz.com", "motherless.com", "rule34.xxx", "nhentai.net", "hanime.tv",
        "hentaihaven.xxx", "e-hentai.org", "sex.com", "adultfriendfinder.com",
        "xnxx.tv", "xvideos2.com", "xvideos3.com", "xhamster.desi", "xhamster19.com",
        "porntrex.com", "vporn.com", "extremetube.com", "4tube.com", "empflix.com",
        "javhd.com", "missav.com", "jable.tv", "fapello.com", "coomer.su",
        "erome.com", "thothub.to", "dirtyship.com", "spankwire.com", "keezmovies.com",
        "croxyproxy.com", "hide.me", "proxysite.com", "kproxy.com", "blockaway.net"
    )

    // Domains requiring SafeSearch DNS enforcement regardless of Google/Gmail account
    val safeSearchDomainOverrides: Map<String, String> = mapOf(
        "google.com" to "216.239.38.120",
        "www.google.com" to "216.239.38.120",
        "google.co.in" to "216.239.38.120",
        "www.google.co.in" to "216.239.38.120",
        "google.com.bd" to "216.239.38.120",
        "www.google.com.bd" to "216.239.38.120",
        "bing.com" to "204.79.197.220",
        "www.bing.com" to "204.79.197.220",
        "youtube.com" to "216.239.38.120",
        "www.youtube.com" to "216.239.38.120",
        "m.youtube.com" to "216.239.38.120",
        "duckduckgo.com" to "52.142.124.215",
        "www.duckduckgo.com" to "52.142.124.215"
    )

    // Multi-language explicit terms (English, Hindi/Hinglish, Bengali/Banglish)
    val defaultBlockedKeywords: Set<String> = setOf(
        "porn", "porno", "pornography", "xxx", "xnxx", "xvideos", "xhamster",
        "redtube", "youporn", "hentai", "nsfw", "sex video", "sex videos",
        "nude video", "nude videos", "naked video", "adult video", "adult videos",
        "explicit video", "hot sex", "hardcore", "blowjob", "handjob", "milf",
        "camgirl", "onlyfans leak", "erotic video", "18+ video", "blue film",
        "bf video", "desi sex", "bhabhi sex", "chudai", "lund", "choot", "gand",
        "nangi video", "ashleel", "ashlil", "অশ্লীল", "পর্ন", "সেক্স ভিডিও",
        "নগ্ন ভিডিও", "ব্লু ফিল্ম", "অ্যাডাল্ট ভিডিও", "সেক্স", "सेक्स वीडियो",
        "अश्लील", "पोर्न", "नग्न वीडियो", "गंदी वीडियो", "एडल्ट वीडियो", "सेक्स",
        "sex clip", "porn video", "free porn", "hd porn", "rule34", "incest video",
        "strip video", "boobs video", "pussy", "dick video", "ass video"
    )

    // High-risk video-intent pairings that catch obfuscated queries like "hot girl video 18+"
    private val videoIntentTerms = setOf("video", "videos", "vid", "clip", "clips", "film", "movie", "reel", "shorts", "ভিডিও", "वीडियो")
    private val explicitIntentModifiers = setOf(
        "sex", "sexy", "nude", "naked", "adult", "explicit", "nsfw", "18+", "uncensored",
        "erotic", "hot", "dirty", "xxx", "porn", "blue", "bf", "desi", "nangi", "gandi",
        "ashleel", "ashlil", "chudai", "bhabhi", "অশ্লীল", "নগ্ন", "সেক্স", "सेक्स", "अश्लील", "नग्न"
    )

    // Prefix triggers to suppress autocomplete suggestions before full query completes
    private val strictPrefixBlocks = setOf("porn", "xxx", "xnx", "xvid", "xham", "hent", "nsfw", "chud", "nang", "sexs", "sex ")

    // Known search & video engines for URL query parameter extraction
    private val supportedSearchHosts = setOf(
        "google.", "bing.", "youtube.", "duckduckgo.", "search.yahoo.", "yahoo.", "brave.", "yandex.", "ecosia.", "startpage."
    )

    // Supported browser package names
    val supportedBrowserPackages: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "org.mozilla.firefox",
        "org.mozilla.focus",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android",
        "com.vivaldi.browser",
        "com.google.android.googlequicksearchbox",
        "com.google.android.youtube"
    )

    val incognitoIndicators: Set<String> = setOf(
        "you’ve gone incognito", "you've gone incognito", "incognito tab",
        "new incognito tab", "inprivate", "private tab", "private browsing",
        "secret mode", "incognito mode", "গুপ্ত মোড", "इनकॉग्निटो", "निजी टैब"
    )

    fun normalizeForMatch(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFKC)
        return decomposed
            .replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "") // zero-width evasion
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('5', 's')
            .replace('@', 'a')
            .replace('$', 's')
            .replace(Regex("[^\\p{L}\\p{N}+.\\-\\s/]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun collapseSpacedLetters(normalized: String): String {
        // Collapses "p o r n" -> "porn", "x x x" -> "xxx"
        return normalized.replace(Regex("(?<=\\b\\w) (?=\\w\\b)"), "")
    }

    fun extractHost(input: String): String {
        var cleaned = input.trim().lowercase()
        cleaned = cleaned.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        val slashIndex = cleaned.indexOf('/')
        if (slashIndex >= 0) cleaned = cleaned.substring(0, slashIndex)
        val qIndex = cleaned.indexOf('?')
        if (qIndex >= 0) cleaned = cleaned.substring(0, qIndex)
        val colonIndex = cleaned.indexOf(':')
        if (colonIndex >= 0) cleaned = cleaned.substring(0, colonIndex)
        return cleaned.trim().trimEnd('.')
    }

    fun extractSearchQuery(urlOrText: String): String? {
        val lower = urlOrText.lowercase()
        val isSearchUrl = supportedSearchHosts.any { lower.contains(it) } &&
            (lower.contains("q=") || lower.contains("search_query=") || lower.contains("p="))
        if (!isSearchUrl) return null
        val regex = Regex("[?&](?:q|search_query|p)=([^&#]+)")
        val match = regex.find(urlOrText) ?: return null
        return try {
            java.net.URLDecoder.decode(match.groupValues[1], "UTF-8")
        } catch (_: Exception) {
            match.groupValues[1].replace('+', ' ')
        }
    }

    fun checkDomain(
        rawDomain: String,
        customBlockedDomains: Set<String> = emptySet(),
        allowDomains: Set<String> = emptySet(),
        layer: DetectionLayer = DetectionLayer.DNS_VPN
    ): FilterDecision {
        val host = extractHost(rawDomain)
        if (host.isBlank()) return FilterDecision(blocked = false)

        // Allowlist takes priority for verified safe domains (e.g. school/work portals)
        if (allowDomains.any { allow -> host == allow || host.endsWith(".$allow") }) {
            return FilterDecision(blocked = false, displayTarget = host)
        }

        val allBlocked = defaultBlockedDomains + customBlockedDomains
        val matched = allBlocked.firstOrNull { rule ->
            val cleanRule = extractHost(rule)
            cleanRule.isNotEmpty() && (host == cleanRule || host.endsWith(".$cleanRule"))
        }
        if (matched != null) {
            val category = when {
                matched.contains("proxy") || matched.contains("hide.me") || matched.contains("blockaway") -> RuleCategory.PROXY
                matched.contains("video") || matched.contains("tube") || matched.contains("tv") -> RuleCategory.VIDEO
                else -> RuleCategory.ADULT
            }
            return FilterDecision(
                blocked = true,
                matchedRule = matched,
                category = category,
                layer = layer,
                displayTarget = maskTarget(host)
            )
        }

        // Check domain label for explicit keywords
        val normalizedHost = normalizeForMatch(host.replace('.', ' ').replace('-', ' '))
        val explicitHostKeyword = defaultBlockedKeywords.firstOrNull { kw ->
            kw.length >= 4 && normalizedHost.contains(kw)
        }
        if (explicitHostKeyword != null) {
            return FilterDecision(
                blocked = true,
                matchedRule = explicitHostKeyword,
                category = RuleCategory.ADULT,
                layer = layer,
                displayTarget = maskTarget(host)
            )
        }

        return FilterDecision(blocked = false, displayTarget = host)
    }

    fun checkSearchOrText(
        rawText: String,
        customBlockedKeywords: Set<String> = emptySet(),
        customBlockedDomains: Set<String> = emptySet(),
        allowDomains: Set<String> = emptySet(),
        suppressSuggestions: Boolean = true,
        layer: DetectionLayer = DetectionLayer.SAFE_SEARCH
    ): FilterDecision {
        if (rawText.isBlank()) return FilterDecision(blocked = false)

        // 1. If the input looks like a URL with a search query, extract and inspect the query first
        extractSearchQuery(rawText)?.let { extracted ->
            val queryDecision = evaluateQueryString(
                extracted,
                customBlockedKeywords,
                suppressSuggestions,
                layer
            )
            if (queryDecision.blocked) return queryDecision
        }

        // 2. Check as a domain / URL directly
        if (rawText.contains('.') && !rawText.contains(' ')) {
            val domainDecision = checkDomain(rawText, customBlockedDomains, allowDomains, layer)
            if (domainDecision.blocked) return domainDecision
        }

        // 3. Check raw query text
        return evaluateQueryString(rawText, customBlockedKeywords, suppressSuggestions, layer)
    }

    private fun evaluateQueryString(
        rawQuery: String,
        customBlockedKeywords: Set<String>,
        suppressSuggestions: Boolean,
        layer: DetectionLayer
    ): FilterDecision {
        val normalized = normalizeForMatch(rawQuery)
        val collapsed = collapseSpacedLetters(normalized)
        val rawLower = rawQuery.lowercase().trim()

        // Prefix check for zero-suggestion protection while typing
        if (suppressSuggestions) {
            val prefixMatch = strictPrefixBlocks.firstOrNull { prefix ->
                rawLower.startsWith(prefix) || normalized.startsWith(prefix) || collapsed.startsWith(prefix)
            }
            if (prefixMatch != null) {
                return FilterDecision(
                    blocked = true,
                    matchedRule = "suggestion_shield:$prefixMatch",
                    category = RuleCategory.SEARCH,
                    layer = layer,
                    isSuggestionSuppressed = true,
                    displayTarget = maskTarget(rawQuery)
                )
            }
        }

        // Exact keyword / phrase match (system + custom)
        val allKeywords = defaultBlockedKeywords + customBlockedKeywords.map { normalizeForMatch(it) }.filter { it.isNotEmpty() }
        val matchedKw = allKeywords.firstOrNull { kw ->
            val kwClean = kw.lowercase()
            val matchesRaw = rawLower.contains(kwClean)
            val matchesNorm = containsWordOrPhrase(normalized, kwClean) || containsWordOrPhrase(collapsed, kwClean)
            matchesRaw || matchesNorm
        }
        if (matchedKw != null) {
            val hasVideo = videoIntentTerms.any { rawLower.contains(it) || normalized.contains(it) }
            return FilterDecision(
                blocked = true,
                matchedRule = matchedKw,
                category = if (hasVideo) RuleCategory.VIDEO else RuleCategory.SEARCH,
                layer = layer,
                isSuggestionSuppressed = true,
                displayTarget = maskTarget(rawQuery)
            )
        }

        // Combined explicit + video intent check
        val tokens = normalized.split(" ").toSet()
        val hasVideoIntent = videoIntentTerms.any { it in tokens || rawLower.contains(it) }
        val hasExplicitIntent = explicitIntentModifiers.any { it in tokens || rawLower.contains(it) }
        if (hasVideoIntent && hasExplicitIntent) {
            return FilterDecision(
                blocked = true,
                matchedRule = "explicit_video_intent",
                category = RuleCategory.VIDEO,
                layer = layer,
                isSuggestionSuppressed = true,
                displayTarget = maskTarget(rawQuery)
            )
        }

        return FilterDecision(blocked = false, displayTarget = rawQuery)
    }

    private fun containsWordOrPhrase(haystack: String, needle: String): Boolean {
        if (needle.isBlank()) return false
        if (needle.any { it.code > 127 }) {
            return haystack.contains(needle)
        }
        val escaped = Regex.escape(needle)
        return Regex("(?<!\\p{L})$escaped(?!\\p{L})").containsMatchIn(haystack)
    }

    fun maskTarget(raw: String): String {
        val clean = raw.trim().take(48)
        if (clean.length <= 4) return "****"
        return "${clean.take(2)}***${clean.takeLast(2)}"
    }

    fun buildSafeSearchSuggestions(
        query: String,
        customBlockedKeywords: Set<String>
    ): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val check = checkSearchOrText(
            rawText = trimmed,
            customBlockedKeywords = customBlockedKeywords,
            suppressSuggestions = true
        )
        // Return ZERO suggestions when inappropriate or explicit
        if (check.blocked) return emptyList()

        val safePool = listOf(
            "Android app development tutorial",
            "Study focus techniques Pomodoro",
            "Healthy morning workout routine",
            "Learn spoken English daily",
            "Science documentaries for students",
            "Mathematics problem solving guide",
            "Productivity habits for goal achievement",
            "History of space exploration",
            "Computer science basics course",
            "Mindfulness breathing exercise"
        )
        return safePool.filter { it.contains(trimmed, ignoreCase = true) }.take(4)
    }

    fun defaultSeedRules(): List<BlockRuleEntity> {
        val domainSeeds = defaultBlockedDomains.take(20).map { domain ->
            BlockRuleEntity(
                pattern = domain,
                ruleType = RuleType.BLOCKED_DOMAIN.value,
                category = when {
                    domain.contains("proxy") || domain.contains("hide.me") -> RuleCategory.PROXY.value
                    domain.contains("tube") || domain.contains("video") -> RuleCategory.VIDEO.value
                    else -> RuleCategory.ADULT.value
                },
                enabled = true,
                isSystemRule = true
            )
        }
        val keywordSeeds = listOf(
            "explicit video", "adult video", "nsfw", "18+ video",
            "sex video", "nude video", "porn", "hentai",
            "অশ্লীল ভিডিও", "সেক্স ভিডিও", "अश्लील वीडियो", "सेक्स वीडियो"
        ).map { kw ->
            BlockRuleEntity(
                pattern = kw,
                ruleType = RuleType.BLOCKED_KEYWORD.value,
                category = RuleCategory.SEARCH.value,
                enabled = true,
                isSystemRule = true
            )
        }
        val allowSeeds = listOf(
            "khanacademy.org", "wikipedia.org", "developer.android.com"
        ).map { domain ->
            BlockRuleEntity(
                pattern = domain,
                ruleType = RuleType.ALLOW_DOMAIN.value,
                category = RuleCategory.SAFE.value,
                enabled = true,
                isSystemRule = true
            )
        }
        return domainSeeds + keywordSeeds + allowSeeds
    }
}
