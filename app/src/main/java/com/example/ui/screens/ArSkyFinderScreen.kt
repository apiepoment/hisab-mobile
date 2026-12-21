package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.HisabUiState
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandSand
import com.example.ui.theme.BrandSky
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2

private data class OrientationReading(
    val azimuthDeg: Float,
    val pitchDeg: Float,
    val hasSensor: Boolean,
)

@Composable
private fun rememberDeviceOrientation(): OrientationReading {
    val context = LocalContext.current
    var azimuth by remember { mutableFloatStateOf(270f) }
    var pitch by remember { mutableFloatStateOf(5f) }
    var hasSensor by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val accelVals = FloatArray(3)
        val magVals = FloatArray(3)
        val rotMatrix = FloatArray(9)
        val outMatrix = FloatArray(9)
        val orientVals = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        // Remap for portrait camera pointing forward (back of phone faces sky)
                        SensorManager.remapCoordinateSystem(rotMatrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, outMatrix)
                        SensorManager.getOrientation(outMatrix, orientVals)
                        val az = ((orientVals[0] * 180.0 / PI).toFloat() + 360f) % 360f
                        val p = (-(orientVals[1] * 180.0 / PI)).toFloat()
                        azimuth = azimuth + ((az - azimuth + 540f) % 360f - 180f) * 0.25f
                        azimuth = (azimuth + 360f) % 360f
                        pitch = pitch + (p - pitch) * 0.25f
                        hasSensor = true
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelVals, 0, 3)
                        if (rotSensor == null && SensorManager.getRotationMatrix(rotMatrix, null, accelVals, magVals)) {
                            SensorManager.remapCoordinateSystem(rotMatrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, outMatrix)
                            SensorManager.getOrientation(outMatrix, orientVals)
                            val az = ((orientVals[0] * 180.0 / PI).toFloat() + 360f) % 360f
                            val p = (-(orientVals[1] * 180.0 / PI)).toFloat()
                            azimuth = (az + 360f) % 360f
                            pitch = p
                            hasSensor = true
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magVals, 0, 3)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotSensor != null) {
            sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose { sm.unregisterListener(listener) }
    }

    return OrientationReading(azimuth, pitch, hasSensor)
}

/**
 * AR Sky Finder showing live CameraX preview (when CAMERA permission is granted)
 * overlaid with real-time sensor reticle tracking the Sun and Moon/Hilal positions.
 * Falls back gracefully to a dark sky horizon dome if camera permission is denied.
 */
@Composable
fun ArSkyFinderScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val orientation = rememberDeviceOrientation()
    val textMeasurer = rememberTextMeasurer()

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraFailed by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPerm = granted }

    val metrics = state.todayMetrics
    val moonAz = (metrics?.moon?.topocentricAzDeg ?: 272.0).toFloat()
    val moonAlt = (metrics?.moon?.topocentricApparentAltDeg ?: 4.0).toFloat()
    val sunAz = (metrics?.sun?.topocentricAzDeg ?: 266.0).toFloat()
    val sunAlt = (metrics?.sun?.topocentricApparentAltDeg ?: -1.0).toFloat()

    val dMoonAz = signedDelta(moonAz, orientation.azimuthDeg)
    val dMoonAlt = moonAlt - orientation.pitchDeg
    val guideText = when {
        !orientation.hasSensor -> "Sensor orientasi tidak terdeteksi — menampilkan simulasi arah Barat."
        kotlin.math.abs(dMoonAz) < 4f && kotlin.math.abs(dMoonAlt) < 4f -> "Terkunci pada arah Bulan/Hilal!"
        else -> buildString {
            append(if (dMoonAz > 0) "Geser Kanan ${dMoonAz.toInt()}°" else "Geser Kiri ${(-dMoonAz).toInt()}°")
            append(" • ")
            append(if (dMoonAlt > 0) "Angkat ${dMoonAlt.toInt()}°" else "Turunkan ${(-dMoonAlt).toInt()}°")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1320), Color(0xFF2B131B), Color(0xFF140C0C)),
                ),
            ),
    ) {
        if (hasCameraPerm && !cameraFailed) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener(
                        {
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                )
                            }.onFailure { cameraFailed = true }
                        },
                        ContextCompat.getMainExecutor(ctx),
                    )
                    previewView
                },
            )
            // Subtle dim scrim so overlay remains readable over bright sky
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        }

        // Real-time Horizon & Celestial Object Reticle Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fovH = 55f
            val fovV = 75f
            val cx = size.width / 2f
            val cy = size.height / 2f
            val pxPerDegX = size.width / fovH
            val pxPerDegY = size.height / fovV

            // Horizon line (alt = 0°)
            val horizonY = cy + orientation.pitchDeg * pxPerDegY
            if (horizonY in -40f..(size.height + 40f)) {
                drawLine(
                    color = BrandSand.copy(alpha = 0.7f),
                    start = Offset(0f, horizonY),
                    end = Offset(size.width, horizonY),
                    strokeWidth = 2f,
                )
                drawText(
                    textMeasurer = textMeasurer,
                    text = "UFUK 0°",
                    topLeft = Offset(16f, horizonY - 22f),
                    style = TextStyle(color = BrandSand, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                )
            }

            // Center targeting crosshair
            drawCircle(color = Color.White.copy(alpha = 0.6f), radius = 26f, center = Offset(cx, cy), style = Stroke(width = 2f))
            drawLine(Color.White.copy(alpha = 0.6f), Offset(cx - 38f, cy), Offset(cx - 12f, cy), strokeWidth = 2f)
            drawLine(Color.White.copy(alpha = 0.6f), Offset(cx + 12f, cy), Offset(cx + 38f, cy), strokeWidth = 2f)
            drawLine(Color.White.copy(alpha = 0.6f), Offset(cx, cy - 38f), Offset(cx, cy - 12f), strokeWidth = 2f)
            drawLine(Color.White.copy(alpha = 0.6f), Offset(cx, cy + 12f), Offset(cx, cy + 38f), strokeWidth = 2f)

            // Draw Sun marker
            val sx = cx + signedDelta(sunAz, orientation.azimuthDeg) * pxPerDegX
            val sy = cy - (sunAlt - orientation.pitchDeg) * pxPerDegY
            if (sx in -30f..(size.width + 30f) && sy in -30f..(size.height + 30f)) {
                drawCircle(color = Color(0xFFF59E0B), radius = 16f, center = Offset(sx, sy))
                drawText(
                    textMeasurer = textMeasurer,
                    text = "Matahari",
                    topLeft = Offset(sx - 24f, sy + 20f),
                    style = TextStyle(color = Color(0xFFFFE082), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                )
            }

            // Draw Moon/Hilal target marker (clamped to screen edge with indicator if off-screen)
            val rawMx = cx + dMoonAz * pxPerDegX
            val rawMy = cy - dMoonAlt * pxPerDegY
            val mx = rawMx.coerceIn(36f, size.width - 36f)
            val my = rawMy.coerceIn(110f, size.height - 150f)
            val onScreen = rawMx in 20f..(size.width - 20f) && rawMy in 90f..(size.height - 130f)

            drawCircle(
                color = if (onScreen) BrandSky else BrandBurgundy,
                radius = if (onScreen) 24f else 18f,
                center = Offset(mx, my),
                style = Stroke(width = 3.5f),
            )
            drawCircle(color = BrandSand, radius = 9f, center = Offset(mx, my))
            drawText(
                textMeasurer = textMeasurer,
                text = if (onScreen) "Hilal / Bulan" else "Arah Hilal →",
                topLeft = Offset((mx - 40f).coerceIn(12f, size.width - 110f), my + 26f),
                style = TextStyle(color = BrandSand, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
        }

        // Top HUD Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ar_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Column {
                    Text("AR SKY FINDER", style = MaterialTheme.typography.labelSmall, color = BrandSand)
                    Text("Pemburu Hilal Horizon", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
            if (!hasCameraPerm || cameraFailed) {
                Button(
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandSand, contentColor = BrandBurgundy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("ar_enable_camera"),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kamera", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Bottom Telemetry & Guidance Overlay
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xCC181012),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(guideText, style = MaterialTheme.typography.titleSmall, color = BrandSand)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        String.format(Locale.US, "Kamera Az: %.1f°  Pitch: %+.1f°", orientation.azimuthDeg, orientation.pitchDeg),
                        style = MonoMetricStyle.copy(color = Color.White),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        String.format(Locale.US, "Bulan Az: %.1f°  Alt: %+.1f°", moonAz, moonAlt),
                        style = MonoMetricStyle.copy(color = BrandSky),
                    )
                    Text(
                        if (hasCameraPerm && !cameraFailed) "Live Kamera" else "Mode Sensor",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandSand,
                    )
                }
            }
        }
    }
}

private fun signedDelta(targetDeg: Float, currentDeg: Float): Float {
    var d = (targetDeg - currentDeg) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}
