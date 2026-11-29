package com.example

import com.example.ai.EmptyOcrTextException
import com.example.ai.ExponentialBackoffConfig
import com.example.ai.ExponentialBackoffExecutor
import com.example.ai.GroqHttpException
import com.example.ai.LabelExtractionService
import com.example.ai.LabelStructuringClient
import com.example.ai.MissingGroqApiKeyException
import com.example.ai.OcrTextExtractor
import com.example.ai.PackagingOcrExtractor
import com.example.ai.RetryModelTarget
import com.example.model.PackagingSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelExtractionServiceTest {

    @Test
    fun rateLimitAndServerErrors_areDetectedAsTransient() {
        val trafficError = GroqHttpException(503, "HTTP 503: Service Unavailable")
        val quotaError = GroqHttpException(429, "HTTP 429: rate_limit_exceeded (Retry-After: 3s)")
        val timeoutError = RuntimeException("SocketTimeoutException: connect timed out")

        assertTrue(LabelExtractionService.isTrafficOrTransientError(trafficError))
        assertTrue(LabelExtractionService.isTrafficOrTransientError(quotaError))
        assertTrue(LabelExtractionService.isTrafficOrTransientError(timeoutError))

        val friendly = LabelExtractionService.toFriendlyErrorMessage(quotaError)
        assertTrue(friendly.contains("openai/gpt-oss-20b", ignoreCase = true))
        assertTrue(friendly.contains("Sample Biscuit Demo", ignoreCase = true))
    }

    @Test
    fun authAndMissingKeyErrors_areNotTreatedAsTrafficErrors() {
        val authError = GroqHttpException(401, "HTTP 401: Invalid API Key")
        val missingKeyError = MissingGroqApiKeyException("GROQ_API_KEY is not configured")
        val emptyOcrError = EmptyOcrTextException("No readable text")

        assertFalse(LabelExtractionService.isTrafficOrTransientError(authError))
        assertFalse(LabelExtractionService.isTrafficOrTransientError(missingKeyError))
        assertFalse(LabelExtractionService.isTrafficOrTransientError(emptyOcrError))

        val friendlyAuth = LabelExtractionService.toFriendlyErrorMessage(authError)
        assertTrue(friendlyAuth.contains("GROQ_API_KEY", ignoreCase = true))
    }

    @Test
    fun networkError_producesClearGuidance() {
        val networkError = RuntimeException("Unable to resolve host api.groq.com")

        assertFalse(LabelExtractionService.isTrafficOrTransientError(networkError))
        val friendly = LabelExtractionService.toFriendlyErrorMessage(networkError)
        assertTrue(friendly.contains("Network unavailable", ignoreCase = true))
    }

    @Test
    fun compactAndMergeOcrText_deduplicatesLinesAndRespectsBudget() {
        val compacted = PackagingOcrExtractor.compactAndMergeOcrText(
            slotTexts = mapOf(
                PackagingSlot.FRONT to "Butter   Biscuits\n\nNet Weight: 150 g",
                PackagingSlot.BACK to "Butter Biscuits\nIngredients: Wheat flour, Sugar, INS 171",
                PackagingSlot.SIDE to "MRP Rs. 45.00 incl. of all taxes"
            ),
            maxTotalChars = 500
        )

        assertTrue(compacted.contains("[FRONT]\nButter Biscuits\nNet Weight: 150 g"))
        // Duplicate "Butter Biscuits" line in BACK should be deduplicated
        assertFalse(compacted.substringAfter("[BACK]").contains("Butter Biscuits"))
        assertTrue(compacted.contains("[SIDE]\nMRP Rs. 45.00 incl. of all taxes"))

        val capped = PackagingOcrExtractor.compactAndMergeOcrText(
            slotTexts = mapOf(PackagingSlot.FRONT to "A".repeat(300)),
            maxTotalChars = 120
        )
        assertTrue(capped.length <= 120)
    }

    @Test
    fun exponentialBackoffConfig_computesCappedDelaysWithJitterAndRetryAfter() {
        val config = ExponentialBackoffConfig(
            maxRetriesPerModel = 3,
            initialDelayMs = 1_000L,
            backoffMultiplier = 2.0,
            maxDelayMs = 6_000L,
            jitterRatio = 0.25
        )

        assertEquals(1_000L, config.computeDelayMs(retryIndex = 0, randomUnit = 0.0))
        assertEquals(2_000L, config.computeDelayMs(retryIndex = 1, randomUnit = 0.0))
        assertEquals(4_000L, config.computeDelayMs(retryIndex = 2, randomUnit = 0.0))
        assertEquals(6_000L, config.computeDelayMs(retryIndex = 3, randomUnit = 0.0))

        assertEquals(1_250L, config.computeDelayMs(retryIndex = 0, randomUnit = 1.0))
        assertEquals(6_000L, config.computeDelayMs(retryIndex = 3, randomUnit = 1.0))

        assertEquals(5_000L, config.computeDelayMs(retryIndex = 0, retryAfterHintMs = 5_000L, randomUnit = 0.0))
        assertEquals(6_000L, config.computeDelayMs(retryIndex = 0, retryAfterHintMs = 20_000L, randomUnit = 0.0))
    }

    @Test
    fun exponentialBackoffExecutor_retriesGroq429WithRetryAfterHeader() = runBlocking {
        val recordedDelays = mutableListOf<Long>()
        var attempts = 0
        val executor = ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(
                maxRetriesPerModel = 3,
                initialDelayMs = 500L,
                backoffMultiplier = 2.0,
                maxDelayMs = 10_000L,
                jitterRatio = 0.0
            ),
            delayFn = { ms -> recordedDelays.add(ms) },
            randomProvider = { 0.0 }
        )

        val result = executor.executeWithFallback(
            targets = listOf(
                RetryModelTarget("openai/gpt-oss-20b") {
                    attempts++
                    when (attempts) {
                        1 -> throw GroqHttpException(429, "HTTP 429: Too Many Requests (Retry-After: 2s)")
                        2 -> throw GroqHttpException(503, "HTTP 503: Service Unavailable")
                        else -> "{\"genericProductName\":{\"value\":\"Biscuits\",\"confidence\":\"HIGH\"}}"
                    }
                }
            ),
            shouldRetry = { LabelExtractionService.isTrafficOrTransientError(it) }
        )

        assertTrue(result.contains("Biscuits"))
        assertEquals(3, attempts)
        assertEquals(listOf(2_000L, 1_000L), recordedDelays)
    }

    @Test
    fun exponentialBackoffExecutor_doesNotRetry401AuthError() = runBlocking {
        val recordedDelays = mutableListOf<Long>()
        var calls = 0

        val executor = ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(maxRetriesPerModel = 3),
            delayFn = { ms -> recordedDelays.add(ms) }
        )

        var thrown: Throwable? = null
        try {
            executor.executeWithFallback(
                targets = listOf(
                    RetryModelTarget("openai/gpt-oss-20b") {
                        calls++
                        throw GroqHttpException(401, "HTTP 401: Invalid API key")
                    }
                ),
                shouldRetry = { LabelExtractionService.isTrafficOrTransientError(it) }
            )
        } catch (t: Throwable) {
            thrown = t
        }

        assertTrue(thrown.message?.contains("401") == true)
        assertEquals(1, calls)
        assertTrue(recordedDelays.isEmpty())
    }

    @Test
    fun exponentialBackoffExecutor_rethrowsCancellationImmediately() = runBlocking {
        val recordedDelays = mutableListOf<Long>()
        val executor = ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(maxRetriesPerModel = 2),
            delayFn = { ms -> recordedDelays.add(ms) }
        )

        var cancelled = false
        try {
            executor.executeWithFallback(
                targets = listOf(
                    RetryModelTarget("openai/gpt-oss-20b") {
                        throw CancellationException("User cancelled")
                    }
                ),
                shouldRetry = { true }
            )
        } catch (_: CancellationException) {
            cancelled = true
        }

        assertTrue(cancelled)
        assertTrue(recordedDelays.isEmpty())
    }

    @Test
    fun extractLabelData_failsFastOnEmptyImagesOrEmptyOcrWithoutCallingGroq() = runBlocking {
        var groqCalls = 0
        val emptyOcr = object : OcrTextExtractor {
            override suspend fun extractCompactText(images: Map<PackagingSlot, String>): String {
                throw EmptyOcrTextException("No readable text detected")
            }
        }
        val fakeGroq = object : LabelStructuringClient {
            override suspend fun structureOcrText(compactOcrText: String): String {
                groqCalls++
                return "{}"
            }
        }

        val service = LabelExtractionService(ocrExtractor = emptyOcr, groqClient = fakeGroq)

        val emptyImagesResult = service.extractLabelData(emptyMap())
        assertTrue(emptyImagesResult.isFailure)
        assertEquals(0, groqCalls)

        val emptyOcrResult = service.extractLabelData(mapOf(PackagingSlot.FRONT to "/tmp/blank.jpg"))
        assertTrue(emptyOcrResult.isFailure)
        assertTrue(emptyOcrResult.exceptionOrNull()?.message?.contains("No readable text", ignoreCase = true) == true)
        assertEquals(0, groqCalls)
    }
}
