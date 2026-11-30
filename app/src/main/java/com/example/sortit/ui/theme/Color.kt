package com.example.sortit.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.WasteCategory

val EcoGreenPrimary = Color(0xFF156B45)
val EcoGreenOnPrimary = Color(0xFFFFFFFF)
val EcoGreenPrimaryContainer = Color(0xFFA7F3C9)
val EcoGreenOnPrimaryContainer = Color(0xFF002112)

val EcoTealSecondary = Color(0xFF3E6857)
val EcoTealOnSecondary = Color(0xFFFFFFFF)
val EcoTealSecondaryContainer = Color(0xFFC1EED8)
val EcoTealOnSecondaryContainer = Color(0xFF0B2016)

val EcoAmberTertiary = Color(0xFF6B5D2F)
val EcoAmberOnTertiary = Color(0xFFFFFFFF)
val EcoAmberTertiaryContainer = Color(0xFFF5E1A7)
val EcoAmberOnTertiaryContainer = Color(0xFF231B00)

val EcoBackgroundLight = Color(0xFFF6FAF6)
val EcoSurfaceLight = Color(0xFFFBFDFB)
val EcoSurfaceVariantLight = Color(0xFFE1EAE3)
val EcoOutlineLight = Color(0xFF707973)

val EcoBackgroundDark = Color(0xFF0F1511)
val EcoSurfaceDark = Color(0xFF141C17)
val EcoSurfaceVariantDark = Color(0xFF3F4942)
val EcoOutlineDark = Color(0xFF8A938C)

// Waste category semantic colors
val WetCategoryColor = Color(0xFF15803D)
val WetCategoryContainer = Color(0xFFDCFCE7)
val DryCategoryColor = Color(0xFF334155)
val DryCategoryContainer = Color(0xFFE2E8F0)
val RecyclableCategoryColor = Color(0xFF0284C7)
val RecyclableCategoryContainer = Color(0xFFE0F2FE)
val HazardousCategoryColor = Color(0xFFDC2626)
val HazardousCategoryContainer = Color(0xFFFEE2E2)

val ConfidenceHighColor = Color(0xFF15803D)
val ConfidenceMediumColor = Color(0xFFB45309)
val ConfidenceLowColor = Color(0xFFDC2626)

data class CategoryColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color
)

fun WasteCategory.colors(): CategoryColors = when (this) {
    WasteCategory.WET -> CategoryColors(
        accent = WetCategoryColor,
        container = WetCategoryContainer,
        onContainer = Color(0xFF052E16)
    )
    WasteCategory.DRY -> CategoryColors(
        accent = DryCategoryColor,
        container = DryCategoryContainer,
        onContainer = Color(0xFF0F172A)
    )
    WasteCategory.RECYCLABLE -> CategoryColors(
        accent = RecyclableCategoryColor,
        container = RecyclableCategoryContainer,
        onContainer = Color(0xFF082F49)
    )
    WasteCategory.HAZARDOUS -> CategoryColors(
        accent = HazardousCategoryColor,
        container = HazardousCategoryContainer,
        onContainer = Color(0xFF450A0A)
    )
}

fun ConfidenceLevel.accentColor(): Color = when (this) {
    ConfidenceLevel.HIGH -> ConfidenceHighColor
    ConfidenceLevel.MEDIUM -> ConfidenceMediumColor
    ConfidenceLevel.LOW -> ConfidenceLowColor
}
