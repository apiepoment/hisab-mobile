package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.domain.astronomy.VisibilityGridPoint
import com.example.domain.astronomy.VisibilityMapData
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandSand
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File
import java.util.Locale
import kotlin.math.abs

enum class MapCriterionMode(val label: String) {
    MABIMS("Neo-MABIMS"),
    YALLOP("Yallop"),
    ODEH("Odeh"),
}

private enum class OsmLayerOption(val label: String, val tileSource: OnlineTileSourceBase) {
    STREET("Peta OSM", TileSourceFactory.MAPNIK),
    TOPO("Topografi", TileSourceFactory.OpenTopo),
}

fun visibilityCellColor(p: VisibilityGridPoint, mode: MapCriterionMode): Color = when (mode) {
    MapCriterionMode.MABIMS -> when {
        p.mabimsMet -> StatusSuccess
        p.wujudulMet -> StatusWarning
        else -> StatusError
    }

    MapCriterionMode.YALLOP -> when (p.yallopZone) {
        "A" -> Color(0xFF0E7A50)
        "B" -> Color(0xFF34A853)
        "C" -> Color(0xFFB7791F)
        "D" -> Color(0xFFD97706)
        "E" -> Color(0xFFC53030)
        else -> Color(0xFF6B1C23)
    }

    MapCriterionMode.ODEH -> when (p.odehZone) {
        "A" -> Color(0xFF0E7A50)
        "B" -> Color(0xFF34A853)
        "C" -> Color(0xFFB7791F)
        else -> Color(0xFF7B1F27)
    }
}

@Composable
fun HilalOsmMapPanel(
    data: VisibilityMapData,
    mode: MapCriterionMode,
    activeLocationName: String,
    activeLat: Double,
    activeLon: Double,
    selectedPoint: VisibilityGridPoint?,
    showGridOverlay: Boolean,
    mapHeight: Dp,
    onToggleExpanded: () -> Unit,
    onSelectCell: (VisibilityGridPoint) -> Unit,
    onTapCoordinate: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var useOfflineFallback by remember { mutableStateOf(false) }
    var selectedLayer by remember { mutableStateOf(OsmLayerOption.STREET) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OsmLayerOption.entries.forEach { layer ->
                    FilterChip(
                        selected = !useOfflineFallback && selectedLayer == layer,
                        onClick = {
                            useOfflineFallback = false
                            selectedLayer = layer
                        },
                        label = { Text(layer.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("map_layer_${layer.name.lowercase()}"),
                    )
                }
            }
            FilterChip(
                selected = useOfflineFallback,
                onClick = { useOfflineFallback = !useOfflineFallback },
                label = { Text("Grid Offline", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("map_toggle_offline"),
            )
        }

        if (!useOfflineFallback) {
            OpenStreetMapCanvas(
                data = data,
                mode = mode,
                layer = selectedLayer,
                activeLocationName = activeLocationName,
                activeLat = activeLat,
                activeLon = activeLon,
                selectedPoint = selectedPoint,
                showGridOverlay = showGridOverlay,
                mapHeight = mapHeight,
                onToggleExpanded = onToggleExpanded,
                onTapCoordinate = onTapCoordinate,
            )
        } else {
            OfflineGridFallbackMap(
                data = data,
                mode = mode,
                activeLat = activeLat,
                activeLon = activeLon,
                selectedPoint = selectedPoint,
                mapHeight = mapHeight,
                onSelectCell = onSelectCell,
            )
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun OpenStreetMapCanvas(
    data: VisibilityMapData,
    mode: MapCriterionMode,
    layer: OsmLayerOption,
    activeLocationName: String,
    activeLat: Double,
    activeLon: Double,
    selectedPoint: VisibilityGridPoint?,
    showGridOverlay: Boolean,
    mapHeight: Dp,
    onToggleExpanded: () -> Unit,
    onTapCoordinate: (Double, Double) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val indonesiaCenter = remember { GeoPoint(-2.2, 117.5) }

    // Configure osmdroid user agent & cacheDir (zero storage permission required)
    val mapView = remember {
        val cfg = Configuration.getInstance()
        val cacheRoot = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        cfg.osmdroidBasePath = cacheRoot
        cfg.osmdroidTileCache = File(cacheRoot, "tiles").apply { mkdirs() }
        cfg.userAgentValue = "${context.packageName}/1.0"

        MapView(context).apply {
            setTileSource(layer.tileSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 18.0
            controller.setZoom(4.4)
            controller.setCenter(indonesiaCenter)
            // Allow smooth panning & pinching inside LazyColumn
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(mapHeight)
            .clip(RoundedCornerShape(14.dp)),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("osm_hilal_map"),
            factory = { mapView },
            update = { mv ->
                if (mv.tileProvider.tileSource.name() != layer.tileSource.name()) {
                    mv.setTileSource(layer.tileSource)
                }

                mv.overlays.clear()

                // Base tap handler for arbitrary coordinates
                val eventsOverlay = MapEventsOverlay(
                    object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            onTapCoordinate(p.latitude, p.longitude)
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean {
                            onTapCoordinate(p.latitude, p.longitude)
                            return true
                        }
                    },
                )
                mv.overlays.add(eventsOverlay)

                // Translucent clickable hilal visibility grid polygons
                if (showGridOverlay) {
                    val halfLat = 1.0
                    val halfLon = 2.0
                    data.points.forEach { p ->
                        val isSelectedCell = selectedPoint != null &&
                            selectedPoint.latDeg in (p.latDeg - halfLat)..(p.latDeg + halfLat) &&
                            selectedPoint.lonDeg in (p.lonDeg - halfLon)..(p.lonDeg + halfLon)
                        val baseColor = visibilityCellColor(p, mode)
                        val polygon = Polygon(mv).apply {
                            points = listOf(
                                GeoPoint(p.latDeg + halfLat, p.lonDeg - halfLon),
                                GeoPoint(p.latDeg + halfLat, p.lonDeg + halfLon),
                                GeoPoint(p.latDeg - halfLat, p.lonDeg + halfLon),
                                GeoPoint(p.latDeg - halfLat, p.lonDeg - halfLon),
                            )
                            fillPaint.color = baseColor.copy(alpha = if (isSelectedCell) 0.50f else 0.28f).toArgb()
                            outlinePaint.color = if (isSelectedCell) Color.White.toArgb() else baseColor.copy(alpha = 0.75f).toArgb()
                            outlinePaint.strokeWidth = if (isSelectedCell) 5.0f else 1.5f
                            setOnClickListener { _, _, eventPos ->
                                onTapCoordinate(eventPos.latitude, eventPos.longitude)
                                true
                            }
                        }
                        mv.overlays.add(polygon)
                    }
                }

                // Active observer location marker
                val activeMarker = Marker(mv).apply {
                    position = GeoPoint(activeLat, activeLon)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = activeLocationName
                    snippet = String.format(Locale.US, "Lokasi aktif: %.3f°, %.3f°", activeLat, activeLon)
                }
                mv.overlays.add(activeMarker)

                // Selected / inspected coordinate marker
                if (selectedPoint != null) {
                    val latDir = if (selectedPoint.latDeg >= 0) "LU" else "LS"
                    val lonDir = if (selectedPoint.lonDeg >= 0) "BT" else "BB"
                    val selMarker = Marker(mv).apply {
                        position = GeoPoint(selectedPoint.latDeg, selectedPoint.lonDeg)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = String.format(
                            Locale.US,
                            "%.2f°%s, %.2f°%s",
                            abs(selectedPoint.latDeg), latDir,
                            abs(selectedPoint.lonDeg), lonDir,
                        )
                        snippet = String.format(
                            Locale.US,
                            "h %.2f° • ARCL %.2f° • Yallop %s",
                            selectedPoint.moonAltDeg, selectedPoint.elongationDeg, selectedPoint.yallopZone,
                        )
                    }
                    mv.overlays.add(selMarker)
                }

                mv.invalidate()
            },
        )

        // Compact floating map controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MapControlIconButton(
                onClick = { mapView.controller.zoomIn() },
                description = "Perbesar peta",
                tag = "map_zoom_in",
            ) { Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
            MapControlIconButton(
                onClick = { mapView.controller.zoomOut() },
                description = "Perkecil peta",
                tag = "map_zoom_out",
            ) { Icon(Icons.Outlined.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
            MapControlIconButton(
                onClick = { mapView.controller.animateTo(indonesiaCenter, 4.4, 450L) },
                description = "Pusatkan peta Indonesia",
                tag = "map_recenter_indonesia",
            ) { Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
            MapControlIconButton(
                onClick = { mapView.controller.animateTo(GeoPoint(activeLat, activeLon), 7.5, 450L) },
                description = "Fokus ke lokasi aktif",
                tag = "map_focus_observer",
            ) { Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
            MapControlIconButton(
                onClick = onToggleExpanded,
                description = "Ubah tinggi peta",
                tag = "map_toggle_size",
            ) { Icon(Icons.Outlined.OpenInFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        }

        // OpenStreetMap attribution (required by OSM license)
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp),
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Text(
                text = "© OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun MapControlIconButton(
    onClick: () -> Unit,
    description: String,
    tag: String,
    icon: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .testTag(tag)
                .semantics { contentDescription = description },
        ) {
            Box(modifier = Modifier) { icon() }
        }
    }
}

@Composable
private fun OfflineGridFallbackMap(
    data: VisibilityMapData,
    mode: MapCriterionMode,
    activeLat: Double,
    activeLon: Double,
    selectedPoint: VisibilityGridPoint?,
    mapHeight: Dp,
    onSelectCell: (VisibilityGridPoint) -> Unit,
) {
    val rows = data.lats.size
    val cols = data.lons.size
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(mapHeight.coerceAtMost(310.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF102030)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 34.dp, bottom = 22.dp, top = 8.dp, end = 8.dp)
                .pointerInput(data, mode) {
                    detectTapGestures { offset ->
                        val col = (offset.x / (size.width.toFloat() / cols)).toInt().coerceIn(0, cols - 1)
                        val row = (offset.y / (size.height.toFloat() / rows)).toInt().coerceIn(0, rows - 1)
                        val idx = row * cols + col
                        if (idx in data.points.indices) {
                            onSelectCell(data.points[idx])
                        }
                    }
                },
        ) {
            val cellW = size.width / cols
            val cellH = size.height / rows

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val p = data.points[r * cols + c]
                    val fill = visibilityCellColor(p, mode)
                    val isSel = selectedPoint != null &&
                        selectedPoint.latDeg in (p.latDeg - 1.0)..(p.latDeg + 1.0) &&
                        selectedPoint.lonDeg in (p.lonDeg - 2.0)..(p.lonDeg + 2.0)
                    drawRect(
                        color = fill.copy(alpha = if (isSel) 0.85f else 0.58f),
                        topLeft = Offset(c * cellW + 0.8f, r * cellH + 0.8f),
                        size = Size(cellW - 1.6f, cellH - 1.6f),
                    )
                    if (isSel) {
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(c * cellW + 1f, r * cellH + 1f),
                            size = Size(cellW - 2f, cellH - 2f),
                            style = Stroke(width = 3.2f),
                        )
                    }
                }
            }

            fun mapX(lon: Double): Float = ((lon - 92.0) / 52.0).toFloat().coerceIn(0f, 1f) * size.width
            fun mapY(lat: Double): Float = ((7.0 - lat) / 18.0).toFloat().coerceIn(0f, 1f) * size.height

            val islands = listOf(
                listOf(95.3 to 5.5, 97.5 to 4.8, 99.2 to 2.9, 101.6 to 0.7, 103.8 to -1.1, 105.7 to -5.8, 104.2 to -5.7, 102.0 to -3.8, 100.3 to -1.0, 97.8 to 1.6, 95.3 to 4.2),
                listOf(105.8 to -6.1, 107.6 to -6.2, 109.2 to -6.7, 111.5 to -6.8, 114.4 to -8.1, 114.1 to -8.7, 111.5 to -8.3, 108.5 to -7.6, 106.2 to -7.0),
                listOf(114.6 to -8.3, 115.6 to -8.6, 116.6 to -8.8, 118.9 to -8.5, 116.4 to -8.2),
                listOf(109.0 to 1.4, 111.5 to 2.2, 114.8 to 4.5, 117.2 to 4.2, 118.7 to 1.4, 116.5 to -1.8, 115.8 to -3.8, 112.1 to -3.4, 109.5 to -1.4),
                listOf(119.0 to -5.4, 119.7 to -2.5, 121.0 to 0.4, 124.8 to 1.5, 124.5 to 0.4, 121.5 to -0.6, 122.4 to -3.2, 121.5 to -4.7, 120.2 to -5.4),
                listOf(131.0 to -1.2, 134.1 to -1.5, 136.5 to -2.4, 141.0 to -2.7, 141.0 to -8.7, 137.8 to -7.5, 134.8 to -4.4, 132.2 to -2.8),
            )
            islands.forEach { pts ->
                val path = Path().apply {
                    pts.forEachIndexed { idx, (lon, lat) ->
                        if (idx == 0) moveTo(mapX(lon), mapY(lat)) else lineTo(mapX(lon), mapY(lat))
                    }
                    close()
                }
                drawPath(path = path, color = Color.White.copy(alpha = 0.25f))
                drawPath(path = path, color = Color.White.copy(alpha = 0.92f), style = Stroke(width = 2.0f))
            }

            listOf(6.0, 0.0, -6.0, -10.0).forEach { lat ->
                val y = mapY(lat)
                val label = when {
                    lat > 0 -> "${lat.toInt()}°U"
                    lat < 0 -> "${(-lat).toInt()}°S"
                    else -> "0°"
                }
                drawText(
                    textMeasurer = textMeasurer,
                    text = label,
                    topLeft = Offset(-31f, (y - 7f).coerceAtLeast(0f)),
                    style = TextStyle(color = BrandSand.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Medium),
                )
            }
            listOf(94, 106, 118, 130, 142).forEach { lon ->
                val x = mapX(lon.toDouble())
                drawText(
                    textMeasurer = textMeasurer,
                    text = "${lon}°E",
                    topLeft = Offset((x - 14f).coerceIn(0f, size.width - 34f), size.height + 5f),
                    style = TextStyle(color = BrandSand.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Medium),
                )
            }

            if (activeLon in 92.0..144.0 && activeLat in -11.0..7.0) {
                val ax = mapX(activeLon)
                val ay = mapY(activeLat)
                drawCircle(color = BrandBurgundy, radius = 9f, center = Offset(ax, ay))
                drawCircle(color = Color.White, radius = 9f, center = Offset(ax, ay), style = Stroke(width = 2.5f))
            }
        }
    }
}
