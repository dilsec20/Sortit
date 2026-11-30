package com.example.sortit.data.local

import androidx.room.TypeConverter
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.ScanSource
import com.example.sortit.core.model.WasteCategory

/**
 * Room TypeConverters for enums and string-delimited lists (CSE226 Unit IV).
 */
class SortItTypeConverters {

    @TypeConverter
    fun fromWasteCategory(category: WasteCategory?): String? = category?.name

    @TypeConverter
    fun toWasteCategory(raw: String?): WasteCategory? =
        raw?.let { name -> WasteCategory.entries.firstOrNull { it.name == name } }

    @TypeConverter
    fun fromConfidenceLevel(level: ConfidenceLevel): String = level.name

    @TypeConverter
    fun toConfidenceLevel(raw: String): ConfidenceLevel =
        ConfidenceLevel.entries.firstOrNull { it.name == raw } ?: ConfidenceLevel.LOW

    @TypeConverter
    fun fromScanSource(source: ScanSource): String = source.name

    @TypeConverter
    fun toScanSource(raw: String): ScanSource =
        ScanSource.entries.firstOrNull { it.name == raw } ?: ScanSource.CAMERA

    @TypeConverter
    fun fromStringList(values: List<String>): String =
        values.joinToString(separator = "|") { it.replace("|", " ") }

    @TypeConverter
    fun toStringList(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }

    @TypeConverter
    fun fromWasteCategoryList(categories: List<WasteCategory>): String =
        categories.joinToString(separator = ",") { it.name }

    @TypeConverter
    fun toWasteCategoryList(raw: String): List<WasteCategory> =
        if (raw.isBlank()) {
            emptyList()
        } else {
            raw.split(",").mapNotNull { token ->
                WasteCategory.entries.firstOrNull { it.name == token.trim() }
            }
        }
}
