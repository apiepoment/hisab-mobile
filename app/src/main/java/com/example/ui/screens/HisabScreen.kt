package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.astronomy.ComparisonOp
import com.example.domain.astronomy.CriterionResult
import com.example.domain.astronomy.CustomMetric
import com.example.domain.astronomy.HisabCalculationConfig
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.HisabUiState
import com.example.ui.components.AltitudeCurveChart
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.MetricTile
import com.example.ui.components.VisibilityStatusBadge
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HisabScreen(
    state: HisabUiState,
    onSelectDate: (Int, Int, Int) -> Unit,
    onShiftDate: (Int) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onUpdateConfig: (HisabCalculationConfig) -> Unit,
    onAddCustomRule: (CustomMetric, ComparisonOp, Double) -> Unit,
    onRemoveCustomRule: (Int) -> Unit,
    onSaveReport: () -> Unit,
    onShareReport: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onRecalculate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val report = state.hisabReport
    val loc = state.activeLocation
    val d = state.targetDate
    var showAdvanced by remember { mutableStateOf(false) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var expandedCriterionKey by remember { mutableStateOf<String?>(null) }

    val openDatePicker = {
        DatePickerDialog(
            context,
            { _, year, month0, day -> onSelectDate(year, month0 + 1, day) },
            d.year, d.month - 1, d.day,
        ).show()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("KALKULATOR HILAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Hisab Multi-Metode", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Evaluasi independen 6 kriteria saat Matahari terbenam (ghurub).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.isCalculating) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        // Inputs Card (Date, Location, Refraction/Topocentric, Advanced)
        item {
            EditorialCard {
                // Date stepper & picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { onShiftDate(-1) },
                        modifier = Modifier.testTag("hisab_prev_day"),
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Hari sebelumnya")
                    }
                    Surface(
                        onClick = openDatePicker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hisab_date_picker"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = WorshipAndCalendarEngine.formatGregorianDate(d.year, d.month, d.day),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    IconButton(
                        onClick = { onShiftDate(1) },
                        modifier = Modifier.testTag("hisab_next_day"),
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Hari berikutnya")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Location selector button
                Surface(
                    onClick = onOpenLocationPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hisab_location_picker"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(loc.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${String.format(Locale.US, "%.4f", loc.latitudeDeg)}°, ${String.format(Locale.US, "%.4f", loc.longitudeDeg)}° • ${loc.elevationMeters.toInt()} m • ${loc.timezoneLabel}",
                                    style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                )
                            }
                        }
                        Text("Ubah", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Parameter Chips
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.config.useRefraction,
                        onClick = { onUpdateConfig(state.config.copy(useRefraction = !state.config.useRefraction)) },
                        label = { Text("Refraksi Atmosfer") },
                    )
                    FilterChip(
                        selected = state.config.useTopocentricForMabims,
                        onClick = {
                            onUpdateConfig(state.config.copy(useTopocentricForMabims = !state.config.useTopocentricForMabims))
                        },
                        label = { Text(if (state.config.useTopocentricForMabims) "Toposentrik" else "Geosentrik") },
                    )
                    FilterChip(
                        selected = showAdvanced,
                        onClick = { showAdvanced = !showAdvanced },
                        label = { Text("Parameter Lanjut") },
                        leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Ambang Batas Kriteria & Aturan Kustom", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThresholdButton(
                                label = "MABIMS h ≥ ${String.format(Locale.US, "%.1f", state.config.mabimsMinAltitudeDeg)}°",
                                onDec = { onUpdateConfig(state.config.copy(mabimsMinAltitudeDeg = (state.config.mabimsMinAltitudeDeg - 0.5).coerceAtLeast(0.0))) },
                                onInc = { onUpdateConfig(state.config.copy(mabimsMinAltitudeDeg = (state.config.mabimsMinAltitudeDeg + 0.5).coerceAtMost(10.0))) },
                                modifier = Modifier.weight(1f),
                            )
                            ThresholdButton(
                                label = "ARCL ≥ ${String.format(Locale.US, "%.1f", state.config.mabimsMinElongationDeg)}°",
                                onDec = { onUpdateConfig(state.config.copy(mabimsMinElongationDeg = (state.config.mabimsMinElongationDeg - 0.2).coerceAtLeast(1.0))) },
                                onInc = { onUpdateConfig(state.config.copy(mabimsMinElongationDeg = (state.config.mabimsMinElongationDeg + 0.2).coerceAtMost(15.0))) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                String.format(Locale.US, "Refraksi Bennett (P=%.0f mbar, T=%.1f°C)", state.config.pressureMbar, state.config.temperatureC),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Switch(
                                checked = state.config.useRefraction,
                                onCheckedChange = { onUpdateConfig(state.config.copy(useRefraction = it)) },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Aturan Kustom (${state.customRules.size})", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { showAddRuleDialog = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah")
                            }
                        }
                        state.customRules.forEachIndexed { idx, rule ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${rule.metric.label} ${rule.operator.symbol} ${rule.threshold} ${rule.metric.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onRemoveCustomRule(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus aturan", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRecalculate,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hisab_calculate_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Hitung Posisi Hilal", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onSaveReport,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hisab_save_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Simpan ke riwayat", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = onShareReport,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hisab_share_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Bagikan teks", modifier = Modifier.size(18.dp))
                    }
                }
                if (report != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onExportPdf,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("hisab_export_pdf"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ekspor PDF", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("hisab_export_csv"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ekspor CSV", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (report != null) {
            val m = report.metrics
            // Sunset & Ijtimak Metadata Banner
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Waktu Ghurub (Sunset)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${WorshipAndCalendarEngine.formatJdToLocalTime(m.sunsetJdUt, loc.utcOffsetHours)} ${loc.timezoneLabel.substringBefore(" ")}",
                                style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Ijtimak Terdekat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                WorshipAndCalendarEngine.formatJdToLocalTime(m.ijtimak.jdUt, loc.utcOffsetHours, includeDate = true),
                                style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            // Primary Astronomical Metrics Grid
            item {
                Text("Metrik Astronomi Saat Ghurub", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "Tinggi Hilal (Topo)",
                        value = String.format(Locale.US, "%.2f", m.moon.topocentricApparentAltDeg),
                        unit = "°",
                        subtitle = "Geo: ${String.format(Locale.US, "%.2f", m.moon.geocentricAltDeg)}°",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Elongasi (ARCL)",
                        value = String.format(Locale.US, "%.2f", m.topocentricElongationDeg),
                        unit = "°",
                        subtitle = "Geo: ${String.format(Locale.US, "%.2f", m.geocentricElongationDeg)}°",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "Umur Bulan",
                        value = String.format(Locale.US, "%.2f", m.moonAgeHours),
                        unit = "jam",
                        subtitle = if (m.moonAgeHours >= 0) "Pasca ijtimak" else "Pra ijtimak",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Lama Hilal (Lag)",
                        value = m.moonsetLagMinutes?.let { String.format(Locale.US, "%.1f", it) } ?: "0.0",
                        unit = "mnt",
                        subtitle = m.moonsetJdUt?.let { "Set: ${WorshipAndCalendarEngine.formatJdToLocalTime(it, loc.utcOffsetHours).take(5)}" } ?: "Terbenam duluan",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "ARCV / DAZ",
                        value = String.format(Locale.US, "%.2f", m.arcvGeometricDeg),
                        unit = "°",
                        subtitle = "DAZ: ${String.format(Locale.US, "%.2f", m.dazDeg)}°",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Iluminasi / W'",
                        value = String.format(Locale.US, "%.2f", m.illuminationPercent),
                        unit = "%",
                        subtitle = "W': ${String.format(Locale.US, "%.2f", m.topocentricCrescentWidthArcmin)}'",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Proportional Western Horizon Geometry Diagram
            item {
                EditorialCard {
                    Text("Visualisasi Geometri Hilal Saat Ghurub", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Posisi proporsional Matahari & Bulan terhadap ufuk barat, garis batas 3° Neo-MABIMS, dan kemiringan sabit (χ).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WesternHorizonCanvas(
                        metrics = m,
                        brightLimbAngleDeg = state.brightLimbAngleDeg,
                    )
                }
            }

            // Six Independent Method Evaluation Cards
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Perbandingan 6 Kriteria Visibilitas", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Setiap metode dievaluasi secara independen dengan rumus dan definisinya sendiri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(report.criteriaResults, key = { it.key }) { criterion ->
                CriterionCard(
                    criterion = criterion,
                    expanded = expandedCriterionKey == criterion.key,
                    onToggle = {
                        expandedCriterionKey = if (expandedCriterionKey == criterion.key) null else criterion.key
                    },
                )
            }

            // 24-Hour Altitude Chart
            item {
                EditorialCard {
                    Text("Kurva Ketinggian Matahari & Bulan (24 Jam)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    AltitudeCurveChart(
                        rows = report.hourlyCurve,
                        highlightHour = 18,
                    )
                }
            }

            // Ephemeris Precision Validation Card (Geocentric vs Topocentric Parallax & Refraction)
            item {
                val parallaxDelta = m.moon.topocentricGeometricAltDeg - m.moon.geocentricAltDeg
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text("Validasi Efemeris: Geosentrik vs Toposentrik", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Koreksi Paralaks (Δh)", style = MaterialTheme.typography.bodySmall)
                        Text(String.format(Locale.US, "%+.3f° (HP %.3f°)", parallaxDelta, m.moon.horizontalParallaxDeg), style = MonoMetricStyle)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Koreksi Refraksi (ΔR)", style = MaterialTheme.typography.bodySmall)
                        Text(String.format(Locale.US, "%+.3f°", m.moon.refractionDeg), style = MonoMetricStyle)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ΔT (TT − UT1)", style = MaterialTheme.typography.bodySmall)
                        Text(String.format(Locale.US, "%.2f detik", m.deltaTSeconds), style = MonoMetricStyle)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Engine: ${m.metadata.engineVersion} • ${m.metadata.providerName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Refraksi: ${if (state.config.useRefraction) String.format(Locale.US, "Bennett (P=%.0f mbar, T=%.1f°C)", state.config.pressureMbar, state.config.temperatureC) else "Nonaktif (Geometris Murni)"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { DisclaimerBanner() }
    }

    if (showAddRuleDialog) {
        AddCustomRuleDialog(
            onDismiss = { showAddRuleDialog = false },
            onAdd = { metric, op, threshold ->
                onAddCustomRule(metric, op, threshold)
                showAddRuleDialog = false
            },
        )
    }
}

@Composable
private fun CriterionCard(
    criterion: CriterionResult,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    EditorialCard(onClick = onToggle, modifier = Modifier.testTag("criterion_${criterion.key}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(criterion.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "v${criterion.version}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = criterion.primaryValueLabel,
                    style = MonoMetricStyle.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VisibilityStatusBadge(status = criterion.status, customLabel = criterion.zoneLabel)
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = criterion.interpretationId,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Syarat: ${criterion.thresholdSummary}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("Kerangka: ${criterion.referenceFrameNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                criterion.detailLines.forEach { line ->
                    Text("• $line", style = MonoMetricStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize))
                }
            }
        }
    }
}

@Composable
private fun ThresholdButton(
    label: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            IconButton(onClick = onDec) { Text("−", style = MaterialTheme.typography.titleMedium) }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = onInc) { Text("+", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun AddCustomRuleDialog(
    onDismiss: () -> Unit,
    onAdd: (CustomMetric, ComparisonOp, Double) -> Unit,
) {
    var selectedMetric by remember { mutableStateOf(CustomMetric.MOON_ALT_TOPO_APP) }
    var selectedOp by remember { mutableStateOf(ComparisonOp.GTE) }
    var thresholdText by remember { mutableStateOf("2.0") }
    var metricMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Aturan Kustom") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { metricMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(selectedMetric.label, maxLines = 1)
                }
                DropdownMenu(expanded = metricMenuOpen, onDismissRequest = { metricMenuOpen = false }) {
                    CustomMetric.entries.forEach { metric ->
                        DropdownMenuItem(
                            text = { Text("${metric.label} (${metric.unit})") },
                            onClick = {
                                selectedMetric = metric
                                metricMenuOpen = false
                            },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComparisonOp.entries.forEach { op ->
                        FilterChip(
                            selected = selectedOp == op,
                            onClick = { selectedOp = op },
                            label = { Text(op.symbol) },
                        )
                    }
                }
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it },
                    label = { Text("Ambang Batas (${selectedMetric.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = thresholdText.replace(',', '.').toDoubleOrNull() ?: return@Button
                    onAdd(selectedMetric, selectedOp, v)
                },
            ) { Text("Tambah") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
