package com.example.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

enum class SpatialGestureEvent {
    PALM_WAKE_WAVE,
    TACTICAL_SHAKE_LOCK
}

/**
 * Project Minority (Mobile Edition):
 * Uses real hardware Proximity + Accelerometer sensors for touchless palm-wave wake
 * and tactical shake commands without requiring heavy webcam loops.
 */
class MinoritySensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _isArmed = MutableStateFlow(false)
    val isArmed: StateFlow<Boolean> = _isArmed.asStateFlow()

    private val _gestureEvents = MutableSharedFlow<SpatialGestureEvent>(extraBufferCapacity = 4)
    val gestureEvents: SharedFlow<SpatialGestureEvent> = _gestureEvents.asSharedFlow()

    private var lastWaveTimestamp = 0L
    private var lastShakeTimestamp = 0L
    private var wasNear = false

    val hasProximitySensor: Boolean get() = proximitySensor != null
    val hasAccelerometer: Boolean get() = accelSensor != null

    fun setArmed(armed: Boolean) {
        if (_isArmed.value == armed) return
        _isArmed.value = armed
        if (armed) {
            proximitySensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            accelSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        } else {
            sensorManager.unregisterListener(this)
            wasNear = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_isArmed.value) return
        val now = System.currentTimeMillis()

        when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                val maxRange = proximitySensor?.maximumRange ?: 5f
                val isNear = event.values[0] < maxRange
                if (wasNear && !isNear && (now - lastWaveTimestamp) > 1500L) {
                    lastWaveTimestamp = now
                    _gestureEvents.tryEmit(SpatialGestureEvent.PALM_WAKE_WAVE)
                }
                wasNear = isNear
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
                if (gForce > 2.35 && (now - lastShakeTimestamp) > 2200L) {
                    lastShakeTimestamp = now
                    _gestureEvents.tryEmit(SpatialGestureEvent.TACTICAL_SHAKE_LOCK)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
