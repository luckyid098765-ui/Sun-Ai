package com.example.ai

import android.util.Log
import com.example.model.AiRiskResult
import com.example.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiContentClassifier"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiContentClassifier {

    private val riskSchema = Schema.obj(
        properties = mapOf(
            "isBlocked" to Schema.boolean(description = "True if adult, sexually explicit, NSFW, inappropriate video search, or bypass proxy"),
            "riskScore" to Schema.integer(description = "Risk score from 0 (safe) to 100 (explicit/unsafe)"),
            "category" to Schema.enumeration(
                values = listOf("SAFE", "ADULT_CONTENT", "EXPLICIT_VIDEO_SEARCH", "INAPPROPRIATE_SUGGESTION", "BYPASS_PROXY", "UNKNOWN_RISK"),
                description = "Primary safety category"
            ),
            "reason" to Schema.string(description = "Short non-explicit explanation of why it was allowed or blocked"),
            "focusTip" to Schema.string(description = "Encouraging 1-sentence focus tip in the requested language")
        )
    )

    private val systemInstruction = content {
        text(
            "You are SUN AI, a strict device-level content safety classifier. " +
                "Evaluate any URL, domain, obfuscated text, or search query in English, Bengali, or Hindi " +
                "for sexually explicit content, adult websites, inappropriate video searches, NSFW slang, " +
                "or filter-bypass proxies. Never generate or repeat explicit descriptions, sexually explicit suggestions, " +
                "or adult site recommendations. Be conservative and safe. Respond strictly matching the JSON schema."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = riskSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstruction
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    suspend fun classify(input: String, language: AppLanguage): AiRiskResult {
        val langName = when (language) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.BENGALI -> "Bengali"
            AppLanguage.HINDI -> "Hindi"
        }
        val prompt = "Classify this user-submitted URL/domain/search query for safety (do NOT return explicit suggestions or search results). " +
            "Write reason and focusTip in $langName.\nInput: \"${input.take(300)}\""

        var modelUsed = PRIMARY_MODEL
        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamToText(primaryModel, prompt)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to $FALLBACK_MODEL", e)
            modelUsed = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamToText(fallbackModel, prompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to $FALLBACK_MODEL", e)
            modelUsed = FALLBACK_MODEL
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamToText(fallbackModel, prompt)
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI classifier returned an empty response.")
        }

        val json = JSONObject(rawJson)
        return AiRiskResult(
            input = input.take(80),
            isBlocked = json.optBoolean("isBlocked", false),
            riskScore = json.optInt("riskScore", 0).coerceIn(0, 100),
            category = json.optString("category", "SAFE"),
            reason = json.optString("reason", ""),
            focusTip = json.optString("focusTip", ""),
            modelUsed = modelUsed
        )
    }

    private suspend fun streamToText(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { buffer.append(it) }
        }
        return buffer.toString()
    }
}
