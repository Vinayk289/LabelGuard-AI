package com.example.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

data class ExponentialBackoffConfig(
    val maxRetriesPerModel: Int = 2,
    val initialDelayMs: Long = 1_000L,
    val backoffMultiplier: Double = 2.0,
    val maxDelayMs: Long = 12_000L,
    val jitterRatio: Double = 0.20
) {
    init {
        require(maxRetriesPerModel >= 0) { "maxRetriesPerModel must be >= 0" }
        require(initialDelayMs > 0L) { "initialDelayMs must be > 0" }
        require(backoffMultiplier >= 1.0) { "backoffMultiplier must be >= 1.0" }
        require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
        require(jitterRatio in 0.0..1.0) { "jitterRatio must be in 0.0..1.0" }
    }

    fun computeDelayMs(
        retryIndex: Int,
        retryAfterHintMs: Long? = null,
        randomUnit: Double = Random.nextDouble()
    ): Long {
        val exponent = retryIndex.coerceAtLeast(0)
        val rawExponential = (initialDelayMs.toDouble() * backoffMultiplier.pow(exponent)).toLong()
        val cappedExponential = min(rawExponential, maxDelayMs)
        val boundedRandom = randomUnit.coerceIn(0.0, 1.0)
        val jitterMs = (cappedExponential.toDouble() * jitterRatio * boundedRandom).toLong()
        val backoffWithJitter = min(cappedExponential + jitterMs, maxDelayMs)

        return if (retryAfterHintMs != null && retryAfterHintMs > 0L) {
            min(max(backoffWithJitter, retryAfterHintMs), maxDelayMs)
        } else {
            backoffWithJitter
        }
    }
}

data class RetryModelTarget<T>(
    val modelName: String,
    val execute: suspend () -> T
)

class ExponentialBackoffExecutor(
    private val config: ExponentialBackoffConfig = ExponentialBackoffConfig(),
    private val delayFn: suspend (Long) -> Unit = { ms -> kotlinx.coroutines.delay(ms) },
    private val randomProvider: () -> Double = { Random.nextDouble() }
) {
    suspend fun <T> executeWithFallback(
        targets: List<RetryModelTarget<T>>,
        shouldRetry: (Throwable) -> Boolean,
        onRetryScheduled: (modelName: String, retryNumber: Int, maxRetries: Int, delayMs: Long, error: Throwable) -> Unit = { _, _, _, _, _ -> },
        onModelFallback: (fromModel: String, toModel: String, error: Throwable) -> Unit = { _, _, _ -> }
    ): T {
        require(targets.isNotEmpty()) { "At least one model target is required" }

        var lastError: Throwable? = null

        for (targetIndex in targets.indices) {
            val target = targets[targetIndex]
            if (targetIndex > 0 && lastError != null) {
                onModelFallback(targets[targetIndex - 1].modelName, target.modelName, lastError)
            }

            for (attempt in 0..config.maxRetriesPerModel) {
                try {
                    return target.execute()
                } catch (e: CancellationException) {
                    if (e !is TimeoutCancellationException) {
                        throw e
                    }
                    lastError = e
                    if (attempt < config.maxRetriesPerModel) {
                        val waitMs = config.computeDelayMs(
                            retryIndex = attempt,
                            retryAfterHintMs = null,
                            randomUnit = randomProvider()
                        )
                        onRetryScheduled(target.modelName, attempt + 1, config.maxRetriesPerModel, waitMs, e)
                        delayFn(waitMs)
                    }
                } catch (t: Throwable) {
                    lastError = t
                    if (!shouldRetry(t)) {
                        throw t
                    }
                    if (attempt < config.maxRetriesPerModel) {
                        val retryAfterHintMs = parseRetryAfterMillis(t)
                        val waitMs = config.computeDelayMs(
                            retryIndex = attempt,
                            retryAfterHintMs = retryAfterHintMs,
                            randomUnit = randomProvider()
                        )
                        onRetryScheduled(target.modelName, attempt + 1, config.maxRetriesPerModel, waitMs, t)
                        delayFn(waitMs)
                    }
                }
            }
        }

        throw lastError ?: IllegalStateException("All AI extraction retry attempts failed.")
    }

    companion object {
        private val retryAfterSecondsRegex = Regex(
            """retry[\s\-_]*after[:\s=]*([0-9]+(?:\.[0-9]+)?)\s*(s|sec|secs|seconds|ms)?""",
            RegexOption.IGNORE_CASE
        )

        fun parseRetryAfterMillis(error: Throwable): Long? {
            var current: Throwable? = error
            while (current != null) {
                val msg = current.message.orEmpty()
                val match = retryAfterSecondsRegex.find(msg)
                if (match != null) {
                    val numeric = match.groupValues[1].toDoubleOrNull()
                    val unit = match.groupValues[2].lowercase()
                    if (numeric != null && numeric > 0.0) {
                        return if (unit == "ms") numeric.toLong() else (numeric * 1000.0).toLong()
                    }
                }
                current = current.cause
            }
            return null
        }
    }
}
