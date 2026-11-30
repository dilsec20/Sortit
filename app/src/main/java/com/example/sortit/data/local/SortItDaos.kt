package com.example.sortit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanRecordDao {
    @Query("SELECT * FROM scan_records ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<ScanRecordEntity>>

    @Query("SELECT * FROM scan_records ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatest(): Flow<ScanRecordEntity?>

    @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ScanRecordEntity?>

    @Query("SELECT * FROM scan_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScanRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ScanRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<ScanRecordEntity>)

    @Update
    suspend fun update(record: ScanRecordEntity)

    @Query("UPDATE scan_records SET userConfirmed = :confirmed, markedUnsure = :unsure WHERE id = :id")
    suspend fun updateConfirmation(id: Long, confirmed: Boolean?, unsure: Boolean)

    @Query("UPDATE scan_records SET hasFeedbackReport = 1 WHERE id = :id")
    suspend fun markFeedbackReported(id: Long)

    @Query("DELETE FROM scan_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_records")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM scan_records")
    suspend fun count(): Int
}

@Dao
interface WasteGuideDao {
    @Query("SELECT * FROM waste_guide_items ORDER BY isPopularQuestion DESC, name ASC")
    fun observeAll(): Flow<List<WasteGuideEntity>>

    @Query(
        """
        SELECT * FROM waste_guide_items 
        WHERE name LIKE '%' || :query || '%' 
           OR keywords LIKE '%' || :query || '%'
           OR generalGuidance LIKE '%' || :query || '%'
        ORDER BY isPopularQuestion DESC, name ASC
        """
    )
    fun search(query: String): Flow<List<WasteGuideEntity>>

    @Query("SELECT * FROM waste_guide_items")
    suspend fun getAllOnce(): List<WasteGuideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WasteGuideEntity>)

    @Query("SELECT COUNT(*) FROM waste_guide_items")
    suspend fun count(): Int
}

@Dao
interface FeedbackReportDao {
    @Query("SELECT * FROM feedback_reports ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<FeedbackReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: FeedbackReportEntity): Long
}

@Dao
interface CampusDao {
    @Query("SELECT * FROM campus_zones ORDER BY name ASC")
    fun observeZones(): Flow<List<CampusZoneEntity>>

    @Transaction
    @Query("SELECT * FROM campus_zones WHERE id = :campusId LIMIT 1")
    fun observeZoneWithBins(campusId: String): Flow<CampusZoneWithBins?>

    @Query("SELECT * FROM campus_bins WHERE campusId = :campusId ORDER BY buildingName ASC")
    fun observeBinsForCampus(campusId: String): Flow<List<CampusBinEntity>>

    @Query("SELECT * FROM campus_bins ORDER BY buildingName ASC")
    fun observeAllBins(): Flow<List<CampusBinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZones(zones: List<CampusZoneEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBins(bins: List<CampusBinEntity>)

    @Query("SELECT COUNT(*) FROM campus_zones")
    suspend fun zoneCount(): Int
}
