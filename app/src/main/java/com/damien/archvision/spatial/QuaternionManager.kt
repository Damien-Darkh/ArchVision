package com.damien.archvision.spatial

import kotlin.math.sqrt

object QuaternionManager {

    fun fromRotationVector(
        values: FloatArray
    ): Quaternion {

        require(values.size >= 3) {
            "Rotation vector must contain at least 3 values"
        }

        val x = values[0]
        val y = values[1]
        val z = values[2]

        val w = if (values.size >= 4) {
            values[3]
        } else {
            sqrt(
                (1f - x*x - y*y - z*z)
                    .coerceAtLeast(0f)
            )
        }

        return Quaternion(
            x = x,
            y = y,
            z = z,
            w = w
        ).normalized()
    }
}
