package com.example.sortit.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScanRecordEntity::class,
        WasteGuideEntity::class,
        FeedbackReportEntity::class,
        CampusZoneEntity::class,
        CampusBinEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(SortItTypeConverters::class)
abstract class SortItDatabase : RoomDatabase() {
    abstract fun scanRecordDao(): ScanRecordDao
    abstract fun wasteGuideDao(): WasteGuideDao
    abstract fun feedbackReportDao(): FeedbackReportDao
    abstract fun campusDao(): CampusDao

    companion object {
        private const val DB_NAME = "sortit_campus.db"

        /**
         * Example schema migration preserved for future version upgrades (CSE226 Unit IV).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Placeholder migration demonstrating Room schema evolution strategy.
            }
        }

        @Volatile
        private var instance: SortItDatabase? = null

        fun getInstance(context: Context): SortItDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SortItDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
