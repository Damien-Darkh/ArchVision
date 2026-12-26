package com.damien.archvision.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlin.math.max

class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    // Focal length of the on-screen preview, in screen pixels
    private val onFocalLength: (Float) -> Unit = {}
) {

    private var layoutListener: android.view.View.OnLayoutChangeListener? = null
    fun startCamera() {

        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({

            val cameraProvider =
                cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()

            preview.surfaceProvider =
                previewView.surfaceProvider

            val cameraSelector =
                CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()

            val camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview
            )

            // Wait until the preview view has been measured
            previewView.post {
                layoutListener?.let { previewView.removeOnLayoutChangeListener(it) }
                layoutListener = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    reportFocalLength(camera, preview)
                }.also { previewView.addOnLayoutChangeListener(it) }
            }

        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun reportFocalLength(camera: Camera, preview: Preview) {
        val info = Camera2CameraInfo.from(camera.cameraInfo)

        val focalMm = info.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
        )?.firstOrNull() ?: return
        val sensorMm = info.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
        ) ?: return
        val pixels = info.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE
        ) ?: return
        val active = info.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE
        ) ?: return
        val buffer = preview.resolutionInfo?.resolution ?: return
        val display = previewView.display ?: return

        // Lens focal length in sensor pixels
        val sensorFocal = focalMm / sensorMm.width * pixels.width

        // The sensor area is cropped and scaled to the preview stream
        val bufferScale = max(
            buffer.width.toFloat() / active.width(),
            buffer.height.toFloat() / active.height()
        )

        // The stream is rotated, then cropped to fill the view (fillCenter)
        val rotation =
            camera.cameraInfo.getSensorRotationDegrees(display.rotation)
        val sideways = rotation == 90 || rotation == 270
        val width = if (sideways) buffer.height else buffer.width
        val height = if (sideways) buffer.width else buffer.height

        val viewScale = max(
            previewView.width.toFloat() / width,
            previewView.height.toFloat() / height
        )

        val focalPixels = sensorFocal * bufferScale * viewScale

        Log.d(
            "CameraManager",
            "focal=${focalMm}mm sensor=$sensorMm stream=$buffer " +
                    "view=${previewView.width}x${previewView.height} " +
                    "focalPx=$focalPixels"
        )

        onFocalLength(focalPixels)
    }

    fun stopCamera() {
        val providerFuture =
            ProcessCameraProvider.getInstance(context)

        providerFuture.addListener({
            val provider = providerFuture.get()
            provider.unbindAll()
        }, ContextCompat.getMainExecutor(context))
    }
}