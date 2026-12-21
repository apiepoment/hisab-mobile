package com.example.data

import com.example.data.local.CalculationHistoryDao
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.LocalUserDao
import com.example.data.local.LocalUserEntity
import com.example.data.local.ObservationJournalDao
import com.example.data.local.ObservationJournalEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.SavedLocationDao
import com.example.data.local.SavedLocationEntity
import com.example.domain.astronomy.HisabReport
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.VisibilityStatus
import com.example.domain.astronomy.WorshipAndCalendarEngine
import kotlinx.coroutines.flow.Flow

sealed interface AuthResult {
    data class Success(val email: String, val fullName: String) : AuthResult
    data class Error(val message: String) : AuthResult
}

class HisabRepository(
    private val locationDao: SavedLocationDao,
    private val historyDao: CalculationHistoryDao,
    private val journalDao: ObservationJournalDao,
    private val userDao: LocalUserDao,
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

    suspend fun registerLocalUser(fullName: String, rawEmail: String, password: String): AuthResult {
        val email = rawEmail.trim().lowercase()
        val name = fullName.trim()
        if (name.length < 2) return AuthResult.Error("Nama lengkap minimal 2 karakter.")
        if (!email.contains("@") || !email.contains(".")) return AuthResult.Error("Format alamat email tidak valid.")
        if (password.length < 8) return AuthResult.Error("Kata sandi minimal 8 karakter.")
        if (userDao.findByEmail(email) != null) {
            return AuthResult.Error("Email sudah terdaftar di perangkat ini. Silakan masuk.")
        }
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword(password.toCharArray(), salt)
        userDao.insert(
            LocalUserEntity(
                fullName = name,
                email = email,
                passwordHash = hash,
                passwordSalt = salt,
            ),
        )
        return AuthResult.Success(email = email, fullName = name)
    }

    suspend fun loginLocalUser(rawEmail: String, password: String): AuthResult {
        val email = rawEmail.trim().lowercase()
        if (email.isBlank() || password.isBlank()) {
            return AuthResult.Error("Email dan kata sandi wajib diisi.")
        }
        val user = userDao.findByEmail(email)
            ?: return AuthResult.Error("Akun tidak ditemukan. Silakan pilih tab Daftar Baru.")
        val ok = PasswordHasher.verify(password.toCharArray(), user.passwordSalt, user.passwordHash)
        if (!ok) return AuthResult.Error("Kata sandi tidak sesuai.")
        return AuthResult.Success(email = user.email, fullName = user.fullName)
    }

    suspend fun resetLocalPassword(rawEmail: String, newPassword: String): AuthResult {
        val email = rawEmail.trim().lowercase()
        if (!email.contains("@") || !email.contains(".")) {
            return AuthResult.Error("Masukkan alamat email yang valid.")
        }
        if (newPassword.length < 8) {
            return AuthResult.Error("Kata sandi baru minimal 8 karakter.")
        }
        val user = userDao.findByEmail(email)
            ?: return AuthResult.Error("Akun dengan email tersebut belum terdaftar di perangkat ini.")
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword(newPassword.toCharArray(), salt)
        userDao.updatePassword(email, hash, salt)
        return AuthResult.Success(email = user.email, fullName = user.fullName)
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
