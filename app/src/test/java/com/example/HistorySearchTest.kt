package com.example

import com.example.model.CheckStatus
import com.example.model.ConfidenceLevel
import com.example.model.ExtractedField
import com.example.model.ExtractedLabelData
import com.example.model.ScanReport
import com.example.ui.screens.HistoryFilter
import com.example.ui.screens.filterHistoryReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class HistorySearchTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 10, minute: Int = 30): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, monthZeroBased, day, hour, minute, 0)
        }.timeInMillis
    }

    private fun buildReport(
        id: Long,
        productName: String,
        timestampMillis: Long,
        status: CheckStatus,
        manufacturer: String? = null
    ): ScanReport {
        return ScanReport(
            id = id,
            timestampMillis = timestampMillis,
            productName = productName,
            primaryImagePath = null,
            allImagePaths = emptyMap(),
            isSampleDemo = false,
            extractedData = ExtractedLabelData(
                genericProductName = ExtractedField(productName, ConfidenceLevel.HIGH),
                manufacturerName = if (manufacturer != null) {
                    ExtractedField(manufacturer, ConfidenceLevel.HIGH)
                } else {
                    ExtractedField()
                }
            ),
            complianceChecks = emptyList(),
            ingredientAlerts = emptyList(),
            passedCount = if (status == CheckStatus.PASS) 8 else 5,
            failedCount = if (status == CheckStatus.FAIL) 2 else 0,
            reviewCount = if (status == CheckStatus.NEEDS_REVIEW) 2 else 0,
            overallStatus = status
        )
    }

    private val sampleReports = listOf(
        buildReport(
            id = 1L,
            productName = "Butter Biscuits Classic",
            timestampMillis = utcMillis(2026, Calendar.NOVEMBER, 28, 7, 30),
            status = CheckStatus.FAIL,
            manufacturer = "Golden Oven Foods"
        ),
        buildReport(
            id = 2L,
            productName = "Organic Almond Milk",
            timestampMillis = utcMillis(2026, Calendar.OCTOBER, 5, 14, 15),
            status = CheckStatus.PASS,
            manufacturer = "PureHarvest Dairy"
        ),
        buildReport(
            id = 3L,
            productName = "Roasted Masala Chips",
            timestampMillis = utcMillis(2026, Calendar.NOVEMBER, 12, 18, 45),
            status = CheckStatus.NEEDS_REVIEW,
            manufacturer = "CrunchCraft Snacks"
        )
    )

    @Test
    fun blankQuery_returnsAllStatusMatchedReports() {
        val all = filterHistoryReports(sampleReports, "   ", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(3, all.size)

        val passed = filterHistoryReports(sampleReports, "", HistoryFilter.PASS, Locale.US, utc)
        assertEquals(listOf(2L), passed.map { it.id })
    }

    @Test
    fun searchByProductName_isCaseInsensitiveAndSupportsPartialTokens() {
        val result = filterHistoryReports(sampleReports, "butter", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(1L), result.map { it.id })

        val multiToken = filterHistoryReports(sampleReports, "almond organic", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(2L), multiToken.map { it.id })
    }

    @Test
    fun searchByScanDate_supportsShortMonthFullMonthIsoAndSlashFormats() {
        val byShortDate = filterHistoryReports(sampleReports, "28 Nov", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(1L), byShortDate.map { it.id })

        val byFullMonth = filterHistoryReports(sampleReports, "October", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(2L), byFullMonth.map { it.id })

        val byIsoDate = filterHistoryReports(sampleReports, "2026-11-12", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(3L), byIsoDate.map { it.id })

        val bySlashDate = filterHistoryReports(sampleReports, "05/10/2026", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(2L), bySlashDate.map { it.id })

        val byMonthAcrossMultiple = filterHistoryReports(sampleReports, "Nov 2026", HistoryFilter.ALL, Locale.US, utc)
        assertEquals(listOf(1L, 3L), byMonthAcrossMultiple.map { it.id })
    }

    @Test
    fun searchCombinedWithStatusFilter_narrowsResultsCorrectly() {
        val novemberReviewOnly = filterHistoryReports(
            sampleReports,
            "Nov",
            HistoryFilter.NEEDS_REVIEW,
            Locale.US,
            utc
        )
        assertEquals(listOf(3L), novemberReviewOnly.map { it.id })
    }

    @Test
    fun nonMatchingQuery_returnsEmptyList() {
        val result = filterHistoryReports(sampleReports, "Chocolate Bar", HistoryFilter.ALL, Locale.US, utc)
        assertTrue(result.isEmpty())
    }
}
