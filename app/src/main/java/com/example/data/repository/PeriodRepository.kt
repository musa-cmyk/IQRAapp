package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AuditLogDocument
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class PeriodRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
  private val auditRepository: AuditRepository = AuditRepository(firestore)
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
    val authoritativeCreator = period.createdBy.ifBlank { auth?.currentUser?.uid ?: "" }
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "name" to period.name.trim(),
      "academicYear" to period.academicYear.trim(),
      "startAt" to period.startAt,
      "endAt" to period.endAt,
      "status" to period.status,
      "createdBy" to authoritativeCreator,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()

    auditRepository.logAction(
      AuditLogDocument(
        actorId = authoritativeCreator,
        actorRole = "ADMIN",
        action = "PERIOD_CREATED",
        entityType = "PERIOD",
        entityId = docRef.id,
        details = "Membuat periode baru: ${period.name} (${period.academicYear})",
        periodId = docRef.id
      )
    )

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

  /**
   * Sets target period as the single ACTIVE period across the system.
   *
   * Business Logic & Concurrency:
   * 1. Queries all currently ACTIVE periods.
   * 2. Uses an atomic WriteBatch to:
   *    - Close all other active periods (sets status=CLOSED, closedAt, updatedAt).
   *    - Activate target period (sets status=ACTIVE, updatedAt).
   * 3. Appends an audit log event.
   *
   * Note on Concurrency Limitation:
   * Client-side Firestore operations cannot guarantee a strict global uniqueness constraint across
   * distributed clients without Cloud Functions or a centralized single-document lock. This batch
   * transition ensures that all active periods known at execution time are atomically closed.
   */
  suspend fun setActivePeriod(periodId: String, actorId: String? = null): Result<Unit> = runCatching {
    val authoritativeActor = actorId ?: auth?.currentUser?.uid ?: "admin"

    // 1. Fetch target period to verify existence
    val targetSnapshot = collection.document(periodId).get().await()
    if (!targetSnapshot.exists()) {
      throw IllegalArgumentException("Periode dengan id '$periodId' tidak ditemukan.")
    }

    // 2. Fetch all currently ACTIVE periods
    val activePeriodsSnapshot = collection.whereEqualTo("status", PeriodDocStatus.ACTIVE.name).get().await()

    // 3. Perform atomic batch update
    val batch = firestore.batch()

    // Close any other active periods
    for (doc in activePeriodsSnapshot.documents) {
      if (doc.id != periodId) {
        batch.update(
          doc.reference,
          mapOf(
            "status" to PeriodDocStatus.CLOSED.name,
            "closedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
    }

    // Activate the target period
    val targetRef = collection.document(periodId)
    batch.update(
      targetRef,
      mapOf(
        "status" to PeriodDocStatus.ACTIVE.name,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    )

    batch.commit().await()

    // 4. Log administrative audit event
    auditRepository.logAction(
      AuditLogDocument(
        actorId = authoritativeActor,
        actorRole = "ADMIN",
        action = "PERIOD_ACTIVATED",
        entityType = "PERIOD",
        entityId = periodId,
        details = "Mengaktifkan periode '$periodId' dan menutup periode aktif sebelumnya.",
        periodId = periodId
      )
    )
  }

  /**
   * Closes an active period.
   */
  suspend fun closePeriod(
    periodId: String,
    actorId: String? = null,
    reason: String? = null
  ): Result<Unit> = runCatching {
    val authoritativeActor = actorId ?: auth?.currentUser?.uid ?: "admin"
    val updates = hashMapOf<String, Any?>(
      "status" to PeriodDocStatus.CLOSED.name,
      "closedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(periodId).update(updates).await()

    auditRepository.logAction(
      AuditLogDocument(
        actorId = authoritativeActor,
        actorRole = "ADMIN",
        action = "PERIOD_CLOSED",
        entityType = "PERIOD",
        entityId = periodId,
        details = reason ?: "Menutup periode '$periodId'.",
        periodId = periodId
      )
    )
  }

  /**
   * Reopens a closed period. Requires an administrative actor ID and non-blank reason.
   */
  suspend fun reopenPeriod(
    periodId: String,
    actorId: String,
    reason: String
  ): Result<Unit> = runCatching {
    require(reason.isNotBlank()) { "Alasan membuka kembali periode tidak boleh kosong." }
    val authoritativeActor = actorId.ifBlank { auth?.currentUser?.uid ?: "admin" }

    val updates = hashMapOf<String, Any?>(
      "status" to PeriodDocStatus.ACTIVE.name,
      "reopenedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(periodId).update(updates).await()

    auditRepository.logAction(
      AuditLogDocument(
        actorId = authoritativeActor,
        actorRole = "ADMIN",
        action = "PERIOD_REOPENED",
        entityType = "PERIOD",
        entityId = periodId,
        details = reason.trim(),
        periodId = periodId
      )
    )
  }
}
