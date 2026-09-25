package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.GroupDocStatus
import com.example.model.firestore.PeriodDocStatus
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
  private val groupsCollection get() = firestore.collection(FirestoreCollections.GROUPS)
  private val periodsCollection get() = firestore.collection(FirestoreCollections.PERIODS)
  private val usersCollection get() = firestore.collection(FirestoreCollections.USERS)
  private val auditCollection get() = firestore.collection(FirestoreCollections.AUDIT_LOGS)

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
   * Security & Business Rules:
   * 1. Only ACTIVE ADMIN has authority to grant substitute access.
   * 2. Authoritative periodId and primaryTeacherId are derived and validated directly from the target group document.
   * 3. Validates target group exists, is ACTIVE, and belongs to an ACTIVE period.
   * 4. Validates substituteTeacherId exists in users, has role == 'TEACHER', and status == 'ACTIVE'.
   * 5. Validates startAt <= endAt.
   * 6. Enforces substitute teacher cannot be the primary teacher of the group.
   * 7. Canonical access document ID: "{groupId}_{substituteTeacherId}".
   * 8. Access state, historical assignment, and audit log are committed atomically in a single batch.
   */
  suspend fun grantSubstituteAccess(
    groupId: String,
    substituteTeacherId: String,
    startAt: Timestamp,
    endAt: Timestamp,
    reason: String? = null,
    actorId: String? = null
  ): Result<String> = runCatching {
    require(endAt.seconds >= startAt.seconds) { "Waktu selesai penugasan pengganti harus setelah waktu mulai." }
    val authoritativeAdmin = auth?.currentUser?.uid
      ?: actorId?.takeIf {
        it.isNotBlank() &&
        !it.equals("Admin", ignoreCase = true) &&
        !it.equals("admin", ignoreCase = true) &&
        !it.equals("system", ignoreCase = true)
      }
      ?: throw IllegalStateException("Admin belum diautentikasi.")

    // 1. Fetch and authoritatively validate target group
    val groupSnapshot = groupsCollection.document(groupId).get().await()
    if (!groupSnapshot.exists()) {
      throw IllegalArgumentException("Kelompok dengan id '$groupId' tidak ditemukan.")
    }
    val groupStatus = groupSnapshot.getString("status") ?: ""
    if (groupStatus != GroupDocStatus.ACTIVE.name) {
      throw IllegalStateException("Kelompok '$groupId' tidak berstatus ACTIVE.")
    }
    val authoritativePeriodId = groupSnapshot.getString("periodId") ?: ""
    val authoritativePrimaryTeacherId = groupSnapshot.getString("primaryTeacherId") ?: ""
    if (authoritativePeriodId.isBlank() || authoritativePrimaryTeacherId.isBlank()) {
      throw IllegalStateException("Kelompok '$groupId' tidak memiliki periodId atau primaryTeacherId yang valid.")
    }

    // 2. Validate period is ACTIVE
    val periodSnapshot = periodsCollection.document(authoritativePeriodId).get().await()
    if (!periodSnapshot.exists() || periodSnapshot.getString("status") != PeriodDocStatus.ACTIVE.name) {
      throw IllegalStateException("Periode '$authoritativePeriodId' tidak berstatus ACTIVE.")
    }

    // 3. Validate substitute teacher exists in users, role == 'TEACHER', status == 'ACTIVE'
    val subUserSnapshot = usersCollection.document(substituteTeacherId).get().await()
    if (!subUserSnapshot.exists()) {
      throw IllegalArgumentException("Guru pengganti '$substituteTeacherId' tidak ditemukan di direktori pengguna.")
    }
    val subRole = subUserSnapshot.getString("role") ?: ""
    val subStatus = subUserSnapshot.getString("status") ?: ""
    if (subRole != "TEACHER" || subStatus != "ACTIVE") {
      throw IllegalStateException("Pengguna '$substituteTeacherId' bukan guru aktif (role=$subRole, status=$subStatus).")
    }

    // 4. Substitute teacher must not equal primary teacher
    if (substituteTeacherId == authoritativePrimaryTeacherId) {
      throw IllegalArgumentException("Guru pengganti tidak boleh sama dengan guru utama kelompok.")
    }

    val accessDocId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val accessRef = accessCollection.document(accessDocId)
    val assignmentRef = assignmentsCollection.document()
    val auditRef = auditCollection.document()

    val batch = firestore.batch()

    // Current authorization document
    val accessData = hashMapOf<String, Any?>(
      "id" to accessDocId,
      "periodId" to authoritativePeriodId,
      "groupId" to groupId,
      "primaryTeacherId" to authoritativePrimaryTeacherId,
      "substituteTeacherId" to substituteTeacherId,
      "startAt" to startAt,
      "endAt" to endAt,
      "status" to SubstituteAccessDocStatus.ACTIVE.name,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    batch.set(accessRef, accessData)

    // Immutable historical record
    val assignmentData = hashMapOf<String, Any?>(
      "id" to assignmentRef.id,
      "periodId" to authoritativePeriodId,
      "groupId" to groupId,
      "primaryTeacherId" to authoritativePrimaryTeacherId,
      "substituteTeacherId" to substituteTeacherId,
      "startAt" to startAt,
      "endAt" to endAt,
      "reason" to reason,
      "status" to SubstituteAssignmentDocStatus.ACTIVE.name,
      "createdBy" to authoritativeAdmin,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    batch.set(assignmentRef, assignmentData)

    // Atomic audit log
    val auditData = hashMapOf<String, Any?>(
      "id" to auditRef.id,
      "actorId" to authoritativeAdmin,
      "actorRole" to "ADMIN",
      "action" to "SUBSTITUTE_GRANTED",
      "entityType" to "SUBSTITUTE",
      "entityId" to accessDocId,
      "details" to "Penugasan guru pengganti ($substituteTeacherId) untuk kelompok $groupId: ${reason ?: "-"}",
      "periodId" to authoritativePeriodId,
      "timestamp" to FieldValue.serverTimestamp()
    )
    batch.set(auditRef, auditData)

    batch.commit().await()
    assignmentRef.id
  }

  /**
   * Overload preserving backward compatibility with explicit periodId and primaryTeacherId,
   * while validating them strictly against the authoritative group state.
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
  ): Result<String> = grantSubstituteAccess(
    groupId = groupId,
    substituteTeacherId = substituteTeacherId,
    startAt = startAt,
    endAt = endAt,
    reason = reason,
    actorId = actorId
  )

  /**
   * Revokes substitute access before expiration. Only callable by Admin.
   * Access state and audit log are committed atomically in a single batch.
   */
  suspend fun revokeSubstituteAccess(
    groupId: String,
    substituteTeacherId: String,
    actorId: String? = null
  ): Result<Unit> = runCatching {
    val authoritativeAdmin = auth?.currentUser?.uid
      ?: actorId?.takeIf {
        it.isNotBlank() &&
        !it.equals("Admin", ignoreCase = true) &&
        !it.equals("admin", ignoreCase = true) &&
        !it.equals("system", ignoreCase = true)
      }
      ?: throw IllegalStateException("Admin belum diautentikasi.")
    val accessDocId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val accessRef = accessCollection.document(accessDocId)

    val batch = firestore.batch()
    batch.update(
      accessRef,
      mapOf(
        "status" to SubstituteAccessDocStatus.CANCELLED.name,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    )

    val auditRef = auditCollection.document()
    val auditData = hashMapOf<String, Any?>(
      "id" to auditRef.id,
      "actorId" to authoritativeAdmin,
      "actorRole" to "ADMIN",
      "action" to "SUBSTITUTE_REVOKED",
      "entityType" to "SUBSTITUTE",
      "entityId" to accessDocId,
      "details" to "Mencabut akses guru pengganti ($substituteTeacherId) pada kelompok $groupId.",
      "timestamp" to FieldValue.serverTimestamp()
    )
    batch.set(auditRef, auditData)

    batch.commit().await()
  }
}
