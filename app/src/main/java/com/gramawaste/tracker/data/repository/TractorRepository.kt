package com.gramawaste.tracker.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.gramawaste.tracker.data.model.FirebasePaths
import com.gramawaste.tracker.data.model.TractorLocation
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

class TractorRepository(
    private val db: FirebaseDatabase = FirebaseDatabase.getInstance(),
) {

    private val ref by lazy { db.getReference(FirebasePaths.REALTIME_TRACTOR) }

    /**
     * Emits tractor location updates from Realtime Database. The UI layer throttles to ~5s.
     */
    fun observeTractorLocation(): Flow<TractorLocation?> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.toTractorOrNull())
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun pushLocation(lat: Double, lng: Double) {
        val payload = mapOf(
            "lat" to lat,
            "lng" to lng,
            "status" to TractorLocation.STATUS_ONLINE,
            "updatedAt" to System.currentTimeMillis(),
        )
        ref.updateChildren(payload).await()
    }

    suspend fun setOffline() {
        val payload = mapOf(
            "status" to TractorLocation.STATUS_OFFLINE,
            "updatedAt" to System.currentTimeMillis(),
        )
        ref.updateChildren(payload).await()
    }

    suspend fun fetchOnce(): TractorLocation? = suspendCoroutine { cont ->
        ref.get().addOnSuccessListener { snap ->
            cont.resume(snap.toTractorOrNull())
        }.addOnFailureListener { e ->
            cont.resumeWithException(e)
        }
    }

    private fun DataSnapshot.toTractorOrNull(): TractorLocation? {
        if (!exists()) return null
        val lat = (child("lat").value as? Number)?.toDouble() ?: return null
        val lng = (child("lng").value as? Number)?.toDouble() ?: return null
        val status = child("status").getValue(String::class.java) ?: TractorLocation.STATUS_ONLINE
        val updatedAt = (child("updatedAt").value as? Number)?.toLong() ?: 0L
        return TractorLocation(lat = lat, lng = lng, status = status, updatedAt = updatedAt)
    }
}
