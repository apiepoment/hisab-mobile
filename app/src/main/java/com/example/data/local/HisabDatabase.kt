package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedLocationEntity::class,
        CalculationHistoryEntity::class,
        ObservationJournalEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun savedLocationDao(): SavedLocationDao
    abstract fun calculationHistoryDao(): CalculationHistoryDao
    abstract fun observationJournalDao(): ObservationJournalDao

    companion object {
        @Volatile
        private var INSTANCE: HisabDatabase? = null

        fun getInstance(context: Context): HisabDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabDatabase::class.java,
                    "hisab_mobile.db",
                ).build().also { INSTANCE = it }
            }
    }
}
