package com.example.browser.vr

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Lightweight gyroscope/rotation-vector tracker creating gentle 3D spatial parallax
 * on the browser panel in response to real head/device motion.
 */
class VrHeadParallaxSensor(
    context: Context,
    private val onParallaxChanged: (yawDeg: Float, pitchDeg: Float) -> Unit,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private var baselineYaw: Float? = null
    private var baselinePitch: Float? = null
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    fun start() {
        gyroSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        baselineYaw = null
        baselinePitch = null
    }

    fun recenter() {
        baselineYaw = null
        baselinePitch = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientation)

        val yawDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
        val pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat()

        if (baselineYaw == null || baselinePitch == null) {
            baselineYaw = yawDeg
            baselinePitch = pitchDeg
            return
        }

        var dYaw = yawDeg - baselineYaw!!
        if (dYaw > 180f) dYaw -= 360f
        if (dYaw < -180f) dYaw += 360f
        val dPitch = pitchDeg - baselinePitch!!

        // Subtle spatial parallax response
        onParallaxChanged((dYaw * 0.28f), (dPitch * 0.22f))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
