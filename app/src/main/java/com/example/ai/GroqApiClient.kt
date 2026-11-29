package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal const val GROQ_API_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
internal const val GROQ_MODEL_ID = "openai/gpt-oss-20b"
private const val PLACEHOLDER_KEY = "GROQ_API_KEY_DEFAULT_VALUE"

class MissingGroqApiKeyException(message: String) : IllegalStateException(message)

class GroqHttpException(
    val statusCode: Int,
    override val message: String
) : RuntimeException(message)

interface LabelStructuringClient {
    suspend fun structureOcrText(compactOcrText: String): String
}

class GroqApiClient(
    private val apiKeyProvider: () -> String = { BuildConfig.GROQ_API_KEY },
    private val endpointUrl: String = GROQ_API_ENDPOINT,
    private val httpClient: OkHttpClient = defaultHttpClient
) : LabelStructuringClient {

    override suspend fun structureOcrText(compactOcrText: String): String {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            throw MissingGroqApiKeyException(
                "GROQ_API_KEY is not configured. Set GROQ_API_KEY in the AI Studio Secrets panel, or try the Sample Biscuit Demo."
            )
        }

        val payload = buildRequestJson(compactOcrText).toString()
        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return withContext(Dispatchers.IO) {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val retryAfter = response.header("Retry-After")?.trim()
                    val apiMessage = extractErrorMessage(rawBody)
                    val retrySuffix = if (!retryAfter.isNullOrEmpty()) {
                        " (Retry-After: ${retryAfter}s)"
                    } else {
                        ""
                    }
                    throw GroqHttpException(
                        statusCode = response.code,
                        message = "HTTP ${response.code}: $apiMessage$retrySuffix"
                    )
                }

                extractContentFromResponse(rawBody)
            }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val defaultHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(35, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()
        }

        private const val SYSTEM_PROMPT =
            "Extract & organize food packaging OCR text into JSON ONLY. " +
                "Never make legal compliance judgments and never invent missing data. " +
                "If absent/unreadable, set value=null and confidence=\"MISSING\". " +
                "Preserve verbatim units, MRP/tax text, dates, contact details, and ingredients/INS/E codes."

        private fun nullableFieldSchema(description: String): JSONObject {
            return JSONObject().apply {
                put("type", "object")
                put("description", description)
                put("additionalProperties", false)
                put("required", JSONArray(listOf("value", "confidence")))
                put(
                    "properties",
                    JSONObject().apply {
                        put(
                            "value",
                            JSONObject().apply {
                                put("type", JSONArray(listOf("string", "null")))
                            }
                        )
                        put(
                            "confidence",
                            JSONObject().apply {
                                put("type", "string")
                                put("enum", JSONArray(listOf("HIGH", "MEDIUM", "LOW", "MISSING")))
                            }
                        )
                    }
                )
            }
        }

        private val extractionJsonSchema: JSONObject by lazy {
            val fieldProps = JSONObject().apply {
                put("manufacturerName", nullableFieldSchema("Manufacturer, packer, or importer name"))
                put("manufacturerAddress", nullableFieldSchema("Registered address"))
                put("genericProductName", nullableFieldSchema("Common/generic food product name"))
                put("netQuantity", nullableFieldSchema("Net weight/volume/count with unit"))
                put("mrp", nullableFieldSchema("MRP with currency & tax wording"))
                put("manufacturingOrPackingDate", nullableFieldSchema("Mfg/Pkg date"))
                put("bestBeforeOrExpiryDate", nullableFieldSchema("Best before / expiry / use by"))
                put("consumerCareDetails", nullableFieldSchema("Consumer care phone/email/address"))
                put("countryOfOrigin", nullableFieldSchema("Country of origin"))
                put("ingredientsList", nullableFieldSchema("Full ingredients & INS/E numbers"))
                put(
                    "isImportedProduct",
                    JSONObject().apply {
                        put("type", "boolean")
                    }
                )
            }

            val requiredKeys = listOf(
                "manufacturerName",
                "manufacturerAddress",
                "genericProductName",
                "netQuantity",
                "mrp",
                "manufacturingOrPackingDate",
                "bestBeforeOrExpiryDate",
                "consumerCareDetails",
                "countryOfOrigin",
                "ingredientsList",
                "isImportedProduct"
            )

            JSONObject().apply {
                put("type", "object")
                put("additionalProperties", false)
                put("required", JSONArray(requiredKeys))
                put("properties", fieldProps)
            }
        }

        internal fun buildRequestJson(compactOcrText: String): JSONObject {
            return JSONObject().apply {
                put("model", GROQ_MODEL_ID)
                put("temperature", 0.0)
                put("reasoning_effort", "low")
                put("max_completion_tokens", 1400)
                put(
                    "messages",
                    JSONArray().apply {
                        put(
                            JSONObject().apply {
                                put("role", "system")
                                put("content", SYSTEM_PROMPT)
                            }
                        )
                        put(
                            JSONObject().apply {
                                put("role", "user")
                                put("content", "OCR TEXT:\n$compactOcrText")
                            }
                        )
                    }
                )
                put(
                    "response_format",
                    JSONObject().apply {
                        put("type", "json_schema")
                        put(
                            "json_schema",
                            JSONObject().apply {
                                put("name", "food_label_extraction")
                                put("strict", true)
                                put("schema", extractionJsonSchema)
                            }
                        )
                    }
                )
            }
        }

        internal fun extractContentFromResponse(rawBody: String): String {
            if (rawBody.isBlank()) {
                throw IllegalStateException("Groq returned an empty HTTP body.")
            }
            val root = JSONObject(rawBody)
            val choices = root.optJSONArray("choices")
            if (choices == null || choices.length() == 0) {
                throw IllegalStateException("Groq response contained no completion choices.")
            }
            val message = choices.getJSONObject(0).optJSONObject("message")
                ?: throw IllegalStateException("Groq response choice is missing message object.")
            val content = message.optString("content", "").trim()
            if (content.isBlank()) {
                throw IllegalStateException("Groq returned empty message content.")
            }
            return content
        }

        internal fun extractErrorMessage(rawBody: String): String {
            if (rawBody.isBlank()) return "Empty error response"
            return try {
                val root = JSONObject(rawBody)
                val errorObj = root.optJSONObject("error")
                errorObj?.optString("message", "")?.takeIf { it.isNotBlank() }
                    ?: rawBody.take(200)
            } catch (_: Exception) {
                rawBody.take(200)
            }
        }
    }
}
