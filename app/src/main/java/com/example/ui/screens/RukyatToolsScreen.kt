package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.astronomy.ExtendedAstronomyEngine
import com.example.domain.astronomy.SunMoonMetrics
import com.example.domain.astronomy.VisibilityGridPoint
import com.example.domain.astronomy.VisibilityMapData
import com.example.domain.astronomy.WorshipAndCalendarEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.DateYmd
import com.example.ui.HisabUiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.MetricTile
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandSand
import com.example.ui.theme.BrandSky
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Proportional western horizon diagram at sunset (ghurub) showing the Sun,
 * Moon at real (DAZ, altitude) with bright-limb tilt angle, Neo-MABIMS 3° line,
 * and elongation arc.
 */
@Composable
fun WesternHorizonCanvas(
    metrics: SunMoonMetrics,
    brightLimbAngleDeg: Double,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val cd = String.format(
        Locale.US,
        "Diagram horizon barat saat ghurub: tinggi hilal %.2f derajat, beda azimut %.2f derajat, elongasi %.2f derajat",
        metrics.moon.topocentricApparentAltDeg,
        metrics.dazDeg,
        metrics.topocentricElongationDeg,
    )

    val maxAltSpan = maxOf(10f, (metrics.moon.topocentricApparentAltDeg.toFloat() + 3f).coerceAtMost(24f))
    val maxDazSpan = maxOf(10f, (abs(metrics.dazDeg.toFloat()) + 4f).coerceAtMost(26f))

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(215.dp)
            .clip(RoundedCornerShape(14.dp))
            .semantics { contentDescription = cd },
    ) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.78f
        val topPad = 22f
        val skyHeight = horizonY - topPad
        val centerX = w * 0.5f

        // Sunset gradient sky
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF18192A),
                    Color(0xFF422233),
                    Color(0xFF8C3B2B),
                    Color(0xFFD98F54),
                ),
                startY = 0f,
                endY = horizonY,
            ),
            size = Size(w, horizonY),
        )
        // Ground below horizon
        drawRect(
            color = Color(0xFF1B1413),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY),
        )

        // Subtle altitude grid lines (0°, 3°, 6°)
        val degToPxY = skyHeight / maxAltSpan
        val degToPxX = (w * 0.42f) / maxDazSpan

        fun yForAlt(altDeg: Float): Float = horizonY - altDeg * degToPxY
        fun xForDaz(dazDeg: Float): Float = centerX + dazDeg * degToPxX

        // Horizon 0°
        drawLine(
            color = BrandSand.copy(alpha = 0.85f),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 2.2f,
        )

        // Neo-MABIMS 3° dashed threshold line
        val y3 = yForAlt(3f)
        drawLine(
            color = StatusSuccess.copy(alpha = 0.85f),
            start = Offset(0f, y3),
            end = Offset(w, y3),
            strokeWidth = 1.8f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "3° Neo-MABIMS",
            topLeft = Offset(10f, y3 - 18f),
            style = TextStyle(color = Color(0xFFA7F3D0), fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
        )

        // Sun at (0, ~0°)
        val sunCenter = Offset(xForDaz(0f), yForAlt(metrics.sun.topocentricApparentAltDeg.toFloat().coerceIn(-2f, 2f)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF3C4), Color(0xFFF59E0B), Color.Transparent),
                center = sunCenter,
                radius = 42f,
            ),
            radius = 42f,
            center = sunCenter,
        )
        drawCircle(color = Color(0xFFFFE082), radius = 13f, center = sunCenter)

        // Moon at (DAZ, h)
        val moonAlt = metrics.moon.topocentricApparentAltDeg.toFloat().coerceIn(-1.5f, maxAltSpan - 1f)
        val signedDaz = TimeScaleSignedDaz(metrics.moon.topocentricAzDeg, metrics.sun.topocentricAzDeg)
            .toFloat()
            .coerceIn(-maxDazSpan + 1.5f, maxDazSpan - 1.5f)
        val moonCenter = Offset(xForDaz(signedDaz), yForAlt(moonAlt))

        // Elongation dashed arc line between Sun and Moon
        drawLine(
            color = BrandSky.copy(alpha = 0.85f),
            start = sunCenter,
            end = moonCenter,
            strokeWidth = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
        )

        // Moon bright-limb crescent oriented toward the Sun
        val tiltRad = atan2(sunCenter.y - moonCenter.y, sunCenter.x - moonCenter.x)
        val tiltDeg = (tiltRad * 180.0 / PI).toFloat()
        drawCircle(color = Color(0x33FFFFFF), radius = 20f, center = moonCenter)
        rotate(degrees = tiltDeg, pivot = moonCenter) {
            drawCircle(color = BrandSand, radius = 11f, center = moonCenter)
            drawCircle(color = Color(0xFF2B1C24), radius = 10.2f, center = Offset(moonCenter.x - 4.2f, moonCenter.y))
        }

        // Labels
        drawText(
            textMeasurer = textMeasurer,
            text = "Barat (${String.format(Locale.US, "%.0f°", metrics.sun.topocentricAzDeg)})",
            topLeft = Offset(centerX - 38f, horizonY + 8f),
            style = TextStyle(color = BrandSand, fontSize = 10.sp, fontWeight = FontWeight.Medium),
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "Utara →",
            topLeft = Offset(w - 58f, horizonY + 8f),
            style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp),
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "← Selatan",
            topLeft = Offset(10f, horizonY + 8f),
            style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp),
        )
        val midArc = Offset((sunCenter.x + moonCenter.x) / 2f + 6f, (sunCenter.y + moonCenter.y) / 2f - 10f)
        drawText(
            textMeasurer = textMeasurer,
            text = "ARCL ${String.format(Locale.US, "%.1f°", metrics.topocentricElongationDeg)}",
            topLeft = Offset(midArc.x.coerceIn(10f, w - 90f), midArc.y.coerceIn(8f, horizonY - 22f)),
            style = TextStyle(color = BrandSky, fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "h ${String.format(Locale.US, "%.2f°", metrics.moon.topocentricApparentAltDeg)}  |  χ ${String.format(Locale.US, "%.0f°", brightLimbAngleDeg)}",
            topLeft = Offset(10f, 8f),
            style = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp, fontWeight = FontWeight.Medium),
        )
    }
}

private fun TimeScaleSignedDaz(moonAz: Double, sunAz: Double): Double {
    var d = (moonAz - sunAz) % 360.0
    if (d > 180.0) d -= 360.0
    if (d < -180.0) d += 360.0
    return d
}

/**
 * Indonesia hilal visibility contour map rendered on OpenStreetMap (osmdroid)
 * with translucent clickable polygon cells, arbitrary coordinate inspection,
 * and an offline fallback grid — completely free with no API key required.
 */
@Composable
fun VisibilityMapScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onSelectDate: (Int, Int, Int) -> Unit,
    onRefreshMap: () -> Unit,
    onUseCoordinateForHisab: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(MapCriterionMode.MABIMS) }
    var selectedCell by remember { mutableStateOf<VisibilityGridPoint?>(null) }
    var showGridOverlay by remember { mutableStateOf(true) }
    var mapExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.targetDate, state.config) {
        if (state.visibilityMap == null) onRefreshMap()
    }

    val mapData = state.visibilityMap
    val d = state.targetDate

    val openDatePicker = {
        DatePickerDialog(
            context,
            { _, year, month0, day -> onSelectDate(year, month0 + 1, day) },
            d.year, d.month - 1, d.day,
        ).show()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("map_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("VISIBILITAS NASIONAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Peta Kontur Hilal Indonesia", style = MaterialTheme.typography.titleLarge)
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
                    Surface(
                        onClick = openDatePicker,
                        modifier = Modifier.testTag("map_date_picker"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                WorshipAndCalendarEngine.formatGregorianDate(d.year, d.month, d.day),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    FilterChip(
                        selected = showGridOverlay,
                        onClick = { showGridOverlay = !showGridOverlay },
                        label = { Text("Sel Kontur", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        modifier = Modifier.testTag("map_toggle_grid"),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MapCriterionMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("map_mode_${m.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        if (state.isCalculatingExtended && mapData == null) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (mapData != null) {
            item {
                EditorialCard {
                    Text(
                        "Ketuk sel kontur atau titik mana pun di peta untuk melihat detail koordinat dan parameter hilal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HilalOsmMapPanel(
                        data = mapData,
                        mode = mode,
                        activeLocationName = state.activeLocation.name,
                        activeLat = state.activeLocation.latitudeDeg,
                        activeLon = state.activeLocation.longitudeDeg,
                        selectedPoint = selectedCell,
                        showGridOverlay = showGridOverlay,
                        mapHeight = if (mapExpanded) 520.dp else 360.dp,
                        onToggleExpanded = { mapExpanded = !mapExpanded },
                        onSelectCell = { selectedCell = it },
                        onTapCoordinate = { lat, lon ->
                            scope.launch {
                                val exact = withContext(Dispatchers.Default) {
                                    ExtendedAstronomyEngine.computeVisibilityPointAt(
                                        latDeg = lat,
                                        lonDeg = lon,
                                        year = d.year,
                                        month = d.month,
                                        day = d.day,
                                        config = state.config,
                                    )
                                }
                                selectedCell = exact
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MapLegendRow(mode = mode)
                }
            }

            selectedCell?.let { cell ->
                item {
                    SelectedMapPointCard(
                        cell = cell,
                        onUseForHisab = { onUseCoordinateForHisab(cell.latDeg, cell.lonDeg) },
                    )
                }
            }
        }

        item { DisclaimerBanner() }
    }
}

@Composable
private fun SelectedMapPointCard(
    cell: VisibilityGridPoint,
    onUseForHisab: () -> Unit,
) {
    val latDir = if (cell.latDeg >= 0) "LU" else "LS"
    val lonDir = if (cell.lonDeg >= 0) "BT" else "BB"
    val tzLabel = when (cell.utcOffsetHours) {
        7.0 -> "WIB"
        8.0 -> "WITA"
        9.0 -> "WIT"
        else -> "UTC+${cell.utcOffsetHours.toInt()}"
    }
    val ghurubStr = if (cell.sunsetJdUt > 0.0) {
        "${WorshipAndCalendarEngine.formatJdToLocalTime(cell.sunsetJdUt, cell.utcOffsetHours)} $tzLabel"
    } else {
        "-"
    }

    EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("DETAIL KOORDINAT & PARAMETER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    String.format(Locale.US, "%.4f° %s, %.4f° %s", abs(cell.latDeg), latDir, abs(cell.lonDeg), lonDir),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text("Ghurub lokal: $ghurubStr", style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (cell.mabimsMet) StatusSuccess.copy(alpha = 0.14f) else StatusError.copy(alpha = 0.14f),
            ) {
                Text(
                    text = if (cell.mabimsMet) "MABIMS OK" else if (cell.wujudulMet) "Wujudul" else "Belum",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cell.mabimsMet) StatusSuccess else if (cell.wujudulMet) StatusWarning else StatusError,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricTile(
                label = "Tinggi Hilal (Topo)",
                value = String.format(Locale.US, "%.2f", cell.moonAltDeg),
                unit = "°",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Elongasi (ARCL)",
                value = String.format(Locale.US, "%.2f", cell.elongationDeg),
                unit = "°",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricTile(
                label = "Umur Bulan",
                value = String.format(Locale.US, "%.1f", cell.moonAgeHours),
                unit = "jam",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Iluminasi / DAZ",
                value = String.format(Locale.US, "%.2f", cell.illuminationPercent),
                unit = "%",
                subtitle = String.format(Locale.US, "DAZ: %.2f°", cell.dazDeg),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Neo-MABIMS", style = MaterialTheme.typography.bodySmall)
            Text(if (cell.mabimsMet) "Terpenuhi" else "Belum terpenuhi", style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Wujudul Hilal", style = MaterialTheme.typography.bodySmall)
            Text(if (cell.wujudulMet) "Terpenuhi" else "Belum terpenuhi", style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Yallop (1997)", style = MaterialTheme.typography.bodySmall)
            Text(String.format(Locale.US, "Zona %s (q = %.2f)", cell.yallopZone, cell.yallopQ), style = MonoMetricStyle)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Odeh (2006)", style = MaterialTheme.typography.bodySmall)
            Text(String.format(Locale.US, "Zona %s (V = %.2f)", cell.odehZone, cell.odehV), style = MonoMetricStyle)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onUseForHisab,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("map_use_coord_hisab"),
        ) {
            Icon(Icons.Outlined.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Hitung Detail di Kalkulator Hisab", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MapLegendRow(mode: MapCriterionMode) {
    val items = when (mode) {
        MapCriterionMode.MABIMS -> listOf(
            StatusSuccess to "MABIMS OK",
            StatusWarning to "Wujudul saja",
            StatusError to "Belum",
        )
        MapCriterionMode.YALLOP -> listOf(
            Color(0xFF0E7A50) to "A Mudah",
            Color(0xFFB7791F) to "C Optik",
            Color(0xFFC53030) to "E/F Sulit",
        )
        MapCriterionMode.ODEH -> listOf(
            Color(0xFF0E7A50) to "A Mata",
            Color(0xFFB7791F) to "C Optik",
            Color(0xFF7B1F27) to "D Tidak",
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (color, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
