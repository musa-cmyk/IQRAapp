package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AuditLogDocument
import com.example.model.firestore.SubstituteAccessDocStatus
import com.example.model.firestore.SubstituteAccessDocument
import com.example.model.firestore.SubstituteAssignmentDocStatus
import com.example.model.firestore.SubstituteAssignmentDocument
import com.example.util.await
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SubstituteRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
  private val auditRepository: AuditRepository = AuditRepository(firestore)
) {
  private val accessCollection get() = firestore.collection(FirestoreCollections.SUBSTITUTE_ACCESS)
  private val assignmentsCollection get() = firestore.collection(FirestoreCollections.SUBSTITUTE_ASSIGNMENTS)

  suspend fun getSubstituteAccess(groupId: String, substituteTeacherId: String): Result<SubstituteAccessDocument?> = runCatching {
    val docId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val snapshot = accessCollection.document(docId).get().await()
    if (snapshot.exists()) snapshot.toObject(SubstituteAccessDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observeSubstituteAccess(groupId: String, substituteTeacherId: String): Flow<SubstituteAccessDocument?> = callbackFlow {
    val docId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val registration = accessCollection.document(docId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(SubstituteAccessDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeActiveSubstitutesForTeacher(teacherId: String): Flow<List<SubstituteAccessDocument>> = callbackFlow {
    val registration = accessCollection
      .whereEqualTo("substituteTeacherId", teacherId)
      .whereEqualTo("status", SubstituteAccessDocStatus.ACTIVE.name)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(SubstituteAccessDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeSubstitutesForGroup(groupId: String): Flow<List<SubstituteAccessDocument>> = callbackFlow {
    val registration = accessCollection
      .whereEqualTo("groupId", groupId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(SubstituteAccessDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  /**
   * Assigns a temporary substitute teacher to a Tahsin group.
   *
   * PRD & Security Rule:
   * Only ADMIN has authority to grant substitute access. Primary teachers cannot directly grant substitute access.
   * Enforces canonical access document ID: "{groupId}_{substituteTeacherId}".
   */
  suspend fun grantSubstituteAccess(
    periodId: String,
    groupId: String,
    primaryTeacherId: String,
    substituteTeacherId: String,
    startAt: Timestamp,
    endAt: Timestamp,
    reason: String? = null,
    actorId: String? = null
  ): Result<String> = runCatching {
    require(endAt.seconds >= startAt.seconds) { "Waktu selesai penugasan pengganti harus setelah waktu mulai." }
    val authoritativeAdmin = actorId ?: auth?.currentUser?.uid
      ?: throw IllegalStateException("Admin belum diautentikasi.")

    val accessDocId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val accessRef = accessCollection.document(accessDocId)
    val assignmentRef = assignmentsCollection.document()

    firestore.runTransaction { transaction ->
      // 1. Set current access authorization document (canonical ID: {groupId}_{substituteTeacherId})
      val accessData = hashMapOf<String, Any?>(
        "id" to accessDocId,
        "periodId" to periodId,
        "groupId" to groupId,
        "primaryTeacherId" to primaryTeacherId,
        "substituteTeacherId" to substituteTeacherId,
        "startAt" to startAt,
        "endAt" to endAt,
        "status" to SubstituteAccessDocStatus.ACTIVE.name,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      transaction.set(accessRef, accessData)

      // 2. Append immutable historical assignment record
      val assignmentData = hashMapOf<String, Any?>(
        "id" to assignmentRef.id,
        "periodId" to periodId,
        "groupId" to groupId,
        "primaryTeacherId" to primaryTeacherId,
        "substituteTeacherId" to substituteTeacherId,
        "startAt" to startAt,
        "endAt" to endAt,
        "reason" to reason,
        "status" to SubstituteAssignmentDocStatus.ACTIVE.name,
        "createdBy" to authoritativeAdmin,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      transaction.set(assignmentRef, assignmentData)

      assignmentRef.id
    }.await().also { historyId ->
      auditRepository.logAction(
        AuditLogDocument(
          actorId = authoritativeAdmin,
          actorRole = "ADMIN",
          action = "SUBSTITUTE_GRANTED",
          entityType = "SUBSTITUTE",
          entityId = accessDocId,
          details = "Penugasan guru pengganti ($substituteTeacherId) untuk kelompok $groupId: ${reason ?: "-"}",
          periodId = periodId
        )
      )
    }
  }

  /**
   * Revokes substitute access before expiration. Only callable by Admin.
   */
  suspend fun revokeSubstituteAccess(
    groupId: String,
    substituteTeacherId: String,
    actorId: String? = null
  ): Result<Unit> = runCatching {
    val authoritativeAdmin = actorId ?: auth?.currentUser?.uid ?: "admin"
    val accessDocId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val accessRef = accessCollection.document(accessDocId)

    accessRef.update(
      mapOf(
        "status" to SubstituteAccessDocStatus.CANCELLED.name,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()

    auditRepository.logAction(
      AuditLogDocument(
        actorId = authoritativeAdmin,
        actorRole = "ADMIN",
        action = "SUBSTITUTE_REVOKED",
        entityType = "SUBSTITUTE",
        entityId = accessDocId,
        details = "Mencabut akses guru pengganti ($substituteTeacherId) pada kelompok $groupId."
      )
    )
  }
}
