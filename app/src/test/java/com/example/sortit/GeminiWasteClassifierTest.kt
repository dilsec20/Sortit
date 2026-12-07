package com.example.sortit

import com.example.sortit.core.classifier.GeminiWasteClassifier
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.WasteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiWasteClassifierTest {

    @Test
    fun extractCandidateText_parsesValidResponse() {
        val raw = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"itemName\":\"PET bottle\",\"category\":\"RECYCLABLE\",\"confidenceScore\":0.94,\"recommendedAction\":\"Empty and recycle\",\"whyThisCategory\":\"Clear PET plastic.\"}"
                  }]
                }
              }]
            }
        """.trimIndent()
        val text = GeminiWasteClassifier.extractCandidateText(raw)
        assertNotNull(text)

        val result = GeminiWasteClassifier.parseClassificationJson(text!!, "Main Campus")
        assertNotNull(result)
        assertEquals("PET bottle", result?.itemName)
        assertEquals(WasteCategory.RECYCLABLE, result?.category)
        assertEquals(ConfidenceLevel.HIGH, result?.confidenceLevel)
    }

    @Test
    fun parseClassificationJson_stripsMarkdownFencesAndEnforcesLowConfidence() {
        val raw = """
            ```json
            {
              "itemName": "Lined cup",
              "category": "DRY",
              "confidenceScore": 0.42,
              "recommendedAction": "Check campus guide",
              "whyThisCategory": "Ambiguous lining"
            }
            ```
        """.trimIndent()

        val result = GeminiWasteClassifier.parseClassificationJson(raw, "Cafeteria")
        assertNotNull(result)
        assertEquals(WasteCategory.DRY, result?.category)
        assertEquals(ConfidenceLevel.LOW, result?.confidenceLevel)
        assertTrue(result!!.isLowConfidence)
    }

    @Test
    fun parseClassificationJson_returnsNullOnMalformedJson() {
        assertNull(GeminiWasteClassifier.parseClassificationJson("not json", "Campus"))
    }
}
