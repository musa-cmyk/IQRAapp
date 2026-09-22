package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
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
  private val auditCollection get() = firestore.collection(FirestoreCollections.AUDIT_LOGS)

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
    val authoritativeCreator = auth?.currentUser?.uid ?: period.createdBy.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Pengguna belum diautentikasi.")

    val batch = firestore.batch()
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
    batch.set(docRef, data)

    val auditRef = auditCollection.document()
    val auditData = hashMapOf<String, Any?>(
      "id" to auditRef.id,
      "actorId" to authoritativeCreator,
      "actorRole" to "ADMIN",
      "action" to "PERIOD_CREATED",
      "entityType" to "PERIOD",
      "entityId" to docRef.id,
      "details" to "Membuat periode baru: ${period.name} (${period.academicYear})",
      "periodId" to docRef.id,
      "timestamp" to FieldValue.serverTimestamp()
    )
    batch.set(auditRef, auditData)

    batch.commit().await()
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
   *    - Appends an audit log event atomically in the SAME WriteBatch.
   *
   * Note on Concurrency Limitation:
   * Client-side Firestore operations cannot guarantee a strict global uniqueness constraint across
   * distributed clients without Cloud Functions or a centralized single-document lock. This batch
   * transition ensures that all active periods known at execution time are atomically closed.
   */
  suspend fun setActivePeriod(periodId: String, actorId: String? = null): Result<Unit> = runCatching {
    val authoritativeActor = auth?.currentUser?.uid ?: actorId?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Pengguna belum diautentikasi.")

    // 1. Fetch target period to verify existence
    val targetSnapshot = collection.document(periodId).get().await()
    if (!targetSnapshot.exists()) {
      throw IllegalArgumentException("Periode dengan id '$periodId' tidak ditemukan.")
    }

    // 2. Fetch all currently ACTIVE periods
    val activePeriodsSnapshot = collection.whereEqualTo("status", PeriodDocStatus.ACTIVE.name).get().await()

    // 3. Perform atomic batch update including audit record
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

    // Atomically log administrative audit event in the same batch
    val auditRef = auditCollection.document()
    val auditData = hashMapOf<String, Any?>(
      "id" to auditRef.id,
      "actorId" to authoritativeActor,
      "actorRole" to "ADMIN",
      "action" to "PERIOD_ACTIVATED",
      "entityType" to "PERIOD",
      "entityId" to periodId,
      "details" to "Mengaktifkan periode '$periodId' dan menutup periode aktif sebelumnya.",
      "periodId" to periodId,
      "timestamp" to FieldValue.serverTimestamp()
    )
    batch.set(auditRef, auditData)

    batch.commit().await()
  }

  /**
   * Closes an active period. Operational mutation and audit log are committed atomically in a single batch.
   */
  suspend fun closePeriod(
    periodId: String,
    actorId: String? = null,
    reason: String? = null
  ): Result<Unit> = runCatching {
    val authoritativeActor = auth?.currentUser?.uid ?: actorId?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Pengguna belum diautentikasi.")

    val batch = firestore.batch()
    val periodRef = collection.document(periodId)
    batch.update(
      periodRef,
      mapOf(
        "status" to PeriodDocStatus.CLOSED.name,
        "closedAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
    )

    val auditRef = auditCollection.document()
    val auditData = hashMapOf<String, Any?>(
      "id" to auditRef.id,
      "actorId" to authoritativeActor,
      "actorRole" to "ADMIN",
      "action" to "PERIOD_CLOSED",
      "entityType" to "PERIOD",
      "entityId" to periodId,
      "details" to (reason ?: "Menutup periode '$periodId'."),
      "periodId" to periodId,
      "timestamp" to FieldValue.serverTimestamp()
    )
    batch.set(auditRef, auditData)

    batch.commit().await()
  }

  /**
   * Reopens a closed period. Requires an administrative actor ID and non-blank reason.
   * Operational mutation and audit log are committed atomically in a single batch.
   */
  suspend fun reopenPeriod(
    periodId: String,
    actorId: String,
    reason: String
  ): Result<Unit> = runCatching {
    require(reason.isNotBlank()) { "Alasan membuka kembali periode tidak boleh kosong." }
    val authoritativeActor = auth?.currentUser?.uid ?: actorId.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Pengguna belum diautentikasi.")

    val batch = firestore.batch()
    val periodRef = collection.document(periodId)
    batch.update(
      periodRef,
      mapOf(
        "status" to PeriodDocStatus.ACTIVE.name,
        "reopenedAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
    )

    val auditRef = auditCollection.document()
    val auditData = hashMapOf<String, Any?>(
      "id" to auditRef.id,
      "actorId" to authoritativeActor,
      "actorRole" to "ADMIN",
      "action" to "PERIOD_REOPENED",
      "entityType" to "PERIOD",
      "entityId" to periodId,
      "details" to reason.trim(),
      "periodId" to periodId,
      "timestamp" to FieldValue.serverTimestamp()
    )
    batch.set(auditRef, auditData)

    batch.commit().await()
  }
}
