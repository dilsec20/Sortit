package com.example.sortit

import com.example.sortit.core.classifier.OnDeviceWasteClassifier
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.WasteCategory
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnDeviceWasteClassifierTest {

    private val testDispatcher = StandardTestDispatcher()
    private val classifier = OnDeviceWasteClassifier(defaultDispatcher = testDispatcher)

    @Test
    fun classifyPlasticBottle_returnsRecyclableHighConfidence() = runTest(testDispatcher) {
        val result = classifier.classify(bitmap = null, itemHint = "Plastic bottle")
        assertEquals(WasteCategory.RECYCLABLE, result.category)
        assertEquals(ConfidenceLevel.HIGH, result.confidenceLevel)
        assertFalse(result.isLowConfidence)
    }

    @Test
    fun classifyBananaPeel_returnsWetHighConfidence() = runTest(testDispatcher) {
        val result = classifier.classify(bitmap = null, itemHint = "Banana peel")
        assertEquals(WasteCategory.WET, result.category)
        assertEquals(ConfidenceLevel.HIGH, result.confidenceLevel)
    }

    @Test
    fun classifyBattery_returnsHazardousHighConfidence() = runTest(testDispatcher) {
        val result = classifier.classify(bitmap = null, itemHint = "Used battery")
        assertEquals(WasteCategory.HAZARDOUS, result.category)
        assertEquals(ConfidenceLevel.HIGH, result.confidenceLevel)
    }

    @Test
    fun classifyDisposableCup_triggersLowConfidenceRule() = runTest(testDispatcher) {
        val result = classifier.classify(bitmap = null, itemHint = "Disposable coffee cup")
        assertEquals(ConfidenceLevel.LOW, result.confidenceLevel)
        assertTrue(result.isLowConfidence)
    }

    @Test
    fun classifyNullBitmapAndNullHint_returnsLowConfidenceFallback() = runTest(testDispatcher) {
        val result = classifier.classify(bitmap = null, itemHint = null)
        assertEquals(ConfidenceLevel.LOW, result.confidenceLevel)
        assertTrue(result.isLowConfidence)
    }
}
