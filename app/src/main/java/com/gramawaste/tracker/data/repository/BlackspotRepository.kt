package com.gramawaste.tracker.data.repository

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.gramawaste.tracker.data.model.BlackspotReport
import com.gramawaste.tracker.data.model.FirebasePaths
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BlackspotRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
) {

    suspend fun submitReport(
        localUri: Uri,
        lat: Double,
        lng: Double,
        userId: String,
    ): Result<String> = runCatching {
        val id = UUID.randomUUID().toString()
        val storageRef = storage.reference.child("blackspots/$id.jpg")
        storageRef.putFile(localUri).await()
        val downloadUrl = storageRef.downloadUrl.await().toString()
        val doc = hashMapOf(
            "photo_url" to downloadUrl,
            "lat" to lat,
            "lng" to lng,
            "timestamp" to System.currentTimeMillis(),
            "status" to BlackspotReport.STATUS_PENDING,
            "user_id" to userId,
        )
        firestore.collection(FirebasePaths.COLLECTION_BLACKSPOTS).document(id).set(doc).await()
        id
    }

    fun observeReports(statusFilter: String? = null): Flow<List<BlackspotReport>> = callbackFlow {
        var registration: ListenerRegistration? = null
        try {
            var query: Query = firestore.collection(FirebasePaths.COLLECTION_BLACKSPOTS)
            query = if (statusFilter != null) {
                query.whereEqualTo("status", statusFilter)
            } else {
                query
            }
            registration = query.addSnapshotListener { snap, e ->
                if (e != null) {
                    close(e)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    BlackspotReport(
                        id = d.id,
                        photoUrl = d.getString("photo_url").orEmpty(),
                        lat = d.getDouble("lat") ?: 0.0,
                        lng = d.getDouble("lng") ?: 0.0,
                        timestamp = d.getLong("timestamp") ?: 0L,
                        status = d.getString("status").orEmpty(),
                        userId = d.getString("user_id").orEmpty(),
                    )
                }.orEmpty()
                trySend(list)
            }
        } catch (err: Exception) {
            close(err)
        }
        awaitClose { registration?.remove() }
    }

    suspend fun markResolved(reportId: String): Result<Unit> = runCatching {
        firestore.collection(FirebasePaths.COLLECTION_BLACKSPOTS).document(reportId)
            .update("status", BlackspotReport.STATUS_RESOLVED)
            .await()
    }
}
