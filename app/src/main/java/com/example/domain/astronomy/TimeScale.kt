package com.example.domain.astronomy

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure astronomical time scale conversions (UTC, JD, JDE, Delta-T, GMST, LST).
 * References: Jean Meeus, Astronomical Algorithms (2nd ed.), Ch. 7, 10, 12.
 */
object TimeScale {

    const val DEG_TO_RAD = PI / 180.0
    const val RAD_TO_DEG = 180.0 / PI
    const val J2000 = 2451545.0
    const val TT_MINUS_TAI = 32.184

    fun normalizeDeg(deg: Double): Double {
        var r = deg % 360.0
        if (r < 0.0) r += 360.0
        return r
    }

    fun normalizeSignedDeg(deg: Double): Double {
        var r = normalizeDeg(deg)
        if (r > 180.0) r -= 360.0
        return r
    }

    /**
     * Converts a Gregorian calendar date and UTC decimal hour to Julian Date (UT).
     */
    fun toJulianDate(
        year: Int,
        month: Int,
        day: Int,
        hourUtc: Double = 0.0,
    ): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        val dayFrac = day + hourUtc / 24.0
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + dayFrac + b - 1524.5
    }

    fun fromEpochMillisToJd(epochMillis: Long): Double =
        epochMillis / 86_400_000.0 + 2440587.5

    fun fromJdToEpochMillis(jd: Double): Long =
        ((jd - 2440587.5) * 86_400_000.0).toLong()

    data class CalendarDateTime(
        val year: Int,
        val month: Int,
        val day: Int,
        val hour: Int,
        val minute: Int,
        val second: Int,
    )

    fun fromJulianDate(jd: Double): CalendarDateTime {
        val j = jd + 0.5
        val z = floor(j).toLong()
        val f = j - z
        val a = if (z < 2299161L) {
            z
        } else {
            val alpha = floor((z - 1867216.25) / 36524.25).toLong()
            z + 1 + alpha - floor(alpha / 4.0).toLong()
        }
        val b = a + 1524
        val c = floor((b - 122.1) / 365.25).toLong()
        val d = floor(365.25 * c).toLong()
        val e = floor((b - d) / 30.6001).toLong()
        val dayWithFrac = b - d - floor(30.6001 * e).toLong() + f
        val day = floor(dayWithFrac).toInt()
        val month = (if (e < 14) e - 1 else e - 13).toInt()
        val year = (if (month > 2) c - 4716 else c - 4715).toInt()
        val totalSeconds = floor((dayWithFrac - day) * 86400.0 + 0.5).toInt().coerceIn(0, 86399)
        val hour = totalSeconds / 3600
        val minute = (totalSeconds % 3600) / 60
        val second = totalSeconds % 60
        return CalendarDateTime(year, month, day, hour, minute, second)
    }

    /**
     * Espenak & Meeus polynomial approximation for Delta-T (TT - UT1) in seconds.
     */
    fun deltaTSeconds(jd: Double): Double {
        val dt = fromJulianDate(jd)
        val y = dt.year + (dt.month - 0.5) / 12.0
        return when {
            y in 1986.0..2005.0 -> {
                val t = y - 2000.0
                63.86 + 0.3345 * t - 0.060374 * t * t + 0.0017275 * t * t * t +
                    0.000651814 * t * t * t * t + 0.00002373599 * t * t * t * t * t
            }
            y in 2005.0..2050.0 -> {
                val t = y - 2000.0
                62.92 + 0.32217 * t + 0.005589 * t * t
            }
            y in 2050.0..2150.0 -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u - 0.5628 * (2150.0 - y)
            }
            else -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u
            }
        }
    }

    fun toJde(jdUt: Double): Double = jdUt + deltaTSeconds(jdUt) / 86400.0

    /**
     * Mean obliquity of the ecliptic (Meeus Eq. 22.3) in degrees.
     */
    fun meanObliquityDeg(jde: Double): Double {
        val t = (jde - J2000) / 36525.0
        val u = t / 100.0
        val seconds = 21.448 - 4680.93 * u - 1.55 * u * u + 1999.25 * u * u * u -
            51.38 * u * u * u * u - 249.67 * u * u * u * u * u
        return 23.433333333333334 + seconds / 3600.0
    }

    /**
     * Nutation in longitude (deltaPsi) and obliquity (deltaEps) in degrees.
     * Meeus Ch. 22 truncated dominant terms (< 0.5" precision).
     */
    fun nutationDeg(jde: Double): Pair<Double, Double> {
        val t = (jde - J2000) / 36525.0
        val omega = (125.04452 - 1934.136261 * t) * DEG_TO_RAD
        val lSun = (280.4665 + 36000.7698 * t) * DEG_TO_RAD
        val lMoon = (218.3165 + 481267.8813 * t) * DEG_TO_RAD
        val dPsiSec = -17.20 * sin(omega) - 1.32 * sin(2.0 * lSun) - 0.23 * sin(2.0 * lMoon) +
            0.21 * sin(2.0 * omega)
        val dEpsSec = 9.20 * cos(omega) + 0.57 * cos(2.0 * lSun) + 0.10 * cos(2.0 * lMoon) -
            0.09 * cos(2.0 * omega)
        return Pair(dPsiSec / 3600.0, dEpsSec / 3600.0)
    }

    /**
     * Greenwich Mean Sidereal Time in degrees (Meeus Eq. 12.4).
     */
    fun gmstDeg(jdUt: Double): Double {
        val t = (jdUt - J2000) / 36525.0
        val gmst = 280.46061837 + 360.98564736629 * (jdUt - J2000) +
            0.000387933 * t * t - (t * t * t) / 38710000.0
        return normalizeDeg(gmst)
    }

    /**
     * Greenwich Apparent Sidereal Time in degrees.
     */
    fun gastDeg(jdUt: Double): Double {
        val jde = toJde(jdUt)
        val (dPsi, dEps) = nutationDeg(jde)
        val eps = meanObliquityDeg(jde) + dEps
        val eqEq = dPsi * cos(eps * DEG_TO_RAD)
        return normalizeDeg(gmstDeg(jdUt) + eqEq)
    }

    /**
     * Local Apparent Sidereal Time in degrees.
     */
    fun lstDeg(jdUt: Double, longitudeEastDeg: Double): Double =
        normalizeDeg(gastDeg(jdUt) + longitudeEastDeg)

    /**
     * Bennett's atmospheric refraction formula in degrees (Meeus Eq. 16.4).
     * Applied only when converting geometric altitude -> apparent altitude.
     */
    fun atmosphericRefractionDeg(
        geometricAltDeg: Double,
        pressureMbar: Double = 1010.0,
        temperatureC: Double = 27.0,
    ): Double {
        if (geometricAltDeg < -5.0) return 0.0
        val h = geometricAltDeg.coerceAtLeast(-2.0)
        val rArcmin = 1.02 / tan((h + 10.3 / (h + 5.11)) * DEG_TO_RAD)
        val corr = (pressureMbar / 1010.0) * (283.0 / (273.0 + temperatureC))
        return (rArcmin / 60.0) * corr
    }
}
