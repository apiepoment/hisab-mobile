package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY isPreset DESC, id ASC")
    fun getAll(): Flow<List<SavedLocationEntity>>

    @Query("SELECT COUNT(*) FROM saved_locations")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(location: SavedLocationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(locations: List<SavedLocationEntity>)

    @Query("DELETE FROM saved_locations WHERE id = :id AND isPreset = 0")
    suspend fun deleteCustomById(id: Long)
}

@Dao
interface CalculationHistoryDao {
    @Query("SELECT * FROM calculation_history ORDER BY createdAtMillis DESC")
    fun getAll(): Flow<List<CalculationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CalculationHistoryEntity): Long

    @Query("DELETE FROM calculation_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ObservationJournalDao {
    @Query("SELECT * FROM observation_journal ORDER BY createdAtMillis DESC")
    fun getAll(): Flow<List<ObservationJournalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ObservationJournalEntity): Long

    @Query("DELETE FROM observation_journal WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LocalUserDao {
    @Query("SELECT * FROM local_users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): LocalUserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: LocalUserEntity): Long

    @Query("UPDATE local_users SET passwordHash = :hash, passwordSalt = :salt WHERE email = :email")
    suspend fun updatePassword(email: String, hash: String, salt: String): Int
}

