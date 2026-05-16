package com.gramawaste.tracker.utils

import android.Manifest
import android.os.Build

object PermissionUtils {

    val locationPermissions: List<String> = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    val backgroundLocationPermission: String
        get() = Manifest.permission.ACCESS_BACKGROUND_LOCATION

    val cameraPermission: String
        get() = Manifest.permission.CAMERA

    val notificationPermission: String?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            null
        }

    val mediaReadPermission: String?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
}
