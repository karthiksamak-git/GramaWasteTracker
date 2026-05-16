package com.gramawaste.tracker.data.model

data class BlackspotReport(
    val id: String = "",
    val photoUrl: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val timestamp: Long = 0L,
    val status: String = STATUS_PENDING,
    val userId: String = "",
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_RESOLVED = "RESOLVED"
    }
}
