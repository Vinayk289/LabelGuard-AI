package com.example

import com.example.ai.ExponentialBackoffConfig
import com.example.ai.ExponentialBackoffExecutor
import com.example.ai.LabelExtractionService
import com.example.ai.RetryModelTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelExtractionServiceTest {

    @Test
    fun excessiveTrafficAndRateLimitErrors_areDetectedAsTransient() {
        val trafficError = RuntimeException("503 Service Unavailable: excessive traffic on model")
        val quotaError = RuntimeException("HTTP 429 RESOURCE_EXHAUSTED: Too Many Requests")
        val highDemandNested = Exception("Wrapper failure", IllegalStateException("This model is currently experiencing high demand"))

        assertTrue(LabelExtractionService.isTrafficOrTransientError(trafficError))
        assertTrue(LabelExtractionService.isTrafficOrTransientError(quotaError))
        assertTrue(LabelExtractionService.isTrafficOrTransientError(highDemandNested))

        val friendly = LabelExtractionService.toFriendlyErrorMessage(quotaError)
        assertTrue(friendly.contains("high traffic", ignoreCase = true))
        assertTrue(friendly.contains("Sample Biscuit Demo", ignoreCase = true))
    }

    @Test
    fun appCheckError_isNotTreatedAsTrafficError() {
        val appCheckError = RuntimeException("HTTP 403: Firebase App Check token is invalid")

        assertFalse(LabelExtractionService.isTrafficOrTransientError(appCheckError))
        val friendly = LabelExtractionService.toFriendlyErrorMessage(appCheckError)
        assertTrue(friendly.contains("App Check", ignoreCase = true))
    }

    @Test
    fun networkError_producesClearGuidance() {
        val networkError = RuntimeException("Unable to resolve host firebasevertexai.googleapis.com")

        assertFalse(LabelExtractionService.isTrafficOrTransientError(networkError))
        val friendly = LabelExtractionService.toFriendlyErrorMessage(networkError)
        assertTrue(friendly.contains("Network unavailable", ignoreCase = true))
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

        // With max jitter (randomUnit = 1.0): 1000 + 250 = 1250ms, capped at 6000ms
        assertEquals(1_250L, config.computeDelayMs(retryIndex = 0, randomUnit = 1.0))
        assertEquals(6_000L, config.computeDelayMs(retryIndex = 3, randomUnit = 1.0))

        // Respects Retry-After hint when larger than exponential delay (capped at maxDelayMs)
        assertEquals(5_000L, config.computeDelayMs(retryIndex = 0, retryAfterHintMs = 5_000L, randomUnit = 0.0))
        assertEquals(6_000L, config.computeDelayMs(retryIndex = 0, retryAfterHintMs = 20_000L, randomUnit = 0.0))
    }

    @Test
    fun exponentialBackoffExecutor_retries429AndSucceedsWithExponentialDelays() = runBlocking {
        val recordedDelays = mutableListOf<Long>()
        var attempts = 0
        val executor = ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(
                maxRetriesPerModel = 2,
                initialDelayMs = 1_000L,
                backoffMultiplier = 2.0,
                maxDelayMs = 10_000L,
                jitterRatio = 0.0
            ),
            delayFn = { ms -> recordedDelays.add(ms) },
            randomProvider = { 0.0 }
        )

        val result = executor.executeWithFallback(
            targets = listOf(
                RetryModelTarget("gemini-3.8-flash") {
                    attempts++
                    if (attempts < 3) {
                        throw RuntimeException("HTTP 429 Too Many Requests")
                    }
                    "ok-json"
                }
            ),
            shouldRetry = { LabelExtractionService.isTrafficOrTransientError(it) }
        )

        assertEquals("ok-json", result)
        assertEquals(3, attempts)
        assertEquals(listOf(1_000L, 2_000L), recordedDelays)
    }

    @Test
    fun exponentialBackoffExecutor_fallsBackToLiteModelWhenPrimaryExhaustedBy429() = runBlocking {
        val recordedDelays = mutableListOf<Long>()
        val fallbackEvents = mutableListOf<Pair<String, String>>()
        var primaryCalls = 0
        var fallbackCalls = 0

        val executor = ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(
                maxRetriesPerModel = 2,
                initialDelayMs = 500L,
                backoffMultiplier = 2.0,
                maxDelayMs = 5_000L,
                jitterRatio = 0.0
            ),
            delayFn = { ms -> recordedDelays.add(ms) },
            randomProvider = { 0.0 }
        )

        val result = executor.executeWithFallback(
            targets = listOf(
                RetryModelTarget("gemini-3.8-flash") {
                    primaryCalls++
                    throw RuntimeException("429 Too Many Requests: Retry-After: 2s")
                },
                RetryModelTarget("gemini-3.5-flash-lite") {
                    fallbackCalls++
                    if (fallbackCalls == 1) {
                        throw RuntimeException("503 Service Unavailable")
                    }
                    "lite-ok"
                }
            ),
            shouldRetry = { LabelExtractionService.isTrafficOrTransientError(it) },
            onModelFallback = { from, to, _ -> fallbackEvents.add(from to to) }
        )

        assertEquals("lite-ok", result)
        assertEquals(3, primaryCalls)
        assertEquals(2, fallbackCalls)
        assertEquals(listOf("gemini-3.8-flash" to "gemini-3.5-flash-lite"), fallbackEvents)
        // Primary retry 0 & 1 honored Retry-After: 2s (2000ms), fallback retry 0 used 500ms
        assertEquals(listOf(2_000L, 2_000L, 500L), recordedDelays)
    }

    @Test
    fun exponentialBackoffExecutor_doesNotRetryNonTransient403Error() = runBlocking {
        val recordedDelays = mutableListOf<Long>()
        var primaryCalls = 0
        var fallbackCalls = 0

        val executor = ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(maxRetriesPerModel = 2),
            delayFn = { ms -> recordedDelays.add(ms) }
        )

        var thrown: Throwable? = null
        try {
            executor.executeWithFallback(
                targets = listOf(
                    RetryModelTarget("gemini-3.8-flash") {
                        primaryCalls++
                        throw RuntimeException("HTTP 403 App Check token rejected")
                    },
                    RetryModelTarget("gemini-3.5-flash-lite") {
                        fallbackCalls++
                        "should-not-run"
                    }
                ),
                shouldRetry = { LabelExtractionService.isTrafficOrTransientError(it) }
            )
        } catch (t: Throwable) {
            thrown = t
        }

        assertTrue(thrown?.message?.contains("403") == true)
        assertEquals(1, primaryCalls)
        assertEquals(0, fallbackCalls)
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
                    RetryModelTarget("gemini-3.8-flash") {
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
}
