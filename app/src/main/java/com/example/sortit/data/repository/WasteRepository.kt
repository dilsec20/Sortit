package com.example.sortit.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.sortit.core.classifier.WasteClassifier
import com.example.sortit.core.model.CampusBin
import com.example.sortit.core.model.CampusZone
import com.example.sortit.core.model.ClassificationResult
import com.example.sortit.core.model.FeedbackReport
import com.example.sortit.core.model.ScanRecord
import com.example.sortit.core.model.ScanSource
import com.example.sortit.core.model.UserPreferences
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.core.model.WasteGuideItem
import com.example.sortit.core.util.SortItLogger
import com.example.sortit.data.local.SortItDataStore
import com.example.sortit.data.local.SortItDatabase
import com.example.sortit.data.local.toDomain
import com.example.sortit.data.local.toEntity
import com.example.sortit.data.seed.CampusSeedData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Single Source of Truth repository uniting Room persistence, DataStore preferences, and WasteClassifier
 * (CSE226 Units III & IV).
 */
class WasteRepository(
    private val database: SortItDatabase,
    private val dataStore: SortItDataStore,
    private val classifier: WasteClassifier,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val scanDao = database.scanRecordDao()
    private val guideDao = database.wasteGuideDao()
    private val feedbackDao = database.feedbackReportDao()
    private val campusDao = database.campusDao()

    val preferencesFlow: Flow<UserPreferences> = dataStore.preferencesFlow

    val scanHistoryFlow: Flow<List<ScanRecord>> =
        scanDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    val latestScanFlow: Flow<ScanRecord?> =
        scanDao.observeLatest().map { it?.toDomain() }

    val campusZonesFlow: Flow<List<CampusZone>> =
        campusDao.observeZones().map { zones -> zones.map { it.toDomain() } }

    val allBinsFlow: Flow<List<CampusBin>> =
        campusDao.observeAllBins().map { bins -> bins.map { it.toDomain() } }

    val feedbackReportsFlow: Flow<List<FeedbackReport>> =
        feedbackDao.observeAll().map { reports -> reports.map { it.toDomain() } }

    fun observeScanById(id: Long): Flow<ScanRecord?> =
        scanDao.observeById(id).map { it?.toDomain() }

    fun observeGuideItems(query: String): Flow<List<WasteGuideItem>> {
        val trimmed = query.trim()
        val sourceFlow = if (trimmed.isBlank()) {
            guideDao.observeAll()
        } else {
            guideDao.search(trimmed)
        }
        return sourceFlow.map { list -> list.map { it.toDomain() } }
    }

    fun observeBinsForCampus(campusId: String): Flow<List<CampusBin>> =
        campusDao.observeBinsForCampus(campusId).map { bins -> bins.map { it.toDomain() } }

    suspend fun ensureOfflineDataSeeded() = withContext(ioDispatcher) {
        if (campusDao.zoneCount() == 0) {
            SortItLogger.i(TAG, "Seeding offline campus zones and bin coordinates into Room")
            campusDao.insertZones(CampusSeedData.campusZones)
            campusDao.insertBins(CampusSeedData.campusBins)
        }
        if (guideDao.count() == 0) {
            SortItLogger.i(TAG, "Seeding offline waste guide items into Room")
            guideDao.insertAll(CampusSeedData.wasteGuideItems)
        }
        if (scanDao.count() == 0) {
            SortItLogger.i(TAG, "Seeding initial sample history items")
            scanDao.insertAll(CampusSeedData.initialSampleHistory(System.currentTimeMillis()))
        }
    }

    suspend fun classifyAndSaveScan(
        bitmap: Bitmap?,
        itemHint: String?,
        source: ScanSource,
        imageUri: String? = null
    ): Long = withContext(ioDispatcher) {
        val prefs = dataStore.preferencesFlow.first()
        val zones = campusDao.observeZones().first()
        val selectedZone = zones.firstOrNull { it.id == prefs.selectedCampusId }
        val campusRuleNote = selectedZone?.let { "${it.name}: ${it.specialRuleNote}" }
            ?: "Follow marked campus sorting bins."

        val result: ClassificationResult = classifier.classify(
            bitmap = bitmap,
            itemHint = itemHint,
            campusRuleNote = campusRuleNote,
            allowRemoteAi = !prefs.onDeviceOnlyMode
        )

        val record = ScanRecord(
            itemName = result.itemName,
            category = result.category,
            confidenceScore = result.confidenceScore,
            confidenceLevel = result.confidenceLevel,
            recommendedAction = result.recommendedAction,
            explanation = result.whyThisCategory,
            campusNote = result.campusRuleNote,
            source = source,
            imageUri = imageUri,
            timestampMillis = System.currentTimeMillis()
        )

        val insertedId = scanDao.insert(record.toEntity())
        SortItLogger.d(TAG, "Saved scan record #$insertedId (${record.itemName})")
        insertedId
    }

    suspend fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(ioDispatcher) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeStream(stream, null, options)
            }
        }.onFailure {
            SortItLogger.e(TAG, "Failed decoding image Uri: $uri", it)
        }.getOrNull()
    }

    suspend fun confirmScanResult(scanId: Long, confirmed: Boolean) = withContext(ioDispatcher) {
        scanDao.updateConfirmation(id = scanId, confirmed = confirmed, unsure = false)
    }

    suspend fun markScanUnsure(scanId: Long) = withContext(ioDispatcher) {
        scanDao.updateConfirmation(id = scanId, confirmed = false, unsure = true)
    }

    suspend fun submitFeedback(
        scanRecordId: Long?,
        itemName: String,
        reportedCategory: WasteCategory?,
        suggestedCategory: WasteCategory?,
        comment: String
    ) = withContext(ioDispatcher) {
        val prefs = dataStore.preferencesFlow.first()
        val report = FeedbackReport(
            scanRecordId = scanRecordId,
            itemName = itemName,
            reportedCategory = reportedCategory,
            suggestedCategory = suggestedCategory,
            comment = comment.trim(),
            campusId = prefs.selectedCampusId,
            timestampMillis = System.currentTimeMillis()
        )
        feedbackDao.insert(report.toEntity())
        if (scanRecordId != null) {
            scanDao.markFeedbackReported(scanRecordId)
        }
        SortItLogger.i(TAG, "Submitted feedback report for '$itemName'")
    }

    suspend fun deleteScanRecord(id: Long) = withContext(ioDispatcher) {
        scanDao.deleteById(id)
    }

    suspend fun clearScanHistory() = withContext(ioDispatcher) {
        scanDao.deleteAll()
    }

    suspend fun setSelectedCampus(campusId: String) = dataStore.setSelectedCampus(campusId)
    suspend fun setLanguage(language: String) = dataStore.setLanguage(language)
    suspend fun setKeepLocalHistory(enabled: Boolean) = dataStore.setKeepLocalHistory(enabled)
    suspend fun setOnDeviceOnlyMode(enabled: Boolean) = dataStore.setOnDeviceOnlyMode(enabled)
    suspend fun markPrivacyNoticeSeen() = dataStore.markPrivacyNoticeSeen()

    companion object {
        private const val TAG = "WasteRepository"
    }
}
