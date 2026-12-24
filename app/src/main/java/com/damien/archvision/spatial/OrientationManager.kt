package com.damien.archvision.spatial

data class OrientationData(
    val pitch: Float,
    val roll: Float,
    val yaw: Float,
    val quaternion: Quaternion
)

object OrientationManager {

    fun create(
        pitch: Float,
        roll: Float,
        yaw: Float,
        quaternion: Quaternion
    ): OrientationData {

        return OrientationData(
            pitch = pitch,
            roll = roll,
            yaw = yaw,
            quaternion = quaternion.normalized()
        )
    }
}