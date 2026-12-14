package com.shadowvault.core.security

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock

/**
 * Ivmeölçer: telefon yüzü aşağı (z ekseni ≈ -9.8 m/s²) ~400 ms durursa [onFlip] çağrılır.
 * Not: Android 9+ arka planda sensör olaylarını kısıtlar; zaten arka plana geçince kilitlediğimiz
 * için izleme yalnızca ön plandayken (SecureActivity onStart/onStop) yapılır — ayrı servis gerekmez.
 */
class FlipToLockMonitor(context: Context, private val onFlip: () -> Unit) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var downSince = 0L

    fun start() {
        downSince = 0L
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() = sm.unregisterListener(this)

    override fun onSensorChanged(e: SensorEvent) {
        val z = e.values[2]
        if (z < FACE_DOWN_Z) {
            val now = SystemClock.elapsedRealtime()
            if (downSince == 0L) downSince = now
            else if (now - downSince >= HOLD_MS) { downSince = 0L; onFlip() }
        } else downSince = 0L
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object { const val FACE_DOWN_Z = -7.5f; const val HOLD_MS = 400L }
}
