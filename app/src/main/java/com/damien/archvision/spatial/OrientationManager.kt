package com.damien.archvision.spatial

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