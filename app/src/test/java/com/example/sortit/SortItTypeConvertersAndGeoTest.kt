package com.example.sortit

import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.ScanSource
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.util.GeoUtils
import com.example.sortit.data.local.SortItTypeConverters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SortItTypeConvertersAndGeoTest {

    private val converters = SortItTypeConverters()

    @Test
    fun wasteCategoryList_roundTripsCleanly() {
        val input = listOf(WasteCategory.WET, WasteCategory.RECYCLABLE, WasteCategory.HAZARDOUS)
        val serialized = converters.fromWasteCategoryList(input)
        val restored = converters.toWasteCategoryList(serialized)
        assertEquals(input, restored)
    }

    @Test
    fun enumsAndStringLists_roundTripCleanly() {
        assertEquals(ConfidenceLevel.MEDIUM, converters.toConfidenceLevel(converters.fromConfidenceLevel(ConfidenceLevel.MEDIUM)))
        assertEquals(ScanSource.GALLERY, converters.toScanSource(converters.fromScanSource(ScanSource.GALLERY)))
        val keywords = listOf("cup", "coffee", "paper")
        assertEquals(keywords, converters.toStringList(converters.fromStringList(keywords)))
    }

    @Test
    fun geoDistance_computesReasonableCampusMeters() {
        val meters = GeoUtils.distanceMeters(31.2554, 75.7049, 31.2563, 75.7062)
        assertTrue("Expected distance between 100m and 250m, got $meters", meters in 100.0..250.0)
        assertEquals("145 m away", GeoUtils.formatDistance(145.4))
        assertEquals("1.2 km away", GeoUtils.formatDistance(1240.0))
    }
}
