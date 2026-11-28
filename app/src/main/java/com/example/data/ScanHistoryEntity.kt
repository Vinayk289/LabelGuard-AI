package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.CheckStatus
import com.example.model.ExtractedLabelData
import com.example.model.ScanReport
import org.json.JSONObject

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val productName: String,
    val primaryImagePath: String?,
    val allImagePathsJson: String,
    val isSampleDemo: Boolean,
    val extractedDataJson: String,
    val complianceChecksJson: String,
    val ingredientAlertsJson: String,
    val passedCount: Int,
    val failedCount: Int,
    val reviewCount: Int,
    val overallStatus: String
) {
    fun toDomainModel(): ScanReport {
        return ScanReport(
            id = id,
            timestampMillis = timestampMillis,
            productName = productName,
            primaryImagePath = primaryImagePath,
            allImagePaths = ScanReport.imagesFromJsonString(allImagePathsJson),
            isSampleDemo = isSampleDemo,
            extractedData = ExtractedLabelData.fromJson(JSONObject(extractedDataJson)),
            complianceChecks = ScanReport.checksFromJsonString(complianceChecksJson),
            ingredientAlerts = ScanReport.alertsFromJsonString(ingredientAlertsJson),
            passedCount = passedCount,
            failedCount = failedCount,
            reviewCount = reviewCount,
            overallStatus = CheckStatus.fromString(overallStatus)
        )
    }

    companion object {
        fun fromDomainModel(report: ScanReport): ScanHistoryEntity {
            return ScanHistoryEntity(
                id = report.id,
                timestampMillis = report.timestampMillis,
                productName = report.productName,
                primaryImagePath = report.primaryImagePath,
                allImagePathsJson = ScanReport.imagesToJsonString(report.allImagePaths),
                isSampleDemo = report.isSampleDemo,
                extractedDataJson = report.extractedData.toJson().toString(),
                complianceChecksJson = ScanReport.checksToJsonString(report.complianceChecks),
                ingredientAlertsJson = ScanReport.alertsToJsonString(report.ingredientAlerts),
                passedCount = report.passedCount,
                failedCount = report.failedCount,
                reviewCount = report.reviewCount,
                overallStatus = report.overallStatus.name
            )
        }
    }
}
