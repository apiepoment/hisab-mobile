package com.example.domain.astronomy

import com.example.domain.astronomy.TimeScale.DEG_TO_RAD
import com.example.domain.astronomy.TimeScale.J2000
import com.example.domain.astronomy.TimeScale.RAD_TO_DEG
import com.example.domain.astronomy.TimeScale.normalizeDeg
import com.example.domain.astronomy.TimeScale.normalizeSignedDeg
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Standalone high-precision astronomical ephemeris engine implementing Jean Meeus
 * Astronomical Algorithms (Ch. 13, 15, 22, 25, 40, 47, 48, 49) with ELP2000-lite
 * periodic series for the Moon and VSOP-derived solar theory for the Sun.
 * Zero UI or Android framework dependencies.
 */
object EphemerisEngine {

    private const val AU_KM = 149_597_870.7
    private const val EARTH_RADIUS_KM = 6378.14
    private const val EARTH_FLATTENING = 1.0 / 298.257223563

    val METADATA = EphemerisMetadata()

    private data class EclipticCoords(
        val lonDeg: Double,
        val latDeg: Double,
        val distKm: Double,
        val semidiameterArcmin: Double,
        val horizontalParallaxDeg: Double,
    )

    /**
     * Apparent geocentric solar ecliptic coordinates (Meeus Ch. 25).
     */
    private fun sunEcliptic(jde: Double): EclipticCoords {
        val t = (jde - J2000) / 36525.0
        val l0 = normalizeDeg(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val m = normalizeDeg(357.52911 + 35999.05029 * t - 0.0001537 * t * t)
        val e = 0.016708634 - 0.000042037 * t - 0.0000001267 * t * t
        val mRad = m * DEG_TO_RAD
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(mRad) +
            (0.019993 - 0.000101 * t) * sin(2.0 * mRad) +
            0.000289 * sin(3.0 * mRad)
        val trueLon = l0 + c
        val v = (m + c) * DEG_TO_RAD
        val rAu = (1.000001018 * (1.0 - e * e)) / (1.0 + e * cos(v))
        val omega = (125.04 - 1934.136 * t) * DEG_TO_RAD
        val apparentLon = normalizeDeg(trueLon - 0.00569 - 0.00478 * sin(omega))
        val sdArcmin = (959.63 / rAu) / 60.0
        val parallaxDeg = (8.794 / rAu) / 3600.0
        return EclipticCoords(
            lonDeg = apparentLon,
            latDeg = 0.0,
            distKm = rAu * AU_KM,
            semidiameterArcmin = sdArcmin,
            horizontalParallaxDeg = parallaxDeg,
        )
    }

    // Dominant ELP2000-82 periodic terms from Meeus Table 47.A (D, M, M', F, l_coeff, r_coeff)
    private val MOON_LR_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 1.0, 0.0, 6288774.0, -20905355.0),
        doubleArrayOf(2.0, 0.0, -1.0, 0.0, 1274027.0, -3699111.0),
        doubleArrayOf(2.0, 0.0, 0.0, 0.0, 658314.0, -2955968.0),
        doubleArrayOf(0.0, 0.0, 2.0, 0.0, 213618.0, -569925.0),
        doubleArrayOf(0.0, 1.0, 0.0, 0.0, -185116.0, 48888.0),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, -114332.0, -3149.0),
        doubleArrayOf(2.0, 0.0, -2.0, 0.0, 58793.0, 246158.0),
        doubleArrayOf(2.0, -1.0, -1.0, 0.0, 57066.0, -152138.0),
        doubleArrayOf(2.0, 0.0, 1.0, 0.0, 53322.0, -170733.0),
        doubleArrayOf(2.0, -1.0, 0.0, 0.0, 45758.0, -204586.0),
        doubleArrayOf(0.0, 1.0, -1.0, 0.0, -40923.0, -129620.0),
        doubleArrayOf(1.0, 0.0, 0.0, 0.0, -34720.0, 108743.0),
        doubleArrayOf(0.0, 1.0, 1.0, 0.0, -30383.0, 104755.0),
        doubleArrayOf(2.0, 0.0, 0.0, -2.0, 15327.0, 10321.0),
        doubleArrayOf(0.0, 0.0, 1.0, 2.0, -12528.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0, -2.0, 10980.0, 79661.0),
        doubleArrayOf(4.0, 0.0, -1.0, 0.0, 10675.0, -34782.0),
        doubleArrayOf(0.0, 0.0, 3.0, 0.0, 10034.0, -23210.0),
        doubleArrayOf(4.0, 0.0, -2.0, 0.0, 8548.0, -21636.0),
        doubleArrayOf(2.0, 1.0, -1.0, 0.0, -7888.0, 24208.0),
        doubleArrayOf(2.0, 1.0, 0.0, 0.0, -6766.0, 30824.0),
        doubleArrayOf(1.0, 0.0, -1.0, 0.0, -5163.0, -8379.0),
        doubleArrayOf(1.0, 1.0, 0.0, 0.0, 4987.0, -16675.0),
        doubleArrayOf(2.0, -1.0, 1.0, 0.0, 4036.0, -12831.0),
        doubleArrayOf(2.0, 0.0, 2.0, 0.0, 3994.0, -10445.0),
        doubleArrayOf(4.0, 0.0, 0.0, 0.0, 3861.0, -11650.0),
        doubleArrayOf(2.0, 0.0, -3.0, 0.0, 3665.0, 14403.0),
        doubleArrayOf(0.0, 1.0, -2.0, 0.0, -2689.0, -7003.0),
        doubleArrayOf(2.0, 0.0, -1.0, 2.0, -2602.0, 0.0),
        doubleArrayOf(2.0, -1.0, -2.0, 0.0, 2390.0, 10056.0),
        doubleArrayOf(1.0, 0.0, 1.0, 0.0, -2348.0, 6322.0),
        doubleArrayOf(2.0, -2.0, 0.0, 0.0, 2236.0, -9884.0),
        doubleArrayOf(0.0, 1.0, 2.0, 0.0, -2120.0, 5751.0),
        doubleArrayOf(0.0, 2.0, 0.0, 0.0, -2069.0, 0.0),
        doubleArrayOf(2.0, -2.0, -1.0, 0.0, 2048.0, -4950.0),
        doubleArrayOf(2.0, 0.0, 1.0, -2.0, -1773.0, 4130.0),
        doubleArrayOf(2.0, 0.0, 0.0, 2.0, -1595.0, 0.0),
        doubleArrayOf(4.0, -1.0, -1.0, 0.0, 1215.0, -3958.0),
        doubleArrayOf(0.0, 0.0, 2.0, 2.0, -1110.0, 0.0),
        doubleArrayOf(3.0, 0.0, -1.0, 0.0, -892.0, 3258.0),
    )

    // Dominant ELP2000 latitude terms from Meeus Table 47.B (D, M, M', F, b_coeff)
    private val MOON_B_TERMS = arrayOf(
        doubleArrayOf(0.0, 0.0, 0.0, 1.0, 5128122.0),
        doubleArrayOf(0.0, 0.0, 1.0, 1.0, 280602.0),
        doubleArrayOf(0.0, 0.0, 1.0, -1.0, 277693.0),
        doubleArrayOf(2.0, 0.0, 0.0, -1.0, 173237.0),
        doubleArrayOf(2.0, 0.0, -1.0, 1.0, 55413.0),
        doubleArrayOf(2.0, 0.0, -1.0, -1.0, 46271.0),
        doubleArrayOf(2.0, 0.0, 0.0, 1.0, 32573.0),
        doubleArrayOf(0.0, 0.0, 2.0, 1.0, 17198.0),
        doubleArrayOf(2.0, 0.0, 1.0, -1.0, 9266.0),
        doubleArrayOf(0.0, 0.0, 2.0, -1.0, 8822.0),
        doubleArrayOf(2.0, -1.0, 0.0, -1.0, 8216.0),
        doubleArrayOf(2.0, 0.0, -2.0, -1.0, 4324.0),
        doubleArrayOf(2.0, 0.0, 1.0, 1.0, 4200.0),
        doubleArrayOf(2.0, 1.0, 0.0, -1.0, -3359.0),
        doubleArrayOf(2.0, -1.0, -1.0, 1.0, 2463.0),
        doubleArrayOf(2.0, -1.0, 0.0, 1.0, 2211.0),
        doubleArrayOf(2.0, -1.0, -1.0, -1.0, 2065.0),
        doubleArrayOf(0.0, 1.0, -1.0, -1.0, -1870.0),
        doubleArrayOf(4.0, 0.0, -1.0, -1.0, 1828.0),
        doubleArrayOf(0.0, 1.0, 0.0, 1.0, -1794.0),
    )

    /**
     * Apparent geocentric lunar ecliptic coordinates (Meeus Ch. 47).
     */
    private fun moonEcliptic(jde: Double): EclipticCoords {
        val t = (jde - J2000) / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val lPrime = normalizeDeg(218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0)
        val d = normalizeDeg(297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0)
        val m = normalizeDeg(357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0)
        val mPrime = normalizeDeg(134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0)
        val f = normalizeDeg(93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0)
        val a1 = normalizeDeg(119.75 + 131.849 * t)
        val a2 = normalizeDeg(53.09 + 479264.290 * t)
        val a3 = normalizeDeg(313.45 + 481266.484 * t)
        val e = 1.0 - 0.002516 * t - 0.0000074 * t2

        var sumL = 0.0
        var sumR = 0.0
        for (term in MOON_LR_TERMS) {
            val arg = (term[0] * d + term[1] * m + term[2] * mPrime + term[3] * f) * DEG_TO_RAD
            val eFactor = when (abs(term[1]).toInt()) {
                1 -> e
                2 -> e * e
                else -> 1.0
            }
            sumL += term[4] * eFactor * sin(arg)
            sumR += term[5] * eFactor * cos(arg)
        }
        sumL += 3958.0 * sin(a1 * DEG_TO_RAD) +
            1962.0 * sin((lPrime - f) * DEG_TO_RAD) +
            318.0 * sin(a2 * DEG_TO_RAD)

        var sumB = 0.0
        for (term in MOON_B_TERMS) {
            val arg = (term[0] * d + term[1] * m + term[2] * mPrime + term[3] * f) * DEG_TO_RAD
            val eFactor = when (abs(term[1]).toInt()) {
                1 -> e
                2 -> e * e
                else -> 1.0
            }
            sumB += term[4] * eFactor * sin(arg)
        }
        sumB += -2235.0 * sin(lPrime * DEG_TO_RAD) +
            382.0 * sin(a3 * DEG_TO_RAD) +
            175.0 * sin((a1 - f) * DEG_TO_RAD) +
            175.0 * sin((a1 + f) * DEG_TO_RAD) +
            127.0 * sin((lPrime - mPrime) * DEG_TO_RAD) -
            115.0 * sin((lPrime + mPrime) * DEG_TO_RAD)

        val (dPsi, _) = TimeScale.nutationDeg(jde)
        val lon = normalizeDeg(lPrime + sumL / 1_000_000.0 + dPsi)
        val lat = sumB / 1_000_000.0
        val distKm = 385000.56 + sumR / 1000.0
        val parallaxDeg = asin((EARTH_RADIUS_KM / distKm).coerceIn(-1.0, 1.0)) * RAD_TO_DEG
        val sdArcmin = (asin((1737.4 / distKm).coerceIn(-1.0, 1.0)) * RAD_TO_DEG) * 60.0

        return EclipticCoords(
            lonDeg = lon,
            latDeg = lat,
            distKm = distKm,
            semidiameterArcmin = sdArcmin,
            horizontalParallaxDeg = parallaxDeg,
        )
    }

    private fun eclipticToEquatorial(lonDeg: Double, latDeg: Double, obliquityDeg: Double): Pair<Double, Double> {
        val l = lonDeg * DEG_TO_RAD
        val b = latDeg * DEG_TO_RAD
        val eps = obliquityDeg * DEG_TO_RAD
        val ra = atan2(sin(l) * cos(eps) - tan(b) * sin(eps), cos(l))
        val dec = asin((sin(b) * cos(eps) + cos(b) * sin(eps) * sin(l)).coerceIn(-1.0, 1.0))
        return Pair(normalizeDeg(ra * RAD_TO_DEG), dec * RAD_TO_DEG)
    }

    private fun equatorialToHorizontal(
        hourAngleDeg: Double,
        decDeg: Double,
        latDeg: Double,
    ): Pair<Double, Double> {
        val h = hourAngleDeg * DEG_TO_RAD
        val dec = decDeg * DEG_TO_RAD
        val lat = latDeg * DEG_TO_RAD
        val alt = asin((sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(h)).coerceIn(-1.0, 1.0))
        // Azimuth measured from North clockwise (0=N, 90=E, 180=S, 270=W)
        val azFromSouth = atan2(sin(h), cos(h) * sin(lat) - tan(dec) * cos(lat))
        val azFromNorth = normalizeDeg(azFromSouth * RAD_TO_DEG + 180.0)
        return Pair(alt * RAD_TO_DEG, azFromNorth)
    }

    private fun computePosition(
        ecliptic: EclipticCoords,
        jdUt: Double,
        observer: ObserverLocation,
        applyRefraction: Boolean,
        pressureMbar: Double,
        temperatureC: Double,
    ): CelestialPosition {
        val jde = TimeScale.toJde(jdUt)
        val (_, dEps) = TimeScale.nutationDeg(jde)
        val eps = TimeScale.meanObliquityDeg(jde) + dEps
        val (raDeg, decDeg) = eclipticToEquatorial(ecliptic.lonDeg, ecliptic.latDeg, eps)
        val lst = TimeScale.lstDeg(jdUt, observer.longitudeDeg)
        val haDeg = normalizeSignedDeg(lst - raDeg)

        val (geoAlt, geoAz) = equatorialToHorizontal(haDeg, decDeg, observer.latitudeDeg)

        // Topocentric parallax correction (Meeus Ch. 40)
        val bOverA = 1.0 - EARTH_FLATTENING
        val latRad = observer.latitudeDeg * DEG_TO_RAD
        val u = atan2(bOverA * sin(latRad), cos(latRad))
        val rhoSinPhi = bOverA * sin(u) + (observer.elevationMeters / 6378140.0) * sin(latRad)
        val rhoCosPhi = cos(u) + (observer.elevationMeters / 6378140.0) * cos(latRad)
        val piRad = ecliptic.horizontalParallaxDeg * DEG_TO_RAD
        val decRad = decDeg * DEG_TO_RAD
        val haRad = haDeg * DEG_TO_RAD

        val deltaRaRad = atan2(
            -rhoCosPhi * sin(piRad) * sin(haRad),
            cos(decRad) - rhoCosPhi * sin(piRad) * cos(haRad),
        )
        val topoRaDeg = normalizeDeg(raDeg + deltaRaRad * RAD_TO_DEG)
        val topoDecRad = atan2(
            (sin(decRad) - rhoSinPhi * sin(piRad)) * cos(deltaRaRad),
            cos(decRad) - rhoCosPhi * sin(piRad) * cos(haRad),
        )
        val topoHaDeg = normalizeSignedDeg(haDeg - deltaRaRad * RAD_TO_DEG)
        val (topoGeoAlt, topoAz) = equatorialToHorizontal(topoHaDeg, topoDecRad * RAD_TO_DEG, observer.latitudeDeg)

        val refraction = if (applyRefraction) {
            TimeScale.atmosphericRefractionDeg(topoGeoAlt, pressureMbar, temperatureC)
        } else 0.0

        val sdEnhancement = 1.0 + sin(topoGeoAlt * DEG_TO_RAD) * sin(piRad)
        val topoSdArcmin = ecliptic.semidiameterArcmin * sdEnhancement

        return CelestialPosition(
            eclipticLonDeg = ecliptic.lonDeg,
            eclipticLatDeg = ecliptic.latDeg,
            raDeg = topoRaDeg,
            decDeg = topoDecRad * RAD_TO_DEG,
            distanceKm = ecliptic.distKm,
            semidiameterArcmin = topoSdArcmin,
            horizontalParallaxDeg = ecliptic.horizontalParallaxDeg,
            geocentricAltDeg = geoAlt,
            geocentricAzDeg = geoAz,
            topocentricGeometricAltDeg = topoGeoAlt,
            topocentricApparentAltDeg = topoGeoAlt + refraction,
            topocentricAzDeg = topoAz,
            refractionDeg = refraction,
            localHourAngleDeg = topoHaDeg,
        )
    }

    fun sunPosition(
        jdUt: Double,
        observer: ObserverLocation,
        applyRefraction: Boolean = true,
        pressureMbar: Double = 1010.0,
        temperatureC: Double = 27.0,
    ): CelestialPosition = computePosition(
        ecliptic = sunEcliptic(TimeScale.toJde(jdUt)),
        jdUt = jdUt,
        observer = observer,
        applyRefraction = applyRefraction,
        pressureMbar = pressureMbar,
        temperatureC = temperatureC,
    )

    fun moonPosition(
        jdUt: Double,
        observer: ObserverLocation,
        applyRefraction: Boolean = true,
        pressureMbar: Double = 1010.0,
        temperatureC: Double = 27.0,
    ): CelestialPosition = computePosition(
        ecliptic = moonEcliptic(TimeScale.toJde(jdUt)),
        jdUt = jdUt,
        observer = observer,
        applyRefraction = applyRefraction,
        pressureMbar = pressureMbar,
        temperatureC = temperatureC,
    )

    /**
     * Finds solar equation of time in minutes and declination in degrees at given JD.
     */
    fun sunDeclinationAndEqTime(jdUt: Double): Pair<Double, Double> {
        val jde = TimeScale.toJde(jdUt)
        val t = (jde - J2000) / 36525.0
        val sun = sunEcliptic(jde)
        val (_, dEps) = TimeScale.nutationDeg(jde)
        val eps = TimeScale.meanObliquityDeg(jde) + dEps
        val (raDeg, decDeg) = eclipticToEquatorial(sun.lonDeg, 0.0, eps)
        val l0 = normalizeDeg(280.4664567 + 36000.76982779 * t)
        val eqTimeDeg = normalizeSignedDeg(l0 - 0.0057183 - raDeg)
        return Pair(decDeg, eqTimeDeg * 4.0)
    }

    /**
     * Dip of the horizon in degrees due to observer elevation.
     */
    fun horizonDipDeg(elevationMeters: Double): Double {
        if (elevationMeters <= 0.0) return 0.0
        return 0.0293 * sqrt(elevationMeters) // ~1.76 arcmin * sqrt(m)
    }

    /**
     * Solves local sunset JD (UT) on the given local calendar date using bisection.
     * Target apparent upper limb altitude = -dip. (center geometric = -0.8333 - dip)
     */
    fun findSunsetJdUt(
        localYear: Int,
        localMonth: Int,
        localDay: Int,
        observer: ObserverLocation,
    ): Double {
        val targetAltDeg = -0.8333 - horizonDipDeg(observer.elevationMeters)
        val localNoonJd = TimeScale.toJulianDate(localYear, localMonth, localDay, 12.0 - observer.utcOffsetHours)
        var lo = localNoonJd + 2.0 / 24.0
        var hi = localNoonJd + 10.0 / 24.0
        // Bracket properly around target altitude crossing descending
        while (sunPosition(lo, observer, applyRefraction = false).topocentricGeometricAltDeg < targetAltDeg && lo > localNoonJd) {
            lo -= 0.5 / 24.0
        }
        while (sunPosition(hi, observer, applyRefraction = false).topocentricGeometricAltDeg > targetAltDeg && hi < localNoonJd + 0.6) {
            hi += 0.5 / 24.0
        }
        repeat(40) {
            val mid = (lo + hi) * 0.5
            val alt = sunPosition(mid, observer, applyRefraction = false).topocentricGeometricAltDeg
            if (alt > targetAltDeg) lo = mid else hi = mid
        }
        return (lo + hi) * 0.5
    }

    /**
     * Solves local sunrise JD (UT) on the given local calendar date using bisection.
     */
    fun findSunriseJdUt(
        localYear: Int,
        localMonth: Int,
        localDay: Int,
        observer: ObserverLocation,
    ): Double {
        val targetAltDeg = -0.8333 - horizonDipDeg(observer.elevationMeters)
        val localNoonJd = TimeScale.toJulianDate(localYear, localMonth, localDay, 12.0 - observer.utcOffsetHours)
        var lo = localNoonJd - 10.0 / 24.0
        var hi = localNoonJd - 2.0 / 24.0
        while (sunPosition(lo, observer, applyRefraction = false).topocentricGeometricAltDeg > targetAltDeg && lo > localNoonJd - 0.6) {
            lo -= 0.5 / 24.0
        }
        while (sunPosition(hi, observer, applyRefraction = false).topocentricGeometricAltDeg < targetAltDeg && hi < localNoonJd) {
            hi += 0.5 / 24.0
        }
        repeat(40) {
            val mid = (lo + hi) * 0.5
            val alt = sunPosition(mid, observer, applyRefraction = false).topocentricGeometricAltDeg
            if (alt < targetAltDeg) lo = mid else hi = mid
        }
        return (lo + hi) * 0.5
    }

    /**
     * Finds moonset JD (UT) after sunset, or null if the Moon is already below horizon at sunset.
     */
    fun findMoonsetAfterJdUt(
        startJdUt: Double,
        observer: ObserverLocation,
        applyRefraction: Boolean = true,
    ): Double? {
        val moonAtStart = moonPosition(startJdUt, observer, applyRefraction = applyRefraction)
        val startAlt = if (applyRefraction) moonAtStart.topocentricApparentAltDeg else moonAtStart.topocentricGeometricAltDeg
        val dip = horizonDipDeg(observer.elevationMeters)
        // Upper limb threshold when checking if any part of crescent is above horizon
        val target = -moonAtStart.semidiameterArcmin / 60.0 - dip
        if (startAlt < target) return null
        var lo = startJdUt
        var hi = startJdUt + 1.0 / 24.0
        var found = false
        for (step in 1..14) {
            val alt = moonPosition(hi, observer, applyRefraction = applyRefraction).let {
                if (applyRefraction) it.topocentricApparentAltDeg else it.topocentricGeometricAltDeg
            }
            if (alt < target) {
                found = true
                break
            }
            lo = hi
            hi += 1.0 / 24.0
        }
        if (!found) return null
        repeat(36) {
            val mid = (lo + hi) * 0.5
            val alt = moonPosition(mid, observer, applyRefraction = applyRefraction).let {
                if (applyRefraction) it.topocentricApparentAltDeg else it.topocentricGeometricAltDeg
            }
            if (alt > target) lo = mid else hi = mid
        }
        return (lo + hi) * 0.5
    }

    /**
     * Solves exact geocentric conjunction (Ijtimak) where lambda_moon == lambda_sun
     * nearest to the provided reference JD (searching backwards/forwards up to 31 days).
     */
    fun findNearestIjtimak(referenceJdUt: Double): IjtimakInfo {
        fun diffDeg(jdUt: Double): Double {
            val jde = TimeScale.toJde(jdUt)
            return normalizeSignedDeg(moonEcliptic(jde).lonDeg - sunEcliptic(jde).lonDeg)
        }
        // Step in 6-hour increments backwards/around reference to locate zero crossing (- -> +)
        val curDiff = diffDeg(referenceJdUt)
        val estOffsetDays = curDiff / 12.1907491 // mean synodic motion deg/day
        var guess = referenceJdUt - estOffsetDays
        // Refine using secant/bisection bracket around guess
        var lo = guess - 1.5
        var hi = guess + 1.5
        // Ensure proper bracket
        if (diffDeg(lo) > 0) lo -= 1.0
        if (diffDeg(hi) < 0) hi += 1.0
        repeat(48) {
            val mid = (lo + hi) * 0.5
            if (diffDeg(mid) < 0.0) lo = mid else hi = mid
        }
        val jdConj = (lo + hi) * 0.5
        val conjLon = sunEcliptic(TimeScale.toJde(jdConj)).lonDeg
        return IjtimakInfo(
            jdUt = jdConj,
            epochMillisUtc = TimeScale.fromJdToEpochMillis(jdConj),
            geocentricConjunctionLonDeg = conjLon,
        )
    }

    /**
     * Finds the previous ijtimak strictly before `referenceJdUt`.
     */
    fun findPreviousIjtimak(referenceJdUt: Double): IjtimakInfo {
        var ij = findNearestIjtimak(referenceJdUt)
        if (ij.jdUt > referenceJdUt + 0.05) {
            ij = findNearestIjtimak(ij.jdUt - 29.53)
        }
        return ij
    }

    /**
     * Finds the next ijtimak strictly after `referenceJdUt`.
     */
    fun findNextIjtimak(referenceJdUt: Double): IjtimakInfo {
        var ij = findNearestIjtimak(referenceJdUt)
        if (ij.jdUt <= referenceJdUt) {
            ij = findNearestIjtimak(ij.jdUt + 29.53)
        }
        return ij
    }

    private fun angularSeparationDeg(alt1: Double, az1: Double, alt2: Double, az2: Double): Double {
        val a1 = alt1 * DEG_TO_RAD
        val a2 = alt2 * DEG_TO_RAD
        val dAz = (az1 - az2) * DEG_TO_RAD
        val cosSep = (sin(a1) * sin(a2) + cos(a1) * cos(a2) * cos(dAz)).coerceIn(-1.0, 1.0)
        return acos(cosSep) * RAD_TO_DEG
    }

    private fun angularSeparationEclipticDeg(lon1: Double, lat1: Double, lon2: Double, lat2: Double): Double {
        val b1 = lat1 * DEG_TO_RAD
        val b2 = lat2 * DEG_TO_RAD
        val dL = (lon1 - lon2) * DEG_TO_RAD
        val cosSep = (sin(b1) * sin(b2) + cos(b1) * cos(b2) * cos(dL)).coerceIn(-1.0, 1.0)
        return acos(cosSep) * RAD_TO_DEG
    }

    private fun phaseNameIndonesian(diffLonDeg: Double, illumPct: Double): String = when {
        illumPct < 1.2 -> "Bulan Baru (Ijtimak)"
        diffLonDeg < 85.0 -> "Hilal / Sabit Awal"
        diffLonDeg < 95.0 -> "Kuartir Pertama"
        diffLonDeg < 173.0 -> "Cembung Awal"
        diffLonDeg <= 187.0 -> "Purnama (Badr)"
        diffLonDeg < 265.0 -> "Cembung Akhir"
        diffLonDeg < 275.0 -> "Kuartir Akhir"
        else -> "Sabit Akhir (Mahak)"
    }

    /**
     * Evaluates complete astronomical metrics at an arbitrary JD (UT), typically sunset.
     */
    fun computeMetricsAt(
        evalJdUt: Double,
        sunsetJdUt: Double,
        observer: ObserverLocation,
        config: HisabCalculationConfig = HisabCalculationConfig(),
    ): SunMoonMetrics {
        val sun = sunPosition(evalJdUt, observer, config.useRefraction, config.pressureMbar, config.temperatureC)
        val moon = moonPosition(evalJdUt, observer, config.useRefraction, config.pressureMbar, config.temperatureC)
        val ijtimak = findNearestIjtimak(evalJdUt)
        val moonAgeHours = (evalJdUt - ijtimak.jdUt) * 24.0

        val moonsetJd = if (abs(evalJdUt - sunsetJdUt) < 0.05) {
            findMoonsetAfterJdUt(evalJdUt, observer, config.useRefraction)
        } else {
            findMoonsetAfterJdUt(evalJdUt, observer, config.useRefraction)
        }
        val lagMinutes = moonsetJd?.let { (it - sunsetJdUt) * 1440.0 }?.takeIf { it > 0.0 }

        val geoElong = angularSeparationEclipticDeg(
            moon.eclipticLonDeg, moon.eclipticLatDeg,
            sun.eclipticLonDeg, sun.eclipticLatDeg,
        )
        val topoElong = angularSeparationDeg(
            moon.topocentricGeometricAltDeg, moon.topocentricAzDeg,
            sun.topocentricGeometricAltDeg, sun.topocentricAzDeg,
        )
        val arcvGeo = moon.topocentricGeometricAltDeg - sun.topocentricGeometricAltDeg
        val arcvApp = moon.topocentricApparentAltDeg - sun.topocentricApparentAltDeg
        val daz = normalizeSignedDeg(moon.topocentricAzDeg - sun.topocentricAzDeg)

        val phaseAngleDeg = (180.0 - geoElong).coerceIn(0.0, 180.0)
        val illumination = ((1.0 + cos(phaseAngleDeg * DEG_TO_RAD)) * 0.5) * 100.0
        val geoW = moon.semidiameterArcmin * (1.0 - cos(geoElong * DEG_TO_RAD))
        val topoW = moon.semidiameterArcmin * (1.0 - cos(topoElong * DEG_TO_RAD))

        val diffLon = normalizeDeg(moon.eclipticLonDeg - sun.eclipticLonDeg)
        val isWaxing = diffLon <= 180.0

        return SunMoonMetrics(
            evalJdUt = evalJdUt,
            evalEpochMillisUtc = TimeScale.fromJdToEpochMillis(evalJdUt),
            sunsetJdUt = sunsetJdUt,
            moonsetJdUt = moonsetJd,
            deltaTSeconds = TimeScale.deltaTSeconds(evalJdUt),
            sun = sun,
            moon = moon,
            ijtimak = ijtimak,
            moonAgeHours = moonAgeHours,
            moonsetLagMinutes = lagMinutes,
            geocentricElongationDeg = geoElong,
            topocentricElongationDeg = topoElong,
            arcvGeometricDeg = arcvGeo,
            arcvApparentDeg = arcvApp,
            dazDeg = daz,
            phaseAngleDeg = phaseAngleDeg,
            illuminationPercent = illumination,
            geocentricCrescentWidthArcmin = geoW,
            topocentricCrescentWidthArcmin = topoW,
            phaseNameId = phaseNameIndonesian(diffLon, illumination),
            isWaxing = isWaxing,
            metadata = METADATA,
        )
    }

    /**
     * Evaluates Sun & Moon at sunset on the given local date (primary hisab mode).
     */
    fun computeAtSunset(
        localYear: Int,
        localMonth: Int,
        localDay: Int,
        observer: ObserverLocation,
        config: HisabCalculationConfig = HisabCalculationConfig(),
    ): SunMoonMetrics {
        val sunsetJd = findSunsetJdUt(localYear, localMonth, localDay, observer)
        return computeMetricsAt(sunsetJd, sunsetJd, observer, config)
    }

    /**
     * Generates a 24-hour local ephemeris table (00:00..23:00 local time).
     */
    fun generateHourlyEphemeris(
        localYear: Int,
        localMonth: Int,
        localDay: Int,
        observer: ObserverLocation,
        useRefraction: Boolean = true,
    ): List<EphemerisRow> = (0..23).map { hourLocal ->
        val jdUt = TimeScale.toJulianDate(localYear, localMonth, localDay, hourLocal - observer.utcOffsetHours)
        val sun = sunPosition(jdUt, observer, useRefraction)
        val moon = moonPosition(jdUt, observer, useRefraction)
        val elong = angularSeparationEclipticDeg(
            moon.eclipticLonDeg, moon.eclipticLatDeg,
            sun.eclipticLonDeg, sun.eclipticLatDeg,
        )
        val illum = ((1.0 + cos((180.0 - elong) * DEG_TO_RAD)) * 0.5) * 100.0
        EphemerisRow(
            hourLocal = hourLocal,
            epochMillisUtc = TimeScale.fromJdToEpochMillis(jdUt),
            sunAltDeg = if (useRefraction) sun.topocentricApparentAltDeg else sun.topocentricGeometricAltDeg,
            sunAzDeg = sun.topocentricAzDeg,
            moonAltDeg = if (useRefraction) moon.topocentricApparentAltDeg else moon.topocentricGeometricAltDeg,
            moonAzDeg = moon.topocentricAzDeg,
            elongationDeg = elong,
            illuminationPercent = illum,
        )
    }
}
