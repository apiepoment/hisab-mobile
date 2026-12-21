package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.HisabUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.theme.MonoMetricStyle
import java.util.Calendar

@Composable
fun CalendarScreen(
    state: HisabUiState,
    hijriOffsetDays: Int,
    onOffsetChange: (Int) -> Unit,
    onJumpToDateHisab: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var viewYear by remember { mutableIntStateOf(state.today.year) }
    var viewMonth by remember { mutableIntStateOf(state.today.month) }
    var selectedDay by remember { mutableIntStateOf(state.today.day) }

    var convYear by remember { mutableIntStateOf(state.today.year) }
    var convMonth by remember { mutableIntStateOf(state.today.month) }
    var convDay by remember { mutableIntStateOf(state.today.day) }
    val convHijri = remember(convYear, convMonth, convDay, hijriOffsetDays) {
        WorshipAndCalendarEngine.gregorianToHijri(convYear, convMonth, convDay, hijriOffsetDays)
    }

    val daysInMonth = remember(viewYear, viewMonth) {
        Calendar.getInstance().apply { set(viewYear, viewMonth - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val firstDayOfWeek = remember(viewYear, viewMonth) {
        Calendar.getInstance().apply { set(viewYear, viewMonth - 1, 1) }.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun
    }

    val selectedHijri = remember(viewYear, viewMonth, selectedDay, hijriOffsetDays) {
        WorshipAndCalendarEngine.gregorianToHijri(viewYear, viewMonth, selectedDay.coerceAtMost(daysInMonth), hijriOffsetDays)
    }
    val events = remember(state.todayHijri.year, hijriOffsetDays) {
        WorshipAndCalendarEngine.majorEventsForHijriYear(state.todayHijri.year, hijriOffsetDays)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("KALENDER HIJRIAH", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Kalender & Konversi", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Tanggal Hijriah bersifat prediksi/estimasi tabular dan dapat dikoreksi ±2 hari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Offset Correction Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Koreksi:", style = MaterialTheme.typography.labelMedium)
                (-2..2).forEach { off ->
                    FilterChip(
                        selected = hijriOffsetDays == off,
                        onClick = { onOffsetChange(off) },
                        label = { Text(if (off > 0) "+$off" else "$off") },
                    )
                }
            }
        }

        // Monthly Grid
        item {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        if (viewMonth == 1) {
                            viewMonth = 12; viewYear -= 1
                        } else viewMonth -= 1
                        selectedDay = 1
                    }) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Bulan sebelumnya")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${WorshipAndCalendarEngine.GREGORIAN_MONTHS_ID[viewMonth - 1]} $viewYear",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "${selectedHijri.monthNameId} ${selectedHijri.year} H (Est.)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = {
                        if (viewMonth == 12) {
                            viewMonth = 1; viewYear += 1
                        } else viewMonth += 1
                        selectedDay = 1
                    }) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Bulan berikutnya")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                // Day headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val totalCells = firstDayOfWeek + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0..6) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - firstDayOfWeek + 1
                                if (dayNum in 1..daysInMonth) {
                                    val isToday = viewYear == state.today.year && viewMonth == state.today.month && dayNum == state.today.day
                                    val isSelected = dayNum == selectedDay
                                    val hDate = WorshipAndCalendarEngine.gregorianToHijri(viewYear, viewMonth, dayNum, hijriOffsetDays)
                                    val isStartOfHijri = hDate.day == 1
                                    Surface(
                                        onClick = { selectedDay = dayNum },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.95f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> Color.Transparent
                                        },
                                        border = if (isStartOfHijri && !isSelected) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                        } else null,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(2.dp),
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            Text(
                                                text = "${hDate.day}",
                                                style = MonoMetricStyle.copy(
                                                    fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                                ),
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                                    isStartOfHijri -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            WorshipAndCalendarEngine.formatGregorianDate(viewYear, viewMonth, selectedDay.coerceAtMost(daysInMonth)),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "${selectedHijri.formatted()} (Prediksi)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Button(
                        onClick = { onJumpToDateHisab(viewYear, viewMonth, selectedDay.coerceAtMost(daysInMonth)) },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Hisab Hilal")
                    }
                }
            }
        }

        // Date Converter Card
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Konverter Masehi → Hijriah", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            WorshipAndCalendarEngine.formatGregorianDate(convYear, convMonth, convDay),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            convHijri.formatted(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Surface(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m0, d ->
                                    convYear = y; convMonth = m0 + 1; convDay = d
                                },
                                convYear, convMonth - 1, convDay,
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            "Pilih Tanggal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        // Islamic Major Events
        item {
            Text(
                "Hari Besar Islam ${state.todayHijri.year} H (Estimasi)",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        items(events, key = { it.title }) { ev ->
            EditorialCard(onClick = { onJumpToDateHisab(ev.gregorianYear, ev.gregorianMonth, ev.gregorianDay) }) {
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
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Column {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            Text(ev.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(ev.hijriLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            WorshipAndCalendarEngine.formatGregorianDate(ev.gregorianYear, ev.gregorianMonth, ev.gregorianDay),
                            style = MonoMetricStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        )
                    }
                }
            }
        }

        item { DisclaimerBanner() }
    }
}
