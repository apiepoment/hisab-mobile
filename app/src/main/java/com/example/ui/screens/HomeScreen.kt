package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Brightness3
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalculationHistoryEntity
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.HisabUiState
import com.example.ui.MainTab
import com.example.ui.SubScreen
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.HisabLogoBanner
import com.example.ui.components.MoonPhaseGraphic
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandBurgundyDeep
import com.example.ui.theme.BrandSand
import com.example.ui.theme.BrandSky
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import java.util.Locale

@Composable
fun HomeScreen(
    state: HisabUiState,
    history: List<CalculationHistoryEntity>,
    onSelectTab: (MainTab) -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onJumpToIjtimak: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenHistoryItem: (CalculationHistoryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = state.todayMetrics
    val loc = state.activeLocation
    val todayLabel = WorshipAndCalendarEngine.formatGregorianDate(
        state.today.year, state.today.month, state.today.day,
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Brand Logo Header (User's actual HISAB Mobile logo on Burgundy)
        item {
            HisabLogoBanner(height = 58.dp)
        }

        // Date & Location bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.todayHijri.formatted() + " (Est.)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    onClick = onOpenLocationPicker,
                    modifier = Modifier.testTag("home_location_button"),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Lokasi aktif",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = loc.name.substringBefore(" ("),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Hero Moon Phase & Live Astronomy Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1E1718), BrandBurgundyDeep, BrandBurgundy),
                        ),
                    )
                    .padding(18.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KONDISI LANGIT SAAT INI",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandSand.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = metrics?.phaseNameId ?: "Menghitung...",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = metrics?.let {
                                    "Iluminasi ${String.format(Locale.US, "%.1f", it.illuminationPercent)}% • Elongasi ${String.format(Locale.US, "%.1f", it.geocentricElongationDeg)}°"
                                } ?: "Meeus ELP2000-lite",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandSky,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (metrics != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    HeroMiniStat(
                                        label = "Tinggi Bulan",
                                        value = "${String.format(Locale.US, "%.1f", metrics.moon.topocentricApparentAltDeg)}°",
                                    )
                                    HeroMiniStat(
                                        label = "Ghurub",
                                        value = WorshipAndCalendarEngine.formatJdToLocalTime(
                                            metrics.sunsetJdUt, loc.utcOffsetHours,
                                        ).take(5),
                                    )
                                }
                            }
                        }
                        MoonPhaseGraphic(
                            illuminationPercent = metrics?.illuminationPercent ?: 0.0,
                            isWaxing = metrics?.isWaxing ?: true,
                            size = 94.dp,
                            darkDiskColor = Color(0xFF231316),
                            litDiskColor = BrandSand,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onSelectTab(MainTab.HISAB) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_open_hisab_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandSand,
                            contentColor = BrandBurgundyDeep,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buka Kalkulator Hilal", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Next Ijtimak Highlight Card
        if (state.nextIjtimak != null) {
            item {
                val ijText = WorshipAndCalendarEngine.formatJdToLocalTime(
                    state.nextIjtimak.jdUt, loc.utcOffsetHours, includeDate = true,
                )
                EditorialCard(
                    onClick = onJumpToIjtimak,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.testTag("home_next_ijtimak_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NightsStay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column {
                                Text(
                                    text = "Ijtimak (Konjungsi) Berikutnya",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$ijText ${loc.timezoneLabel.substringBefore(" ")}",
                                    style = MonoMetricStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                )
                                Text(
                                    text = "Ketuk untuk hitung hilal pada tanggal ini",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Hitung ijtimak",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Quick Access Module Grid
        item {
            Text(
                text = "Akses Cepat Modul",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAccessTile(
                    icon = Icons.Outlined.Explore,
                    title = "Kiblat & Salat",
                    subtitle = "Kompas & jadwal",
                    onClick = { onOpenSubScreen(SubScreen.WORSHIP) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_worship"),
                )
                QuickAccessTile(
                    icon = Icons.Outlined.Visibility,
                    title = "Observasi",
                    subtitle = "Jurnal lapangan",
                    onClick = { onOpenSubScreen(SubScreen.OBSERVATION) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_observation"),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAccessTile(
                    icon = Icons.Outlined.Public,
                    title = "Efemeris",
                    subtitle = "Posisi 24 jam",
                    onClick = { onSelectTab(MainTab.SKY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_sky"),
                )
                QuickAccessTile(
                    icon = Icons.Outlined.AutoStories,
                    title = "Ilmu Falak",
                    subtitle = "Panduan metode",
                    onClick = { onOpenSubScreen(SubScreen.EDUCATION) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_education"),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAccessTile(
                    icon = Icons.Outlined.Map,
                    title = "Peta Hilal",
                    subtitle = "Kontur Indonesia",
                    onClick = { onOpenSubScreen(SubScreen.VISIBILITY_MAP) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_visibility_map"),
                )
                QuickAccessTile(
                    icon = Icons.Outlined.CameraAlt,
                    title = "AR Finder",
                    subtitle = "Bidik ufuk barat",
                    onClick = { onOpenSubScreen(SubScreen.AR_SKY_FINDER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_ar_finder"),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAccessTile(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "12 Bulan",
                    subtitle = "Hisab 1 tahun",
                    onClick = { onOpenSubScreen(SubScreen.ANNUAL_HIJRI) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_annual_hijri"),
                )
                QuickAccessTile(
                    icon = Icons.Outlined.Brightness3,
                    title = "Gerhana",
                    subtitle = "Kusuf & Khusuf",
                    onClick = { onOpenSubScreen(SubScreen.ECLIPSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_eclipse"),
                )
            }
        }

        // Today's Prayer mini preview
        if (state.todayPrayers != null) {
            item {
                val p = state.todayPrayers
                EditorialCard(onClick = { onOpenSubScreen(SubScreen.WORSHIP) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Jadwal Salat Hari Ini", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "Detail",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        PrayerMiniCol("Subuh", WorshipAndCalendarEngine.formatDecimalHour(p.fajr))
                        PrayerMiniCol("Dzuhur", WorshipAndCalendarEngine.formatDecimalHour(p.dhuhr))
                        PrayerMiniCol("Ashar", WorshipAndCalendarEngine.formatDecimalHour(p.asr))
                        PrayerMiniCol("Maghrib", WorshipAndCalendarEngine.formatDecimalHour(p.maghrib), highlight = true)
                        PrayerMiniCol("Isya", WorshipAndCalendarEngine.formatDecimalHour(p.isha))
                    }
                }
            }
        }

        // Recent Saved Calculations
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Riwayat Hisab Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (history.isNotEmpty()) {
                    Surface(
                        onClick = { onOpenSubScreen(SubScreen.HISTORY) },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                    ) {
                        Text(
                            "Lihat Semua",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                        Column {
                            Text("Belum ada riwayat tersimpan", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Jalankan kalkulasi di tab Hisab lalu simpan hasil untuk perbandingan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(history.take(3), key = { it.id }) { item ->
                EditorialCard(onClick = { onOpenHistoryItem(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "h ${String.format(Locale.US, "%.2f", item.moonAltitudeDeg)}° • ARCL ${String.format(Locale.US, "%.2f", item.elongationDeg)}° • Yallop ${item.yallopZone}",
                                style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (item.neoMabimsMet) StatusSuccessContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = if (item.neoMabimsMet) "MABIMS OK" else "Belum",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.neoMabimsMet) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Scientific Honesty Disclaimer
        item {
            DisclaimerBanner()
        }
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = BrandSky.copy(alpha = 0.85f))
        Text(
            value,
            style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold, color = Color.White),
        )
    }
}

@Composable
private fun QuickAccessTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PrayerMiniCol(label: String, time: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = time,
            style = MonoMetricStyle.copy(
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}
