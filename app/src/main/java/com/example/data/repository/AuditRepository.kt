package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AuditLogDocument
import com.example.util.await
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AuditRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  private val collection get() = firestore.collection(FirestoreCollections.AUDIT_LOGS)

  /**
   * Appends an immutable audit log entry.
   * Client operations are append-only.
   */
  suspend fun logAction(log: AuditLogDocument): Result<String> = runCatching {
    val docRef = collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "actorId" to log.actorId,
      "actorRole" to log.actorRole,
      "action" to log.action,
      "entityType" to log.entityType,
      "entityId" to log.entityId,
      "before" to log.before,
      "after" to log.after,
      "details" to log.details,
      "periodId" to log.periodId,
      "createdAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  suspend fun logAudit(
    actorId: String,
    actorRole: String,
    action: String,
    entityType: String,
    entityId: String,
    details: String,
    periodId: String? = null,
    before: Map<String, Any?>? = null,
    after: Map<String, Any?>? = null
  ): Result<String> {
    return logAction(
      AuditLogDocument(
        actorId = actorId,
        actorRole = actorRole,
        action = action,
        entityType = entityType,
        entityId = entityId,
        details = details,
        periodId = periodId,
        before = before,
        after = after
      )
    )
  }

  fun observeAuditLogs(periodId: String? = null, limit: Long = 50): Flow<List<AuditLogDocument>> = callbackFlow {
    var query: Query = collection.orderBy("createdAt", Query.Direction.DESCENDING)
    if (!periodId.isNullOrBlank()) {
      query = query.whereEqualTo("periodId", periodId)
    }
    query = query.limit(limit)

    val registration = query.addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(emptyList())
        return@addSnapshotListener
      }
      val items = snapshot?.documents?.mapNotNull { doc ->
        doc.toObject(AuditLogDocument::class.java)?.copy(id = doc.id)
      } ?: emptyList()
      trySend(items)
    }
    awaitClose { registration.remove() }
  }
}
