package com.example.domain

import com.example.model.CheckStatus
import com.example.model.ScanReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class WeeklyComplianceBucket(
    val label: String,
    val dateRangeLabel: String,
    val compliantCount: Int,
    val nonCompliantCount: Int
)

data class MonthlyComplianceSummary(
    val totalCount: Int,
    val compliantCount: Int,
    val nonCompliantCount: Int,
    val compliantPercent: Int,
    val weeklyBuckets: List<WeeklyComplianceBucket>,
    val windowDays: Int = 30
)

object MonthlyComplianceAnalytics {
    internal const val MILLIS_PER_DAY: Long = 24L * 60L * 60L * 1000L
    internal const val DEFAULT_WINDOW_DAYS: Int = 30

    fun summarizeLastMonth(
        reports: List<ScanReport>,
        nowMillis: Long = System.currentTimeMillis(),
        windowDays: Int = DEFAULT_WINDOW_DAYS,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthlyComplianceSummary {
        val windowStartMillis = nowMillis - windowDays * MILLIS_PER_DAY
        val recentReports = reports.filter { report ->
            report.timestampMillis >= windowStartMillis && report.timestampMillis <= nowMillis + MILLIS_PER_DAY
        }

        val compliantCount = recentReports.count { it.overallStatus == CheckStatus.PASS }
        val nonCompliantCount = recentReports.size - compliantCount
        val compliantPercent = if (recentReports.isNotEmpty()) {
            (compliantCount * 100) / recentReports.size
        } else {
            0
        }

        // Partition the past 30 days into 4 chronological buckets:
        // [30..23 days ago], [22..16 days ago], [15..8 days ago], [7..0 days ago]
        val bucketRangesDaysAgo = listOf(
            30 to 23,
            22 to 16,
            15 to 8,
            7 to 0
        )

        val dateFormatter = SimpleDateFormat("d MMM", locale).apply {
            this.timeZone = timeZone
        }

        val weeklyBuckets = bucketRangesDaysAgo.mapIndexed { index, (startDaysAgo, endDaysAgo) ->
            val bucketStartMillis = nowMillis - startDaysAgo * MILLIS_PER_DAY
            val bucketEndMillis = if (endDaysAgo == 0) {
                nowMillis + MILLIS_PER_DAY
            } else {
                nowMillis - (endDaysAgo - 1) * MILLIS_PER_DAY
            }

            val bucketReports = recentReports.filter { report ->
                report.timestampMillis >= bucketStartMillis && report.timestampMillis < bucketEndMillis
            }

            val bucketCompliant = bucketReports.count { it.overallStatus == CheckStatus.PASS }
            val bucketNonCompliant = bucketReports.size - bucketCompliant

            val label = if (index == bucketRangesDaysAgo.lastIndex) "Last 7d" else "Wk ${index + 1}"
            val rangeStartText = dateFormatter.format(Date(bucketStartMillis))
            val rangeEndText = dateFormatter.format(Date(nowMillis - endDaysAgo * MILLIS_PER_DAY))

            WeeklyComplianceBucket(
                label = label,
                dateRangeLabel = "$rangeStartText–$rangeEndText",
                compliantCount = bucketCompliant,
                nonCompliantCount = bucketNonCompliant
            )
        }

        return MonthlyComplianceSummary(
            totalCount = recentReports.size,
            compliantCount = compliantCount,
            nonCompliantCount = nonCompliantCount,
            compliantPercent = compliantPercent,
            weeklyBuckets = weeklyBuckets,
            windowDays = windowDays
        )
    }
}
