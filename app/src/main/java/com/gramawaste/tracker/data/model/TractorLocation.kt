package com.gramawaste.tracker.data.model

data class TractorLocation(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val status: String = STATUS_ONLINE,
    val updatedAt: Long = 0L,
) {
    companion object {
        const val STATUS_ONLINE = "online"
        const val STATUS_OFFLINE = "offline"
    }

    val isOnline: Boolean get() = status != STATUS_OFFLINE
}
