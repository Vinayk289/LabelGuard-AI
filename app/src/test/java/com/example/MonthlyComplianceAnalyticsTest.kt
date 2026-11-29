package com.example

import com.example.domain.MonthlyComplianceAnalytics
import com.example.model.CheckStatus
import com.example.model.ExtractedLabelData
import com.example.model.ScanReport
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class MonthlyComplianceAnalyticsTest {

    private val nowMillis = 1_764_340_000_000L
    private val dayMs = MonthlyComplianceAnalytics.MILLIS_PER_DAY
    private val utc = TimeZone.getTimeZone("UTC")

    private fun reportAtDaysAgo(id: Long, daysAgo: Int, status: CheckStatus): ScanReport {
        return ScanReport(
            id = id,
            timestampMillis = nowMillis - daysAgo * dayMs,
            productName = "Product $id",
            primaryImagePath = null,
            allImagePaths = emptyMap(),
            isSampleDemo = false,
            extractedData = ExtractedLabelData(),
            complianceChecks = emptyList(),
            ingredientAlerts = emptyList(),
            passedCount = if (status == CheckStatus.PASS) 8 else 5,
            failedCount = if (status == CheckStatus.FAIL) 2 else 0,
            reviewCount = if (status == CheckStatus.NEEDS_REVIEW) 2 else 0,
            overallStatus = status
        )
    }

    @Test
    fun summarizeLastMonth_countsOnlyLast30DaysAndGroupsCompliantVsNonCompliant() {
        val reports = listOf(
            reportAtDaysAgo(1L, 1, CheckStatus.PASS),          // Last 7d: compliant
            reportAtDaysAgo(2L, 3, CheckStatus.FAIL),          // Last 7d: non-compliant
            reportAtDaysAgo(3L, 10, CheckStatus.NEEDS_REVIEW), // Wk 3: non-compliant
            reportAtDaysAgo(4L, 18, CheckStatus.PASS),         // Wk 2: compliant
            reportAtDaysAgo(5L, 25, CheckStatus.PASS),         // Wk 1: compliant
            reportAtDaysAgo(6L, 35, CheckStatus.FAIL),         // >30 days ago: excluded
            reportAtDaysAgo(7L, 45, CheckStatus.PASS)          // >30 days ago: excluded
        )

        val summary = MonthlyComplianceAnalytics.summarizeLastMonth(
            reports = reports,
            nowMillis = nowMillis,
            locale = Locale.US,
            timeZone = utc
        )

        assertEquals(5, summary.totalCount)
        assertEquals(3, summary.compliantCount)
        assertEquals(2, summary.nonCompliantCount)
        assertEquals(60, summary.compliantPercent)

        assertEquals(4, summary.weeklyBuckets.size)
        // Wk 1 (30..23 days ago): id 5 (PASS)
        assertEquals(1, summary.weeklyBuckets[0].compliantCount)
        assertEquals(0, summary.weeklyBuckets[0].nonCompliantCount)
        // Wk 2 (22..16 days ago): id 4 (PASS)
        assertEquals(1, summary.weeklyBuckets[1].compliantCount)
        assertEquals(0, summary.weeklyBuckets[1].nonCompliantCount)
        // Wk 3 (15..8 days ago): id 3 (NEEDS_REVIEW -> non-compliant)
        assertEquals(0, summary.weeklyBuckets[2].compliantCount)
        assertEquals(1, summary.weeklyBuckets[2].nonCompliantCount)
        // Last 7d (7..0 days ago): id 1 (PASS), id 2 (FAIL)
        assertEquals(1, summary.weeklyBuckets[3].compliantCount)
        assertEquals(1, summary.weeklyBuckets[3].nonCompliantCount)
    }

    @Test
    fun summarizeLastMonth_handlesEmptyListCleanly() {
        val summary = MonthlyComplianceAnalytics.summarizeLastMonth(
            reports = emptyList(),
            nowMillis = nowMillis,
            locale = Locale.US,
            timeZone = utc
        )

        assertEquals(0, summary.totalCount)
        assertEquals(0, summary.compliantCount)
        assertEquals(0, summary.nonCompliantCount)
        assertEquals(0, summary.compliantPercent)
        assertEquals(4, summary.weeklyBuckets.size)
        assertEquals(0, summary.weeklyBuckets.sumOf { it.compliantCount + it.nonCompliantCount })
    }
}
