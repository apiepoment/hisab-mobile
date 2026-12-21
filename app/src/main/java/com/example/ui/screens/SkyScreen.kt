package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.HisabUiState
import com.example.ui.components.AltitudeCurveChart
import com.example.ui.components.EditorialCard
import com.example.ui.components.MetricTile
import com.example.ui.components.MoonPhaseGraphic
import com.example.ui.theme.BrandSand
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun SkyScreen(
    state: HisabUiState,
    onApplyAtmosphere: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = state.hisabReport
    val m = state.todayMetrics
    val loc = state.activeLocation
    val hourly = report?.hourlyCurve.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("DASHBOARD ASTRONOMI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Langit & Efemeris", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Lokasi: ${loc.name} • ${loc.timezoneLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (m != null) {
            item {
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FASE BULAN REAL-TIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(m.phaseNameId, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Iluminasi ${String.format(Locale.US, "%.2f", m.illuminationPercent)}% • Umur ${String.format(Locale.US, "%.1f", m.moonAgeHours)} jam",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Jarak Bulan: ${String.format(Locale.US, "%,.0f", m.moon.distanceKm)} km",
                                style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            )
                        }
                        MoonPhaseGraphic(
                            illuminationPercent = m.illuminationPercent,
                            isWaxing = m.isWaxing,
                            size = 86.dp,
                            litDiskColor = BrandSand,
                        )
                    }
                }
            }

            // Sun & Moon equatorial/horizontal snapshot
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "Matahari (Alt / Az)",
                        value = String.format(Locale.US, "%.1f°", m.sun.topocentricApparentAltDeg),
                        subtitle = "Az ${String.format(Locale.US, "%.1f°", m.sun.topocentricAzDeg)} • Dec ${String.format(Locale.US, "%.2f°", m.sun.decDeg)}",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Bulan (Alt / Az)",
                        value = String.format(Locale.US, "%.1f°", m.moon.topocentricApparentAltDeg),
                        subtitle = "Az ${String.format(Locale.US, "%.1f°", m.moon.topocentricAzDeg)} • Dec ${String.format(Locale.US, "%.2f°", m.moon.decDeg)}",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "RA Matahari / Bulan",
                        value = "${String.format(Locale.US, "%.1f°", m.sun.raDeg)}",
                        subtitle = "Bulan: ${String.format(Locale.US, "%.1f°", m.moon.raDeg)}",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Semi-Diameter Bulan",
                        value = String.format(Locale.US, "%.2f", m.moon.semidiameterArcmin),
                        unit = "'",
                        subtitle = "Paralaks: ${String.format(Locale.US, "%.3f°", m.moon.horizontalParallaxDeg)}",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Twilight timings & editable Bennett refraction controls
        item {
            AtmosphereTwilightCard(
                twilight = state.twilight,
                pressureMbar = state.config.pressureMbar,
                temperatureC = state.config.temperatureC,
                tzShort = loc.timezoneLabel.substringBefore(" "),
                onApplyAtmosphere = onApplyAtmosphere,
            )
        }

        // 24-hour curve chart
        item {
            EditorialCard {
                Text(
                    "Grafik Altitude Matahari & Bulan",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Tanggal evaluasi: ${WorshipAndCalendarEngine.formatGregorianDate(state.targetDate.year, state.targetDate.month, state.targetDate.day)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                AltitudeCurveChart(rows = hourly, highlightHour = 18)
            }
        }

        // Ephemeris table header
        item {
            Column {
                Text("Tabel Efemeris Per Jam (${loc.timezoneLabel.substringBefore(" ")})", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Jam", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                        Text("☉ Alt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("☽ Alt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("ARCL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Ilum", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                    }
                }
            }
        }

        items(hourly, key = { it.hourLocal }) { row ->
            val highlight = row.hourLocal == 18 || row.hourLocal == 6
            Surface(
                color = if (highlight) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            String.format("%02d:00", row.hourLocal),
                            style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(0.7f),
                        )
                        Text(
                            String.format(Locale.US, "%+.1f°", row.sunAltDeg),
                            style = MonoMetricStyle,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            String.format(Locale.US, "%+.1f°", row.moonAltDeg),
                            style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            String.format(Locale.US, "%.1f°", row.elongationDeg),
                            style = MonoMetricStyle,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            String.format(Locale.US, "%.1f%%", row.illuminationPercent),
                            style = MonoMetricStyle,
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }
        }

        if (m != null) {
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text("Metadata Sumber Efemeris", style = MaterialTheme.typography.titleSmall)
                    Text(m.metadata.providerName, style = MaterialTheme.typography.bodySmall)
                    Text("Rentang validitas: ${m.metadata.validYearRange} • ${m.metadata.timeScaleNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
