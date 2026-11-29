package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class PackagingSlot(val label: String, val hint: String) {
    FRONT("Front Pack", "Brand, product name, net weight"),
    BACK("Back Label", "Ingredients, nutrition, manufacturer"),
    SIDE("Side / Flap", "MRP, dates, batch, consumer care")
}

enum class ScanMode(val label: String) {
    SINGLE("Single Scan"),
    BATCH("Batch & Sequence")
}

sealed interface BatchItemStatus {
    data object Queued : BatchItemStatus
    data object Processing : BatchItemStatus
    data class Completed(
        val reportId: Long,
        val productName: String,
        val overallStatus: CheckStatus,
        val passedCount: Int,
        val failedCount: Int,
        val reviewCount: Int,
        val alertCount: Int,
        val matchedAllergens: List<String> = emptyList()
    ) : BatchItemStatus

    data class Failed(val errorMessage: String) : BatchItemStatus
}

data class BatchProductDraft(
    val id: String,
    val label: String,
    val images: Map<PackagingSlot, String>,
    val status: BatchItemStatus = BatchItemStatus.Queued
)

enum class ConfidenceLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
    MISSING("Not Found");

    companion object {
        fun fromString(raw: String?): ConfidenceLevel {
            return when (raw?.uppercase()?.trim()) {
                "HIGH" -> HIGH
                "MEDIUM" -> MEDIUM
                "LOW" -> LOW
                else -> MISSING
            }
        }
    }
}

data class ExtractedField(
    val value: String? = null,
    val confidence: ConfidenceLevel = ConfidenceLevel.MISSING
) {
    fun normalizedValue(): String? = value?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

    fun toJson(): JSONObject = JSONObject().apply {
        put("value", normalizedValue() ?: JSONObject.NULL)
        put("confidence", confidence.name)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ExtractedField {
            if (obj == null) return ExtractedField()
            val rawVal = if (obj.isNull("value")) null else obj.optString("value", "").takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            val conf = ConfidenceLevel.fromString(obj.optString("confidence", "MISSING"))
            return ExtractedField(
                value = rawVal,
                confidence = if (rawVal == null) ConfidenceLevel.MISSING else conf
            )
        }
    }
}

data class ExtractedLabelData(
    val manufacturerName: ExtractedField = ExtractedField(),
    val manufacturerAddress: ExtractedField = ExtractedField(),
    val genericProductName: ExtractedField = ExtractedField(),
    val netQuantity: ExtractedField = ExtractedField(),
    val mrp: ExtractedField = ExtractedField(),
    val manufacturingOrPackingDate: ExtractedField = ExtractedField(),
    val bestBeforeOrExpiryDate: ExtractedField = ExtractedField(),
    val consumerCareDetails: ExtractedField = ExtractedField(),
    val countryOfOrigin: ExtractedField = ExtractedField(),
    val ingredientsList: ExtractedField = ExtractedField(),
    val isImportedProduct: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("manufacturerName", manufacturerName.toJson())
        put("manufacturerAddress", manufacturerAddress.toJson())
        put("genericProductName", genericProductName.toJson())
        put("netQuantity", netQuantity.toJson())
        put("mrp", mrp.toJson())
        put("manufacturingOrPackingDate", manufacturingOrPackingDate.toJson())
        put("bestBeforeOrExpiryDate", bestBeforeOrExpiryDate.toJson())
        put("consumerCareDetails", consumerCareDetails.toJson())
        put("countryOfOrigin", countryOfOrigin.toJson())
        put("ingredientsList", ingredientsList.toJson())
        put("isImportedProduct", isImportedProduct)
    }

    companion object {
        fun fromJson(obj: JSONObject): ExtractedLabelData {
            return ExtractedLabelData(
                manufacturerName = ExtractedField.fromJson(obj.optJSONObject("manufacturerName")),
                manufacturerAddress = ExtractedField.fromJson(obj.optJSONObject("manufacturerAddress")),
                genericProductName = ExtractedField.fromJson(obj.optJSONObject("genericProductName")),
                netQuantity = ExtractedField.fromJson(obj.optJSONObject("netQuantity")),
                mrp = ExtractedField.fromJson(obj.optJSONObject("mrp")),
                manufacturingOrPackingDate = ExtractedField.fromJson(obj.optJSONObject("manufacturingOrPackingDate")),
                bestBeforeOrExpiryDate = ExtractedField.fromJson(obj.optJSONObject("bestBeforeOrExpiryDate")),
                consumerCareDetails = ExtractedField.fromJson(obj.optJSONObject("consumerCareDetails")),
                countryOfOrigin = ExtractedField.fromJson(obj.optJSONObject("countryOfOrigin")),
                ingredientsList = ExtractedField.fromJson(obj.optJSONObject("ingredientsList")),
                isImportedProduct = obj.optBoolean("isImportedProduct", false)
            )
        }
    }
}

enum class CheckStatus(val displayLabel: String) {
    PASS("PASS"),
    FAIL("FAIL"),
    NEEDS_REVIEW("NEEDS REVIEW");

    companion object {
        fun fromString(raw: String?): CheckStatus {
            return when (raw?.uppercase()?.trim()) {
                "PASS" -> PASS
                "FAIL" -> FAIL
                else -> NEEDS_REVIEW
            }
        }
    }
}

data class ComplianceCheckResult(
    val id: String,
    val title: String,
    val ruleReference: String,
    val status: CheckStatus,
    val reason: String,
    val extractedSummary: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("ruleReference", ruleReference)
        put("status", status.name)
        put("reason", reason)
        put("extractedSummary", extractedSummary)
    }

    companion object {
        fun fromJson(obj: JSONObject): ComplianceCheckResult = ComplianceCheckResult(
            id = obj.optString("id"),
            title = obj.optString("title"),
            ruleReference = obj.optString("ruleReference"),
            status = CheckStatus.fromString(obj.optString("status")),
            reason = obj.optString("reason"),
            extractedSummary = obj.optString("extractedSummary")
        )
    }
}

enum class RegulatoryStatus(val label: String) {
    BANNED("Banned"),
    RESTRICTED("Restricted"),
    NEEDS_REVIEW("Under Review"),
    APPROVED("Permitted");

    companion object {
        fun fromString(raw: String?): RegulatoryStatus {
            return when (raw?.uppercase()?.trim()) {
                "BANNED" -> BANNED
                "RESTRICTED" -> RESTRICTED
                "APPROVED" -> APPROVED
                else -> NEEDS_REVIEW
            }
        }
    }
}

enum class HealthConcernLevel(val label: String) {
    HIGH("High Concern"),
    MODERATE("Moderate Concern"),
    LOW("Low / Advisory");

    companion object {
        fun fromString(raw: String?): HealthConcernLevel {
            return when (raw?.uppercase()?.trim()) {
                "HIGH" -> HIGH
                "MODERATE" -> MODERATE
                else -> LOW
            }
        }
    }
}

data class AdditiveDatabaseEntry(
    val canonicalName: String,
    val category: String = "Food Additive",
    val aliases: List<String>,
    val insNumber: String?,
    val eNumber: String?,
    val healthConcernLevel: HealthConcernLevel = HealthConcernLevel.MODERATE,
    val healthConcerns: List<String> = emptyList(),
    val indiaStatus: String,
    val indiaSeverity: RegulatoryStatus,
    val euStatus: String,
    val euSeverity: RegulatoryStatus,
    val usStatus: String,
    val usSeverity: RegulatoryStatus,
    val warningOrAdvisory: String,
    val source: String,
    val lastVerifiedDate: String
)

data class IngredientAlert(
    val matchedText: String,
    val additiveName: String,
    val category: String = "Food Additive",
    val insOrENumber: String?,
    val healthConcernLevel: HealthConcernLevel = HealthConcernLevel.MODERATE,
    val healthConcerns: List<String> = emptyList(),
    val indiaStatus: String,
    val indiaSeverity: RegulatoryStatus,
    val euStatus: String,
    val euSeverity: RegulatoryStatus,
    val usStatus: String,
    val usSeverity: RegulatoryStatus,
    val warningOrAdvisory: String,
    val source: String,
    val lastVerifiedDate: String,
    val alertLevel: CheckStatus
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("matchedText", matchedText)
        put("additiveName", additiveName)
        put("category", category)
        put("insOrENumber", insOrENumber ?: JSONObject.NULL)
        put("healthConcernLevel", healthConcernLevel.name)
        put("healthConcerns", JSONArray(healthConcerns))
        put("indiaStatus", indiaStatus)
        put("indiaSeverity", indiaSeverity.name)
        put("euStatus", euStatus)
        put("euSeverity", euSeverity.name)
        put("usStatus", usStatus)
        put("usSeverity", usSeverity.name)
        put("warningOrAdvisory", warningOrAdvisory)
        put("source", source)
        put("lastVerifiedDate", lastVerifiedDate)
        put("alertLevel", alertLevel.name)
    }

    companion object {
        fun fromJson(obj: JSONObject): IngredientAlert {
            val concernsArray = obj.optJSONArray("healthConcerns")
            val concerns = if (concernsArray != null) {
                (0 until concernsArray.length()).mapNotNull { idx ->
                    concernsArray.optString(idx).takeIf { it.isNotBlank() }
                }
            } else {
                emptyList()
            }

            return IngredientAlert(
                matchedText = obj.optString("matchedText"),
                additiveName = obj.optString("additiveName"),
                category = obj.optString("category", "Food Additive"),
                insOrENumber = if (obj.isNull("insOrENumber")) null else obj.optString("insOrENumber").takeIf { it.isNotBlank() },
                healthConcernLevel = HealthConcernLevel.fromString(obj.optString("healthConcernLevel", "MODERATE")),
                healthConcerns = concerns,
                indiaStatus = obj.optString("indiaStatus"),
                indiaSeverity = RegulatoryStatus.fromString(obj.optString("indiaSeverity")),
                euStatus = obj.optString("euStatus"),
                euSeverity = RegulatoryStatus.fromString(obj.optString("euSeverity")),
                usStatus = obj.optString("usStatus"),
                usSeverity = RegulatoryStatus.fromString(obj.optString("usSeverity")),
                warningOrAdvisory = obj.optString("warningOrAdvisory"),
                source = obj.optString("source"),
                lastVerifiedDate = obj.optString("lastVerifiedDate"),
                alertLevel = CheckStatus.fromString(obj.optString("alertLevel"))
            )
        }
    }
}

data class ScanReport(
    val id: Long = 0L,
    val timestampMillis: Long,
    val productName: String,
    val primaryImagePath: String?,
    val allImagePaths: Map<PackagingSlot, String>,
    val isSampleDemo: Boolean,
    val extractedData: ExtractedLabelData,
    val complianceChecks: List<ComplianceCheckResult>,
    val ingredientAlerts: List<IngredientAlert>,
    val passedCount: Int,
    val failedCount: Int,
    val reviewCount: Int,
    val overallStatus: CheckStatus
) {
    fun toSummaryText(userAllergens: List<String> = emptyList()): String {
        val sb = StringBuilder()
        sb.appendLine("LABELGUARD AI - COMPLIANCE & ADDITIVE REPORT")
        sb.appendLine("============================================")
        sb.appendLine("Product: $productName")
        sb.appendLine("Overall Status: ${overallStatus.displayLabel}")
        sb.appendLine("Summary: $passedCount Passed | $failedCount Failed | $reviewCount Needs Review")
        val allergenMatches = com.example.domain.AllergenScreener.screen(
            ingredientsText = extractedData.ingredientsList.normalizedValue(),
            userAllergens = userAllergens
        )
        if (allergenMatches.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("PERSONAL ALLERGEN WARNINGS:")
            allergenMatches.forEach { match ->
                sb.appendLine("! ${match.userAllergen.uppercase()} — Matched: ${match.matchedTokens.joinToString(", ")}")
            }
        }
        sb.appendLine()
        sb.appendLine("EXTRACTED DECLARATIONS:")
        sb.appendLine("- Manufacturer: ${extractedData.manufacturerName.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Address: ${extractedData.manufacturerAddress.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Generic Name: ${extractedData.genericProductName.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Net Quantity: ${extractedData.netQuantity.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- MRP: ${extractedData.mrp.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Mfg / Pkg Date: ${extractedData.manufacturingOrPackingDate.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Best Before / Expiry: ${extractedData.bestBeforeOrExpiryDate.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Consumer Care: ${extractedData.consumerCareDetails.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Country of Origin: ${extractedData.countryOfOrigin.normalizedValue() ?: "Not declared"}")
        sb.appendLine("- Imported Product: ${if (extractedData.isImportedProduct) "Yes" else "No / Domestic"}")
        sb.appendLine("- Ingredients: ${extractedData.ingredientsList.normalizedValue() ?: "Not declared"}")
        sb.appendLine()
        sb.appendLine("LEGAL METROLOGY CHECKLIST:")
        complianceChecks.forEach { check ->
            sb.appendLine("[${check.status.displayLabel}] ${check.title} (${check.ruleReference})")
            sb.appendLine("  Reason: ${check.reason}")
        }
        sb.appendLine()
        sb.appendLine("INGREDIENT ADDITIVE ALERTS (Sample Academic Dataset):")
        if (ingredientAlerts.isEmpty()) {
            sb.appendLine("- No flagged additives matched in the demonstration dataset.")
        } else {
            ingredientAlerts.forEach { alert ->
                sb.appendLine("[${alert.alertLevel.displayLabel} | ${alert.healthConcernLevel.label}] ${alert.additiveName} (${alert.insOrENumber ?: "No INS/E"})")
                if (alert.healthConcerns.isNotEmpty()) {
                    sb.appendLine("  Health Concerns: ${alert.healthConcerns.joinToString("; ")}")
                }
                sb.appendLine("  India: ${alert.indiaStatus} | EU: ${alert.euStatus} | US: ${alert.usStatus}")
                sb.appendLine("  Advisory: ${alert.warningOrAdvisory}")
                sb.appendLine("  Source: ${alert.source} (Verified: ${alert.lastVerifiedDate})")
            }
        }
        sb.appendLine()
        sb.appendLine("DISCLAIMER: Academic decision-support prototype only. Not legal certification.")
        return sb.toString()
    }

    companion object {
        fun checksToJsonString(checks: List<ComplianceCheckResult>): String {
            val arr = JSONArray()
            checks.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun checksFromJsonString(jsonStr: String): List<ComplianceCheckResult> {
            val arr = JSONArray(jsonStr)
            return (0 until arr.length()).map { ComplianceCheckResult.fromJson(arr.getJSONObject(it)) }
        }

        fun alertsToJsonString(alerts: List<IngredientAlert>): String {
            val arr = JSONArray()
            alerts.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun alertsFromJsonString(jsonStr: String): List<IngredientAlert> {
            val arr = JSONArray(jsonStr)
            return (0 until arr.length()).map { IngredientAlert.fromJson(arr.getJSONObject(it)) }
        }

        fun imagesToJsonString(images: Map<PackagingSlot, String>): String {
            val obj = JSONObject()
            images.forEach { (slot, path) -> obj.put(slot.name, path) }
            return obj.toString()
        }

        fun imagesFromJsonString(jsonStr: String): Map<PackagingSlot, String> {
            if (jsonStr.isBlank()) return emptyMap()
            val obj = JSONObject(jsonStr)
            val result = mutableMapOf<PackagingSlot, String>()
            PackagingSlot.entries.forEach { slot ->
                val value = obj.optString(slot.name, "")
                if (value.isNotBlank()) {
                    result[slot] = value
                }
            }
            return result
        }
    }
}
