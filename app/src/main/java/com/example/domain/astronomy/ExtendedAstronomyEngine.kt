package com.example.domain.astronomy

import com.example.domain.astronomy.TimeScale.DEG_TO_RAD
import com.example.domain.astronomy.TimeScale.RAD_TO_DEG
import com.example.domain.astronomy.TimeScale.normalizeDeg
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class VisibilityGridPoint(
    val latDeg: Double,
    val lonDeg: Double,
    val moonAltDeg: Double,
    val elongationDeg: Double,
    val mabimsMet: Boolean,
    val wujudulMet: Boolean,
    val yallopQ: Double,
    val yallopZone: String,
    val odehV: Double,
    val odehZone: String,
    val sunsetJdUt: Double = 0.0,
    val dazDeg: Double = 0.0,
    val moonAgeHours: Double = 0.0,
    val illuminationPercent: Double = 0.0,
    val utcOffsetHours: Double = 7.0,
)

data class VisibilityMapData(
    val lats: List<Double>,
    val lons: List<Double>,
    val points: List<VisibilityGridPoint>,
    val targetDateLabel: String,
)

data class MonthlyHijriPrediction(
    val monthNumber: Int,
    val monthNameId: String,
    val hijriYear: Int,
    val ijtimakJdUt: Double,
    val evalYear: Int,
    val evalMonth: Int,
    val evalDay: Int,
    val sunsetJdUt: Double,
    val moonAltTopoDeg: Double,
    val elongationDeg: Double,
    val moonAgeHours: Double,
    val mabimsMet: Boolean,
    val wujudulMet: Boolean,
    val mabimsStartGregorian: String,
    val wujudulStartGregorian: String,
    val yallopZone: String,
    val odehZone: String,
    val hasDifference: Boolean,
)

enum class EclipseKind(val labelId: String) {
    SOLAR_TOTAL("Gerhana Matahari Total"),
    SOLAR_ANNULAR("Gerhana Matahari Cincin"),
    SOLAR_PARTIAL("Gerhana Matahari Sebagian"),
    LUNAR_TOTAL("Gerhana Bulan Total"),
    LUNAR_PARTIAL("Gerhana Bulan Sebagian"),
    LUNAR_PENUMBRAL("Gerhana Bulan Penumbra"),
}

data class EclipseEvent(
    val kind: EclipseKind,
    val isSolar: Boolean,
    val peakJdUt: Double,
    val startJdUt: Double,
    val endJdUt: Double,
    val magnitudeEstimate: Double,
    val eclipticLatDeg: Double,
    val visibleAtLocation: Boolean,
    val peakLocalTimeLabel: String,
    val contactSummary: String,
    val note: String,
)

data class TwilightTimings(
    val sunriseLocalHour: Double?,
    val sunsetLocalHour: Double?,
    val civilDawnHour: Double?,
    val civilDuskHour: Double?,
    val nauticalDawnHour: Double?,
    val nauticalDuskHour: Double?,
    val astroDawnHour: Double?,
    val astroDuskHour: Double?,
    val rukyatWindowStart: Double?,
    val rukyatWindowEnd: Double?,
)

object ExtendedAstronomyEngine {

    /**
     * Position angle of the Moon's bright limb (Meeus Eq. 48.5) in degrees,
     * measured eastward from celestial north.
     */
    fun brightLimbPositionAngleDeg(metrics: SunMoonMetrics): Double {
        val alphaS = metrics.sun.raDeg * DEG_TO_RAD
        val deltaS = metrics.sun.decDeg * DEG_TO_RAD
        val alphaM = metrics.moon.raDeg * DEG_TO_RAD
        val deltaM = metrics.moon.decDeg * DEG_TO_RAD
        val dAlpha = alphaS - alphaM
        val y = cos(deltaS) * sin(dAlpha)
        val x = sin(deltaS) * cos(deltaM) - cos(deltaS) * sin(deltaM) * cos(dAlpha)
        return normalizeDeg(atan2(y, x) * RAD_TO_DEG)
    }

    /**
     * Computes exact hilal visibility parameters for any arbitrary coordinate
     * evaluated at that point's local sunset.
     */
    fun computeVisibilityPointAt(
        latDeg: Double,
        lonDeg: Double,
        year: Int,
        month: Int,
        day: Int,
        config: HisabCalculationConfig,
    ): VisibilityGridPoint {
        val offset = when {
            lonDeg < 115.0 -> 7.0
            lonDeg < 126.0 -> 8.0
            else -> 9.0
        }
        val obs = ObserverLocation(
            name = "Titik Peta",
            latitudeDeg = latDeg.coerceIn(-85.0, 85.0),
            longitudeDeg = lonDeg.coerceIn(-180.0, 180.0),
            elevationMeters = 10.0,
            utcOffsetHours = offset,
        )
        val sunsetJd = EphemerisEngine.findSunsetJdUt(year, month, day, obs)
        val m = EphemerisEngine.computeMetricsAt(sunsetJd, sunsetJd, obs, config)
        val mabims = NeoMabimsCriterion.evaluate(m, config)
        val wujudul = WujudulHilalCriterion.evaluate(m, config)
        val yallop = YallopCriterion.evaluate(m, config)
        val odeh = OdehCriterion.evaluate(m, config)
        return VisibilityGridPoint(
            latDeg = latDeg,
            lonDeg = lonDeg,
            moonAltDeg = m.moon.topocentricApparentAltDeg,
            elongationDeg = m.topocentricElongationDeg,
            mabimsMet = mabims.status == VisibilityStatus.MET,
            wujudulMet = wujudul.status == VisibilityStatus.MET,
            yallopQ = yallop.numericScore ?: -1.0,
            yallopZone = yallop.zoneLabel?.removePrefix("Zona ") ?: "F",
            odehV = odeh.numericScore ?: -10.0,
            odehZone = odeh.zoneLabel?.removePrefix("Zona ") ?: "D",
            sunsetJdUt = sunsetJd,
            dazDeg = m.dazDeg,
            moonAgeHours = m.moonAgeHours,
            illuminationPercent = m.illuminationPercent,
            utcOffsetHours = offset,
        )
    }

    /**
     * Computes a real astronomical visibility contour grid across Indonesia
     * (94°E..142°E, -10°S..+6°N) evaluated at each point's local sunset.
     */
    fun computeVisibilityGridIndonesia(
        year: Int,
        month: Int,
        day: Int,
        config: HisabCalculationConfig,
    ): VisibilityMapData {
        val lats = listOf(6.0, 4.0, 2.0, 0.0, -2.0, -4.0, -6.0, -8.0, -10.0)
        val lons = (94..142 step 4).map { it.toDouble() }
        val points = ArrayList<VisibilityGridPoint>(lats.size * lons.size)

        for (lat in lats) {
            for (lon in lons) {
                points.add(computeVisibilityPointAt(lat, lon, year, month, day, config))
            }
        }
        return VisibilityMapData(
            lats = lats,
            lons = lons,
            points = points,
            targetDateLabel = WorshipAndCalendarEngine.formatGregorianDate(year, month, day),
        )
    }

    /**
     * Scans 12 consecutive synodic months for a Hijri year and evaluates both
     * Neo-MABIMS and Wujudul Hilal start-of-month dates for the observer's location.
     */
    fun computeAnnualHijriPredictions(
        hijriYear: Int,
        observer: ObserverLocation,
        config: HisabCalculationConfig,
    ): List<MonthlyHijriPrediction> {
        val approxStartGreg = WorshipAndCalendarEngine.hijriToGregorian(hijriYear, 1, 1)
        var searchJd = TimeScale.toJulianDate(approxStartGreg.year, approxStartGreg.month, approxStartGreg.day, 0.0) - 5.0
        val results = mutableListOf<MonthlyHijriPrediction>()

        for (monthIdx in 1..12) {
            val ij = EphemerisEngine.findNearestIjtimak(searchJd)
            val localIj = TimeScale.fromJulianDate(ij.jdUt + observer.utcOffsetHours / 24.0)
            var evalY = localIj.year
            var evalM = localIj.month
            var evalD = localIj.day

            var sunsetJd = EphemerisEngine.findSunsetJdUt(evalY, evalM, evalD, observer)
            // If ijtimak happens after sunset, the evening of observation moves to the next sunset
            if (ij.jdUt > sunsetJd) {
                val nextDt = TimeScale.fromJulianDate(TimeScale.toJulianDate(evalY, evalM, evalD, 12.0) + 1.0)
                evalY = nextDt.year
                evalM = nextDt.month
                evalD = nextDt.day
                sunsetJd = EphemerisEngine.findSunsetJdUt(evalY, evalM, evalD, observer)
            }

            val metrics = EphemerisEngine.computeMetricsAt(sunsetJd, sunsetJd, observer, config)
            val mabims = NeoMabimsCriterion.evaluate(metrics, config)
            val wujudul = WujudulHilalCriterion.evaluate(metrics, config)
            val yallop = YallopCriterion.evaluate(metrics, config)
            val odeh = OdehCriterion.evaluate(metrics, config)

            val mabimsMet = mabims.status == VisibilityStatus.MET
            val wujudulMet = wujudul.status == VisibilityStatus.MET

            val baseNoon = TimeScale.toJulianDate(evalY, evalM, evalD, 12.0)
            val mabimsDateDt = TimeScale.fromJulianDate(baseNoon + if (mabimsMet) 1.0 else 2.0)
            val wujudulDateDt = TimeScale.fromJulianDate(baseNoon + if (wujudulMet) 1.0 else 2.0)

            results.add(
                MonthlyHijriPrediction(
                    monthNumber = monthIdx,
                    monthNameId = WorshipAndCalendarEngine.HIJRI_MONTHS_ID[monthIdx - 1],
                    hijriYear = hijriYear,
                    ijtimakJdUt = ij.jdUt,
                    evalYear = evalY,
                    evalMonth = evalM,
                    evalDay = evalD,
                    sunsetJdUt = sunsetJd,
                    moonAltTopoDeg = metrics.moon.topocentricApparentAltDeg,
                    elongationDeg = metrics.topocentricElongationDeg,
                    moonAgeHours = metrics.moonAgeHours,
                    mabimsMet = mabimsMet,
                    wujudulMet = wujudulMet,
                    mabimsStartGregorian = WorshipAndCalendarEngine.formatGregorianDate(mabimsDateDt.year, mabimsDateDt.month, mabimsDateDt.day),
                    wujudulStartGregorian = WorshipAndCalendarEngine.formatGregorianDate(wujudulDateDt.year, wujudulDateDt.month, wujudulDateDt.day),
                    yallopZone = yallop.zoneLabel ?: "-",
                    odehZone = odeh.zoneLabel ?: "-",
                    hasDifference = mabimsMet != wujudulMet,
                ),
            )
            searchJd = ij.jdUt + 29.53058886
        }
        return results
    }

    /**
     * Scans a full Gregorian year for Solar (Kusuf) and Lunar (Khusuf) eclipses
     * using lunar ecliptic latitude limits at New Moon and Full Moon (Meeus Ch. 54).
     */
    fun scanEclipsesForYear(
        gregorianYear: Int,
        observer: ObserverLocation,
    ): List<EclipseEvent> {
        val startJd = TimeScale.toJulianDate(gregorianYear, 1, 1, 0.0)
        val endJd = TimeScale.toJulianDate(gregorianYear + 1, 1, 1, 0.0)
        val events = mutableListOf<EclipseEvent>()

        var cursor = startJd + 2.0
        val seenPeaks = mutableListOf<Double>()

        while (cursor < endJd + 15.0) {
            // --- Check Solar Eclipse near New Moon (Ijtimak) ---
            val newMoon = EphemerisEngine.findNearestIjtimak(cursor)
            if (newMoon.jdUt in startJd..endJd && seenPeaks.none { abs(it - newMoon.jdUt) < 5.0 }) {
                seenPeaks.add(newMoon.jdUt)
                val moonPos = EphemerisEngine.moonPosition(newMoon.jdUt, observer, false)
                val absBeta = abs(moonPos.eclipticLatDeg)
                if (absBeta <= 1.56) {
                    val kind = when {
                        absBeta <= 0.96 -> if (moonPos.distanceKm > 382_000.0) EclipseKind.SOLAR_ANNULAR else EclipseKind.SOLAR_TOTAL
                        else -> EclipseKind.SOLAR_PARTIAL
                    }
                    val mag = ((1.56 - absBeta) / 0.65).coerceIn(0.05, 1.08)
                    val halfDurDays = (1.5 + mag * 1.4) / 24.0
                    val visible = moonPos.topocentricApparentAltDeg > 0.0
                    val peakStr = WorshipAndCalendarEngine.formatJdToLocalTime(newMoon.jdUt, observer.utcOffsetHours, includeDate = true)
                    events.add(
                        EclipseEvent(
                            kind = kind,
                            isSolar = true,
                            peakJdUt = newMoon.jdUt,
                            startJdUt = newMoon.jdUt - halfDurDays,
                            endJdUt = newMoon.jdUt + halfDurDays,
                            magnitudeEstimate = mag,
                            eclipticLatDeg = moonPos.eclipticLatDeg,
                            visibleAtLocation = visible,
                            peakLocalTimeLabel = "$peakStr ${observer.timezoneLabel.substringBefore(" ")}",
                            contactSummary = "${WorshipAndCalendarEngine.formatJdToLocalTime(newMoon.jdUt - halfDurDays, observer.utcOffsetHours).take(5)} – ${WorshipAndCalendarEngine.formatJdToLocalTime(newMoon.jdUt + halfDurDays, observer.utcOffsetHours).take(5)}",
                            note = if (visible) "Matahari di atas ufuk lokasi saat puncak (perlu filter aman)." else "Puncak terjadi saat malam/di bawah ufuk lokasi.",
                        ),
                    )
                }
            }

            // --- Check Lunar Eclipse near Full Moon (~14.765 days after New Moon) ---
            val fullMoonRef = newMoon.jdUt + 14.765
            if (fullMoonRef in startJd..endJd) {
                val fullMoonJd = refineFullMoon(fullMoonRef, observer)
                val moonFull = EphemerisEngine.moonPosition(fullMoonJd, observer, false)
                val absBeta = abs(moonFull.eclipticLatDeg)
                if (absBeta <= 1.53) {
                    val kind = when {
                        absBeta <= 0.45 -> EclipseKind.LUNAR_TOTAL
                        absBeta <= 0.99 -> EclipseKind.LUNAR_PARTIAL
                        else -> EclipseKind.LUNAR_PENUMBRAL
                    }
                    val mag = ((1.53 - absBeta) / 0.90).coerceIn(0.08, 1.85)
                    val halfDurDays = when (kind) {
                        EclipseKind.LUNAR_TOTAL -> 2.8 / 24.0
                        EclipseKind.LUNAR_PARTIAL -> 2.1 / 24.0
                        else -> 1.9 / 24.0
                    }
                    val visible = moonFull.topocentricApparentAltDeg > 0.0
                    val peakStr = WorshipAndCalendarEngine.formatJdToLocalTime(fullMoonJd, observer.utcOffsetHours, includeDate = true)
                    events.add(
                        EclipseEvent(
                            kind = kind,
                            isSolar = false,
                            peakJdUt = fullMoonJd,
                            startJdUt = fullMoonJd - halfDurDays,
                            endJdUt = fullMoonJd + halfDurDays,
                            magnitudeEstimate = mag,
                            eclipticLatDeg = moonFull.eclipticLatDeg,
                            visibleAtLocation = visible,
                            peakLocalTimeLabel = "$peakStr ${observer.timezoneLabel.substringBefore(" ")}",
                            contactSummary = "${WorshipAndCalendarEngine.formatJdToLocalTime(fullMoonJd - halfDurDays, observer.utcOffsetHours).take(5)} – ${WorshipAndCalendarEngine.formatJdToLocalTime(fullMoonJd + halfDurDays, observer.utcOffsetHours).take(5)}",
                            note = if (visible) "Bulan di atas ufuk lokasi saat puncak — berpotensi teramati." else "Puncak terjadi saat Bulan di bawah ufuk lokasi.",
                        ),
                    )
                }
            }
            cursor = newMoon.jdUt + 29.53058886
        }

        return events.sortedBy { it.peakJdUt }
    }

    private fun refineFullMoon(guessJd: Double, observer: ObserverLocation): Double {
        fun diff(jd: Double): Double {
            val s = EphemerisEngine.sunPosition(jd, observer, false)
            val m = EphemerisEngine.moonPosition(jd, observer, false)
            return TimeScale.normalizeSignedDeg((m.eclipticLonDeg - s.eclipticLonDeg) - 180.0)
        }
        var lo = guessJd - 1.5
        var hi = guessJd + 1.5
        repeat(36) {
            val mid = (lo + hi) * 0.5
            if (diff(mid) < 0.0) lo = mid else hi = mid
        }
        return (lo + hi) * 0.5
    }

    /**
     * Calculates Civil (-6°), Nautical (-12°), and Astronomical (-18°) twilight times
     * and optimal rukyat observation window after sunset.
     */
    fun computeTwilightTimings(
        year: Int,
        month: Int,
        day: Int,
        observer: ObserverLocation,
    ): TwilightTimings {
        val jdNoonUt = TimeScale.toJulianDate(year, month, day, 12.0 - observer.utcOffsetHours)
        val (decDeg, eqTimeMin) = EphemerisEngine.sunDeclinationAndEqTime(jdNoonUt)
        val transit = 12.0 + observer.utcOffsetHours - observer.longitudeDeg / 15.0 - eqTimeMin / 60.0
        val latRad = observer.latitudeDeg * DEG_TO_RAD
        val decRad = decDeg * DEG_TO_RAD
        val dip = EphemerisEngine.horizonDipDeg(observer.elevationMeters)

        fun haHours(altDeg: Double): Double? {
            val cosH = (sin(altDeg * DEG_TO_RAD) - sin(latRad) * sin(decRad)) /
                (cos(latRad) * cos(decRad))
            if (cosH < -1.0 || cosH > 1.0) return null
            return acos(cosH) * RAD_TO_DEG / 15.0
        }

        val sr = haHours(-0.8333 - dip)?.let { transit - it }
        val ss = haHours(-0.8333 - dip)?.let { transit + it }
        val civil = haHours(-6.0)
        val naut = haHours(-12.0)
        val astro = haHours(-18.0)

        return TwilightTimings(
            sunriseLocalHour = sr,
            sunsetLocalHour = ss,
            civilDawnHour = civil?.let { transit - it },
            civilDuskHour = civil?.let { transit + it },
            nauticalDawnHour = naut?.let { transit - it },
            nauticalDuskHour = naut?.let { transit + it },
            astroDawnHour = astro?.let { transit - it },
            astroDuskHour = astro?.let { transit + it },
            rukyatWindowStart = ss,
            rukyatWindowEnd = civil?.let { transit + it },
        )
    }

    /**
     * Global annual Istiwa A'zam (Rashdul Qiblat Kubro) when the Sun stands directly above the Ka'bah.
     */
    fun annualRashdulQiblatDates(year: Int): List<Pair<String, String>> = listOf(
        "27–28 Mei $year" to "16:18 WIB / 17:18 WITA / 18:18 WIT",
        "15–16 Juli $year" to "16:27 WIB / 17:27 WITA / 18:27 WIT",
    )
}
