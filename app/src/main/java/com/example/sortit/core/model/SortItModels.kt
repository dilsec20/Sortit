package com.example.sortit.core.model

/**
 * Core campus waste categories defined in SortIt specification.
 */
enum class WasteCategory(
    val displayName: String,
    val shortLabel: String,
    val binName: String,
    val summary: String
) {
    WET(
        displayName = "Wet / Organic",
        shortLabel = "Wet waste",
        binName = "Compost or Wet Waste Bin",
        summary = "Food scraps, tea leaves, fruit peels"
    ),
    DRY(
        displayName = "Dry Waste",
        shortLabel = "Dry waste",
        binName = "Dry Waste Bin",
        summary = "Clean paper, wrappers, tissues"
    ),
    RECYCLABLE(
        displayName = "Recyclable",
        shortLabel = "Recyclable",
        binName = "Recycling Bin (where available)",
        summary = "Clean bottles, cans, rigid plastics"
    ),
    HAZARDOUS(
        displayName = "Hazardous",
        shortLabel = "Hazardous",
        binName = "Marked Collection Point",
        summary = "Batteries, e-waste, sharps, chemicals"
    )
}

enum class ConfidenceLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromScore(score: Float): ConfidenceLevel = when {
            score >= 0.78f -> HIGH
            score >= 0.55f -> MEDIUM
            else -> LOW
        }
    }
}

enum class ScanSource {
    CAMERA,
    GALLERY,
    SAMPLE
}

data class WasteGuideItem(
    val id: String,
    val name: String,
    val category: WasteCategory,
    val keywords: List<String>,
    val generalGuidance: String,
    val campusRule: String,
    val whyThisCategory: String,
    val isPopularQuestion: Boolean = false,
    val popularQuestion: String? = null
)

data class CampusZone(
    val id: String,
    val name: String,
    val description: String,
    val specialRuleNote: String,
    val centerLat: Double,
    val centerLng: Double
)

data class CampusBin(
    val id: String,
    val campusId: String,
    val buildingName: String,
    val floorOrSpot: String,
    val acceptedCategories: List<WasteCategory>,
    val latitude: Double,
    val longitude: Double,
    val note: String
)

data class ScanRecord(
    val id: Long = 0L,
    val itemName: String,
    val category: WasteCategory,
    val confidenceScore: Float,
    val confidenceLevel: ConfidenceLevel,
    val recommendedAction: String,
    val explanation: String,
    val campusNote: String,
    val source: ScanSource,
    val imageUri: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val userConfirmed: Boolean? = null,
    val markedUnsure: Boolean = false,
    val hasFeedbackReport: Boolean = false
)

data class FeedbackReport(
    val id: Long = 0L,
    val scanRecordId: Long?,
    val itemName: String,
    val reportedCategory: WasteCategory?,
    val suggestedCategory: WasteCategory?,
    val comment: String,
    val campusId: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ClassificationResult(
    val itemName: String,
    val category: WasteCategory,
    val confidenceScore: Float,
    val confidenceLevel: ConfidenceLevel,
    val recommendedAction: String,
    val whyThisCategory: String,
    val campusRuleNote: String,
    val isLowConfidence: Boolean = confidenceLevel == ConfidenceLevel.LOW
)

data class UserPreferences(
    val selectedCampusId: String = "main_campus",
    val language: String = "English",
    val keepLocalHistory: Boolean = true,
    val onDeviceOnlyMode: Boolean = false,
    val hasSeenPrivacyNotice: Boolean = false
)

data class NearbyBinUi(
    val bin: CampusBin,
    val distanceMeters: Double?
)
