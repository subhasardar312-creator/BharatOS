package com.bharatos.launcher.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class TiltOrientationSample(
    val pitchDeg: Float,
    val rollDeg: Float
)

/**
 * BHARAT OS Module 77: Shared Sensor Fusion & Ambient Environment Engine.
 * Provides tilt-compensated compass equations, low-pass filtering,
 * and genuine hardware fusion capability detection.
 */
object BharatSensorFusionEngine {

    fun lowPassFilter(previous: Float, current: Float, alpha: Float = 0.18f): Float {
        val safeAlpha = alpha.coerceIn(0.01f, 0.99f)
        return previous + safeAlpha * (current - previous)
    }

    fun computePitchRollDeg(ax: Float, ay: Float, az: Float): TiltOrientationSample {
        val norm = sqrt((ax * ax + ay * ay + az * az).toDouble()).coerceAtLeast(1e-6)
        val nx = ax / norm
        val ny = ay / norm
        val nz = az / norm
        val pitchRad = atan2(-nx, sqrt(ny * ny + nz * nz))
        val rollRad = atan2(ny, nz)
        return TiltOrientationSample(
            pitchDeg = Math.toDegrees(pitchRad).toFloat(),
            rollDeg = Math.toDegrees(rollRad).toFloat()
        )
    }

    fun computeTiltCompensatedAzimuthDeg(
        ax: Float,
        ay: Float,
        az: Float,
        mx: Float,
        my: Float,
        mz: Float
    ): Float {
        val tilt = computePitchRollDeg(ax, ay, az)
        val pitch = Math.toRadians(tilt.pitchDeg.toDouble())
        val roll = Math.toRadians(tilt.rollDeg.toDouble())

        val xH = mx * cos(pitch) + mz * sin(pitch)
        val yH = mx * sin(roll) * sin(pitch) + my * cos(roll) - mz * sin(roll) * cos(pitch)
        var azDeg = Math.toDegrees(atan2(-yH, xH)).toFloat()
        if (azDeg < 0f) azDeg += 360f
        return azDeg
    }

    fun hasHardwareRotationVector(context: Context): Boolean {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        return sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null
    }
}
