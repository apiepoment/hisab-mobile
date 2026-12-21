package com.example

import com.example.domain.astronomy.ComparisonOp
import com.example.domain.astronomy.CustomCriteriaRule
import com.example.domain.astronomy.CustomMetric
import com.example.domain.astronomy.EphemerisEngine
import com.example.domain.astronomy.ExtendedAstronomyEngine
import com.example.domain.astronomy.HisabCalculationConfig
import com.example.domain.astronomy.HisabCalculator
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.TimeScale
import com.example.domain.astronomy.VisibilityStatus
import com.example.domain.astronomy.WorshipAndCalendarEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AstronomyEngineTest {

    @Test
    fun julianDate_j2000_isExact() {
        val jd = TimeScale.toJulianDate(2000, 1, 1, 12.0)
        assertEquals(2451545.0, jd, 1e-6)
        val roundTrip = TimeScale.fromJulianDate(jd)
        assertEquals(2000, roundTrip.year)
        assertEquals(1, roundTrip.month)
        assertEquals(1, roundTrip.day)
        assertEquals(12, roundTrip.hour)
    }

    @Test
    fun jakartaQibla_matchesReferenceBearingAndDistance() {
        val qibla = WorshipAndCalendarEngine.calculateQibla(ObserverLocation.DEFAULT_JAKARTA)
        // Jakarta Pusat -> Ka'bah is ~295.15° (WNW), distance ~7917 km
        assertEquals(295.15, qibla.azimuthFromNorthDeg, 0.25)
        assertEquals(7917.0, qibla.distanceKm, 25.0)
    }

    @Test
    fun jakartaPrayerTimes_areChronologicallyOrdered() {
        val p = WorshipAndCalendarEngine.calculatePrayerTimes(2026, 3, 20, ObserverLocation.DEFAULT_JAKARTA)
        assertNotNull(p.fajr)
        assertNotNull(p.sunrise)
        assertNotNull(p.dhuhr)
        assertNotNull(p.asr)
        assertNotNull(p.maghrib)
        assertNotNull(p.isha)
        assertTrue(p.fajr!! < p.sunrise!!)
        assertTrue(p.sunrise!! < p.dhuhr!!)
        assertTrue(p.dhuhr!! < p.asr!!)
        assertTrue(p.asr!! < p.maghrib!!)
        assertTrue(p.maghrib!! < p.isha!!)
        // Sunset near equinox in Jakarta ~18:00 WIB
        assertEquals(18.0, p.maghrib!!, 0.25)
    }

    @Test
    fun hisabCalculator_evaluatesAllSixIndependentCriteria() {
        val report = HisabCalculator.calculate(
            localYear = 2026,
            localMonth = 12,
            localDay = 20,
            observer = ObserverLocation.DEFAULT_JAKARTA,
            customRules = listOf(
                CustomCriteriaRule(CustomMetric.ELONGATION_GEO, ComparisonOp.GTE, 0.0),
            ),
        )
        assertEquals(6, report.criteriaResults.size)
        val keys = report.criteriaResults.map { it.key }.toSet()
        assertTrue(keys.containsAll(listOf("neo_mabims", "wujudul_hilal", "yallop", "odeh", "danjon", "custom")))
        assertEquals(24, report.hourlyCurve.size)
        assertEquals(VisibilityStatus.MET, report.criteriaResults.first { it.key == "custom" }.status)
    }

    @Test
    fun ijtimak_solver_findsZeroElongationMoment() {
        val refJd = TimeScale.toJulianDate(2026, 2, 18, 0.0)
        val ij = EphemerisEngine.findNearestIjtimak(refJd)
        val sun = EphemerisEngine.sunPosition(ij.jdUt, ObserverLocation.DEFAULT_JAKARTA, false)
        val moon = EphemerisEngine.moonPosition(ij.jdUt, ObserverLocation.DEFAULT_JAKARTA, false)
        val diff = TimeScale.normalizeSignedDeg(moon.eclipticLonDeg - sun.eclipticLonDeg)
        assertEquals(0.0, diff, 0.05)
    }

    @Test
    fun hijriConverter_returnsValidRange() {
        val h = WorshipAndCalendarEngine.gregorianToHijri(2026, 12, 20)
        assertTrue(h.year in 1447..1449)
        assertTrue(h.month in 1..12)
        assertTrue(h.day in 1..30)
    }

    @Test
    fun brightLimbAngle_isInValidCircleRange() {
        val report = HisabCalculator.calculate(2026, 12, 20, ObserverLocation.DEFAULT_JAKARTA)
        val angle = ExtendedAstronomyEngine.brightLimbPositionAngleDeg(report.metrics)
        assertTrue("Expected angle in [0, 360), got $angle", angle >= 0.0 && angle < 360.0)
    }

    @Test
    fun visibilityGridIndonesia_returnsCompleteGrid() {
        val grid = ExtendedAstronomyEngine.computeVisibilityGridIndonesia(
            year = 2026,
            month = 3,
            day = 19,
            config = HisabCalculationConfig(),
        )
        assertEquals(grid.lats.size * grid.lons.size, grid.points.size)
        assertTrue(grid.points.isNotEmpty())
        assertTrue(grid.points.all { it.yallopZone in setOf("A", "B", "C", "D", "E", "F") })
    }

    @Test
    fun annualHijriPredictions_returnsTwelveDistinctMonths() {
        val preds = ExtendedAstronomyEngine.computeAnnualHijriPredictions(
            hijriYear = 1447,
            observer = ObserverLocation.DEFAULT_JAKARTA,
            config = HisabCalculationConfig(),
        )
        assertEquals(12, preds.size)
        assertEquals((1..12).toList(), preds.map { it.monthNumber })
    }

    @Test
    fun eclipseScanner_detectsAtLeastFourEclipsesIn2026() {
        val eclipses = ExtendedAstronomyEngine.scanEclipsesForYear(2026, ObserverLocation.DEFAULT_JAKARTA)
        assertTrue("Expected >= 4 eclipses in 2026, got ${eclipses.size}", eclipses.size >= 4)
        assertTrue(eclipses.any { it.isSolar })
        assertTrue(eclipses.any { !it.isSolar })
    }

    @Test
    fun twilightTimings_areChronologicallyOrdered() {
        val t = ExtendedAstronomyEngine.computeTwilightTimings(2026, 3, 20, ObserverLocation.DEFAULT_JAKARTA)
        val astroDawn = requireNotNull(t.astroDawnHour)
        val nautDawn = requireNotNull(t.nauticalDawnHour)
        val civilDawn = requireNotNull(t.civilDawnHour)
        val sunrise = requireNotNull(t.sunriseLocalHour)
        val sunset = requireNotNull(t.sunsetLocalHour)
        val civilDusk = requireNotNull(t.civilDuskHour)
        val nautDusk = requireNotNull(t.nauticalDuskHour)
        val astroDusk = requireNotNull(t.astroDuskHour)
        assertTrue(astroDawn < nautDawn)
        assertTrue(nautDawn < civilDawn)
        assertTrue(civilDawn < sunrise)
        assertTrue(sunrise < sunset)
        assertTrue(sunset < civilDusk)
        assertTrue(civilDusk < nautDusk)
        assertTrue(nautDusk < astroDusk)
    }
}

