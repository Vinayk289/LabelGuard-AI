package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.ConfidenceLevel
import com.example.model.ExtractedField
import com.example.model.ExtractedLabelData
import com.example.model.PackagingSlot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

private const val TAG = "LabelExtractionService"
private const val PRIMARY_MODEL_NAME = "gemini-3.8-flash"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

class LabelExtractionService(private val context: Context) {

    private fun fieldSchema(description: String): Schema = Schema.obj(
        properties = mapOf(
            "value" to Schema.string(
                description = "$description. Return null if not clearly visible or absent.",
                nullable = true
            ),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW", "MISSING"),
                description = "Extraction confidence: HIGH if crisp and unambiguous, MEDIUM if partially obscured, LOW if blurry/uncertain, MISSING if absent or unreadable."
            )
        )
    )

    private val labelSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "manufacturerName" to fieldSchema("Legal name of manufacturer, packer, or importer"),
                "manufacturerAddress" to fieldSchema("Full address of manufacturer, packer, or importer"),
                "genericProductName" to fieldSchema("Generic or common name of the food product (e.g., Butter Biscuits, Potato Chips)"),
                "netQuantity" to fieldSchema("Net weight, volume, or count with unit (e.g., 150 g, 500 ml)"),
                "mrp" to fieldSchema("Maximum Retail Price including currency and tax wording if shown"),
                "manufacturingOrPackingDate" to fieldSchema("Manufacturing, packing, or PKD date"),
                "bestBeforeOrExpiryDate" to fieldSchema("Best before, use by, or expiry date declaration"),
                "consumerCareDetails" to fieldSchema("Consumer care phone number, email, website, or customer care address"),
                "countryOfOrigin" to fieldSchema("Country of origin declaration (e.g., Made in India, Product of Italy)"),
                "ingredientsList" to fieldSchema("Full verbatim list of ingredients and INS/E additive codes"),
                "isImportedProduct" to Schema.boolean(
                    description = "True if the label indicates the product is imported or mentions an importer/foreign country of origin."
                )
            )
        )
    }

    private fun buildModel(modelName: String): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = labelSchema
        }
    )

    private val primaryModel by lazy { buildModel(PRIMARY_MODEL_NAME) }
    private val fallbackModel by lazy { buildModel(FALLBACK_MODEL_NAME) }

    private val retryExecutor by lazy {
        ExponentialBackoffExecutor(
            config = ExponentialBackoffConfig(
                maxRetriesPerModel = 2,
                initialDelayMs = 1_000L,
                backoffMultiplier = 2.0,
                maxDelayMs = 10_000L,
                jitterRatio = 0.20
            )
        )
    }

    suspend fun extractLabelData(
        images: Map<PackagingSlot, String>,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<ExtractedLabelData> {
        if (images.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please capture or upload at least one packaging image."))
        }

        return try {
            onStatusUpdate("Preparing packaging images...")
            val loadedBitmaps = withContext(Dispatchers.IO) {
                images.entries.mapNotNull { (slot, pathOrUri) ->
                    loadScaledBitmap(pathOrUri)?.let { bmp -> slot to bmp }
                }
            }

            if (loadedBitmaps.isEmpty()) {
                return Result.failure(IllegalStateException("Could not decode the selected packaging images. Please retake or pick clearer photos."))
            }

            val promptText = buildString {
                appendLine("You are a precision Legal Metrology & Food Label Inspection AI.")
                appendLine("Inspect all attached packaging images (${loadedBitmaps.joinToString { it.first.label }}) and extract the 10 regulatory label declarations.")
                appendLine("STRICT ACCURACY RULES:")
                appendLine("1. NEVER invent, assume, or hallucinate missing details.")
                appendLine("2. If a declaration is not visible or unreadable across the images, set value = null and confidence = \"MISSING\".")
                appendLine("3. Preserve exact printed text for Net Quantity, MRP, Dates, Consumer Care, and Ingredients (including INS/E numbers like INS 171, E171, Potassium bromate).")
                appendLine("4. Set isImportedProduct = true only if the packaging states Imported by / Country of origin outside domestic market.")
            }

            val requestContent = content {
                text(promptText)
                loadedBitmaps.forEach { (slot, bitmap) ->
                    text("Packaging view: ${slot.label}")
                    image(bitmap)
                }
            }

            onStatusUpdate("Analysing packaging labels with Gemini...")
            val rawJson = generateWithRetryAndFallback(requestContent, onStatusUpdate)
            if (rawJson.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response. Please try again or use Sample Demo mode."))
            }

            val parsed = parseResponseJson(rawJson)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini label extraction timed out", e)
            Result.failure(Exception("AI analysis timed out. Check your connection and try again, or try Sample Biscuit Demo mode."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini label extraction failed", e)
            Result.failure(Exception(toFriendlyErrorMessage(e), e))
        }
    }

    private suspend fun generateWithRetryAndFallback(
        requestContent: Content,
        onStatusUpdate: (String) -> Unit
    ): String? {
        val targets = listOf(
            RetryModelTarget(PRIMARY_MODEL_NAME) {
                val response = withTimeout(55_000L) {
                    primaryModel.generateContent(requestContent)
                }
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Empty response from $PRIMARY_MODEL_NAME")
            },
            RetryModelTarget(FALLBACK_MODEL_NAME) {
                val response = withTimeout(55_000L) {
                    fallbackModel.generateContent(requestContent)
                }
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Empty response from $FALLBACK_MODEL_NAME")
            }
        )

        return retryExecutor.executeWithFallback(
            targets = targets,
            shouldRetry = { error -> isTrafficOrTransientError(error) },
            onRetryScheduled = { modelName, retryNumber, maxRetries, delayMs, error ->
                val delaySeconds = String.format(java.util.Locale.US, "%.1f", delayMs / 1000.0)
                Log.w(TAG, "Transient/429 error on $modelName; retry $retryNumber/$maxRetries in ${delayMs}ms: ${error.message}")
                onStatusUpdate("High traffic (429/busy) on $modelName. Retrying ($retryNumber/$maxRetries) in ${delaySeconds}s...")
            },
            onModelFallback = { fromModel, toModel, error ->
                Log.w(TAG, "Switching from $fromModel to $toModel after exhausted retries: ${error.message}")
                onStatusUpdate("High demand on $fromModel. Switching to $toModel...")
            }
        )
    }

    internal fun parseResponseJson(jsonString: String): ExtractedLabelData {
        val json = try {
            JSONObject(jsonString)
        } catch (e: JSONException) {
            val start = jsonString.indexOf('{')
            val end = jsonString.lastIndexOf('}')
            if (start >= 0 && end > start) {
                JSONObject(jsonString.substring(start, end + 1))
            } else {
                throw e
            }
        }

        fun readField(key: String): ExtractedField {
            val obj = json.optJSONObject(key) ?: return ExtractedField()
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

    private fun loadScaledBitmap(pathOrUri: String): Bitmap? {
        return try {
            val rawBytes: ByteArray = if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } else {
                val file = File(pathOrUri)
                if (file.exists()) file.readBytes() else null
            } ?: return null

            if (rawBytes.isEmpty()) return null

            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

            val maxDim = 1280
            var sampleSize = 1
            while ((boundsOptions.outWidth / sampleSize) > maxDim * 2 ||
                (boundsOptions.outHeight / sampleSize) > maxDim * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampled = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: return null

            val longest = max(sampled.width, sampled.height)
            val scaled = if (longest > maxDim) {
                val ratio = maxDim.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    sampled,
                    (sampled.width * ratio).toInt().coerceAtLeast(1),
                    (sampled.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== sampled) sampled.recycle()
                }
            } else {
                sampled
            }

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            scaled.recycle()
            val compressedBytes = out.toByteArray()
            BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size)
        } catch (e: Exception) {
            Log.e(TAG, "Error loading bitmap from $pathOrUri", e)
            null
        }
    }

    companion object {
        internal fun isTrafficOrTransientError(error: Throwable): Boolean {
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

            return listOf(
                "429",
                "503",
                "500",
                "resource_exhausted",
                "resource exhausted",
                "unavailable",
                "excessive traffic",
                "high demand",
                "high traffic",
                "overloaded",
                "too many requests",
                "rate limit",
                "quota",
                "try again later",
                "temporarily"
            ).any { cue -> combined.contains(cue) }
        }

        internal fun toFriendlyErrorMessage(error: Throwable): String {
            val msg = error.message.orEmpty()
            return when {
                isTrafficOrTransientError(error) ->
                    "Gemini AI is currently experiencing high traffic (retried with primary & lite models). Please wait a few seconds and try again, or use the Sample Biscuit Demo."
                msg.contains("403", ignoreCase = true) ||
                    msg.contains("App Check", ignoreCase = true) ->
                    "AI verification error (App Check / authorization). Please retry or test offline with the Sample Biscuit Demo."
                msg.contains("network", ignoreCase = true) ||
                    msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("Failed to connect", ignoreCase = true) ->
                    "Network unavailable. Connect to the internet for live Gemini analysis, or load the Sample Biscuit Demo."
                else -> error.localizedMessage ?: "Failed to analyse packaging images with Gemini."
            }
        }
    }
}
