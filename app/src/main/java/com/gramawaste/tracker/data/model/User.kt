package com.gramawaste.tracker.data.model

enum class UserRole {
    RESIDENT,
    DRIVER,
    ADMIN,
}

data class User(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
    val homeLat: Double? = null,
    val homeLng: Double? = null,
)
