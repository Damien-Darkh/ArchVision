package com.damien.archvision

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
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

    private val isDebuggable by lazy {
        applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }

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

        val previewView = findViewById<PreviewView>(R.id.cameraPreview)
        trackingStatus = findViewById(R.id.trackingStatus)
        quaternionText = findViewById(R.id.quaternionText)
        accelerationText = findViewById(R.id.accelerationText)
        orientationText = findViewById(R.id.orientationText)
        startButton = findViewById(R.id.startSessionButton)

        cameraManager = CameraManager(this, this, previewView) { focalPx ->
            filamentView.setFocalLengthPixels(focalPx)
        }

        startButton.setOnClickListener {
            if (sessionRunning) stopSession() else checkCameraPermission()
        }

        filamentView = ArchVisionFilamentView(this)

        findViewById<FrameLayout>(R.id.glContainer).addView(
            filamentView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        filamentView.loadModel("models/axes.glb")

        // DeviceSensors already delivers on the main thread
        deviceSensors = DeviceSensors(this) { data ->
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

    private fun checkCameraPermission() {
        val status = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        )

        if (status == PackageManager.PERMISSION_GRANTED) {
            startSession()
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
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

    // The last measurements stay on screen after stopping
    private fun stopSession() {
        if (!sessionRunning) return

        sessionRunning = false
        deviceSensors.stop()
        cameraManager.stopCamera()

        trackingStatus.text = "CAPTURE STOPPED"
        startButton.text = "START AR SESSION"
    }

    private fun updateSensorDisplay(data: SensorData) {
        val magnitude = sqrt(
            data.quaternionX * data.quaternionX +
                    data.quaternionY * data.quaternionY +
                    data.quaternionZ * data.quaternionZ +
                    data.quaternionW * data.quaternionW
        )

        if (isDebuggable) {
            Log.d("ArchVisionData", "$data magnitude=$magnitude")
        }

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
