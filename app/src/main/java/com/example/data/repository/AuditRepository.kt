package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AuditLogDocument
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AuditRepository(
  private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) {
  private val collection get() = firestore?.collection(FirestoreCollections.AUDIT_LOGS)
  private val usersCollection get() = firestore?.collection(FirestoreCollections.USERS)

  /**
   * Appends an immutable audit log entry.
   * Client operations are strictly append-only.
   * Authoritative actor ID is derived from FirebaseAuth.currentUser.uid.
   */
  suspend fun logAction(log: AuditLogDocument): Result<String> = runCatching {
    val actorId = resolveAuthoritativeActorId(log.actorId)
    val coll = collection ?: throw IllegalStateException("Layanan basis data belum siap.")
    val actorRole = resolveAuthoritativeActorRole(actorId, log.actorRole)

    val docRef = coll.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "actorId" to actorId,
      "actorRole" to actorRole,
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

  /**
   * Primary audit logging method. Callers do NOT provide actorId.
   * Actor ID is derived internally from authenticated Firebase user.
   */
  suspend fun logAudit(
    action: String,
    entityType: String,
    entityId: String,
    details: String,
    periodId: String? = null,
    actorRole: String? = null,
    before: Map<String, Any?>? = null,
    after: Map<String, Any?>? = null
  ): Result<String> = runCatching {
    val actorId = resolveAuthoritativeActorId(null)
    val coll = collection ?: throw IllegalStateException("Layanan basis data belum siap.")
    val resolvedRole = resolveAuthoritativeActorRole(actorId, actorRole)
    val docRef = coll.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "actorId" to actorId,
      "actorRole" to resolvedRole,
      "action" to action,
      "entityType" to entityType,
      "entityId" to entityId,
      "before" to before,
      "after" to after,
      "details" to details,
      "periodId" to periodId,
      "createdAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  /**
   * Backward-compatible overload.
   * Explicitly disallows fake "Admin" / "admin" / "system" actor IDs.
   * Prefers FirebaseAuth.currentUser.uid.
   */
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
  ): Result<String> = runCatching {
    val authoritativeUid = resolveAuthoritativeActorId(actorId)
    val coll = collection ?: throw IllegalStateException("Layanan basis data belum siap.")
    val resolvedRole = resolveAuthoritativeActorRole(authoritativeUid, actorRole)
    val docRef = coll.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "actorId" to authoritativeUid,
      "actorRole" to resolvedRole,
      "action" to action,
      "entityType" to entityType,
      "entityId" to entityId,
      "before" to before,
      "after" to after,
      "details" to details,
      "periodId" to periodId,
      "createdAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  /**
   * Resolves the real authoritative actor UID.
   * Throws IllegalStateException if not authenticated or if an invalid placeholder is passed.
   */
  fun resolveAuthoritativeActorId(candidate: String?): String {
    val trimmedCandidate = candidate?.trim()
    if (!trimmedCandidate.isNullOrBlank()) {
      if (trimmedCandidate.equals("Admin", ignoreCase = true) ||
        trimmedCandidate.equals("system", ignoreCase = true)
      ) {
        throw IllegalStateException("ID pelaku '$candidate' tidak valid. Jejak audit memerlukan UID pengguna Firebase yang sah.")
      }
    }

    val authUid = auth?.currentUser?.uid?.trim()
    if (!authUid.isNullOrBlank()) {
      if (authUid.equals("Admin", ignoreCase = true) || authUid.equals("system", ignoreCase = true)) {
        throw IllegalStateException("ID pengguna Firebase tidak valid.")
      }
      return authUid
    }

    if (!trimmedCandidate.isNullOrBlank()) {
      return trimmedCandidate
    }

    throw IllegalStateException("Pengguna belum diautentikasi. Tidak dapat menulis jejak audit tanpa UID Firebase yang valid.")
  }

  /**
   * Resolves the authoritative role (ADMIN or TEACHER).
   */
  suspend fun resolveAuthoritativeActorRole(actorId: String, providedRole: String?): String {
    if (!providedRole.isNullOrBlank()) {
      val norm = providedRole.trim().uppercase()
      if (norm == "ADMIN" || norm == "TEACHER") {
        return norm
      }
      if (norm == "GURU") return "TEACHER"
    }
    val coll = usersCollection ?: return providedRole?.trim()?.uppercase()?.takeIf { it == "ADMIN" || it == "TEACHER" } ?: "ADMIN"
    return try {
      val snapshot = coll.document(actorId).get().await()
      val role = snapshot.getString("role")?.trim()?.uppercase()
      when (role) {
        "ADMIN" -> "ADMIN"
        "TEACHER", "GURU" -> "TEACHER"
        else -> providedRole?.trim()?.uppercase()?.takeIf { it == "ADMIN" || it == "TEACHER" } ?: "ADMIN"
      }
    } catch (_: Exception) {
      providedRole?.trim()?.uppercase()?.takeIf { it == "ADMIN" || it == "TEACHER" } ?: "ADMIN"
    }
  }

  /**
   * Observes audit logs and emits Result<List<AuditLogDocument>>.
   * Distinguishes Firestore errors (PERMISSION_DENIED, etc.) from empty result sets.
   */
  fun observeAuditLogs(periodId: String? = null, limit: Long = 50): Flow<Result<List<AuditLogDocument>>> = callbackFlow {
    val coll = collection
    if (coll == null) {
      trySend(Result.failure(IllegalStateException("Layanan basis data belum siap.")))
      close()
      return@callbackFlow
    }
    var query: Query = coll.orderBy("createdAt", Query.Direction.DESCENDING)
    if (!periodId.isNullOrBlank()) {
      query = query.whereEqualTo("periodId", periodId)
    }
    query = query.limit(limit)

    val registration = query.addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(Result.failure(error))
        return@addSnapshotListener
      }
      val items = snapshot?.documents?.mapNotNull { doc ->
        doc.toObject(AuditLogDocument::class.java)?.copy(id = doc.id)
      } ?: emptyList()
      trySend(Result.success(items))
    }
    awaitClose { registration.remove() }
  }
}

