package com.damien.archvision


import com.damien.archvision.spatial.OrientationManager
import org.junit.Before
import org.junit.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import java.util.concurrent.Executors
import org.mockito.Mockito
import org.mockito.MockitoRule

class DeviceSensorsTest {

    @Mock
    private lateinit var sensorManager: android.hardware.SensorManager

    @InjectMocks
    private lateinit var deviceSensors: DeviceSensors

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        deviceSensors.orientationManager = mock(OrientationManager::class.java)
    }

    @Test
    fun testRegisterSensors() {
        deviceSensors.registerSensors()
        verify(sensorManager).registerListener(any(), any(), anyInt())
    }

    @Test
    fun testUnregisterSensors() {
        deviceSensors.unregisterSensors()
        verify(sensorManager).unregisterListener(any())
    }

    @Test
    fun testStartSession() {
        deviceSensors.startSession()
        verify(sensorManager).registerListener(any(), any(), anyInt())
    }

    @Test
    fun testStopSession() {
        deviceSensors.stopSession()
        verify(sensorManager).unregisterListener(any())
    }
}