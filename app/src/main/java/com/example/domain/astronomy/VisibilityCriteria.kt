package com.example.domain.astronomy

import java.util.Locale
import kotlin.math.pow

/**
 * Independent criterion contract matching Stage 04 Blueprint §4.5 & §4.6.
 * Each method is evaluated strictly with its own formula, thresholds, and provenance.
 */
interface VisibilityCriterion {
    val key: String
    val name: String
    val version: String
    fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult
}

private fun Double.fmt(decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", this)

/**
 * 1. Neo-MABIMS (2021): minimum Moon altitude 3.0° and elongation 6.4°.
 */
object NeoMabimsCriterion : VisibilityCriterion {
    override val key = "neo_mabims"
    override val name = "Neo-MABIMS"
    override val version = "2021.1"

    override fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult {
        val alt = if (config.useTopocentricForMabims) {
            if (config.useRefraction) metrics.moon.topocentricApparentAltDeg else metrics.moon.topocentricGeometricAltDeg
        } else {
            metrics.moon.geocentricAltDeg
        }
        val elong = if (config.useTopocentricForMabims) metrics.topocentricElongationDeg else metrics.geocentricElongationDeg
        val altOk = alt >= config.mabimsMinAltitudeDeg
        val elongOk = elong >= config.mabimsMinElongationDeg
        val met = altOk && elongOk
        val frame = buildString {
            append(if (config.useTopocentricForMabims) "Toposentrik" else "Geosentrik")
            append(if (config.useRefraction && config.useTopocentricForMabims) " (Apparent)" else " (Geometris)")
        }
        return CriterionResult(
            key = key,
            name = name,
            version = version,
            status = if (met) VisibilityStatus.MET else VisibilityStatus.NOT_MET,
            zoneLabel = if (met) "Imkan Rukyat" else "Istikmal",
            primaryValueLabel = "h ${alt.fmt()}° • ARCL ${elong.fmt()}°",
            thresholdSummary = "h ≥ ${config.mabimsMinAltitudeDeg.fmt(1)}° DAN ARCL ≥ ${config.mabimsMinElongationDeg.fmt(1)}°",
            interpretationId = if (met) {
                "Memenuhi syarat Neo-MABIMS (${config.mabimsMinAltitudeDeg.fmt(1)}° / ${config.mabimsMinElongationDeg.fmt(1)}°). Status ini merupakan prediksi astronomi, bukan bukti rukyat."
            } else {
                val missing = buildList {
                    if (!altOk) add("tinggi hilal (${alt.fmt()}° < ${config.mabimsMinAltitudeDeg.fmt(1)}°)")
                    if (!elongOk) add("elongasi (${elong.fmt()}° < ${config.mabimsMinElongationDeg.fmt(1)}°)")
                }.joinToString(" & ")
                "Belum memenuhi syarat pada parameter $missing."
            },
            referenceFrameNote = frame,
            numericScore = alt,
            detailLines = listOf(
                "Tinggi Hilal (h): ${alt.fmt(3)}° (min ${config.mabimsMinAltitudeDeg.fmt(1)}°) — ${if (altOk) "OK" else "Kurang"}",
                "Elongasi (ARCL): ${elong.fmt(3)}° (min ${config.mabimsMinElongationDeg.fmt(1)}°) — ${if (elongOk) "OK" else "Kurang"}",
                "Umur Bulan: ${metrics.moonAgeHours.fmt(2)} jam pasca ijtimak",
            ),
        )
    }
}

/**
 * 2. Wujudul Hilal: geometric criterion requiring ijtimak before sunset & Moon above horizon at sunset.
 */
object WujudulHilalCriterion : VisibilityCriterion {
    override val key = "wujudul_hilal"
    override val name = "Wujudul Hilal"
    override val version = "1.0"

    override fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult {
        val afterIjtimak = metrics.moonAgeHours > 0.0
        val moonAlt = if (config.useRefraction) metrics.moon.topocentricApparentAltDeg else metrics.moon.topocentricGeometricAltDeg
        val aboveHorizon = moonAlt > 0.0
        val met = afterIjtimak && aboveHorizon
        return CriterionResult(
            key = key,
            name = name,
            version = version,
            status = if (met) VisibilityStatus.MET else VisibilityStatus.NOT_MET,
            zoneLabel = if (met) "Wujud" else "Belum Wujud",
            primaryValueLabel = "h ${moonAlt.fmt()}° • Umur ${metrics.moonAgeHours.fmt(1)} jam",
            thresholdSummary = "Ijtimak < Ghurub DAN h > 0°",
            interpretationId = if (met) {
                "Ijtimak telah terjadi sebelum Matahari terbenam dan Bulan masih berada di atas ufuk saat ghurub (kriteria geometris, bukan model probabilitas visibilitas)."
            } else {
                if (!afterIjtimak) {
                    "Ijtimak belum terjadi saat Matahari terbenam (umur Bulan ${metrics.moonAgeHours.fmt(2)} jam)."
                } else {
                    "Bulan sudah terbenam sebelum Matahari terbenam (h = ${moonAlt.fmt(2)}°)."
                }
            },
            referenceFrameNote = "Geometris/Hisab Hakiki • Ufuk Mar'i/Hakiki",
            numericScore = moonAlt,
            detailLines = listOf(
                "Ijtimak sebelum Ghurub: ${if (afterIjtimak) "Ya" else "Tidak"} (${metrics.moonAgeHours.fmt(2)} jam)",
                "Tinggi Bulan saat Ghurub: ${moonAlt.fmt(3)}° (> 0°)",
                "Lama Bulan di atas ufuk: ${metrics.moonsetLagMinutes?.let { "${it.fmt(1)} menit" } ?: "0 menit"}",
            ),
        )
    }
}

/**
 * 3. Yallop (1997): q = (ARCV - f(W')) / 10
 * f(W') = 11.8371 - 6.3226*W' + 0.7319*W'^2 - 0.1018*W'^3
 */
object YallopCriterion : VisibilityCriterion {
    override val key = "yallop"
    override val name = "Yallop (1997)"
    override val version = "NAO-TN69"

    override fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult {
        val w = metrics.topocentricCrescentWidthArcmin
        val arcv = metrics.arcvGeometricDeg
        val fW = 11.8371 - 6.3226 * w + 0.7319 * w.pow(2) - 0.1018 * w.pow(3)
        val q = (arcv - fW) / 10.0

        val (zone, desc, status) = when {
            q > 0.216 -> Triple("A", "Mudah terlihat dengan mata telanjang.", VisibilityStatus.MET)
            q > -0.014 -> Triple("B", "Terlihat dalam kondisi langit baik.", VisibilityStatus.MET)
            q > -0.160 -> Triple("C", "Mungkin memerlukan bantuan alat optik.", VisibilityStatus.MARGINAL)
            q > -0.232 -> Triple("D", "Memerlukan bantuan optik (teleskop/binokular).", VisibilityStatus.MARGINAL)
            q > -0.293 -> Triple("E", "Di bawah kemampuan teleskop menurut model.", VisibilityStatus.NOT_MET)
            else -> Triple("F", "Di bawah batas model Yallop (tidak terlihat).", VisibilityStatus.NOT_MET)
        }

        return CriterionResult(
            key = key,
            name = name,
            version = version,
            status = status,
            zoneLabel = "Zona $zone",
            primaryValueLabel = "q = ${q.fmt(3)}",
            thresholdSummary = "A > 0.216 • B > -0.014 • C > -0.160 • D > -0.232",
            interpretationId = desc,
            referenceFrameNote = "ARCV Geometris Toposentrik & Lebar Sabit W'",
            numericScore = q,
            detailLines = listOf(
                "ARCV: ${arcv.fmt(3)}° • W': ${w.fmt(3)}'",
                "f(W'): ${fW.fmt(3)}°",
                "Nilai q = (${arcv.fmt(2)} - ${fW.fmt(2)}) / 10 = ${q.fmt(4)}",
            ),
        )
    }
}

/**
 * 4. Odeh (2004): V = ARCV - f(W)
 * f(W) = 7.1651 - 6.3226*W + 0.7319*W^2 - 0.1018*W^3
 */
object OdehCriterion : VisibilityCriterion {
    override val key = "odeh"
    override val name = "Odeh (2004)"
    override val version = "ICOP-2004"

    override fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult {
        val w = metrics.topocentricCrescentWidthArcmin
        val arcv = metrics.arcvGeometricDeg
        val fW = 7.1651 - 6.3226 * w + 0.7319 * w.pow(2) - 0.1018 * w.pow(3)
        val v = arcv - fW

        val (zone, desc, status) = when {
            v >= 5.65 -> Triple("A", "Terlihat dengan mata telanjang.", VisibilityStatus.MET)
            v >= 2.00 -> Triple("B", "Terlihat dalam kondisi mendukung (mungkin perlu optik).", VisibilityStatus.MET)
            v >= -0.96 -> Triple("C", "Hanya terlihat dengan bantuan alat optik.", VisibilityStatus.MARGINAL)
            else -> Triple("D", "Tidak terlihat meski dengan bantuan alat optik.", VisibilityStatus.NOT_MET)
        }

        return CriterionResult(
            key = key,
            name = name,
            version = version,
            status = status,
            zoneLabel = "Zona $zone",
            primaryValueLabel = "V = ${v.fmt(3)}",
            thresholdSummary = "A ≥ 5.65 • B ≥ 2.00 • C ≥ -0.96 • D < -0.96",
            interpretationId = desc,
            referenceFrameNote = "ARCV Geometris Toposentrik & Lebar Sabit W",
            numericScore = v,
            detailLines = listOf(
                "ARCV: ${arcv.fmt(3)}° • W: ${w.fmt(3)}'",
                "f(W): ${fW.fmt(3)}°",
                "Nilai V = ${arcv.fmt(2)} - ${fW.fmt(2)} = ${v.fmt(4)} (berbeda dari nilai q Yallop)",
            ),
        )
    }
}

/**
 * 5. Danjon Limit: geometric elongation bound (default 7.0°).
 * Treated strictly as a geometric limit, NOT a full visibility predictor.
 */
object DanjonCriterion : VisibilityCriterion {
    override val key = "danjon"
    override val name = "Batas Danjon"
    override val version = "1936-Limit"

    override fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult {
        val elong = metrics.geocentricElongationDeg
        val above = elong >= config.danjonMinElongationDeg
        return CriterionResult(
            key = key,
            name = name,
            version = version,
            status = if (above) VisibilityStatus.GEOMETRIC_ONLY else VisibilityStatus.NOT_MET,
            zoneLabel = if (above) "Di Atas Batas" else "Di Bawah Batas",
            primaryValueLabel = "ARCL ${elong.fmt()}°",
            thresholdSummary = "Batas Elongasi ≥ ${config.danjonMinElongationDeg.fmt(1)}°",
            interpretationId = if (above) {
                "Elongasi melewati batas geometris Danjon (${config.danjonMinElongationDeg.fmt(1)}°). Catatan: berada di atas batas tidak otomatis menjamin hilal terlihat."
            } else {
                "Elongasi di bawah batas Danjon — secara geometris sabit terputus oleh bayangan topografi Bulan."
            },
            referenceFrameNote = "Elongasi Geosentrik • Batas Geometris",
            numericScore = elong,
            detailLines = listOf(
                "Elongasi Geosentrik: ${elong.fmt(3)}°",
                "Elongasi Toposentrik: ${metrics.topocentricElongationDeg.fmt(3)}°",
                "Threshold Batas Danjon: ${config.danjonMinElongationDeg.fmt(1)}°",
            ),
        )
    }
}

/**
 * 6. Custom Criteria: structured rule engine (metric, operator, threshold).
 * Strictly validated with no arbitrary code execution.
 */
class CustomCriterion(private val rules: List<CustomCriteriaRule>) : VisibilityCriterion {
    override val key = "custom"
    override val name = "Kriteria Kustom"
    override val version = "RuleSet-v1"

    override fun evaluate(metrics: SunMoonMetrics, config: HisabCalculationConfig): CriterionResult {
        if (rules.isEmpty()) {
            return CriterionResult(
                key = key,
                name = name,
                version = version,
                status = VisibilityStatus.GEOMETRIC_ONLY,
                zoneLabel = "Tanpa Aturan",
                primaryValueLabel = "0 aturan",
                thresholdSummary = "Tambahkan aturan pada editor Kriteria Kustom",
                interpretationId = "Belum ada aturan kustom yang dikonfigurasi.",
                referenceFrameNote = "Evaluasi Terstruktur",
                numericScore = null,
                detailLines = emptyList(),
            )
        }
        val evals = rules.map { rule ->
            val v = rule.extractValue(metrics)
            val passed = rule.evaluate(metrics)
            Triple(rule, v, passed)
        }
        val allMet = evals.all { it.third }
        val passedCount = evals.count { it.third }
        return CriterionResult(
            key = key,
            name = name,
            version = version,
            status = if (allMet) VisibilityStatus.MET else VisibilityStatus.NOT_MET,
            zoneLabel = "$passedCount/${rules.size} Lolos",
            primaryValueLabel = if (allMet) "Semua Syarat OK" else "$passedCount dari ${rules.size}",
            thresholdSummary = rules.joinToString(" & ") { "${it.metric.name} ${it.operator.symbol} ${it.threshold}" },
            interpretationId = if (allMet) {
                "Seluruh aturan kustom (${rules.size} parameter) terpenuhi."
            } else {
                "Sebagian aturan kustom belum terpenuhi."
            },
            referenceFrameNote = "Aturan Terstruktur (Validasi Rentang)",
            numericScore = passedCount.toDouble() / rules.size.toDouble(),
            detailLines = evals.map { (rule, value, ok) ->
                val vStr = value?.fmt(2) ?: "N/A"
                "${rule.metric.label}: $vStr ${rule.metric.unit} ${rule.operator.symbol} ${rule.threshold.fmt(2)} — ${if (ok) "OK" else "Gagal"}"
            },
        )
    }
}

object HisabCalculator {
    fun calculate(
        localYear: Int,
        localMonth: Int,
        localDay: Int,
        observer: ObserverLocation,
        config: HisabCalculationConfig = HisabCalculationConfig(),
        customRules: List<CustomCriteriaRule> = defaultCustomRules(),
    ): HisabReport {
        val metrics = EphemerisEngine.computeAtSunset(localYear, localMonth, localDay, observer, config)
        val criteria = listOf(
            NeoMabimsCriterion.evaluate(metrics, config),
            WujudulHilalCriterion.evaluate(metrics, config),
            YallopCriterion.evaluate(metrics, config),
            OdehCriterion.evaluate(metrics, config),
            DanjonCriterion.evaluate(metrics, config),
            CustomCriterion(customRules).evaluate(metrics, config),
        )
        val hourly = EphemerisEngine.generateHourlyEphemeris(
            localYear, localMonth, localDay, observer, config.useRefraction,
        )
        return HisabReport(
            location = observer,
            metrics = metrics,
            criteriaResults = criteria,
            config = config,
            customRules = customRules,
            hourlyCurve = hourly,
        )
    }

    fun defaultCustomRules(): List<CustomCriteriaRule> = listOf(
        CustomCriteriaRule(CustomMetric.MOON_ALT_TOPO_APP, ComparisonOp.GTE, 2.0),
        CustomCriteriaRule(CustomMetric.ELONGATION_GEO, ComparisonOp.GTE, 3.0),
        CustomCriteriaRule(CustomMetric.MOON_AGE, ComparisonOp.GTE, 8.0),
    )
}
