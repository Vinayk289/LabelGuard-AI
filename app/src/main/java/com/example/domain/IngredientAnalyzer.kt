package com.example.domain

import android.content.Context
import com.example.model.AdditiveDatabaseEntry
import com.example.model.CheckStatus
import com.example.model.ConfidenceLevel
import com.example.model.ExtractedField
import com.example.model.ExtractedLabelData
import com.example.model.HealthConcernLevel
import com.example.model.IngredientAlert
import com.example.model.RegulatoryStatus

object IngredientAnalyzer {

    const val SAMPLE_DATASET_NOTICE =
        "Sample Academic Additive Dataset (food_additives_db.json — India / EU / US). For demonstration only — not an authoritative current regulatory database."

    @Volatile
    private var loadedDatabase: List<AdditiveDatabaseEntry>? = null

    fun getDatabase(context: Context? = null): List<AdditiveDatabaseEntry> {
        loadedDatabase?.let { return it }
        if (context != null) {
            return FoodAdditiveDatabase.loadFromAssets(context).also { loadedDatabase = it }
        }
        return FoodAdditiveDatabase.fallbackEntries()
    }

    /**
     * Compares extracted ingredient text against the local JSON-based additive database
     * to flag potential health concerns and cross-jurisdiction regulatory advisories.
     */
    fun flagPotentialHealthConcerns(
        ingredientsText: String?,
        database: List<AdditiveDatabaseEntry>
    ): List<IngredientAlert> {
        val raw = ingredientsText?.trim().orEmpty()
        if (raw.isBlank() || database.isEmpty()) return emptyList()

        // Split on commas, semicolons, and newlines while preserving parenthetical codes inside tokens
        val tokens = raw.split(Regex("[,;\\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val matchedAlerts = mutableListOf<IngredientAlert>()
        val seenAdditives = mutableSetOf<String>()

        for (entry in database) {
            val matchingToken = tokens.firstOrNull { token ->
                matchesAdditiveToken(token = token, entry = entry)
            }

            if (matchingToken != null && seenAdditives.add(entry.canonicalName)) {
                val alertLevel = when {
                    entry.healthConcernLevel == HealthConcernLevel.HIGH ||
                        entry.indiaSeverity == RegulatoryStatus.BANNED ||
                        entry.euSeverity == RegulatoryStatus.BANNED ||
                        entry.usSeverity == RegulatoryStatus.BANNED -> CheckStatus.FAIL
                    entry.healthConcernLevel == HealthConcernLevel.MODERATE ||
                        entry.indiaSeverity == RegulatoryStatus.NEEDS_REVIEW ||
                        entry.euSeverity == RegulatoryStatus.NEEDS_REVIEW ||
                        entry.usSeverity == RegulatoryStatus.NEEDS_REVIEW ||
                        entry.indiaSeverity == RegulatoryStatus.RESTRICTED ||
                        entry.euSeverity == RegulatoryStatus.RESTRICTED -> CheckStatus.NEEDS_REVIEW
                    else -> CheckStatus.PASS
                }

                val codeLabel = listOfNotNull(entry.insNumber, entry.eNumber)
                    .joinToString(" / ")
                    .ifBlank { null }

                matchedAlerts.add(
                    IngredientAlert(
                        matchedText = matchingToken,
                        additiveName = entry.canonicalName,
                        category = entry.category,
                        insOrENumber = codeLabel,
                        healthConcernLevel = entry.healthConcernLevel,
                        healthConcerns = entry.healthConcerns,
                        indiaStatus = entry.indiaStatus,
                        indiaSeverity = entry.indiaSeverity,
                        euStatus = entry.euStatus,
                        euSeverity = entry.euSeverity,
                        usStatus = entry.usStatus,
                        usSeverity = entry.usSeverity,
                        warningOrAdvisory = entry.warningOrAdvisory,
                        source = entry.source,
                        lastVerifiedDate = entry.lastVerifiedDate,
                        alertLevel = alertLevel
                    )
                )
            }
        }

        // Order highest health concern / banned alerts first
        return matchedAlerts.sortedWith(
            compareBy<IngredientAlert>(
                {
                    when (it.alertLevel) {
                        CheckStatus.FAIL -> 0
                        CheckStatus.NEEDS_REVIEW -> 1
                        CheckStatus.PASS -> 2
                    }
                },
                {
                    when (it.healthConcernLevel) {
                        HealthConcernLevel.HIGH -> 0
                        HealthConcernLevel.MODERATE -> 1
                        HealthConcernLevel.LOW -> 2
                    }
                }
            )
        )
    }

    private fun matchesAdditiveToken(token: String, entry: AdditiveDatabaseEntry): Boolean {
        val lowerToken = token.lowercase()
        return entry.aliases.any { alias ->
            val trimmedAlias = alias.trim().lowercase()
            if (trimmedAlias.all { it.isDigit() }) {
                // Match numeric INS/E code in forms like "INS 171", "E171", "INS-171", or "(171)" when INS/E precedes
                Regex("""\b(ins|e)\s*[-:]?\s*$trimmedAlias\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn(lowerToken) ||
                    Regex("""\b(ins|e)\s*\([^)]*\b$trimmedAlias\b[^)]*\)""", RegexOption.IGNORE_CASE)
                        .containsMatchIn(lowerToken)
            } else {
                Regex("""\b${Regex.escape(trimmedAlias)}\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn(lowerToken)
            }
        }
    }

    fun analyzeIngredients(
        ingredientsText: String?,
        context: Context? = null
    ): List<IngredientAlert> {
        val database = getDatabase(context)
        return flagPotentialHealthConcerns(ingredientsText, database)
    }

    fun sampleBiscuitExtractedData(): ExtractedLabelData {
        return ExtractedLabelData(
            manufacturerName = ExtractedField("Sunrise Baked Foods Pvt. Ltd.", ConfidenceLevel.HIGH),
            manufacturerAddress = ExtractedField("Plot 42, MIDC Food Park, Pune, Maharashtra 411019, India", ConfidenceLevel.HIGH),
            genericProductName = ExtractedField("Butter Biscuits", ConfidenceLevel.HIGH),
            netQuantity = ExtractedField("150 g", ConfidenceLevel.HIGH),
            mrp = ExtractedField("₹30.00 (Incl. of all taxes)", ConfidenceLevel.HIGH),
            manufacturingOrPackingDate = ExtractedField(null, ConfidenceLevel.MISSING),
            bestBeforeOrExpiryDate = ExtractedField("Best before 6 months from packaging", ConfidenceLevel.MEDIUM),
            consumerCareDetails = ExtractedField("Email: care@sunrisebaked.example", ConfidenceLevel.LOW),
            countryOfOrigin = ExtractedField(null, ConfidenceLevel.MISSING),
            ingredientsList = ExtractedField(
                "Refined wheat flour (Maida), Sugar, Butter (12%), Refined palm oil, Titanium dioxide (INS 171), Potassium bromate (flour treatment agent), Raising agents (INS 500ii), Soy lecithin (INS 322), Iodised salt",
                ConfidenceLevel.HIGH
            ),
            isImportedProduct = false
        )
    }
}
