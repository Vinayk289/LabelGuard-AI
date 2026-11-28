package com.example

import com.example.domain.ComplianceEngine
import com.example.domain.IngredientAnalyzer
import com.example.model.CheckStatus
import com.example.model.ConfidenceLevel
import com.example.model.ExtractedField
import com.example.model.ExtractedLabelData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComplianceEngineTest {

    @Test
    fun sampleBiscuitDemo_producesPassFailAndNeedsReviewWithAdditiveAlerts() {
        val sampleData = IngredientAnalyzer.sampleBiscuitExtractedData()
        val checks = ComplianceEngine.evaluate(sampleData)

        assertEquals(8, checks.size)
        assertTrue(checks.any { it.status == CheckStatus.PASS })
        assertTrue(checks.any { it.status == CheckStatus.FAIL })
        assertTrue(checks.any { it.status == CheckStatus.NEEDS_REVIEW })
        assertEquals(CheckStatus.FAIL, ComplianceEngine.summarizeOverallStatus(checks))

        val alerts = IngredientAnalyzer.analyzeIngredients(sampleData.ingredientsList.value)
        assertTrue(alerts.any { it.additiveName.contains("Potassium bromate", ignoreCase = true) })
        assertTrue(alerts.any { it.additiveName.contains("Titanium dioxide", ignoreCase = true) })
    }

    @Test
    fun fullyCompliantLabel_returnsAllPass() {
        val compliant = ExtractedLabelData(
            manufacturerName = ExtractedField("Alpine Dairy Foods Ltd.", ConfidenceLevel.HIGH),
            manufacturerAddress = ExtractedField("Plot 18, Industrial Sector 4, Bengaluru 560058, India", ConfidenceLevel.HIGH),
            genericProductName = ExtractedField("Pasteurised Butter", ConfidenceLevel.HIGH),
            netQuantity = ExtractedField("200 g", ConfidenceLevel.HIGH),
            mrp = ExtractedField("₹125.00 (Incl. of all taxes)", ConfidenceLevel.HIGH),
            manufacturingOrPackingDate = ExtractedField("11/2026", ConfidenceLevel.HIGH),
            bestBeforeOrExpiryDate = ExtractedField("Best before 9 months from mfg.", ConfidenceLevel.HIGH),
            consumerCareDetails = ExtractedField("Toll Free: 1800-123-4567, care@alpinedairy.example", ConfidenceLevel.HIGH),
            countryOfOrigin = ExtractedField("India", ConfidenceLevel.HIGH),
            ingredientsList = ExtractedField("Milk fat, Salt", ConfidenceLevel.HIGH),
            isImportedProduct = false
        )

        val checks = ComplianceEngine.evaluate(compliant)
        assertTrue(checks.all { it.status == CheckStatus.PASS })
        assertEquals(CheckStatus.PASS, ComplianceEngine.summarizeOverallStatus(checks))
    }

    @Test
    fun importedProductWithoutCountryOfOrigin_failsOriginCheck() {
        val imported = ExtractedLabelData(
            isImportedProduct = true,
            countryOfOrigin = ExtractedField(null, ConfidenceLevel.MISSING)
        )
        val checks = ComplianceEngine.evaluate(imported)
        val originCheck = checks.first { it.id == "country_of_origin" }
        assertEquals(CheckStatus.FAIL, originCheck.status)
    }
}
