package com.example

import com.example.data.ContentFilterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SunFilterEngineTest {

    @Test
    fun blocksAdultDomainsAndSubdomains() {
        assertTrue(ContentFilterEngine.checkDomain("pornhub.com").blocked)
        assertTrue(ContentFilterEngine.checkDomain("www.xvideos.com").blocked)
        assertTrue(ContentFilterEngine.checkDomain("m.xhamster.desi").blocked)
        assertTrue(ContentFilterEngine.checkDomain("https://croxyproxy.com/go").blocked)
    }

    @Test
    fun allowsSafeDomainsAndRespectsAllowlist() {
        assertFalse(ContentFilterEngine.checkDomain("wikipedia.org").blocked)
        assertFalse(ContentFilterEngine.checkDomain("developer.android.com").blocked)
    }

    @Test
    fun blocksExplicitAndInappropriateVideoSearchesWithoutSuggestions() {
        val queries = listOf(
            "sex video",
            "adult video 18+",
            "p0rn video",
            "p o r n",
            "https://www.google.com/search?q=explicit+video",
            "https://www.youtube.com/results?search_query=nude+video",
            "অশ্লীল ভিডিও",
            "सेक्स वीडियो"
        )
        for (q in queries) {
            val decision = ContentFilterEngine.checkSearchOrText(q, suppressSuggestions = true)
            assertTrue("Expected query to be blocked: $q", decision.blocked)
            val suggestions = ContentFilterEngine.buildSafeSearchSuggestions(q, emptySet())
            assertTrue("Expected ZERO suggestions for blocked query: $q", suggestions.isEmpty())
        }
    }

    @Test
    fun allowsSafeEducationalSearchesWithSuggestions() {
        val decision = ContentFilterEngine.checkSearchOrText("study focus techniques")
        assertFalse(decision.blocked)
        val suggestions = ContentFilterEngine.buildSafeSearchSuggestions("study", emptySet())
        assertTrue(suggestions.isNotEmpty())
        assertEquals("216.239.38.120", ContentFilterEngine.safeSearchDomainOverrides["www.google.com"])
        assertEquals("216.239.38.120", ContentFilterEngine.safeSearchDomainOverrides["www.youtube.com"])
    }
}
