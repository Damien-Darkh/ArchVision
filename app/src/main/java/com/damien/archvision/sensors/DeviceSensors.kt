
package com.damien.archvision.sensors

import android.content.ContentValues.TAG
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log

import com.damien.archvision.spatial.Quaternion
import com.damien.archvision.spatial.QuaternionManager

data class SensorData(
    val accelerationX: Float,
    val accelerationY: Float,
    val accelerationZ: Float,

    val gyroX: Float,
    val gyroY: Float,
    val gyroZ: Float,

    val pitch: Float,
    val roll: Float,
    val yaw: Float,

    val quaternionX: Float,
    val quaternionY: Float,
    val quaternionZ: Float,
    val quaternionW: Float
)

class DeviceSensors(
    context: Context,
    private val onSensorUpdate: (SensorData) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE)
                as SensorManager

    private val accelerometer =
        sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

    private val gyroscope =
        sensorManager.getDefaultSensor(
            Sensor.TYPE_GYROSCOPE
        )

    private val rotationVector =
        sensorManager.getDefaultSensor(
            Sensor.TYPE_ROTATION_VECTOR
        )

    private var currentQuaternion =
        Quaternion(0f, 0f, 0f, 1f)

    private var isRunning = false

    private val acceleration = FloatArray(3)
    private val angularVelocity = FloatArray(3)

    private var pitch = 0f
    private var roll = 0f
    private var yaw = 0f

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    fun start() {

        if (isRunning) return

        isRunning = true

        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
        }

        gyroscope?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
        }

        rotationVector?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent) {

        when (event.sensor.type) {

            Sensor.TYPE_ACCELEROMETER -> {
                event.values.copyInto(acceleration)
            }

            Sensor.TYPE_GYROSCOPE -> {
                event.values.copyInto(angularVelocity)
            }

            Sensor.TYPE_ROTATION_VECTOR -> {

                currentQuaternion =
                    QuaternionManager.fromRotationVector(
                        event.values
                    )

                SensorManager.getRotationMatrixFromVector(
                    rotationMatrix,
                    event.values
                )

                SensorManager.getOrientation(
                    rotationMatrix,
                    orientationAngles
                )

                yaw = Math.toDegrees(
                    orientationAngles[0].toDouble()
                ).toFloat()

                pitch = Math.toDegrees(
                    orientationAngles[1].toDouble()
                ).toFloat()

                roll = Math.toDegrees(
                    orientationAngles[2].toDouble()
                ).toFloat()
            }
        }

        onSensorUpdate(
            SensorData(
                acceleration[0],
                acceleration[1],
                acceleration[2],

                angularVelocity[0],
                angularVelocity[1],
                angularVelocity[2],

                pitch,
                roll,
                yaw,

                currentQuaternion.x,
                currentQuaternion.y,
                currentQuaternion.z,
                currentQuaternion.w
            )
        )
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {}

    fun stop() {

        if (!isRunning) return

        sensorManager.unregisterListener(this)

        isRunning = false
    }

    fun isRotationVectorAvailable(): Boolean {
        return rotationVector != null
    }
}
