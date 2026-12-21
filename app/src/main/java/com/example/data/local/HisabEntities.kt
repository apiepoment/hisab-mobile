package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.astronomy.ObserverLocation

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val elevationMeters: Double,
    val utcOffsetHours: Double,
    val timezoneLabel: String,
    val isPreset: Boolean = false,
) {
    fun toDomain(): ObserverLocation = ObserverLocation(
        id = id,
        name = name,
        latitudeDeg = latitudeDeg,
        longitudeDeg = longitudeDeg,
        elevationMeters = elevationMeters,
        utcOffsetHours = utcOffsetHours,
        timezoneLabel = timezoneLabel,
    )
}

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val locationName: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val elevationMeters: Double,
    val targetYear: Int,
    val targetMonth: Int,
    val targetDay: Int,
    val sunsetTimeLabel: String,
    val moonAltitudeDeg: Double,
    val elongationDeg: Double,
    val moonAgeHours: Double,
    val illuminationPct: Double,
    val yallopQ: Double,
    val yallopZone: String,
    val odehV: Double,
    val odehZone: String,
    val neoMabimsMet: Boolean,
    val wujudulHilalMet: Boolean,
    val engineVersion: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "observation_journal")
data class ObservationJournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val observerName: String,
    val locationName: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val observedDateLabel: String,
    val skyCondition: String,
    val instrument: String,
    val visibilityStatus: String, // TERLIHAT | TIDAK_TERLIHAT | TIDAK_PASTI
    val notes: String,
    val photoUri: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "local_users",
    indices = [androidx.room.Index(value = ["email"], unique = true)],
)
data class LocalUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

