package com.damien.archvision.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.Surface
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

data class SensorData(
    // Linear acceleration, gravity removed (m/s²)
    val accelerationX: Float,
    val accelerationY: Float,
    val accelerationZ: Float,

    // Orientation (degrees)
    val pitch: Float,
    val roll: Float,
    val yaw: Float,

    // Orientation quaternion
    val quaternionX: Float,
    val quaternionY: Float,
    val quaternionZ: Float,
    val quaternionW: Float
)

class DeviceSensors(
    context: Context,
    private val onSensorData: (SensorData) -> Unit
) : SensorEventListener {

    companion object {
        private const val TAG = "DeviceSensors"
        private const val RAD_TO_DEG = 57.29577951308232f
        private const val SENSOR_DELAY = SensorManager.SENSOR_DELAY_GAME
        private const val MIN_UPDATE_INTERVAL_MS = 16L
        private const val ALPHA = 0.85f
    }

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val display =
        context.getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)

    private val handler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)

    private val rotationVectorSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val linearAccelerationSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private val rotationMatrix = FloatArray(9)
    private val screenMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var hasOrientation = false

    private val acceleration = FloatArray(3)
    private val filteredAcceleration = FloatArray(3)
    private val gravity = FloatArray(3)
    private val magneticField = FloatArray(3)

    private var hasAccelerometer = false
    private var hasMagnetometer = false

    private var useRotationVector = false
    private var useLinearAcceleration = false

    private var lastUpdateTime = 0L

    private var pitch = 0f
    private var yaw = 0f
    private var roll = 0f

    private var quaternionX = 0f
    private var quaternionY = 0f
    private var quaternionZ = 0f
    private var quaternionW = 1f

    @Synchronized
    fun start() {
        if (!running.compareAndSet(false, true)) return

        lastUpdateTime = 0L
        hasAccelerometer = false
        hasMagnetometer = false
        hasOrientation = false


        useRotationVector = register(rotationVectorSensor)
        useLinearAcceleration = register(linearAccelerationSensor)

        // The accelerometer covers either fallback; register it once
        if (!useRotationVector || !useLinearAcceleration) {
            register(accelerometerSensor)
        }

        if (!useRotationVector) {
            Log.w(TAG, "Rotation vector unavailable. Using fallback sensors.")
            register(magnetometerSensor)
        }

        Log.d(TAG, "Device sensors started")
    }

    private fun register(sensor: Sensor?): Boolean =
        sensor != null &&
                sensorManager.registerListener(this, sensor, SENSOR_DELAY)

    @Synchronized
    fun stop() {
        if (!running.compareAndSet(true, false)) return

        sensorManager.unregisterListener(this)
        lastUpdateTime = 0L

        Log.d(TAG, "Device sensors stopped")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!running.get() || event == null || event.values.size < 3) return

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> updateRotationVector(event.values)
            Sensor.TYPE_ACCELEROMETER -> updateAccelerometer(event.values)
            Sensor.TYPE_MAGNETIC_FIELD -> updateMagnetometer(event.values)
            Sensor.TYPE_LINEAR_ACCELERATION -> filterAcceleration(event.values)
        }
    }

    private fun updateRotationVector(values: FloatArray) {
        SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
        updateScreenOrientation()
        publishData()
    }

    private fun updateAccelerometer(values: FloatArray) {
        for (i in 0..2) {
            gravity[i] = ALPHA * gravity[i] + (1f - ALPHA) * values[i]
        }
        hasAccelerometer = true

        if (!useRotationVector) updateFallbackOrientation()

        if (!useLinearAcceleration) {
            for (i in 0..2) {
                acceleration[i] = values[i] - gravity[i]
            }
            filterAcceleration(acceleration)
        }
    }

    private fun updateMagnetometer(values: FloatArray) {
        for (i in 0..2) {
            magneticField[i] = values[i]
        }
        hasMagnetometer = true

        updateFallbackOrientation()
    }

    private fun filterAcceleration(values: FloatArray) {
        for (i in 0..2) {
            filteredAcceleration[i] =
                ALPHA * filteredAcceleration[i] + (1f - ALPHA) * values[i]
        }
        publishData()
    }

    private fun updateFallbackOrientation() {
        if (!hasAccelerometer || !hasMagnetometer) return

        val success = SensorManager.getRotationMatrix(
            rotationMatrix,
            null,
            gravity,
            magneticField
        )
        if (!success) return

        updateScreenOrientation()
        publishData()
    }

    // Adjusts the rotation matrix for the current screen rotation
    private fun updateScreenOrientation() {
        val (axisX, axisY) = when (display.rotation) {
            Surface.ROTATION_90 ->
                SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 ->
                SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 ->
                SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else ->
                SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

        SensorManager.remapCoordinateSystem(
            rotationMatrix,
            axisX,
            axisY,
            screenMatrix
        )
        SensorManager.getOrientation(screenMatrix, orientationAngles)
        updateQuaternion(screenMatrix)

        yaw = orientationAngles[0] * RAD_TO_DEG
        pitch = orientationAngles[1] * RAD_TO_DEG
        roll = orientationAngles[2] * RAD_TO_DEG

        hasOrientation = true

    }

    private fun updateQuaternion(m: FloatArray) {
        val r00 = m[0]
        val r01 = m[1]
        val r02 = m[2]
        val r10 = m[3]
        val r11 = m[4]
        val r12 = m[5]
        val r20 = m[6]
        val r21 = m[7]
        val r22 = m[8]

        val trace = r00 + r11 + r22

        val x: Float
        val y: Float
        val z: Float
        val w: Float

        if (trace > 0f) {
            val s = sqrt(trace + 1f) * 2f
            w = 0.25f * s
            x = (r21 - r12) / s
            y = (r02 - r20) / s
            z = (r10 - r01) / s
        } else if (r00 > r11 && r00 > r22) {
            val s = sqrt(1f + r00 - r11 - r22) * 2f
            w = (r21 - r12) / s
            x = 0.25f * s
            y = (r01 + r10) / s
            z = (r02 + r20) / s
        } else if (r11 > r22) {
            val s = sqrt(1f + r11 - r00 - r22) * 2f
            w = (r02 - r20) / s
            x = (r01 + r10) / s
            y = 0.25f * s
            z = (r12 + r21) / s
        } else {
            val s = sqrt(1f + r22 - r00 - r11) * 2f
            w = (r10 - r01) / s
            x = (r02 + r20) / s
            y = (r12 + r21) / s
            z = 0.25f * s
        }

        val magnitude = sqrt(x * x + y * y + z * z + w * w)
        if (magnitude <= 0.000001f) return

        quaternionX = x / magnitude
        quaternionY = y / magnitude
        quaternionZ = z / magnitude
        quaternionW = w / magnitude
    }

    private fun publishData() {
        if (!running.get() || !hasOrientation) return
        if (!running.get()) return

        val now = System.currentTimeMillis()
        if (lastUpdateTime != 0L && now - lastUpdateTime < MIN_UPDATE_INTERVAL_MS) {
            return
        }
        lastUpdateTime = now

        val data = SensorData(
            accelerationX = filteredAcceleration[0],
            accelerationY = filteredAcceleration[1],
            accelerationZ = filteredAcceleration[2],
            pitch = pitch,
            roll = roll,
            yaw = yaw,
            quaternionX = quaternionX,
            quaternionY = quaternionY,
            quaternionZ = quaternionZ,
            quaternionW = quaternionW
        )

        handler.post {
            if (running.get()) onSensorData(data)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d(TAG, "Sensor accuracy changed: ${sensor?.name}, accuracy=$accuracy")
    }
}