package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.astronomy.HisabReport
import com.example.domain.astronomy.MonthlyHijriPrediction
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.DateYmd
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Offline report exporter producing branded A4 PDF reports (via Android PdfDocument)
 * and UTF-8 CSV tables saved inside cacheDir/exports/ and shared via FileProvider.
 * Zero broad storage permissions required.
 */
object HisabExporter {

    private const val EXPORT_SUBDIR = "exports"
    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.cacheDir, EXPORT_SUBDIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun toFileProviderUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun exportHisabPdf(
        context: Context,
        report: HisabReport,
        targetDate: DateYmd,
    ): Uri {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        drawReportPage(page.canvas, report, targetDate)
        doc.finishPage(page)

        val dateTag = String.format(Locale.US, "%04d%02d%02d", targetDate.year, targetDate.month, targetDate.day)
        val outFile = File(ensureExportDir(context), "hisab_laporan_$dateTag.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return toFileProviderUri(context, outFile)
    }

    private fun drawReportPage(canvas: Canvas, report: HisabReport, targetDate: DateYmd) {
        val m = report.metrics
        val loc = report.location
        val margin = 36f
        val contentRight = PAGE_WIDTH - margin

        val burgundyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#790D16") }
        val sandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5D3AF") }
        val lightCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5EFE1") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5C7AE")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5D3AF")
            textSize = 9.5f
        }
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#790D16")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#241F1F")
            textSize = 9.2f
        }
        val boldBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#241F1F")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#241F1F")
            textSize = 8.4f
            typeface = Typeface.MONOSPACE
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#655A52")
            textSize = 7.8f
        }

        // Branded Header Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, burgundyPaint)
        canvas.drawRect(0f, 84f, PAGE_WIDTH.toFloat(), 88f, sandPaint)
        canvas.drawText("HISAB MOBILE — LAPORAN PERHITUNGAN HILAL", margin, 36f, whiteTitle)
        val dateStr = WorshipAndCalendarEngine.formatGregorianDate(targetDate.year, targetDate.month, targetDate.day)
        canvas.drawText("Calculate the Sky. Understand the Hilal.  •  Tanggal Evaluasi: $dateStr", margin, 56f, whiteSub)
        canvas.drawText("Engine: ${m.metadata.engineVersion}  |  ${m.metadata.providerName}", margin, 71f, whiteSub)

        var y = 110f

        // Metadata Box
        canvas.drawRoundRect(margin, y, contentRight, y + 66f, 8f, 8f, lightCardPaint)
        canvas.drawRoundRect(margin, y, contentRight, y + 66f, 8f, 8f, borderPaint)
        val tzShort = loc.timezoneLabel.substringBefore(" ")
        val sunsetStr = WorshipAndCalendarEngine.formatJdToLocalTime(m.sunsetJdUt, loc.utcOffsetHours)
        val ijtimakStr = WorshipAndCalendarEngine.formatJdToLocalTime(m.ijtimak.jdUt, loc.utcOffsetHours, includeDate = true)
        canvas.drawText("Lokasi Pengamatan: ${loc.name}", margin + 12f, y + 18f, boldBody)
        canvas.drawText(
            String.format(
                Locale.US,
                "Koordinat: %.4f°, %.4f°  |  Elevasi: %.0f m  |  Zona: %s",
                loc.latitudeDeg, loc.longitudeDeg, loc.elevationMeters, loc.timezoneLabel,
            ),
            margin + 12f, y + 34f, bodyPaint,
        )
        canvas.drawText("Waktu Ghurub: $sunsetStr $tzShort  |  Ijtimak: $ijtimakStr $tzShort", margin + 12f, y + 50f, monoPaint)
        y += 84f

        // Key Parameters Section
        canvas.drawText("PARAMETER ASTRONOMI SAAT GHURUB", margin, y, sectionTitle)
        y += 10f
        val metricsRows = listOf(
            "Tinggi Bulan (Toposentrik Apparent)" to String.format(Locale.US, "%.3f° (Refraksi: %.3f°)", m.moon.topocentricApparentAltDeg, m.moon.refractionDeg),
            "Tinggi Bulan (Geosentrik / Paralaks)" to String.format(Locale.US, "%.3f° (HP: %.3f°)", m.moon.geocentricAltDeg, m.moon.horizontalParallaxDeg),
            "Elongasi (Toposentrik / Geosentrik)" to String.format(Locale.US, "%.3f° / %.3f°", m.topocentricElongationDeg, m.geocentricElongationDeg),
            "ARCV (Geometris) / Beda Azimut (DAZ)" to String.format(Locale.US, "%.3f° / %.2f°", m.arcvGeometricDeg, m.dazDeg),
            "Umur Bulan / Lama Hilal (Lag)" to String.format(Locale.US, "%.2f jam / %.1f menit", m.moonAgeHours, m.moonsetLagMinutes ?: 0.0),
            "Iluminasi / Lebar Sabit (W')" to String.format(Locale.US, "%.2f%% / %.2f'  (ΔT=%.2f dtk)", m.illuminationPercent, m.topocentricCrescentWidthArcmin, m.deltaTSeconds),
        )
        metricsRows.forEachIndexed { idx, (label, value) ->
            val rowTop = y + idx * 19f
            if (idx % 2 == 0) {
                canvas.drawRect(margin, rowTop, contentRight, rowTop + 19f, Paint().apply { color = Color.parseColor("#FAF6ED") })
            }
            canvas.drawText(label, margin + 8f, rowTop + 13f, bodyPaint)
            canvas.drawText(value, margin + 235f, rowTop + 13f, monoPaint)
        }
        y += metricsRows.size * 19f + 22f

        // 6 Criteria Comparison Section
        canvas.drawText("EVALUASI 6 KRITERIA VISIBILITAS (INDEPENDEN)", margin, y, sectionTitle)
        y += 8f
        canvas.drawRect(margin, y, contentRight, y + 18f, burgundyPaint)
        val headerWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Kriteria", margin + 8f, y + 12.5f, headerWhite)
        canvas.drawText("Status", margin + 150f, y + 12.5f, headerWhite)
        canvas.drawText("Nilai Utama", margin + 255f, y + 12.5f, headerWhite)
        canvas.drawText("Catatan / Zona", margin + 390f, y + 12.5f, headerWhite)
        y += 18f

        report.criteriaResults.forEachIndexed { idx, c ->
            val rowTop = y + idx * 24f
            if (idx % 2 == 1) {
                canvas.drawRect(margin, rowTop, contentRight, rowTop + 24f, Paint().apply { color = Color.parseColor("#FAF6ED") })
            }
            canvas.drawText("${c.name} (v${c.version})", margin + 8f, rowTop + 15f, boldBody)
            canvas.drawText(c.status.labelId, margin + 150f, rowTop + 15f, bodyPaint)
            canvas.drawText(c.primaryValueLabel.take(26), margin + 255f, rowTop + 15f, monoPaint)
            canvas.drawText((c.zoneLabel ?: "-").take(22), margin + 390f, rowTop + 15f, bodyPaint)
            canvas.drawLine(margin, rowTop + 24f, contentRight, rowTop + 24f, borderPaint)
        }
        y += report.criteriaResults.size * 24f + 22f

        // 24h Ephemeris Excerpt (every 2 hours + 17/18/19 around sunset)
        canvas.drawText("RINGKASAN EFEMERIS PER JAM ($tzShort)", margin, y, sectionTitle)
        y += 8f
        canvas.drawRect(margin, y, contentRight, y + 17f, lightCardPaint)
        canvas.drawText("Jam", margin + 8f, y + 12f, boldBody)
        canvas.drawText("Alt Matahari", margin + 75f, y + 12f, boldBody)
        canvas.drawText("Az Matahari", margin + 165f, y + 12f, boldBody)
        canvas.drawText("Alt Bulan", margin + 255f, y + 12f, boldBody)
        canvas.drawText("Az Bulan", margin + 335f, y + 12f, boldBody)
        canvas.drawText("ARCL", margin + 415f, y + 12f, boldBody)
        canvas.drawText("Ilum", margin + 475f, y + 12f, boldBody)
        y += 17f

        val excerpt = report.hourlyCurve.filter { it.hourLocal % 2 == 0 || it.hourLocal in 17..19 }
        excerpt.take(15).forEachIndexed { idx, row ->
            val rowTop = y + idx * 15f
            canvas.drawText(String.format(Locale.US, "%02d:00", row.hourLocal), margin + 8f, rowTop + 11f, monoPaint)
            canvas.drawText(String.format(Locale.US, "%+6.2f°", row.sunAltDeg), margin + 75f, rowTop + 11f, monoPaint)
            canvas.drawText(String.format(Locale.US, "%6.2f°", row.sunAzDeg), margin + 165f, rowTop + 11f, monoPaint)
            canvas.drawText(String.format(Locale.US, "%+6.2f°", row.moonAltDeg), margin + 255f, rowTop + 11f, monoPaint)
            canvas.drawText(String.format(Locale.US, "%6.2f°", row.moonAzDeg), margin + 335f, rowTop + 11f, monoPaint)
            canvas.drawText(String.format(Locale.US, "%5.2f°", row.elongationDeg), margin + 415f, rowTop + 11f, monoPaint)
            canvas.drawText(String.format(Locale.US, "%5.2f%%", row.illuminationPercent), margin + 475f, rowTop + 11f, monoPaint)
        }

        // Footer Disclaimer
        canvas.drawLine(margin, PAGE_HEIGHT - 54f, contentRight, PAGE_HEIGHT - 54f, borderPaint)
        canvas.drawText(
            "Catatan Ilmiah: Prediksi astronomi tidak menggantikan keputusan otoritas resmi atau hasil rukyat aktual.",
            margin, PAGE_HEIGHT - 38f, mutedPaint,
        )
        canvas.drawText(
            "Referensi: ${m.metadata.referenceFrame}  •  Refraksi: ${if (report.config.useRefraction) String.format(Locale.US, "Bennett P=%.0f mbar, T=%.1f°C", report.config.pressureMbar, report.config.temperatureC) else "Nonaktif"}",
            margin, PAGE_HEIGHT - 26f, mutedPaint,
        )
    }

    fun exportEphemerisCsv(
        context: Context,
        report: HisabReport,
        targetDate: DateYmd,
    ): Uri {
        val dateTag = String.format(Locale.US, "%04d%02d%02d", targetDate.year, targetDate.month, targetDate.day)
        val outFile = File(ensureExportDir(context), "hisab_efemeris_$dateTag.csv")
        val content = buildString {
            appendLine("# HISAB Mobile Ephemeris Export")
            appendLine("# Location: ${report.location.name} (${report.location.latitudeDeg}, ${report.location.longitudeDeg})")
            appendLine("# Date: $dateTag")
            appendLine("# Timezone: ${report.location.timezoneLabel}")
            appendLine("jam_lokal,sun_alt_deg,sun_az_deg,moon_alt_deg,moon_az_deg,elongation_deg,illumination_pct")
            report.hourlyCurve.forEach { r ->
                appendLine(
                    String.format(
                        Locale.US,
                        "%02d:00,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f",
                        r.hourLocal, r.sunAltDeg, r.sunAzDeg, r.moonAltDeg, r.moonAzDeg, r.elongationDeg, r.illuminationPercent,
                    ),
                )
            }
        }
        outFile.writeText(content, Charsets.UTF_8)
        return toFileProviderUri(context, outFile)
    }

    fun exportAnnualHijriCsv(
        context: Context,
        predictions: List<MonthlyHijriPrediction>,
        hijriYear: Int,
        locationName: String,
    ): Uri {
        val outFile = File(ensureExportDir(context), "hisab_hijriah_${hijriYear}H.csv")
        val content = buildString {
            appendLine("# HISAB Mobile 12-Month Hijri Prediction ($hijriYear H)")
            appendLine("# Location: $locationName")
            appendLine("# Disclaimer: Prediksi astronomi tidak menggantikan keputusan otoritas resmi atau hasil rukyat aktual.")
            appendLine("bulan_ke,nama_bulan,moon_alt_topo_deg,elongation_deg,moon_age_hours,awal_neo_mabims,awal_wujudul_hilal,zona_yallop,zona_odeh,berbeda")
            predictions.forEach { p ->
                appendLine(
                    String.format(
                        Locale.US,
                        "%d,\"%s\",%.3f,%.3f,%.2f,\"%s\",\"%s\",\"%s\",\"%s\",%s",
                        p.monthNumber, p.monthNameId, p.moonAltTopoDeg, p.elongationDeg, p.moonAgeHours,
                        p.mabimsStartGregorian, p.wujudulStartGregorian, p.yallopZone, p.odehZone,
                        if (p.hasDifference) "YA" else "TIDAK",
                    ),
                )
            }
        }
        outFile.writeText(content, Charsets.UTF_8)
        return toFileProviderUri(context, outFile)
    }

    fun shareFileUri(
        context: Context,
        uri: Uri,
        mimeType: String,
        title: String,
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
