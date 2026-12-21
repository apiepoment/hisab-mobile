package com.example.domain.astronomy

import com.example.domain.astronomy.TimeScale.DEG_TO_RAD
import com.example.domain.astronomy.TimeScale.RAD_TO_DEG
import com.example.domain.astronomy.TimeScale.normalizeDeg
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PrayerMethod(
    val label: String,
    val fajrAngleDeg: Double,
    val ishaAngleDeg: Double,
    val ihtiyathMin: Int,
) {
    KEMENAG("Kemenag RI (20° / 18°)", 20.0, 18.0, 2),
    MUHAMMADIYAH("Muhammadiyah (18° / 18°)", 18.0, 18.0, 2),
    MWL("MWL (18° / 17°)", 18.0, 17.0, 0),
    EGYPT("Egyptian (19.5° / 17.5°)", 19.5, 17.5, 0),
}

/**
 * Astronomical Prayer Times, Qibla Bearing & Distance, Rashdul Qiblat,
 * and Hijri Calendar Converter (Tabular Umm al-Qura/Kuwaiti + Indonesian events).
 */
object WorshipAndCalendarEngine {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206
    private const val EARTH_MEAN_RADIUS_KM = 6371.0088

    val HIJRI_MONTHS_ID = listOf(
        "Muharram",
        "Safar",
        "Rabiul Awal",
        "Rabiul Akhir",
        "Jumadil Awal",
        "Jumadil Akhir",
        "Rajab",
        "Syakban",
        "Ramadhan",
        "Syawal",
        "Zulkaidah",
        "Zulhijah",
    )

    val GREGORIAN_MONTHS_ID = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )

    /**
     * Calculates accurate astronomical prayer times in local decimal hours.
     */
    fun calculatePrayerTimes(
        year: Int,
        month: Int,
        day: Int,
        observer: ObserverLocation,
        method: PrayerMethod = PrayerMethod.KEMENAG,
        isHanafiAsr: Boolean = false,
    ): PrayerTimesResult {
        val jdNoonUt = TimeScale.toJulianDate(year, month, day, 12.0 - observer.utcOffsetHours)
        val (decDeg, eqTimeMin) = EphemerisEngine.sunDeclinationAndEqTime(jdNoonUt)
        val transitLocal = 12.0 + observer.utcOffsetHours - observer.longitudeDeg / 15.0 - eqTimeMin / 60.0

        val latRad = observer.latitudeDeg * DEG_TO_RAD
        val decRad = decDeg * DEG_TO_RAD
        val dip = EphemerisEngine.horizonDipDeg(observer.elevationMeters)

        fun hourAngleForAlt(altDeg: Double): Double? {
            val cosH = (sin(altDeg * DEG_TO_RAD) - sin(latRad) * sin(decRad)) /
                (cos(latRad) * cos(decRad))
            if (cosH < -1.0 || cosH > 1.0) return null
            return acos(cosH) * RAD_TO_DEG / 15.0
        }

        val i = method.ihtiyathMin / 60.0
        val fajrHa = hourAngleForAlt(-method.fajrAngleDeg)
        val sunriseHa = hourAngleForAlt(-0.8333 - dip)
        val dhuhaHa = hourAngleForAlt(4.5)
        val asrShadowFactor = if (isHanafiAsr) 2.0 else 1.0
        val asrAltDeg = atan(1.0 / (asrShadowFactor + tan(abs(latRad - decRad)))) * RAD_TO_DEG
        val asrHa = hourAngleForAlt(asrAltDeg)
        val ishaHa = hourAngleForAlt(-method.ishaAngleDeg)

        val fajr = fajrHa?.let { transitLocal - it + i }
        val imsak = fajr?.let { it - 10.0 / 60.0 }
        val sunrise = sunriseHa?.let { transitLocal - it }
        val dhuha = dhuhaHa?.let { transitLocal - it + i }
        val dhuhr = transitLocal + i
        val asr = asrHa?.let { transitLocal + it + i }
        val maghrib = sunriseHa?.let { transitLocal + it + i }
        val isha = ishaHa?.let { transitLocal + it + i }

        return PrayerTimesResult(
            imsak = imsak,
            fajr = fajr,
            sunrise = sunrise,
            dhuha = dhuha,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha,
            methodName = method.label,
            ihtiyathMinutes = method.ihtiyathMin,
        )
    }

    /**
     * Great-circle Qibla bearing (clockwise from True North) and distance to Ka'bah.
     */
    fun calculateQibla(observer: ObserverLocation): QiblaResult {
        val phi1 = observer.latitudeDeg * DEG_TO_RAD
        val phi2 = KAABA_LAT * DEG_TO_RAD
        val dLon = (KAABA_LON - observer.longitudeDeg) * DEG_TO_RAD

        val y = sin(dLon)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(dLon)
        val bearing = normalizeDeg(atan2(y, x) * RAD_TO_DEG)

        // Haversine great-circle distance
        val dLat = phi2 - phi1
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val distanceKm = EARTH_MEAN_RADIUS_KM * c

        return QiblaResult(
            azimuthFromNorthDeg = bearing,
            distanceKm = distanceKm,
            rashdulQiblatLocalHour = null,
        )
    }

    /**
     * Finds the local hour when the Sun aligns with Qibla azimuth (Rashdul Qiblat harian)
     * or null if the Sun doesn't pass through that azimuth above horizon today.
     */
    fun findRashdulQiblatLocalHour(
        year: Int,
        month: Int,
        day: Int,
        observer: ObserverLocation,
    ): Double? {
        val qiblaAz = calculateQibla(observer).azimuthFromNorthDeg
        val oppositeAz = normalizeDeg(qiblaAz + 180.0)
        var bestHour: Double? = null
        var bestErr = 999.0
        for (m in 360..1080 step 5) { // 06:00 .. 18:00 local
            val h = m / 60.0
            val jdUt = TimeScale.toJulianDate(year, month, day, h - observer.utcOffsetHours)
            val sun = EphemerisEngine.sunPosition(jdUt, observer, true)
            if (sun.topocentricApparentAltDeg <= 3.0) continue
            val err1 = abs(TimeScale.normalizeSignedDeg(sun.topocentricAzDeg - qiblaAz))
            val err2 = abs(TimeScale.normalizeSignedDeg(sun.topocentricAzDeg - oppositeAz))
            val err = minOf(err1, err2)
            if (err < bestErr) {
                bestErr = err
                bestHour = h
            }
        }
        return if (bestErr < 1.5) bestHour else null
    }

    /**
     * Standard Kuwaiti/tabular civil Hijri conversion (clear fallback & calendar reference).
     * Clearly tagged `isEstimated = true` in accordance with scientific transparency rules.
     */
    fun gregorianToHijri(year: Int, month: Int, day: Int, offsetDays: Int = 0): HijriDate {
        val jd = TimeScale.toJulianDate(year, month, day, 12.0) + offsetDays
        val l0 = floor(jd + 0.5).toLong() - 1948440L + 10632L
        val n = (l0 - 1L) / 10631L
        var l = l0 - 10631L * n + 354L
        val j = ((10985L - l) / 5316L) * ((50L * l) / 17719L) +
            (l / 5670L) * ((43L * l) / 15238L)
        l = l - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l) / 709L).toInt().coerceIn(1, 12)
        val hDay = (l - (709L * hMonth) / 24L).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()
        return HijriDate(
            year = hYear,
            month = hMonth,
            day = hDay,
            monthNameId = HIJRI_MONTHS_ID[hMonth - 1],
            isEstimated = true,
        )
    }

    data class GregorianYmd(val year: Int, val month: Int, val day: Int)

    /**
     * Converts a Hijri date (year, month 1..12, day 1..30) to Gregorian YMD (tabular estimate).
     */
    fun hijriToGregorian(hYear: Int, hMonth: Int, hDay: Int, offsetDays: Int = 0): GregorianYmd {
        val jd = ((11L * hYear + 3L) / 30L) + 354L * hYear + 30L * hMonth -
            ((hMonth - 1L) / 2L) + hDay + 1948440L - 385L - offsetDays
        val dt = TimeScale.fromJulianDate(jd.toDouble() + 0.0)
        return GregorianYmd(dt.year, dt.month, dt.day)
    }

    /**
     * Returns key Islamic events for the given Hijri year (estimated).
     */
    fun majorEventsForHijriYear(hYear: Int, offsetDays: Int = 0): List<IslamicEvent> {
        val specs = listOf(
            Triple("Tahun Baru Hijriah", Pair(1, 1), "Awal bulan Muharram"),
            Triple("Hari Asyura", Pair(1, 10), "Puasa sunah 10 Muharram"),
            Triple("Maulid Nabi SAW", Pair(3, 12), "Peringatan kelahiran Nabi Muhammad SAW"),
            Triple("Isra Mi'raj", Pair(7, 27), "Peringatan perjalanan malam Isra Mi'raj"),
            Triple("Nisfu Syakban", Pair(8, 15), "Pertengahan bulan Syakban"),
            Triple("Awal Ramadhan", Pair(9, 1), "Prediksi awal puasa (menunggu Sidang Isbat)"),
            Triple("Nuzulul Qur'an", Pair(9, 17), "Malam turunnya Al-Qur'an"),
            Triple("Idul Fitri", Pair(10, 1), "Prediksi 1 Syawal (menunggu Sidang Isbat)"),
            Triple("Hari Arafah", Pair(12, 9), "Wukuf di Arafah & puasa sunah"),
            Triple("Idul Adha", Pair(12, 10), "Prediksi 10 Zulhijah (menunggu Sidang Isbat)"),
        )
        return specs.map { (title, md, note) ->
            val g = hijriToGregorian(hYear, md.first, md.second, offsetDays)
            IslamicEvent(
                title = title,
                hijriLabel = "${md.second} ${HIJRI_MONTHS_ID[md.first - 1]} $hYear H",
                gregorianYear = g.year,
                gregorianMonth = g.month,
                gregorianDay = g.day,
                note = note,
            )
        }
    }

    fun formatDecimalHour(hour: Double?): String {
        if (hour == null || hour.isNaN()) return "--:--"
        val normalized = ((hour % 24.0) + 24.0) % 24.0
        val totalMin = (normalized * 60.0 + 0.5).toInt()
        val hh = (totalMin / 60) % 24
        val mm = totalMin % 60
        return String.format("%02d:%02d", hh, mm)
    }

    fun formatJdToLocalTime(jdUt: Double?, utcOffsetHours: Double, includeDate: Boolean = false): String {
        if (jdUt == null || jdUt.isNaN()) return "--:--"
        val localJd = jdUt + utcOffsetHours / 24.0
        val dt = TimeScale.fromJulianDate(localJd)
        return if (includeDate) {
            val monthShort = GREGORIAN_MONTHS_ID.getOrNull(dt.month - 1)?.take(3) ?: "${dt.month}"
            String.format("%02d %s %04d, %02d:%02d:%02d", dt.day, monthShort, dt.year, dt.hour, dt.minute, dt.second)
        } else {
            String.format("%02d:%02d:%02d", dt.hour, dt.minute, dt.second)
        }
    }

    fun formatGregorianDate(year: Int, month: Int, day: Int): String {
        val m = GREGORIAN_MONTHS_ID.getOrNull(month - 1) ?: "$month"
        return "$day $m $year"
    }
}
