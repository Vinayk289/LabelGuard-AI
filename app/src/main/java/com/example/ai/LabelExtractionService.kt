package com.example.ai

import android.content.Context
import android.util.Log
import com.example.model.ConfidenceLevel
import com.example.model.ExtractedField
import com.example.model.ExtractedLabelData
import com.example.model.PackagingSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "LabelExtractionService"

class LabelExtractionService(
    private val ocrExtractor: OcrTextExtractor,
    private val groqClient: LabelStructuringClient,
    private val retryExecutor: ExponentialBackoffExecutor = ExponentialBackoffExecutor(
        config = ExponentialBackoffConfig(
            maxRetriesPerModel = 3,
            initialDelayMs = 1_000L,
            backoffMultiplier = 2.0,
            maxDelayMs = 10_000L,
            jitterRatio = 0.20
        )
    )
) {
    constructor(context: Context) : this(
        ocrExtractor = PackagingOcrExtractor(context),
        groqClient = GroqApiClient()
    )

    suspend fun extractLabelData(
        images: Map<PackagingSlot, String>,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<ExtractedLabelData> {
        if (images.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please capture or upload at least one packaging image."))
        }

        return try {
            onStatusUpdate("Running on-device ML Kit OCR on ${images.size} packaging image(s)...")
            val compactOcrText = ocrExtractor.extractCompactText(images)

            onStatusUpdate("Structuring OCR text with Groq ($GROQ_MODEL_ID)...")
            val rawJson = structureWithRetry(compactOcrText, onStatusUpdate)
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Groq returned an empty response. Please retry or use Sample Biscuit Demo mode."))
            }

            val parsed = parseResponseJson(rawJson)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            logError("Groq label structuring timed out", e)
            Result.failure(Exception("AI structuring timed out. Check your connection and retry, or use Sample Biscuit Demo mode."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError("OCR + Groq label extraction failed", e)
            Result.failure(Exception(toFriendlyErrorMessage(e), e))
        }
    }

    private suspend fun structureWithRetry(
        compactOcrText: String,
        onStatusUpdate: (String) -> Unit
    ): String {
        val targets = listOf(
            RetryModelTarget(GROQ_MODEL_ID) {
                withTimeout(40_000L) {
                    groqClient.structureOcrText(compactOcrText)
                }
            }
        )

        return retryExecutor.executeWithFallback(
            targets = targets,
            shouldRetry = { error -> isTrafficOrTransientError(error) },
            onRetryScheduled = { modelName, retryNumber, maxRetries, delayMs, error ->
                val delaySeconds = String.format(java.util.Locale.US, "%.1f", delayMs / 1000.0)
                logWarn("Transient/429 error on $modelName; retry $retryNumber/$maxRetries in ${delayMs}ms: ${error.message}")
                onStatusUpdate("Groq API busy (429/transient) on $modelName. Retrying ($retryNumber/$maxRetries) in ${delaySeconds}s...")
            }
        )
    }

    private fun logWarn(message: String) {
        runCatching { Log.w(TAG, message) }
    }

    private fun logError(message: String, error: Throwable) {
        runCatching { Log.e(TAG, message, error) }
    }

    internal fun parseResponseJson(rawResponse: String): ExtractedLabelData {
        val sanitized = rawResponse
            .replace(Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""```json\s*""", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()

        val json = try {
            JSONObject(sanitized)
        } catch (e: JSONException) {
            val start = sanitized.indexOf('{')
            val end = sanitized.lastIndexOf('}')
            if (start >= 0 && end > start) {
                JSONObject(sanitized.substring(start, end + 1))
            } else {
                throw e
            }
        }

        fun readField(key: String): ExtractedField {
            val obj = json.optJSONObject(key)
            if (obj == null) {
                val scalar = if (json.isNull(key)) {
                    null
                } else {
                    json.optString(key, "").trim().takeIf {
                        it.isNotEmpty() && !it.equals("null", ignoreCase = true)
                    }
                }
                return if (scalar == null) {
                    ExtractedField()
                } else {
                    ExtractedField(value = scalar, confidence = ConfidenceLevel.MEDIUM)
                }
            }

            val value = if (obj.isNull("value")) {
                null
            } else {
                obj.optString("value", "").trim().takeIf {
                    it.isNotEmpty() && !it.equals("null", ignoreCase = true)
                }
            }
            val conf = if (value == null) {
                ConfidenceLevel.MISSING
            } else {
                ConfidenceLevel.fromString(obj.optString("confidence", "MEDIUM"))
            }
            return ExtractedField(value = value, confidence = conf)
        }

        return ExtractedLabelData(
            manufacturerName = readField("manufacturerName"),
            manufacturerAddress = readField("manufacturerAddress"),
            genericProductName = readField("genericProductName"),
            netQuantity = readField("netQuantity"),
            mrp = readField("mrp"),
            manufacturingOrPackingDate = readField("manufacturingOrPackingDate"),
            bestBeforeOrExpiryDate = readField("bestBeforeOrExpiryDate"),
            consumerCareDetails = readField("consumerCareDetails"),
            countryOfOrigin = readField("countryOfOrigin"),
            ingredientsList = readField("ingredientsList"),
            isImportedProduct = json.optBoolean("isImportedProduct", false)
        )
    }

    companion object {
        internal fun isTrafficOrTransientError(error: Throwable): Boolean {
            if (error is MissingGroqApiKeyException || error is EmptyOcrTextException) {
                return false
            }
            if (error is GroqHttpException) {
                return error.statusCode == 429 || error.statusCode in 500..599
            }

            val combined = buildString {
                var current: Throwable? = error
                while (current != null) {
                    append(current::class.java.simpleName)
                    append(' ')
                    append(current.message.orEmpty())
                    append(' ')
                    current = current.cause
                }
            }.lowercase()

            if (combined.contains("401") || combined.contains("403") || combined.contains("invalid api key")) {
                return false
            }

            return listOf(
                "429",
                "500",
                "502",
                "503",
                "504",
                "too many requests",
                "rate limit",
                "rate_limit_exceeded",
                "service unavailable",
                "overloaded",
                "temporarily",
                "try again later",
                "sockettimeoutexception",
                "timed out"
            ).any { cue -> combined.contains(cue) }
        }

        internal fun toFriendlyErrorMessage(error: Throwable): String {
            if (error is MissingGroqApiKeyException || error is EmptyOcrTextException) {
                return error.message ?: "Unable to extract packaging text."
            }
            val msg = error.message.orEmpty()
            return when {
                isTrafficOrTransientError(error) ->
                    "Groq API ($GROQ_MODEL_ID) is experiencing high traffic or rate limits after automatic retries. Please wait a few seconds and tap Retry, or use the Sample Biscuit Demo."
                msg.contains("401", ignoreCase = true) ||
                    msg.contains("403", ignoreCase = true) ||
                    msg.contains("invalid api key", ignoreCase = true) ->
                    "Groq API authentication failed (401/403). Verify GROQ_API_KEY in the AI Studio Secrets panel, or test offline with the Sample Biscuit Demo."
                msg.contains("network", ignoreCase = true) ||
                    msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("Failed to connect", ignoreCase = true) ||
                    msg.contains("UnknownHostException", ignoreCase = true) ->
                    "Network unavailable. Connect to the internet for live Groq extraction, or load the Sample Biscuit Demo."
                else -> error.localizedMessage ?: "Failed to extract packaging label fields via OCR and Groq."
            }
        }
    }
}
