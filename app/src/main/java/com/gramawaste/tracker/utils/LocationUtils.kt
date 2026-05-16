package com.gramawaste.tracker.utils

import com.google.android.gms.maps.model.LatLng
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object LocationUtils {

    /**
     * Haversine distance in meters between two WGS84 points.
     */
    fun distanceMeters(aLat: Double, aLng: Double, bLat: Double, bLng: Double): Int {
        val earth = 6371000.0
        val dLat = Math.toRadians(bLat - aLat)
        val dLng = Math.toRadians(bLng - aLng)
        val lat1 = Math.toRadians(aLat)
        val lat2 = Math.toRadians(bLat)
        val h =
            sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(h), sqrt(1 - h))
        return (earth * c).toInt()
    }

    fun distanceMeters(from: LatLng, to: LatLng): Int =
        distanceMeters(from.latitude, from.longitude, to.latitude, to.longitude)
}
