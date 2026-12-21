package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

data class CompassReading(
    val azimuthDeg: Float,
    val hasSensor: Boolean,
)

/**
 * Observes real device magnetic/rotation-vector compass sensor with low-pass smoothing.
 */
@Composable
fun rememberDeviceCompass(): CompassReading {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    val accelSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val magnetSensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
    val hasSensor = rotationSensor != null || (accelSensor != null && magnetSensor != null)

    val azimuthState = remember { mutableFloatStateOf(0f) }

    DisposableEffect(sensorManager, hasSensor) {
        if (!hasSensor) return@DisposableEffect onDispose {}

        val gravity = FloatArray(3)
        val geomag = FloatArray(3)
        val rMat = FloatArray(9)
        val orient = FloatArray(3)
        var hasGrav = false
        var hasMag = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var newAz: Float? = null
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rMat, event.values)
                    SensorManager.getOrientation(rMat, orient)
                    newAz = Math.toDegrees(orient[0].toDouble()).toFloat()
                } else {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGrav = true
                    } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        System.arraycopy(event.values, 0, geomag, 0, 3)
                        hasMag = true
                    }
                    if (hasGrav && hasMag && SensorManager.getRotationMatrix(rMat, null, gravity, geomag)) {
                        SensorManager.getOrientation(rMat, orient)
                        newAz = Math.toDegrees(orient[0].toDouble()).toFloat()
                    }
                }
                if (newAz != null) {
                    val normalized = (newAz + 360f) % 360f
                    val prev = azimuthState.floatValue
                    var diff = normalized - prev
                    if (diff > 180f) diff -= 360f
                    if (diff < -180f) diff += 360f
                    azimuthState.floatValue = (prev + diff * 0.25f + 360f) % 360f
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magnetSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return CompassReading(azimuthDeg = azimuthState.floatValue, hasSensor = hasSensor)
}
