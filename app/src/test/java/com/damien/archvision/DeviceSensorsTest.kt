
package com.damien.archvision

import org.junit.Before
import org.junit.Test

import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.mockito.kotlin.verify

import android.hardware.Sensor
import android.hardware.SensorManager

import com.damien.archvision.sensors.DeviceSensors

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class DeviceSensorsTest {

    private lateinit var mockSensorManager: SensorManager

    private lateinit var mockAccelerometer: Sensor
    private lateinit var mockGyroscope: Sensor
    private lateinit var mockRotationVector: Sensor

    private lateinit var deviceSensors: DeviceSensors

    @Before
    fun setUp() {

        mockSensorManager = mock()

        mockAccelerometer = mock()
        mockGyroscope = mock()
        mockRotationVector = mock()

        whenever(
            mockSensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER
            )
        ).thenReturn(mockAccelerometer)

        whenever(
            mockSensorManager.getDefaultSensor(
                Sensor.TYPE_GYROSCOPE
            )
        ).thenReturn(mockGyroscope)

        whenever(
            mockSensorManager.getDefaultSensor(
                Sensor.TYPE_ROTATION_VECTOR
            )
        ).thenReturn(mockRotationVector)

        deviceSensors = DeviceSensors(
            mockSensorManager
        ) { }
    }

    @Test
    fun testRegisterAndStartSession() {

        assertFalse(deviceSensors.isRunning())

        deviceSensors.start()

        assertTrue(deviceSensors.isRunning())

        verify(mockSensorManager).registerListener(
            deviceSensors,
            mockAccelerometer,
            SensorManager.SENSOR_DELAY_GAME
        )

        verify(mockSensorManager).registerListener(
            deviceSensors,
            mockGyroscope,
            SensorManager.SENSOR_DELAY_GAME
        )

        verify(mockSensorManager).registerListener(
            deviceSensors,
            mockRotationVector,
            SensorManager.SENSOR_DELAY_GAME
        )
    }

    @Test
    fun testUnregisterAndStopSession() {

        deviceSensors.start()

        deviceSensors.stop()

        assertFalse(deviceSensors.isRunning())

        verify(mockSensorManager).unregisterListener(
            deviceSensors
        )
    }

    @Test
    fun testStartDoesNotRegisterTwice() {

        deviceSensors.start()
        deviceSensors.start()

        verify(mockSensorManager,
            org.mockito.kotlin.times(1)
        ).registerListener(
            deviceSensors,
            mockAccelerometer,
            SensorManager.SENSOR_DELAY_GAME
        )
    }

    @Test
    fun testStopDoesNotUnregisterTwice() {

        deviceSensors.start()

        deviceSensors.stop()
        deviceSensors.stop()

        verify(mockSensorManager,
            org.mockito.kotlin.times(1)
        ).unregisterListener(deviceSensors)
    }

    @Test
    fun testRotationVectorAvailability() {

        assertTrue(
            deviceSensors.isRotationVectorAvailable()
        )
    }
}
