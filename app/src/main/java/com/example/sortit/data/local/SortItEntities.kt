package com.example.sortit.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.sortit.core.model.CampusBin
import com.example.sortit.core.model.CampusZone
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.FeedbackReport
import com.example.sortit.core.model.ScanRecord
import com.example.sortit.core.model.ScanSource
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.model.WasteGuideItem

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemName: String,
    val category: WasteCategory,
    val confidenceScore: Float,
    val confidenceLevel: ConfidenceLevel,
    val recommendedAction: String,
    val explanation: String,
    val campusNote: String,
    val source: ScanSource,
    val imageUri: String? = null,
    val timestampMillis: Long,
    val userConfirmed: Boolean? = null,
    val markedUnsure: Boolean = false,
    val hasFeedbackReport: Boolean = false
)

@Entity(tableName = "waste_guide_items")
data class WasteGuideEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: WasteCategory,
    val keywords: List<String>,
    val generalGuidance: String,
    val campusRule: String,
    val whyThisCategory: String,
    val isPopularQuestion: Boolean = false,
    val popularQuestion: String? = null
)

@Entity(tableName = "feedback_reports")
data class FeedbackReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scanRecordId: Long?,
    val itemName: String,
    val reportedCategory: WasteCategory?,
    val suggestedCategory: WasteCategory?,
    val comment: String,
    val campusId: String,
    val timestampMillis: Long
)

@Entity(tableName = "campus_zones")
data class CampusZoneEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val specialRuleNote: String,
    val centerLat: Double,
    val centerLng: Double
)

@Entity(
    tableName = "campus_bins",
    foreignKeys = [
        ForeignKey(
            entity = CampusZoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["campusId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["campusId"])]
)
data class CampusBinEntity(
    @PrimaryKey val id: String,
    val campusId: String,
    val buildingName: String,
    val floorOrSpot: String,
    val acceptedCategories: List<WasteCategory>,
    val latitude: Double,
    val longitude: Double,
    val note: String
)

/**
 * Room one-to-many relationship between a campus zone and its disposal bins (CSE226 Unit IV).
 */
data class CampusZoneWithBins(
    @Embedded val zone: CampusZoneEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "campusId"
    )
    val bins: List<CampusBinEntity>
)

fun ScanRecordEntity.toDomain(): ScanRecord = ScanRecord(
    id = id,
    itemName = itemName,
    category = category,
    confidenceScore = confidenceScore,
    confidenceLevel = confidenceLevel,
    recommendedAction = recommendedAction,
    explanation = explanation,
    campusNote = campusNote,
    source = source,
    imageUri = imageUri,
    timestampMillis = timestampMillis,
    userConfirmed = userConfirmed,
    markedUnsure = markedUnsure,
    hasFeedbackReport = hasFeedbackReport
)

fun ScanRecord.toEntity(): ScanRecordEntity = ScanRecordEntity(
    id = id,
    itemName = itemName,
    category = category,
    confidenceScore = confidenceScore,
    confidenceLevel = confidenceLevel,
    recommendedAction = recommendedAction,
    explanation = explanation,
    campusNote = campusNote,
    source = source,
    imageUri = imageUri,
    timestampMillis = timestampMillis,
    userConfirmed = userConfirmed,
    markedUnsure = markedUnsure,
    hasFeedbackReport = hasFeedbackReport
)

fun WasteGuideEntity.toDomain(): WasteGuideItem = WasteGuideItem(
    id = id,
    name = name,
    category = category,
    keywords = keywords,
    generalGuidance = generalGuidance,
    campusRule = campusRule,
    whyThisCategory = whyThisCategory,
    isPopularQuestion = isPopularQuestion,
    popularQuestion = popularQuestion
)

fun WasteGuideItem.toEntity(): WasteGuideEntity = WasteGuideEntity(
    id = id,
    name = name,
    category = category,
    keywords = keywords,
    generalGuidance = generalGuidance,
    campusRule = campusRule,
    whyThisCategory = whyThisCategory,
    isPopularQuestion = isPopularQuestion,
    popularQuestion = popularQuestion
)

fun CampusZoneEntity.toDomain(): CampusZone = CampusZone(
    id = id,
    name = name,
    description = description,
    specialRuleNote = specialRuleNote,
    centerLat = centerLat,
    centerLng = centerLng
)

fun CampusBinEntity.toDomain(): CampusBin = CampusBin(
    id = id,
    campusId = campusId,
    buildingName = buildingName,
    floorOrSpot = floorOrSpot,
    acceptedCategories = acceptedCategories,
    latitude = latitude,
    longitude = longitude,
    note = note
)

fun FeedbackReport.toEntity(): FeedbackReportEntity = FeedbackReportEntity(
    id = id,
    scanRecordId = scanRecordId,
    itemName = itemName,
    reportedCategory = reportedCategory,
    suggestedCategory = suggestedCategory,
    comment = comment,
    campusId = campusId,
    timestampMillis = timestampMillis
)

fun FeedbackReportEntity.toDomain(): FeedbackReport = FeedbackReport(
    id = id,
    scanRecordId = scanRecordId,
    itemName = itemName,
    reportedCategory = reportedCategory,
    suggestedCategory = suggestedCategory,
    comment = comment,
    campusId = campusId,
    timestampMillis = timestampMillis
)
