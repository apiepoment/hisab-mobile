package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.astronomy.ExtendedAstronomyEngine
import com.example.domain.astronomy.PrayerMethod
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.HisabUiState
import com.example.ui.components.EditorialCard
import com.example.ui.components.MetricTile
import com.example.ui.components.rememberDeviceCompass
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandSand
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusSuccess
import java.util.Locale
import kotlin.math.abs

@Composable
fun WorshipScreen(
    state: HisabUiState,
    prayerMethod: PrayerMethod,
    isHanafiAsr: Boolean,
    onBack: () -> Unit,
    onSelectMethod: (PrayerMethod) -> Unit,
    onToggleHanafi: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val compass = rememberDeviceCompass()
    val qibla = state.qibla
    val prayers = state.todayPrayers
    val loc = state.activeLocation
    val qiblaAz = qibla?.azimuthFromNorthDeg ?: 295.0
    val relativeDelta = if (compass.hasSensor) {
        val d = ((qiblaAz - compass.azimuthDeg) % 360.0 + 360.0) % 360.0
        if (d > 180.0) d - 360.0 else d
    } else 0.0
    val aligned = compass.hasSensor && abs(relativeDelta) < 6.0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("IBADAH & KIBLAT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Waktu Salat & Arah Kiblat", style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        // Qibla Compass Card
        item {
            EditorialCard {
                Text("Kompas Arah Kiblat", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (compass.hasSensor) {
                        if (aligned) "Perangkat tepat menghadap arah Kiblat" else "Putar perangkat hingga jarum merah sejajar ke atas"
                    } else {
                        "Sensor kompas tidak terdeteksi — menampilkan azimuth Kiblat statis dari Utara Sejati"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (aligned) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    QiblaCompassDial(
                        headingDeg = if (compass.hasSensor) compass.azimuthDeg else 0f,
                        qiblaAzimuthDeg = qiblaAz.toFloat(),
                        aligned = aligned,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        label = "Azimuth Kiblat",
                        value = String.format(Locale.US, "%.2f", qiblaAz),
                        unit = "°",
                        subtitle = "Dari Utara Sejati",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Jarak ke Ka'bah",
                        value = String.format(Locale.US, "%,.0f", qibla?.distanceKm ?: 0.0),
                        unit = "km",
                        subtitle = loc.name.substringBefore(" ("),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (qibla?.rashdulQiblatLocalHour != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Rashdul Qiblat Harian", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${WorshipAndCalendarEngine.formatDecimalHour(qibla.rashdulQiblatLocalHour)} ${loc.timezoneLabel.substringBefore(" ")}",
                                style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }
            }
        }

        // Prayer Schedule Card
        item {
            EditorialCard {
                Text("Jadwal Salat Hari Ini", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${loc.name} • ${WorshipAndCalendarEngine.formatGregorianDate(state.today.year, state.today.month, state.today.day)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PrayerMethod.entries.take(2).forEach { m ->
                        FilterChip(
                            selected = prayerMethod == m,
                            onClick = { onSelectMethod(m) },
                            label = { Text(m.name, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mazhab Ashar Hanafi (bayangan 2x)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isHanafiAsr, onCheckedChange = onToggleHanafi)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (prayers != null) {
                    val rows = listOf(
                        "Imsak" to prayers.imsak,
                        "Subuh (Fajr)" to prayers.fajr,
                        "Terbit (Syuruq)" to prayers.sunrise,
                        "Dhuha" to prayers.dhuha,
                        "Dzuhur" to prayers.dhuhr,
                        "Ashar" to prayers.asr,
                        "Maghrib (Ghurub)" to prayers.maghrib,
                        "Isya" to prayers.isha,
                    )
                    rows.forEachIndexed { idx, (label, hour) ->
                        val isMaghrib = label.startsWith("Maghrib")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isMaghrib) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isMaghrib) FontWeight.Bold else FontWeight.Normal,
                                color = if (isMaghrib) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                WorshipAndCalendarEngine.formatDecimalHour(hour),
                                style = MonoMetricStyle.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMaghrib) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Metode: ${prayers.methodName} • Ihtiyath +${prayers.ihtiyathMinutes} menit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Annual Rashdul Qiblat (Istiwa A'zam)
        item {
            val annualDates = ExtendedAstronomyEngine.annualRashdulQiblatDates(state.today.year)
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Text("Istiwa A'zam (Rashdul Qiblat Tahunan)", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Matahari melintas tepat di atas Ka'bah — bayangan benda tegak menunjuk arah Kiblat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                annualDates.forEachIndexed { idx, (dateLabel, timeLabel) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(dateLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(timeLabel, style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.primary))
                    }
                    if (idx < annualDates.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QiblaCompassDial(
    headingDeg: Float,
    qiblaAzimuthDeg: Float,
    aligned: Boolean,
) {
    val ringColor = if (aligned) StatusSuccess else MaterialTheme.colorScheme.outlineVariant
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLow
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val cd = stringResource(R.string.cd_qibla_compass)

    Box(
        modifier = Modifier
            .size(210.dp)
            .clip(CircleShape)
            .semantics { contentDescription = "$cd ${String.format(Locale.US, "%.1f", qiblaAzimuthDeg)}°" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.45f

            drawCircle(color = bgColor, radius = r, center = c)
            drawCircle(color = ringColor, radius = r, center = c, style = Stroke(width = if (aligned) 8f else 3f))

            rotate(degrees = -headingDeg, pivot = c) {
                for (deg in 0 until 360 step 15) {
                    val isCardinal = deg % 90 == 0
                    rotate(degrees = deg.toFloat(), pivot = c) {
                        drawLine(
                            color = if (deg == 0) BrandBurgundy else tickColor,
                            start = Offset(c.x, c.y - r + 4f),
                            end = Offset(c.x, c.y - r + if (isCardinal) 22f else 12f),
                            strokeWidth = if (isCardinal) 4f else 2f,
                        )
                    }
                }
                // Qibla pointer arrow
                rotate(degrees = qiblaAzimuthDeg, pivot = c) {
                    val arrowPath = Path().apply {
                        moveTo(c.x, c.y - r + 24f)
                        lineTo(c.x - 16f, c.y - 12f)
                        lineTo(c.x, c.y - 24f)
                        lineTo(c.x + 16f, c.y - 12f)
                        close()
                    }
                    drawPath(path = arrowPath, color = if (aligned) StatusSuccess else BrandBurgundy)
                    drawLine(
                        color = if (aligned) StatusSuccess else BrandBurgundy,
                        start = c,
                        end = Offset(c.x, c.y - r + 32f),
                        strokeWidth = 6f,
                    )
                    // Ka'bah gold square marker
                    drawCircle(color = BrandSand, radius = 10f, center = Offset(c.x, c.y - r + 16f))
                }
            }
            // Center pivot
            drawCircle(color = BrandBurgundy, radius = 10f, center = c)
        }
    }
}
