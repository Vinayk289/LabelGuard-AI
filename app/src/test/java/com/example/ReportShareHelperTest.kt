package com.example

import com.example.domain.ComplianceEngine
import com.example.domain.IngredientAnalyzer
import com.example.model.PackagingSlot
import com.example.model.ScanReport
import com.example.share.ReportShareHelper
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportShareHelperTest {

    @Test
    fun buildSocialShareText_includesStatusFindingsAlertsAndDisclaimer() {
        val sample = IngredientAnalyzer.sampleBiscuitExtractedData()
        val checks = ComplianceEngine.evaluate(sample)
        val alerts = IngredientAnalyzer.analyzeIngredients(sample.ingredientsList.value)
        val report = ScanReport(
            id = 42L,
            timestampMillis = 1764340000000L,
            productName = "Butter Biscuits",
            primaryImagePath = "sample://biscuit",
            allImagePaths = mapOf(PackagingSlot.FRONT to "sample://biscuit"),
            isSampleDemo = true,
            extractedData = sample,
            complianceChecks = checks,
            ingredientAlerts = alerts,
            passedCount = checks.count { it.status.name == "PASS" },
            failedCount = checks.count { it.status.name == "FAIL" },
            reviewCount = checks.count { it.status.name == "NEEDS_REVIEW" },
            overallStatus = ComplianceEngine.summarizeOverallStatus(checks)
        )

        val sharedText = ReportShareHelper.buildSocialShareText(report)
        assertTrue(sharedText.contains("Butter Biscuits"))
        assertTrue(sharedText.contains("FAIL"))
        assertTrue(sharedText.contains("Potassium bromate"))
        assertTrue(sharedText.contains("academic", ignoreCase = true))
    }
}
