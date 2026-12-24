
package com.damien.archvision.spatial

import kotlin.math.sqrt

data class Quaternion(
    val x: Float,
    val y: Float,
    val z: Float,
    val w: Float
) {

    fun magnitude(): Float {
        return sqrt(
            x*x + y*y + z*z + w*w
        )
    }

    fun normalized(): Quaternion {

        val magnitude = magnitude()

        if (magnitude < 1e-8f) {
            return Quaternion(0f, 0f, 0f, 1f)
        }

        return Quaternion(
            x / magnitude,
            y / magnitude,
            z / magnitude,
            w / magnitude
        )
    }
}
