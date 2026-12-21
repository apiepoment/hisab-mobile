package com.example.domain.astronomy

/**
 * Core immutable data contracts for the standalone Astronomy Engine.
 */
data class ObserverLocation(
    val id: Long = 0L,
    val name: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val elevationMeters: Double = 10.0,
    val utcOffsetHours: Double = 7.0,
    val timezoneLabel: String = "WIB (UTC+7)",
) {
    companion object {
        val DEFAULT_JAKARTA = ObserverLocation(
            id = 1L,
            name = "Jakarta Pusat",
            latitudeDeg = -6.1754,
            longitudeDeg = 106.8272,
            elevationMeters = 12.0,
            utcOffsetHours = 7.0,
            timezoneLabel = "WIB (UTC+7)",
        )

        val PRESET_INDONESIA = listOf(
            DEFAULT_JAKARTA,
            ObserverLocation(2L, "Yogyakarta (Parangtritis)", -8.0258, 110.3311, 15.0, 7.0, "WIB (UTC+7)"),
            ObserverLocation(3L, "Bandung (Bosscha Lembang)", -6.8245, 107.6156, 1310.0, 7.0, "WIB (UTC+7)"),
            ObserverLocation(4L, "Surabaya (Nambangan)", -7.2134, 112.7852, 8.0, 7.0, "WIB (UTC+7)"),
            ObserverLocation(5L, "Kebumen (Pantai Suwuk)", -7.7586, 109.4067, 10.0, 7.0, "WIB (UTC+7)"),
            ObserverLocation(6L, "Banda Aceh (Lhoknga)", 5.4741, 95.2422, 18.0, 7.0, "WIB (UTC+7)"),
            ObserverLocation(7L, "Makassar (Losari)", -5.1432, 119.4079, 5.0, 8.0, "WITA (UTC+8)"),
            ObserverLocation(8L, "Lombok (Ampenan)", -8.5670, 116.0736, 10.0, 8.0, "WITA (UTC+8)"),
            ObserverLocation(9L, "Balikpapan", -1.2379, 116.8529, 20.0, 8.0, "WITA (UTC+8)"),
            ObserverLocation(10L, "Ambon", -3.6954, 128.1814, 15.0, 9.0, "WIT (UTC+9)"),
            ObserverLocation(11L, "Makkah Al-Mukarramah", 21.4225, 39.8262, 277.0, 3.0, "AST (UTC+3)"),
        )
    }
}

data class CelestialPosition(
    val eclipticLonDeg: Double,
    val eclipticLatDeg: Double,
    val raDeg: Double,
    val decDeg: Double,
    val distanceKm: Double,
    val semidiameterArcmin: Double,
    val horizontalParallaxDeg: Double,
    val geocentricAltDeg: Double,
    val geocentricAzDeg: Double,
    val topocentricGeometricAltDeg: Double,
    val topocentricApparentAltDeg: Double,
    val topocentricAzDeg: Double,
    val refractionDeg: Double,
    val localHourAngleDeg: Double,
)

data class EphemerisMetadata(
    val engineVersion: String = "HISAB-Engine v1.0.0",
    val providerName: String = "Meeus Ch.25/47 (ELP2000-truncated)",
    val referenceFrame: String = "True Equinox of Date (Geosentrik → Toposentrik)",
    val timeScaleNote: String = "UTC → UT1/TT (Espenak-Meeus ΔT)",
    val validYearRange: String = "1900–2150 M",
    val refractionModel: String = "Bennett (1982) P=1010 mbar, T=27°C",
)

data class IjtimakInfo(
    val jdUt: Double,
    val epochMillisUtc: Long,
    val geocentricConjunctionLonDeg: Double,
)

data class SunMoonMetrics(
    val evalJdUt: Double,
    val evalEpochMillisUtc: Long,
    val sunsetJdUt: Double,
    val moonsetJdUt: Double?,
    val deltaTSeconds: Double,
    val sun: CelestialPosition,
    val moon: CelestialPosition,
    val ijtimak: IjtimakInfo,
    val moonAgeHours: Double,
    val moonsetLagMinutes: Double?,
    val geocentricElongationDeg: Double,
    val topocentricElongationDeg: Double,
    val arcvGeometricDeg: Double,
    val arcvApparentDeg: Double,
    val dazDeg: Double,
    val phaseAngleDeg: Double,
    val illuminationPercent: Double,
    val geocentricCrescentWidthArcmin: Double,
    val topocentricCrescentWidthArcmin: Double,
    val phaseNameId: String,
    val isWaxing: Boolean,
    val metadata: EphemerisMetadata,
)

enum class VisibilityStatus(val labelId: String) {
    MET("Terpenuhi"),
    NOT_MET("Belum Terpenuhi"),
    MARGINAL("Batas Tipis"),
    GEOMETRIC_ONLY("Batas Geometris"),
}

data class CriterionResult(
    val key: String,
    val name: String,
    val version: String,
    val status: VisibilityStatus,
    val zoneLabel: String?,
    val primaryValueLabel: String,
    val thresholdSummary: String,
    val interpretationId: String,
    val referenceFrameNote: String,
    val numericScore: Double?,
    val detailLines: List<String>,
)

data class HisabCalculationConfig(
    val useRefraction: Boolean = true,
    val useTopocentricForMabims: Boolean = true,
    val mabimsMinAltitudeDeg: Double = 3.0,
    val mabimsMinElongationDeg: Double = 6.4,
    val danjonMinElongationDeg: Double = 7.0,
    val pressureMbar: Double = 1010.0,
    val temperatureC: Double = 27.0,
)

enum class CustomMetric(val label: String, val unit: String) {
    MOON_ALT_TOPO_APP("Tinggi Bulan Toposentrik (Apparent)", "°"),
    MOON_ALT_GEO("Tinggi Bulan Geosentrik", "°"),
    ELONGATION_GEO("Elongasi Geosentrik", "°"),
    ELONGATION_TOPO("Elongasi Toposentrik", "°"),
    MOON_AGE("Umur Bulan (pasca Ijtimak)", "jam"),
    MOONSET_LAG("Lama Hilal di Atas Ufuk (Lag)", "menit"),
    ARCV("Arc of Vision (ARCV)", "°"),
    DAZ("Beda Azimut (DAZ)", "°"),
    ILLUMINATION("Iluminasi Bulan", "%"),
}

enum class ComparisonOp(val symbol: String) {
    GTE(">="),
    GT(">"),
    LTE("<="),
    LT("<"),
}

data class CustomCriteriaRule(
    val metric: CustomMetric,
    val operator: ComparisonOp,
    val threshold: Double,
) {
    fun evaluate(metrics: SunMoonMetrics): Boolean {
        val value = extractValue(metrics) ?: return false
        return when (operator) {
            ComparisonOp.GTE -> value >= threshold
            ComparisonOp.GT -> value > threshold
            ComparisonOp.LTE -> value <= threshold
            ComparisonOp.LT -> value < threshold
        }
    }

    fun extractValue(metrics: SunMoonMetrics): Double? = when (metric) {
        CustomMetric.MOON_ALT_TOPO_APP -> metrics.moon.topocentricApparentAltDeg
        CustomMetric.MOON_ALT_GEO -> metrics.moon.geocentricAltDeg
        CustomMetric.ELONGATION_GEO -> metrics.geocentricElongationDeg
        CustomMetric.ELONGATION_TOPO -> metrics.topocentricElongationDeg
        CustomMetric.MOON_AGE -> metrics.moonAgeHours
        CustomMetric.MOONSET_LAG -> metrics.moonsetLagMinutes
        CustomMetric.ARCV -> metrics.arcvGeometricDeg
        CustomMetric.DAZ -> metrics.dazDeg
        CustomMetric.ILLUMINATION -> metrics.illuminationPercent
    }
}

data class EphemerisRow(
    val hourLocal: Int,
    val epochMillisUtc: Long,
    val sunAltDeg: Double,
    val sunAzDeg: Double,
    val moonAltDeg: Double,
    val moonAzDeg: Double,
    val elongationDeg: Double,
    val illuminationPercent: Double,
)

data class HijriDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..30
    val monthNameId: String,
    val isEstimated: Boolean = true,
) {
    fun formatted(): String = "$day $monthNameId $year H"
}

data class IslamicEvent(
    val title: String,
    val hijriLabel: String,
    val gregorianYear: Int,
    val gregorianMonth: Int,
    val gregorianDay: Int,
    val note: String,
)

data class PrayerTimesResult(
    val imsak: Double?,
    val fajr: Double?,
    val sunrise: Double?,
    val dhuha: Double?,
    val dhuhr: Double?,
    val asr: Double?,
    val maghrib: Double?,
    val isha: Double?,
    val methodName: String,
    val ihtiyathMinutes: Int,
)

data class QiblaResult(
    val azimuthFromNorthDeg: Double,
    val distanceKm: Double,
    val rashdulQiblatLocalHour: Double?,
)

data class HisabReport(
    val location: ObserverLocation,
    val metrics: SunMoonMetrics,
    val criteriaResults: List<CriterionResult>,
    val config: HisabCalculationConfig,
    val customRules: List<CustomCriteriaRule>,
    val hourlyCurve: List<EphemerisRow>,
)
