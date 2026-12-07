package com.example.sortit.core.classifier

import android.graphics.Bitmap
import android.util.Base64
import com.example.sortit.core.model.ClassificationResult
import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.util.SortItLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Gemini Vision classifier backed by the Gemini Developer REST API (`generativelanguage.googleapis.com`).
 * Uses structured JSON output and falls back gracefully if the device is offline or an API call fails.
 */
class GeminiWasteClassifier(
    private val apiKey: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val modelCandidates: List<String> = listOf(
        "gemini-3-flash-preview",
        "gemini-3.1-flash-lite-preview"
    )
) {

    suspend fun classifyBitmap(
        bitmap: Bitmap,
        itemHint: String?,
        campusRuleNote: String
    ): ClassificationResult? = withContext(ioDispatcher) {
        if (apiKey.isBlank()) return@withContext null

        val jpegBase64 = encodeScaledJpegBase64(bitmap)
        val prompt = buildPrompt(itemHint, campusRuleNote)

        for (model in modelCandidates) {
            val parsed = withTimeoutOrNull(15_000L) {
                callGeminiModel(model, prompt, jpegBase64, campusRuleNote)
            }
            if (parsed != null) {
                SortItLogger.i(
                    TAG,
                    "Gemini ($model) classified '${parsed.itemName}' -> ${parsed.category} (${parsed.confidenceScore})"
                )
                return@withContext parsed
            }
        }
        null
    }

    private fun callGeminiModel(
        model: String,
        prompt: String,
        jpegBase64: String,
        campusRuleNote: String
    ): ClassificationResult? {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 14_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        return try {
            val payload = buildRequestPayload(prompt, jpegBase64)
            conn.outputStream.use { os ->
                os.write(payload.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                SortItLogger.w(TAG, "Gemini $model HTTP $code: ${responseText.take(240)}")
                return null
            }
            extractCandidateText(responseText)?.let { text ->
                parseClassificationJson(text, campusRuleNote)
            }
        } catch (e: Exception) {
            SortItLogger.w(TAG, "Gemini $model request failed: ${e.message}")
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun encodeScaledJpegBase64(bitmap: Bitmap): String {
        val maxDim = 768
        val scale = minOf(
            1f,
            maxDim.toFloat() / bitmap.width.coerceAtLeast(1),
            maxDim.toFloat() / bitmap.height.coerceAtLeast(1)
        )
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun buildPrompt(itemHint: String?, campusRuleNote: String): String {
        val hintLine = if (!itemHint.isNullOrBlank()) "User hint: $itemHint.\n" else ""
        val campusLine = if (campusRuleNote.isNotBlank()) "Campus rules: $campusRuleNote\n" else ""
        return """
            Identify the primary waste item in this photo for a campus waste segregation app.
            ${hintLine}${campusLine}
            Choose exactly one category from:
            - WET (food scraps, fruit peels, tea leaves, organic compostables)
            - DRY (clean paper, cardboard, snack wrappers, plastic-lined coffee cups)
            - RECYCLABLE (clean empty plastic bottles, aluminum cans, glass jars)
            - HAZARDOUS (batteries, chargers, cables, e-waste, sharps, chemicals)

            If the image is blurry, dark, ambiguous, or contains no clear waste item, set confidenceScore below 0.50 and advise checking the guide.
            Return ONLY valid JSON with these exact keys:
            {
              "itemName": "short item name",
              "category": "WET|DRY|RECYCLABLE|HAZARDOUS",
              "confidenceScore": 0.0 to 1.0,
              "recommendedAction": "1-2 short actionable disposal sentences",
              "whyThisCategory": "1 short explanation sentence"
            }
        """.trimIndent()
    }

    private fun buildRequestPayload(prompt: String, jpegBase64: String): String {
        val textPart = JSONObject().put("text", prompt)
        val imagePart = JSONObject().put(
            "inlineData",
            JSONObject()
                .put("mimeType", "image/jpeg")
                .put("data", jpegBase64)
        )
        val content = JSONObject()
            .put("role", "user")
            .put("parts", JSONArray().put(textPart).put(imagePart))
        val generationConfig = JSONObject()
            .put("temperature", 0.2)
            .put("responseMimeType", "application/json")
        return JSONObject()
            .put("contents", JSONArray().put(content))
            .put("generationConfig", generationConfig)
            .toString()
    }

    companion object {
        private const val TAG = "GeminiClassifier"

        internal fun extractCandidateText(rawResponseJson: String): String? {
            return runCatching {
                val root = JSONObject(rawResponseJson)
                val candidates = root.optJSONArray("candidates") ?: return null
                if (candidates.length() == 0) return null
                val parts = candidates.getJSONObject(0)
                    .optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: return null
                if (parts.length() == 0) return null
                parts.getJSONObject(0).optString("text").takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        internal fun parseClassificationJson(
            rawModelText: String,
            campusRuleNote: String
        ): ClassificationResult? {
            return runCatching {
                val cleaned = rawModelText.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val json = JSONObject(cleaned)
                val itemName = json.optString("itemName", "Scanned waste item")
                    .ifBlank { "Scanned waste item" }
                val rawCategory = json.optString("category", "DRY").trim().uppercase()
                val category = WasteCategory.entries.firstOrNull { it.name == rawCategory }
                    ?: WasteCategory.DRY
                val score = json.optDouble("confidenceScore", 0.5)
                    .toFloat()
                    .coerceIn(0f, 1f)
                val level = ConfidenceLevel.fromScore(score)
                val recommended = json.optString("recommendedAction", "")
                    .ifBlank { "Place in the ${category.binName}." }
                val why = json.optString("whyThisCategory", "")
                    .ifBlank { "Classified by Gemini Vision based on item material and campus rules." }

                ClassificationResult(
                    itemName = itemName,
                    category = category,
                    confidenceScore = score,
                    confidenceLevel = level,
                    recommendedAction = recommended,
                    whyThisCategory = why,
                    campusRuleNote = campusRuleNote.ifBlank { "Follow marked campus sorting bins." }
                )
            }.onFailure {
                SortItLogger.w(TAG, "Failed parsing Gemini JSON: ${it.message}")
            }.getOrNull()
        }
    }
}

/**
 * Routes real photo scans to Gemini Vision AI when allowed and configured,
 * with automatic fallback to the offline heuristic classifier.
 */
class HybridWasteClassifier(
    private val geminiClassifier: GeminiWasteClassifier,
    private val onDeviceFallback: OnDeviceWasteClassifier = OnDeviceWasteClassifier()
) : WasteClassifier {

    override suspend fun classify(
        bitmap: Bitmap?,
        itemHint: String?,
        campusRuleNote: String,
        allowRemoteAi: Boolean
    ): ClassificationResult {
        if (allowRemoteAi && bitmap != null) {
            val geminiResult = geminiClassifier.classifyBitmap(
                bitmap = bitmap,
                itemHint = itemHint,
                campusRuleNote = campusRuleNote
            )
            if (geminiResult != null) {
                return geminiResult
            }
            SortItLogger.i("HybridClassifier", "Falling back to on-device classifier")
        }
        return onDeviceFallback.classify(
            bitmap = bitmap,
            itemHint = itemHint,
            campusRuleNote = campusRuleNote,
            allowRemoteAi = false
        )
    }
}
