package com.damien.archvision

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

import com.damien.archvision.camera.CameraManager
import com.damien.archvision.sensors.DeviceSensors
import com.damien.archvision.sensors.SensorData
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {

    private lateinit var cameraManager: CameraManager
    private lateinit var deviceSensors: DeviceSensors

    private lateinit var trackingStatus: TextView
    private lateinit var quaternionText: TextView
    private lateinit var accelerationText: TextView
    private lateinit var orientationText: TextView
    private lateinit var startButton: Button

    private var sessionRunning = false
    private var activityResumed = false

    private val cameraPermission =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                startSession()
            } else {
                trackingStatus.text = "CAMERA PERMISSION DENIED"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        val previewView =
            findViewById<PreviewView>(R.id.cameraPreview)

        trackingStatus =
            findViewById(R.id.trackingStatus)

        quaternionText =
            findViewById(R.id.quaternionText)

        accelerationText =
            findViewById(R.id.accelerationText)

        orientationText =
            findViewById(R.id.orientationText)

        startButton =
            findViewById(R.id.startSessionButton)

        cameraManager = CameraManager(
            this,
            this,
            previewView
        )

        deviceSensors = DeviceSensors(this) { data ->
            runOnUiThread {
                updateSensorDisplay(data)
            }
        }

        startButton.setOnClickListener {
            if (sessionRunning) {
                stopSession()
            } else {
                checkCameraPermission()
            }
        }
    }

    private fun checkCameraPermission() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startSession()
        } else {
            cameraPermission.launch(
                Manifest.permission.CAMERA
            )
        }
    }

    private fun startSession() {

        if (sessionRunning) return

        sessionRunning = true

        trackingStatus.text = "ARCHVISION SESSION ACTIVE"
        startButton.text = "STOP AR SESSION"

        if (activityResumed) {
            cameraManager.startCamera()
            deviceSensors.start()
        }
    }

    private fun stopSession() {

        sessionRunning = false

        deviceSensors.stop()
        cameraManager.stopCamera()

        trackingStatus.text = "CAPTURE STOPPED"
        startButton.text = "START AR SESSION"

        quaternionText.text =
            "X: 0.000  Y: 0.000  Z: 0.000  W: 1.000"

        accelerationText.text =
            "AX: 0.00  AY: 0.00  AZ: 0.00"

        orientationText.text =
            "P: 0.0°  Y: 0.0°  R: 0.0°"
    }


    private fun updateSensorDisplay(data: SensorData) {

        trackingStatus.text = "SENSORS ACTIVE"

        val magnitude = kotlin.math.sqrt(
            data.quaternionX * data.quaternionX +
                    data.quaternionY * data.quaternionY +
                    data.quaternionZ * data.quaternionZ +
                    data.quaternionW * data.quaternionW
        )

        android.util.Log.d(
            "ARCHVISION_QUATERNION",
            "Magnitude: $magnitude"
        )

        orientationText.text = String.format(
            java.util.Locale.US,
            "P: %.1f°   Y: %.1f°   R: %.1f°",
            data.pitch,
            data.yaw,
            data.roll
        )

        accelerationText.text = String.format(
            java.util.Locale.US,
            "AX: %.2f   AY: %.2f   AZ: %.2f m/s²",
            data.accelerationX,
            data.accelerationY,
            data.accelerationZ
        )

        quaternionText.text = String.format(
            java.util.Locale.US,
            "X: %.3f   Y: %.3f   Z: %.3f   W: %.3f   T: %.3f",
            data.quaternionX,
            data.quaternionY,
            data.quaternionZ,
            data.quaternionW,
            sqrt(
                data.quaternionX*data.quaternionX+
                data.quaternionY*data.quaternionY+
                data.quaternionZ*data.quaternionZ+
                data.quaternionW*data.quaternionW
            )
        )
    }

    override fun onResume() {
        super.onResume()

        activityResumed = true

        if (sessionRunning) {
            deviceSensors.start()
            cameraManager.startCamera()
        }
    }

    override fun onPause() {

        activityResumed = false

        deviceSensors.stop()
        cameraManager.stopCamera()

        super.onPause()
    }
}
