package com.example.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.CheckStatus
import com.example.model.ScanReport
import com.example.ui.components.formatScanTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "ReportShareHelper"

object ReportShareHelper {

    fun buildSocialShareText(
        report: ScanReport,
        userAllergens: List<String> = emptyList()
    ): String {
        val statusIcon = when (report.overallStatus) {
            CheckStatus.PASS -> "PASS"
            CheckStatus.FAIL -> "FAIL"
            CheckStatus.NEEDS_REVIEW -> "NEEDS REVIEW"
        }

        val allergenMatches = com.example.domain.AllergenScreener.screen(
            ingredientsText = report.extractedData.ingredientsList.normalizedValue(),
            userAllergens = userAllergens
        )

        return buildString {
            appendLine("LabelGuard AI — Food Label Compliance Report")
            appendLine("Product: ${report.productName}")
            report.extractedData.manufacturerName.normalizedValue()?.let {
                appendLine("Manufacturer: $it")
            }
            appendLine("Overall Status: $statusIcon (${report.passedCount} Pass | ${report.reviewCount} Review | ${report.failedCount} Fail)")

            if (allergenMatches.isNotEmpty()) {
                appendLine()
                appendLine("Personal Allergen Warnings:")
                allergenMatches.forEach { match ->
                    appendLine("! ${match.userAllergen.uppercase()}: ${match.matchedTokens.joinToString(", ")}")
                }
            }

            val flaggedChecks = report.complianceChecks.filter { it.status != CheckStatus.PASS }
            if (flaggedChecks.isNotEmpty()) {
                appendLine()
                appendLine("Key Findings:")
                flaggedChecks.take(4).forEach { check ->
                    appendLine("- [${check.status.displayLabel}] ${check.title}: ${check.reason}")
                }
            }

            if (report.ingredientAlerts.isNotEmpty()) {
                appendLine()
                appendLine("Additive Alerts (${report.ingredientAlerts.size}):")
                report.ingredientAlerts.take(3).forEach { alert ->
                    val code = alert.insOrENumber?.let { " ($it)" } ?: ""
                    appendLine("- ${alert.additiveName}$code: India [${alert.indiaStatus}] | EU [${alert.euStatus}] | US [${alert.usStatus}]")
                }
            }

            appendLine()
            append("Note: Academic Legal Metrology decision-support prototype; not official legal certification.")
        }
    }

    fun shareAsText(
        context: Context,
        report: ScanReport,
        userAllergens: List<String> = emptyList()
    ): Boolean {
        val text = buildSocialShareText(report, userAllergens)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "LabelGuard AI Report: ${report.productName}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return launchChooser(context, intent, "Share Compliance Report")
    }

    suspend fun shareAsImageCard(
        context: Context,
        report: ScanReport,
        userAllergens: List<String> = emptyList()
    ): Boolean {
        val imageUri = createReportCardUri(context, report) ?: return false
        val summaryText = buildSocialShareText(report, userAllergens)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_SUBJECT, "LabelGuard AI Report: ${report.productName}")
            putExtra(Intent.EXTRA_TEXT, summaryText)
            clipData = ClipData.newRawUri("LabelGuard Compliance Card", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchChooser(context, intent, "Share Compliance Card")
    }

    private fun launchChooser(context: Context, shareIntent: Intent, title: String): Boolean {
        return try {
            val chooser = Intent.createChooser(shareIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open share chooser", e)
            false
        }
    }

    private suspend fun createReportCardUri(context: Context, report: ScanReport): Uri? =
        withContext(Dispatchers.IO) {
            var bitmap: Bitmap? = null
            try {
                // Prune older temporary shared cards
                context.cacheDir.listFiles { file ->
                    file.name.startsWith("shared_report_") && file.name.endsWith(".png")
                }?.forEach { old -> old.delete() }

                bitmap = renderReportCardBitmap(report)
                val outFile = File(context.cacheDir, "shared_report_${report.id}_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
            } catch (e: Exception) {
                Log.e(TAG, "Could not render or save shareable report image", e)
                null
            } finally {
                bitmap?.recycle()
            }
        }

    internal fun renderReportCardBitmap(report: ScanReport): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Brand palette matching Theme / Color.kt
        val navyDeep = Color.parseColor("#0A1628")
        val navySurface = Color.parseColor("#102038")
        val navyElevated = Color.parseColor("#172C4B")
        val navyBorder = Color.parseColor("#243E63")
        val tealPrimary = Color.parseColor("#14B8A6")
        val tealBright = Color.parseColor("#2DD4BF")
        val crispWhite = Color.parseColor("#F8FAFC")
        val softWhite = Color.parseColor("#E2E8F0")
        val slateMuted = Color.parseColor("#94A3B8")
        val statusColor = when (report.overallStatus) {
            CheckStatus.PASS -> Color.parseColor("#22C55E")
            CheckStatus.FAIL -> Color.parseColor("#EF4444")
            CheckStatus.NEEDS_REVIEW -> Color.parseColor("#F59E0B")
        }
        val statusBg = when (report.overallStatus) {
            CheckStatus.PASS -> Color.parseColor("#0D3322")
            CheckStatus.FAIL -> Color.parseColor("#3A1219")
            CheckStatus.NEEDS_REVIEW -> Color.parseColor("#38230A")
        }

        // Background
        canvas.drawColor(navyDeep)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = navyBorder
        }

        // Header Accent Bar
        cardPaint.color = tealPrimary
        canvas.drawRect(0f, 0f, width.toFloat(), 14f, cardPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crispWhite
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tealBright
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softWhite
            textSize = 26f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 22f
        }

        // Header Text
        canvas.drawText("LabelGuard AI", 64f, 88f, titlePaint)
        canvas.drawText("Legal Metrology & Food Label Inspection", 64f, 126f, subtitlePaint)
        canvas.drawText(formatScanTimestamp(report.timestampMillis), 64f, 162f, mutedPaint)

        // Overall Status Pill in top right
        val badgeRect = RectF(width - 330f, 52f, width - 64f, 118f)
        cardPaint.color = statusBg
        canvas.drawRoundRect(badgeRect, 33f, 33f, cardPaint)
        borderPaint.color = statusColor
        canvas.drawRoundRect(badgeRect, 33f, 33f, borderPaint)

        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            report.overallStatus.displayLabel,
            badgeRect.centerX(),
            badgeRect.centerY() + 9f,
            badgeTextPaint
        )

        // Product Overview Card
        val productRect = RectF(64f, 198f, width - 64f, 368f)
        cardPaint.color = navySurface
        canvas.drawRoundRect(productRect, 24f, 24f, cardPaint)
        borderPaint.color = navyBorder
        canvas.drawRoundRect(productRect, 24f, 24f, borderPaint)

        val productTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crispWhite
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawWrappedText(
            canvas = canvas,
            text = report.productName,
            paint = productTitlePaint,
            x = 96f,
            y = 224f,
            maxWidth = width - 192,
            maxLines = 2
        )
        val mfg = report.extractedData.manufacturerName.normalizedValue() ?: "Manufacturer not declared"
        drawWrappedText(
            canvas = canvas,
            text = mfg,
            paint = mutedPaint,
            x = 96f,
            y = 318f,
            maxWidth = width - 192,
            maxLines = 1
        )

        // Three Metric Tiles (Pass / Review / Fail)
        val metricsY = 398f
        val metricsH = 132f
        val tileGap = 20f
        val tileWidth = (width - 128f - tileGap * 2f) / 3f

        val metrics = listOf(
            Triple("PASSED", report.passedCount.toString(), Color.parseColor("#22C55E")),
            Triple("REVIEW", report.reviewCount.toString(), Color.parseColor("#F59E0B")),
            Triple("FAILED", report.failedCount.toString(), Color.parseColor("#EF4444"))
        )

        metrics.forEachIndexed { idx, (label, value, color) ->
            val left = 64f + idx * (tileWidth + tileGap)
            val rect = RectF(left, metricsY, left + tileWidth, metricsY + metricsH)
            cardPaint.color = navySurface
            canvas.drawRoundRect(rect, 20f, 20f, cardPaint)
            borderPaint.color = color
            canvas.drawRoundRect(rect, 20f, 20f, borderPaint)

            val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = 46f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val lblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = softWhite
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(value, rect.centerX(), rect.top + 68f, numPaint)
            canvas.drawText(label, rect.centerX(), rect.top + 106f, lblPaint)
        }

        // Checklist Highlights Panel
        val checklistTop = 560f
        val checklistBottom = 1040f
        val checklistRect = RectF(64f, checklistTop, width - 64f, checklistBottom)
        cardPaint.color = navySurface
        canvas.drawRoundRect(checklistRect, 24f, 24f, cardPaint)
        borderPaint.color = navyBorder
        canvas.drawRoundRect(checklistRect, 24f, 24f, borderPaint)

        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tealBright
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("LEGAL METROLOGY CHECKS", 96f, checklistTop + 48f, sectionPaint)

        var rowY = checklistTop + 86f
        report.complianceChecks.take(8).forEach { check ->
            val dotColor = when (check.status) {
                CheckStatus.PASS -> Color.parseColor("#22C55E")
                CheckStatus.FAIL -> Color.parseColor("#EF4444")
                CheckStatus.NEEDS_REVIEW -> Color.parseColor("#F59E0B")
            }
            cardPaint.color = dotColor
            canvas.drawCircle(108f, rowY - 8f, 9f, cardPaint)

            val checkTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = crispWhite
                textSize = 23f
            }
            canvas.drawText(check.title, 134f, rowY, checkTitlePaint)

            val checkStatusPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dotColor
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(check.status.displayLabel, width - 96f, rowY, checkStatusPaint)
            rowY += 46f
        }

        // Ingredient Additive Alerts Strip
        val alertsTop = 1068f
        val alertsBottom = 1236f
        val alertsRect = RectF(64f, alertsTop, width - 64f, alertsBottom)
        cardPaint.color = navyElevated
        canvas.drawRoundRect(alertsRect, 20f, 20f, cardPaint)
        borderPaint.color = navyBorder
        canvas.drawRoundRect(alertsRect, 20f, 20f, borderPaint)

        canvas.drawText("INGREDIENT ADDITIVE ALERTS", 96f, alertsTop + 44f, sectionPaint)
        val alertsSummary = if (report.ingredientAlerts.isEmpty()) {
            "No flagged additives matched in the India/EU/US sample dataset."
        } else {
            report.ingredientAlerts.take(3).joinToString("  •  ") { alert ->
                val code = alert.insOrENumber?.let { " ($it)" } ?: ""
                "${alert.additiveName}$code"
            }
        }
        drawWrappedText(
            canvas = canvas,
            text = alertsSummary,
            paint = bodyPaint,
            x = 96f,
            y = alertsTop + 62f,
            maxWidth = width - 192,
            maxLines = 3
        )

        // Footer Disclaimer
        canvas.drawText(
            "Academic decision-support prototype only — not official legal certification.",
            64f,
            1296f,
            mutedPaint
        )

        return bitmap
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Int,
        maxLines: Int
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
