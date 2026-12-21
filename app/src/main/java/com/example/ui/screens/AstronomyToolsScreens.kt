package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Brightness3
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.astronomy.EclipseEvent
import com.example.domain.astronomy.MonthlyHijriPrediction
import com.example.domain.astronomy.TwilightTimings
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.HisabUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.MetricTile
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.util.Locale

@Composable
fun AnnualHijriScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onChangeYear: (Int) -> Unit,
    onOpenMonthHisab: (Int, Int, Int) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val year = state.selectedHijriYear
    val rows = state.annualHijriPredictions

    LaunchedEffect(year, state.activeLocation, state.config) {
        if (rows.isEmpty()) onChangeYear(year)
    }

    val diffCount = rows.count { it.hasDifference }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("annual_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("PROYEKSI TAHUNAN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Hisab Otomatis 12 Bulan", style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        item {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onChangeYear(year - 1) }, modifier = Modifier.testTag("annual_prev_year")) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Tahun sebelumnya")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$year H", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text(state.activeLocation.name.substringBefore(" ("), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onChangeYear(year + 1) }, modifier = Modifier.testTag("annual_next_year")) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Tahun berikutnya")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "Total Bulan",
                        value = "${rows.size}",
                        unit = "bln",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Potensi Berbeda",
                        value = "$diffCount",
                        unit = "bln",
                        subtitle = "MABIMS vs Wujudul",
                        accentColor = if (diffCount > 0) StatusWarning else StatusSuccess,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onExportCsv,
                    enabled = rows.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("annual_export_csv"),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ekspor Tabel 12 Bulan (CSV)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (state.isCalculatingExtended && rows.isEmpty()) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        items(rows, key = { it.monthNumber }) { p ->
            AnnualMonthCard(
                p = p,
                onClick = { onOpenMonthHisab(p.evalYear, p.evalMonth, p.evalDay) },
            )
        }

        item { DisclaimerBanner() }
    }
}

@Composable
private fun AnnualMonthCard(
    p: MonthlyHijriPrediction,
    onClick: () -> Unit,
) {
    EditorialCard(
        onClick = onClick,
        borderColor = if (p.hasDifference) StatusWarning else MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.testTag("annual_month_${p.monthNumber}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${p.monthNumber}. ${p.monthNameId} ${p.hijriYear} H", style = MaterialTheme.typography.titleSmall)
                Text(
                    String.format(Locale.US, "h %.2f° • ARCL %.2f° • Umur %.1f j", p.moonAltTopoDeg, p.elongationDeg, p.moonAgeHours),
                    style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                )
            }
            if (p.hasDifference) {
                Surface(shape = RoundedCornerShape(999.dp), color = StatusWarningContainer) {
                    Text(
                        "Berbeda",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarning,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            } else {
                Surface(shape = RoundedCornerShape(999.dp), color = StatusSuccessContainer) {
                    Text(
                        "Seragam",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusSuccess,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Neo-MABIMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(p.mabimsStartGregorian, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Wujudul Hilal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(p.wujudulStartGregorian, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Yallop / Odeh", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${p.yallopZone.removePrefix("Zona ")} / ${p.odehZone.removePrefix("Zona ")}",
                    style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
fun EclipseScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onChangeYear: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val year = state.selectedEclipseYear
    val events = state.eclipses

    LaunchedEffect(year, state.activeLocation) {
        if (events.isEmpty()) onChangeYear(year)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("eclipse_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("KUSUF & KHUSUF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Detektor Gerhana Tahunan", style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        item {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onChangeYear(year - 1) }, modifier = Modifier.testTag("eclipse_prev_year")) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Tahun sebelumnya")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$year M", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text("${events.size} peristiwa terdeteksi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onChangeYear(year + 1) }, modifier = Modifier.testTag("eclipse_next_year")) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Tahun berikutnya")
                    }
                }
            }
        }

        if (state.isCalculatingExtended && events.isEmpty()) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (events.isEmpty() && !state.isCalculatingExtended) {
            item {
                EditorialCard {
                    Text("Tidak ada gerhana terdeteksi pada rentang ini.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(events, key = { it.peakJdUt }) { ev ->
                EclipseCard(ev = ev)
            }
        }

        item { DisclaimerBanner() }
    }
}

@Composable
private fun EclipseCard(ev: EclipseEvent) {
    val badgeBg = if (ev.visibleAtLocation) StatusSuccessContainer else StatusInfoContainer
    val badgeFg = if (ev.visibleAtLocation) StatusSuccess else StatusInfo
    EditorialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (ev.isSolar) Icons.Outlined.WbSunny else Icons.Outlined.Brightness3,
                    contentDescription = null,
                    tint = if (ev.isSolar) StatusError else MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(ev.kind.labelId, style = MaterialTheme.typography.titleSmall)
                    Text(ev.peakLocalTimeLabel, style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                }
            }
            Surface(shape = RoundedCornerShape(999.dp), color = badgeBg) {
                Text(
                    if (ev.visibleAtLocation) "Di atas ufuk" else "Di bawah ufuk",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            String.format(
                Locale.US,
                "Kontak: %s  •  Mag: %.2f  •  β: %+.2f°",
                ev.contactSummary, ev.magnitudeEstimate, ev.eclipticLatDeg,
            ),
            style = MonoMetricStyle,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(ev.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Displays real astronomical twilight timings (Civil -6°, Nautical -12°, Astronomical -18°),
 * optimal rukyat window, and interactive pressure/temperature sliders wired into Bennett refraction.
 */
@Composable
fun AtmosphereTwilightCard(
    twilight: TwilightTimings?,
    pressureMbar: Double,
    temperatureC: Double,
    tzShort: String,
    onApplyAtmosphere: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var localP by remember(pressureMbar) { mutableFloatStateOf(pressureMbar.toFloat()) }
    var localT by remember(temperatureC) { mutableFloatStateOf(temperatureC.toFloat()) }

    EditorialCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.WbTwilight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Twilight & Koreksi Atmosfer", style = MaterialTheme.typography.titleSmall)
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (twilight != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Jendela Rukyat Optimal", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "${WorshipAndCalendarEngine.formatDecimalHour(twilight.rukyatWindowStart)} – ${WorshipAndCalendarEngine.formatDecimalHour(twilight.rukyatWindowEnd)} $tzShort",
                        style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            TwilightRow("Sipil (-6°)", twilight.civilDawnHour, twilight.civilDuskHour)
            TwilightRow("Nautikal (-12°)", twilight.nauticalDawnHour, twilight.nauticalDuskHour)
            TwilightRow("Astronomi (-18°)", twilight.astroDawnHour, twilight.astroDuskHour)
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))
        Text("Parameter Refraksi Bennett (Offline)", style = MaterialTheme.typography.labelLarge)
        Text(
            "Menyesuaikan refraksi atmosfer lokal secara langsung tanpa layanan cuaca eksternal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tekanan Udara", style = MaterialTheme.typography.bodySmall)
            Text("${localP.toInt()} mbar", style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold))
        }
        Slider(
            value = localP,
            onValueChange = { localP = it },
            valueRange = 900f..1050f,
            onValueChangeFinished = { onApplyAtmosphere(localP.toDouble(), localT.toDouble()) },
            modifier = Modifier.testTag("atmos_pressure_slider"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Suhu Permukaan", style = MaterialTheme.typography.bodySmall)
            Text(String.format(Locale.US, "%.1f °C", localT), style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold))
        }
        Slider(
            value = localT,
            onValueChange = { localT = it },
            valueRange = 0f..45f,
            onValueChangeFinished = { onApplyAtmosphere(localP.toDouble(), localT.toDouble()) },
            modifier = Modifier.testTag("atmos_temp_slider"),
        )
    }
}

@Composable
private fun TwilightRow(label: String, dawn: Double?, dusk: Double?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
        Text("Fajar ${WorshipAndCalendarEngine.formatDecimalHour(dawn)}", style = MonoMetricStyle, modifier = Modifier.weight(1f))
        Text("Senja ${WorshipAndCalendarEngine.formatDecimalHour(dusk)}", style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.primary))
    }
}
