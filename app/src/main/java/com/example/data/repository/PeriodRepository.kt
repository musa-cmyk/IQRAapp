package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.util.await
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class PeriodRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  private val collection get() = firestore.collection(FirestoreCollections.PERIODS)

  suspend fun getPeriod(periodId: String): Result<PeriodDocument?> = runCatching {
    val snapshot = collection.document(periodId).get().await()
    if (snapshot.exists()) snapshot.toObject(PeriodDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observePeriod(periodId: String): Flow<PeriodDocument?> = callbackFlow {
    val registration = collection.document(periodId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(PeriodDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeAllPeriods(): Flow<List<PeriodDocument>> = callbackFlow {
    val registration = collection.orderBy("academicYear").addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(emptyList())
        return@addSnapshotListener
      }
      val items = snapshot?.documents?.mapNotNull { doc ->
        doc.toObject(PeriodDocument::class.java)?.copy(id = doc.id)
      } ?: emptyList()
      trySend(items)
    }
    awaitClose { registration.remove() }
  }

  suspend fun getActivePeriod(): Result<PeriodDocument?> = runCatching {
    val snapshot = collection.whereEqualTo("status", PeriodDocStatus.ACTIVE.name).limit(1).get().await()
    snapshot.documents.firstOrNull()?.let { doc ->
      doc.toObject(PeriodDocument::class.java)?.copy(id = doc.id)
    }
  }

  fun observeActivePeriod(): Flow<PeriodDocument?> = callbackFlow {
    val registration = collection
      .whereEqualTo("status", PeriodDocStatus.ACTIVE.name)
      .limit(1)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(null)
          return@addSnapshotListener
        }
        val doc = snapshot?.documents?.firstOrNull()?.let { d ->
          d.toObject(PeriodDocument::class.java)?.copy(id = d.id)
        }
        trySend(doc)
      }
    awaitClose { registration.remove() }
  }

  suspend fun createPeriod(period: PeriodDocument): Result<String> = runCatching {
    val docRef = if (period.id.isNotBlank()) collection.document(period.id) else collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "name" to period.name.trim(),
      "academicYear" to period.academicYear.trim(),
      "startAt" to period.startAt,
      "endAt" to period.endAt,
      "status" to period.status,
      "createdBy" to period.createdBy,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  suspend fun updatePeriod(period: PeriodDocument): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "name" to period.name.trim(),
      "academicYear" to period.academicYear.trim(),
      "startAt" to period.startAt,
      "endAt" to period.endAt,
      "status" to period.status,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(period.id).update(updates).await()
  }

  suspend fun setActivePeriod(periodId: String, actorId: String): Result<Unit> = runCatching {
    firestore.runTransaction { transaction ->
      // Ensure other periods are not ACTIVE
      val activePeriods = collection.whereEqualTo("status", PeriodDocStatus.ACTIVE.name).get()
      val snapshot = transaction.get(collection.document(periodId))
      if (!snapshot.exists()) {
        throw IllegalArgumentException("Periode dengan id $periodId tidak ditemukan.")
      }
      transaction.update(
        collection.document(periodId),
        mapOf(
          "status" to PeriodDocStatus.ACTIVE.name,
          "reopenedAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
    }.await()
  }

  suspend fun closePeriod(periodId: String, actorId: String): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "status" to PeriodDocStatus.CLOSED.name,
      "closedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(periodId).update(updates).await()
  }

  suspend fun reopenPeriod(periodId: String, actorId: String): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "status" to PeriodDocStatus.ACTIVE.name,
      "reopenedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(periodId).update(updates).await()
  }
}
