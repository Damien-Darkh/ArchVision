package com.damien.archvision.rendering

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.Choreographer
import android.view.TextureView

import com.google.android.filament.Engine
import com.google.android.filament.Filament
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.ModelViewer

import java.nio.ByteBuffer
import java.nio.ByteOrder

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class ArchVisionFilamentView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TextureView(context, attrs), Choreographer.FrameCallback {

    companion object {
        private const val TAG = "ArchVisionFilament"

        init {
            System.loadLibrary("filament-jni")
            System.loadLibrary("gltfio-jni")
            System.loadLibrary("filament-utils-jni")

            Filament.init()

            Log.i(TAG, "Filament native libraries loaded successfully")
        }
    }

    private val uiHelper =
        UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
            isOpaque = false
        }

    private val engine = Engine.create()

    private val viewer = ModelViewer(
        this,
        engine,
        uiHelper,
        null
    )

    private var rendering = false
    private var destroyed = false

    private var qx = 0f
    private var qy = 0f
    private var qz = 0f
    private var qw = 1f

    // Compass heading captured from the first sensor reading
    private var heading: Float? = null

    private var focalPixels = 0f

    fun setFocalLengthPixels(value: Float) {
        focalPixels = value
    }

    // Filament's lens model assumes a sensor 24 units tall
    private fun applyFocalLength() {
        if (focalPixels <= 0f || viewer.view.viewport.height <= 0 || height <= 0) return

        val lens = 24f * focalPixels / height
        if (viewer.cameraFocalLength != lens) viewer.cameraFocalLength = lens
    }

    init {
        isOpaque = false

        // Clear every frame to transparent so the camera shows through
        viewer.scene.skybox = null
        viewer.view.blendMode =
            com.google.android.filament.View.BlendMode.TRANSLUCENT
        viewer.renderer.clearOptions = viewer.renderer.clearOptions.apply {
            clear = true
            clearColor = floatArrayOf(0f, 0f, 0f, 0f)
        }
    }

    fun loadModel(assetPath: String) {
        try {
            val bytes = context.assets.open(assetPath).use {
                it.readBytes()
            }

            val buffer = ByteBuffer
                .allocateDirect(bytes.size)
                .order(ByteOrder.nativeOrder())

            buffer.put(bytes)
            buffer.flip()

            viewer.loadModelGlb(buffer)

            updateOrientation(qx, qy, qz, qw)

            Log.d(TAG, "Model loaded: $assetPath")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to load model: $assetPath", e)
        }
    }

    // Quaternion product a * b, stored as x, y, z, w
    private fun mul(a: FloatArray, b: FloatArray) = floatArrayOf(
        a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
        a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
        a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
        a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]
    )

    private fun toViewRotation(
        x: Float,
        y: Float,
        z: Float,
        w: Float
    ): FloatArray {
        // No sensor data yet: show the cube straight on
        if (x == 0f && y == 0f && z == 0f && w == 1f) {
            return floatArrayOf(0f, 0f, 0f, 1f)
        }

        // Remember which way you faced first, so the cube's front faces you
        val yaw = heading
            ?: atan2(x * z + w * y, w * x - y * z).also { heading = it }

        val yawQ = floatArrayOf(0f, 0f, sin(yaw / 2), cos(yaw / 2))
        val s = 0.7071068f
        val yUpToZUp = floatArrayOf(s, 0f, 0f, s)

        // Inverse of the device rotation, applied to the model
        return mul(floatArrayOf(-x, -y, -z, w), mul(yawQ, yUpToZUp))
    }

    fun updateOrientation(
        x: Float,
        y: Float,
        z: Float,
        w: Float
    ) {
        qx = x
        qy = y
        qz = z
        qw = w

        val asset = viewer.asset ?: return

        val magnitude = sqrt(
            x * x + y * y + z * z + w * w
        )

        if (magnitude < 0.000001f) return

        val (nx, ny, nz, nw) = toViewRotation(
            x / magnitude,
            y / magnitude,
            z / magnitude,
            w / magnitude
        )

        val xx = nx * nx
        val yy = ny * ny
        val zz = nz * nz

        val xy = nx * ny
        val xz = nx * nz
        val yz = ny * nz

        val wx = nw * nx
        val wy = nw * ny
        val wz = nw * nz

        val matrix = FloatArray(16)

        matrix[0] = (1f - 2f * (yy + zz))
        matrix[1] = (2f * (xy + wz))
        matrix[2] = (2f * (xz - wy))

        matrix[4] = (2f * (xy - wz))
        matrix[5] = (1f - 2f * (xx + zz))
        matrix[6] = (2f * (yz + wx))

        matrix[8] = (2f * (xz + wy))
        matrix[9] = (2f * (yz - wx))
        matrix[10] = (1f - 2f * (xx + yy))

        matrix[15] = 1f

        // Anchor the origin 4 units along your starting direction,
        // so it moves across the screen as you turn
        val eye = viewer.camera.getPosition(FloatArray(3))
        matrix[12] = eye[0] - 4f * matrix[8]
        matrix[13] = eye[1] - 4f * matrix[9]
        matrix[14] = eye[2] - 4f * matrix[10]

        val transformManager = engine.transformManager
        val instance = transformManager.getInstance(asset.root)

        if (instance != 0) {
            transformManager.setTransform(instance, matrix)
        }
    }

    fun startRendering() {
        if (destroyed || rendering) return

        rendering = true

        Choreographer.getInstance()
            .postFrameCallback(this)
    }

    fun stopRendering() {
        rendering = false

        Choreographer.getInstance()
            .removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!rendering || destroyed) return

        applyFocalLength()
        updateOrientation(qx, qy, qz, qw)
        viewer.render(frameTimeNanos)

        Choreographer.getInstance()
            .postFrameCallback(this)
    }

    fun destroy() {
        if (destroyed) return

        stopRendering()
        destroyed = true

        // ModelViewer releases the model and engine when the view detaches
    }
}