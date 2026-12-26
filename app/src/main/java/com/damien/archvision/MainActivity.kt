
package com.damien.archvision

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

import com.damien.archvision.camera.CameraManager
import com.damien.archvision.rendering.ArchVisionFilamentView
import com.damien.archvision.sensors.DeviceSensors
import com.damien.archvision.sensors.SensorData

import java.util.Locale
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {

    private lateinit var cameraManager: CameraManager
    private lateinit var deviceSensors: DeviceSensors

    private lateinit var filamentView: ArchVisionFilamentView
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

        cameraManager = CameraManager(this, this, previewView) { focalPx ->
            filamentView.setFocalLengthPixels(focalPx)
        }

        startButton.setOnClickListener {
            if (sessionRunning) {
                stopSession()
            } else {
                checkCameraPermission()
            }
        }

        // Initialize Filament view
        filamentView = ArchVisionFilamentView(this)

        // Add Filament to the existing XML container
        val glContainer = findViewById<FrameLayout>(
            R.id.glContainer
        )

        glContainer.addView(
            filamentView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Load the GLB model
        filamentView.loadModel("models/axes.glb")

        // Initialize sensors
        deviceSensors = DeviceSensors(this) { data ->

            runOnUiThread {

                if (sessionRunning) {

                    updateSensorDisplay(data)

                    filamentView.updateOrientation(
                        data.quaternionX,
                        data.quaternionY,
                        data.quaternionZ,
                        data.quaternionW
                    )
                }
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

        if (!sessionRunning) return

        sessionRunning = false

        deviceSensors.stop()
        cameraManager.stopCamera()

        trackingStatus.text = "CAPTURE STOPPED"
        startButton.text = "START AR SESSION"

        resetSensorDisplay()
    }

    private fun resetSensorDisplay() {

        quaternionText.text =
            "X: 0.000 Y: 0.000 Z: 0.000 W: 1.000"

        accelerationText.text =
            "AX: 0.00 AY: 0.00 AZ: 0.00"

        orientationText.text =
            "P: 0.0° Y: 0.0° R: 0.0°"
    }

    private fun updateSensorDisplay(data: SensorData) {

        val magnitude = sqrt(
                data.quaternionX * data.quaternionX +
                        data.quaternionY * data.quaternionY +
                        data.quaternionZ * data.quaternionZ +
                        data.quaternionW * data.quaternionW
            )


        android.util.Log.d(
            "QUATERNION",
            "quaternion: X: ${data.quaternionX}, Y: ${data.quaternionY}, Z: ${data.quaternionZ}, W: ${data.quaternionW}, T: ${magnitude}"
        )
        android.util.Log.d(
            "Position",
            "Position: P: ${data.pitch},Y: ${data.yaw},R: ${data.roll}"
        )

        android.util.Log.d(
            "Acceleration",
            "Acceleration: AX: ${data.accelerationX},AY: ${data.accelerationY},AZ: ${data.accelerationZ}"
        )

        orientationText.text = String.format(
            Locale.US,
            "P: %.1f° Y: %.1f° R: %.1f°",
            data.pitch,
            data.yaw,
            data.roll
        )

        accelerationText.text = String.format(
            Locale.US,
            "AX: %.2f AY: %.2f AZ: %.2f m/s²",
            data.accelerationX,
            data.accelerationY,
            data.accelerationZ
        )

        quaternionText.text = String.format(
            Locale.US,
            "X: %.3f Y: %.3f Z: %.3f W: %.3f T: %.3f",
            data.quaternionX,
            data.quaternionY,
            data.quaternionZ,
            data.quaternionW,
            magnitude
        )
    }

    override fun onResume() {
        super.onResume()

        activityResumed = true

        filamentView.startRendering()

        if (sessionRunning) {
            cameraManager.startCamera()
            deviceSensors.start()
        }
    }
    override fun onPause() {

        activityResumed = false

        deviceSensors.stop()
        cameraManager.stopCamera()

        filamentView.stopRendering()

        super.onPause()
    }

    override fun onDestroy() {
        filamentView.destroy()
        super.onDestroy()
    }
}
