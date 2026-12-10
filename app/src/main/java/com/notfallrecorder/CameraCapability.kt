package com.notfallrecorder

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build

/** Prüft, ob das Gerät Front- und Rückkamera gleichzeitig betreiben kann. */
object CameraCapability {

    fun concurrentFrontBackSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val cm = context.getSystemService(CameraManager::class.java) ?: return false
        return try {
            cm.concurrentCameraIds.any { combo ->
                var front = false
                var back = false
                for (id in combo) {
                    when (cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)) {
                        CameraCharacteristics.LENS_FACING_FRONT -> front = true
                        CameraCharacteristics.LENS_FACING_BACK -> back = true
                    }
                }
                front && back
            }
        } catch (e: Exception) {
            false
        }
    }
}
