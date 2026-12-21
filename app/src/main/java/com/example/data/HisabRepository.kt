package com.example.data

import com.example.data.local.CalculationHistoryDao
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.ObservationJournalDao
import com.example.data.local.ObservationJournalEntity
import com.example.data.local.SavedLocationDao
import com.example.data.local.SavedLocationEntity
import com.example.domain.astronomy.HisabReport
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.VisibilityStatus
import com.example.domain.astronomy.WorshipAndCalendarEngine
import kotlinx.coroutines.flow.Flow

class HisabRepository(
    private val locationDao: SavedLocationDao,
    private val historyDao: CalculationHistoryDao,
    private val journalDao: ObservationJournalDao,
) {
    val savedLocations: Flow<List<SavedLocationEntity>> = locationDao.getAll()
    val calculationHistory: Flow<List<CalculationHistoryEntity>> = historyDao.getAll()
    val observationJournals: Flow<List<ObservationJournalEntity>> = journalDao.getAll()

    suspend fun ensurePresetLocationsSeeded() {
        if (locationDao.count() == 0) {
            locationDao.insertAll(
                ObserverLocation.PRESET_INDONESIA.map { loc ->
                    SavedLocationEntity(
                        id = loc.id,
                        name = loc.name,
                        latitudeDeg = loc.latitudeDeg,
                        longitudeDeg = loc.longitudeDeg,
                        elevationMeters = loc.elevationMeters,
                        utcOffsetHours = loc.utcOffsetHours,
                        timezoneLabel = loc.timezoneLabel,
                        isPreset = true,
                    )
                },
            )
        }
    }

    suspend fun saveCustomLocation(location: ObserverLocation): Long =
        locationDao.insert(
            SavedLocationEntity(
                name = location.name,
                latitudeDeg = location.latitudeDeg,
                longitudeDeg = location.longitudeDeg,
                elevationMeters = location.elevationMeters,
                utcOffsetHours = location.utcOffsetHours,
                timezoneLabel = location.timezoneLabel,
                isPreset = false,
            ),
        )

    suspend fun deleteCustomLocation(id: Long) = locationDao.deleteCustomById(id)

    suspend fun saveCalculation(
        year: Int,
        month: Int,
        day: Int,
        report: HisabReport,
        title: String? = null,
    ): Long {
        val m = report.metrics
        val mabims = report.criteriaResults.firstOrNull { it.key == "neo_mabims" }
        val wujudul = report.criteriaResults.firstOrNull { it.key == "wujudul_hilal" }
        val yallop = report.criteriaResults.firstOrNull { it.key == "yallop" }
        val odeh = report.criteriaResults.firstOrNull { it.key == "odeh" }
        val sunsetStr = WorshipAndCalendarEngine.formatJdToLocalTime(
            m.sunsetJdUt,
            report.location.utcOffsetHours,
        )
        val finalTitle = title ?: "${report.location.name} • ${WorshipAndCalendarEngine.formatGregorianDate(year, month, day)}"
        return historyDao.insert(
            CalculationHistoryEntity(
                title = finalTitle,
                locationName = report.location.name,
                latitudeDeg = report.location.latitudeDeg,
                longitudeDeg = report.location.longitudeDeg,
                elevationMeters = report.location.elevationMeters,
                targetYear = year,
                targetMonth = month,
                targetDay = day,
                sunsetTimeLabel = sunsetStr,
                moonAltitudeDeg = m.moon.topocentricApparentAltDeg,
                elongationDeg = m.topocentricElongationDeg,
                moonAgeHours = m.moonAgeHours,
                illuminationPct = m.illuminationPercent,
                yallopQ = yallop?.numericScore ?: 0.0,
                yallopZone = yallop?.zoneLabel ?: "-",
                odehV = odeh?.numericScore ?: 0.0,
                odehZone = odeh?.zoneLabel ?: "-",
                neoMabimsMet = mabims?.status == VisibilityStatus.MET,
                wujudulHilalMet = wujudul?.status == VisibilityStatus.MET,
                engineVersion = m.metadata.engineVersion,
            ),
        )
    }

    suspend fun deleteHistory(id: Long) = historyDao.deleteById(id)

    suspend fun saveObservation(entry: ObservationJournalEntity): Long = journalDao.insert(entry)

    suspend fun deleteObservation(id: Long) = journalDao.deleteById(id)
}
