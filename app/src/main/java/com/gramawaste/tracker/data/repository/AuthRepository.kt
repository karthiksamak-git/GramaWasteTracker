package com.gramawaste.tracker.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.gramawaste.tracker.data.model.FirebasePaths
import com.gramawaste.tracker.data.model.User
import com.gramawaste.tracker.data.model.UserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    val currentFirebaseUser: FirebaseUser?
        get() = auth.currentUser

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(
        email: String,
        password: String,
        displayName: String,
        role: UserRole,
    ): Result<Unit> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: error("User id missing")
        val data = hashMapOf<String, Any>(
            "email" to email,
            "displayName" to displayName,
            "role" to role.name,
        )
        firestore.collection(FirebasePaths.COLLECTION_USERS).document(uid).set(data).await()
    }

    suspend fun loadUser(uid: String): Result<User> = runCatching {
        val snap = firestore.collection(FirebasePaths.COLLECTION_USERS).document(uid).get().await()
        val roleName = snap.getString("role").orEmpty()
        val role = runCatching { UserRole.valueOf(roleName) }.getOrDefault(UserRole.RESIDENT)
        val homeLat = if (snap.contains("homeLat")) snap.getDouble("homeLat") else null
        val homeLng = if (snap.contains("homeLng")) snap.getDouble("homeLng") else null
        User(
            uid = uid,
            email = snap.getString("email").orEmpty(),
            displayName = snap.getString("displayName").orEmpty(),
            role = role,
            homeLat = homeLat,
            homeLng = homeLng,
        )
    }

    suspend fun updateHomeLocation(uid: String, lat: Double, lng: Double): Result<Unit> = runCatching {
        firestore.collection(FirebasePaths.COLLECTION_USERS).document(uid)
            .update(mapOf("homeLat" to lat, "homeLng" to lng))
            .await()
    }

    fun signOut() {
        auth.signOut()
    }
}
