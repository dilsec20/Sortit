package com.example.sortit.core.classifier

import android.graphics.Bitmap
import android.graphics.Color
import com.example.sortit.core.model.ClassificationResult
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.util.SortItLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Contract for waste item classification (supports on-device heuristics, TFLite, or REST API swap).
 */
interface WasteClassifier {
    suspend fun classify(
        bitmap: Bitmap?,
        itemHint: String? = null,
        campusRuleNote: String = "",
        allowRemoteAi: Boolean = true
    ): ClassificationResult
}

/**
 * On-device heuristic waste classifier running on Dispatchers.Default with cancellation & timeout safety.
 * Demonstrates Coroutines, Dispatchers, and uncertainty-aware classification from the SortIt proposal.
 */
class OnDeviceWasteClassifier(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : WasteClassifier {

    override suspend fun classify(
        bitmap: Bitmap?,
        itemHint: String?,
        campusRuleNote: String,
        allowRemoteAi: Boolean
    ): ClassificationResult = withContext(defaultDispatcher) {
        SortItLogger.d(TAG, "Starting classification (hasBitmap=${bitmap != null}, hint=$itemHint)")

        // Small simulated inference window that respects coroutine cancellation and timeout.
        val result = withTimeoutOrNull(4_000L) {
            delay(350L)
            if (!itemHint.isNullOrBlank()) {
                classifyByHint(itemHint.trim(), campusRuleNote)
            } else if (bitmap != null) {
                classifyByImageFeatures(bitmap, campusRuleNote)
            } else {
                uncertainResult("Unidentified item", campusRuleNote)
            }
        } ?: uncertainResult(itemHint ?: "Timed-out scan", campusRuleNote)

        SortItLogger.i(
            TAG,
            "Classified '${result.itemName}' -> ${result.category.name} (${result.confidenceLevel.label}, ${result.confidenceScore})"
        )
        result
    }

    internal fun classifyByHint(hint: String, campusRuleNote: String): ClassificationResult {
        val normalized = hint.lowercase()
        val ruleNote = campusRuleNote.ifBlank { "Follow the nearest campus sorting station labels." }

        return when {
            containsAny(normalized, listOf("bottle", "pet", "can", "soda", "tin", "jar")) -> {
                val isBottle = normalized.contains("bottle") || normalized.contains("pet")
                ClassificationResult(
                    itemName = if (isBottle) "Clean plastic bottle" else "Aluminum beverage can",
                    category = WasteCategory.RECYCLABLE,
                    confidenceScore = 0.90f,
                    confidenceLevel = ConfidenceLevel.HIGH,
                    recommendedAction = "Empty any liquid first. Place in the marked recycling bin if campus rules accept this item.",
                    whyThisCategory = if (isBottle) {
                        "Clear rigid PET bottle contours and clean surface match campus recyclable plastics."
                    } else {
                        "Reflective cylindrical metal container matches recyclable aluminum cans."
                    },
                    campusRuleNote = ruleNote
                )
            }
            containsAny(normalized, listOf("banana", "peel", "apple", "food", "tea", "coffee ground", "orange", "organic")) -> {
                ClassificationResult(
                    itemName = hint.replaceFirstChar { it.uppercase() },
                    category = WasteCategory.WET,
                    confidenceScore = 0.86f,
                    confidenceLevel = ConfidenceLevel.HIGH,
                    recommendedAction = "Drop directly into the green Compost / Wet waste bin without plastic bags.",
                    whyThisCategory = "Biodegradable organic food matter breaks down cleanly in campus compost bins.",
                    campusRuleNote = ruleNote
                )
            }
            containsAny(normalized, listOf("battery", "charger", "cable", "earphone", "phone", "sharp", "e-waste", "bulb")) -> {
                ClassificationResult(
                    itemName = hint.replaceFirstChar { it.uppercase() },
                    category = WasteCategory.HAZARDOUS,
                    confidenceScore = 0.88f,
                    confidenceLevel = ConfidenceLevel.HIGH,
                    recommendedAction = "Do NOT place in regular bins. Take this item to the marked Hazardous collection point.",
                    whyThisCategory = "Electronics, batteries, and sharps pose fire, chemical, or injury hazards in regular waste.",
                    campusRuleNote = ruleNote
                )
            }
            containsAny(normalized, listOf("cup", "coffee cup", "lined", "mixed", "mystery", "unknown", "blurry")) -> {
                // Intentionally triggers Low/Medium confidence for ambiguous lined cups or uncertain items
                val isCup = normalized.contains("cup")
                ClassificationResult(
                    itemName = if (isCup) "Disposable coffee cup" else "Uncertain waste item",
                    category = WasteCategory.DRY,
                    confidenceScore = if (isCup) 0.51f else 0.42f,
                    confidenceLevel = ConfidenceLevel.LOW,
                    recommendedAction = if (isCup) {
                        "Check if the cup has a plastic lining. Pour out liquid, recycle a clean lid, and check the campus guide before binning."
                    } else {
                        "Confidence is low. Please inspect the Waste Guide or choose \"I'm not sure\" rather than guessing."
                    },
                    whyThisCategory = if (isCup) {
                        "Paper cups look recyclable but often contain a thin plastic lining that belongs in Dry Waste."
                    } else {
                        "Mixed materials or poor lighting prevented a confident match."
                    },
                    campusRuleNote = ruleNote
                )
            }
            containsAny(normalized, listOf("wrapper", "paper", "cardboard", "napkin", "tissue", "packet", "chip")) -> {
                ClassificationResult(
                    itemName = hint.replaceFirstChar { it.uppercase() },
                    category = WasteCategory.DRY,
                    confidenceScore = 0.81f,
                    confidenceLevel = ConfidenceLevel.HIGH,
                    recommendedAction = "Ensure no food or liquid remains, then place in the Dry waste bin.",
                    whyThisCategory = "Clean paper and multi-layer snack wrappers belong in Dry Waste on campus.",
                    campusRuleNote = ruleNote
                )
            }
            else -> uncertainResult(hint.replaceFirstChar { it.uppercase() }, ruleNote)
        }
    }

    internal fun classifyByImageFeatures(bitmap: Bitmap, campusRuleNote: String): ClassificationResult {
        val sample = sampleImageStats(bitmap)
        val ruleNote = campusRuleNote.ifBlank { "Check local campus bin labels before disposal." }

        return when {
            // Very dark / underexposed frame -> low confidence safety fallback
            sample.avgBrightness < 0.22f -> ClassificationResult(
                itemName = "Low-light captured item",
                category = WasteCategory.DRY,
                confidenceScore = 0.44f,
                confidenceLevel = ConfidenceLevel.LOW,
                recommendedAction = "Lighting is too dim for a reliable check. Retake in good light, check the Waste Guide, or tap \"I'm not sure\".",
                whyThisCategory = "Low frame brightness limits surface material detection; possible dark electronics or wrapper.",
                campusRuleNote = ruleNote
            )
            // Cool blue/cyan bright tones -> likely bottle/can
            sample.coolRatio > 0.40f && sample.avgBrightness > 0.48f -> ClassificationResult(
                itemName = "Plastic bottle or beverage container",
                category = WasteCategory.RECYCLABLE,
                confidenceScore = 0.82f,
                confidenceLevel = ConfidenceLevel.HIGH,
                recommendedAction = "Empty any liquid first. Place in the marked recycling bin if campus rules accept this container.",
                whyThisCategory = "Cool translucent highlights and bright surface profile match clean bottles or cans.",
                campusRuleNote = ruleNote
            )
            // Warm organic yellow/green/brown tones -> food/wet waste
            sample.warmOrganicRatio > 0.42f -> ClassificationResult(
                itemName = "Organic / food waste item",
                category = WasteCategory.WET,
                confidenceScore = 0.79f,
                confidenceLevel = ConfidenceLevel.HIGH,
                recommendedAction = "Remove any plastic wrapping and place in the green Wet / Organic compost bin.",
                whyThisCategory = "Warm organic hues and natural texture variance indicate biodegradable food waste.",
                campusRuleNote = ruleNote
            )
            // High bright neutral -> clean paper / dry wrapper
            sample.avgSaturation < 0.18f && sample.avgBrightness > 0.62f -> ClassificationResult(
                itemName = "Paper or dry packaging",
                category = WasteCategory.DRY,
                confidenceScore = 0.68f,
                confidenceLevel = ConfidenceLevel.MEDIUM,
                recommendedAction = "Keep clean and dry, then place in the Dry waste bin (check if clean office paper can be recycled).",
                whyThisCategory = "High-brightness neutral tones resemble clean paper, cardboard, or light packaging.",
                campusRuleNote = ruleNote
            )
            else -> uncertainResult("Captured waste item", ruleNote)
        }
    }

    private fun uncertainResult(itemName: String, campusRuleNote: String): ClassificationResult {
        return ClassificationResult(
            itemName = itemName,
            category = WasteCategory.DRY,
            confidenceScore = 0.46f,
            confidenceLevel = ConfidenceLevel.LOW,
            recommendedAction = "Confidence is low. Check the Waste Guide or choose \"I'm not sure\" instead of risking bin contamination.",
            whyThisCategory = "Visual features overlap multiple categories (e.g., mixed packaging vs soiled recyclable).",
            campusRuleNote = campusRuleNote.ifBlank { "Ask campus staff or check the Waste Guide for mixed items." }
        )
    }

    private fun sampleImageStats(bitmap: Bitmap): ImageStats {
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        var count = 0
        var brightnessSum = 0f
        var saturationSum = 0f
        var coolCount = 0
        var organicCount = 0

        val hsv = FloatArray(3)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                Color.colorToHSV(pixel, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val valB = hsv[2]
                brightnessSum += valB
                saturationSum += sat
                if (sat > 0.15f && hue in 165f..255f) coolCount++
                if (sat > 0.20f && (hue in 20f..140f)) organicCount++
                count++
                x += stepX
            }
            y += stepY
        }

        val safeCount = count.coerceAtLeast(1)
        return ImageStats(
            avgBrightness = brightnessSum / safeCount,
            avgSaturation = saturationSum / safeCount,
            coolRatio = coolCount.toFloat() / safeCount,
            warmOrganicRatio = organicCount.toFloat() / safeCount
        )
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }

    private data class ImageStats(
        val avgBrightness: Float,
        val avgSaturation: Float,
        val coolRatio: Float,
        val warmOrganicRatio: Float
    )

    companion object {
        private const val TAG = "Classifier"

        fun scoreFromFeatures(
            brightness: Float,
            saturation: Float,
            coolRatio: Float
        ): ConfidenceLevel {
            val score = when {
                brightness < 0.22f -> 0.44f
                coolRatio > 0.40f && brightness > 0.48f -> 0.82f
                saturation < 0.18f && brightness > 0.62f -> 0.68f
                else -> 0.46f + abs(saturation - 0.5f) * 0.1f
            }
            return ConfidenceLevel.fromScore(score)
        }
    }
}
