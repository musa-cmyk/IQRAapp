package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AssignmentDocAction
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.GroupDocStatus
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentAssignmentHistoryDocument
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class StudentAssignmentRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) {
  private val assignmentsCollection get() = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENTS)
  private val historyCollection get() = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENT_HISTORY)
  private val groupsCollection get() = firestore.collection(FirestoreCollections.GROUPS)
  private val periodsCollection get() = firestore.collection(FirestoreCollections.PERIODS)

  suspend fun getAssignment(periodId: String, studentId: String): Result<StudentAssignmentDocument?> = runCatching {
    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val snapshot = assignmentsCollection.document(docId).get().await()
    if (snapshot.exists()) snapshot.toObject(StudentAssignmentDocument::class.java)?.copy(id = snapshot.id) else null
  }

  suspend fun getAssignmentsForStudent(studentId: String): Result<List<StudentAssignmentDocument>> = runCatching {
    val snapshot = assignmentsCollection
      .whereEqualTo("studentId", studentId)
      .get()
      .await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(StudentAssignmentDocument::class.java)?.copy(id = doc.id)
    }
  }

  fun observeAssignment(periodId: String, studentId: String): Flow<StudentAssignmentDocument?> = callbackFlow {
    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val registration = assignmentsCollection.document(docId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(StudentAssignmentDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeAssignmentsByGroup(periodId: String, groupId: String): Flow<List<StudentAssignmentDocument>> = callbackFlow {
    val registration = assignmentsCollection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("groupId", groupId)
      .whereEqualTo("status", AssignmentDocStatus.ACTIVE.name)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(StudentAssignmentDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeAssignmentsByTeacher(periodId: String, teacherId: String): Flow<List<StudentAssignmentDocument>> = callbackFlow {
    val registration = assignmentsCollection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("primaryTeacherId", teacherId)
      .whereEqualTo("status", AssignmentDocStatus.ACTIVE.name)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(StudentAssignmentDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeAssignmentHistory(periodId: String, studentId: String): Flow<List<StudentAssignmentHistoryDocument>> = callbackFlow {
    val registration = historyCollection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("studentId", studentId)
      .orderBy("createdAt")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(StudentAssignmentHistoryDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  /**
   * Normal teacher assignment: assigns a student to the teacher's own ACTIVE group.
   *
   * Business Rules Enforced:
   * 1. Requires authenticated teacher session (authoritative UID from FirebaseAuth).
   * 2. Validates that the active period exists and is in ACTIVE status.
   * 3. Validates that the target group exists, belongs to the active period, is ACTIVE, and is owned by this teacher.
   * 4. Checks the student's primary assignment lock ("{periodId}_{studentId}").
   *    If the student is already actively assigned to another group/teacher, rejects the operation
   *    (only Admin may perform transfers).
   * 5. Atomically writes the canonical assignment document and appends an immutable audit history record.
   *    If reactivating an inactive student, uses field update constrained to ['status', 'updatedAt'].
   */
  suspend fun assignStudentToOwnGroup(
    periodId: String,
    studentId: String,
    groupId: String,
    reason: String? = null
  ): Result<StudentAssignmentDocument> = runCatching {
    val currentTeacherId = auth?.currentUser?.uid
      ?: throw IllegalStateException("Guru belum diautentikasi.")

    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val assignmentRef = assignmentsCollection.document(docId)
    val groupRef = groupsCollection.document(groupId)
    val periodRef = periodsCollection.document(periodId)
    val historyRef = historyCollection.document()

    firestore.runTransaction { transaction ->
      // 1. Verify period is ACTIVE
      val periodSnapshot = transaction.get(periodRef)
      if (!periodSnapshot.exists() || periodSnapshot.getString("status") != PeriodDocStatus.ACTIVE.name) {
        throw IllegalStateException("Penetapan siswa hanya dapat dilakukan pada periode berstatus ACTIVE.")
      }

      // 2. Verify target group exists and belongs to currently authenticated teacher
      val groupSnapshot = transaction.get(groupRef)
      if (!groupSnapshot.exists()) {
        throw IllegalArgumentException("Kelompok dengan id '$groupId' tidak ditemukan.")
      }
      val targetGroup = groupSnapshot.toObject(GroupDocument::class.java)
        ?: throw IllegalArgumentException("Format data kelompok tidak valid.")

      if (targetGroup.periodId != periodId) {
        throw IllegalStateException("Kelompok target berada pada periode '${targetGroup.periodId}', bukan periode aktif '$periodId'.")
      }
      if (targetGroup.primaryTeacherId != currentTeacherId) {
        throw SecurityException("Guru hanya dapat mendaftarkan siswa ke kelompok binaannya sendiri.")
      }
      if (targetGroup.status != GroupDocStatus.ACTIVE.name) {
        throw IllegalStateException("Kelompok target tidak berstatus aktif.")
      }

      // 3. Read current primary assignment lock
      val currentSnapshot = transaction.get(assignmentRef)
      val currentAssignment = if (currentSnapshot.exists()) {
        currentSnapshot.toObject(StudentAssignmentDocument::class.java)
      } else null

      if (currentAssignment != null && currentAssignment.status == AssignmentDocStatus.ACTIVE.name) {
        val sameGroup = currentAssignment.groupId == groupId
        val sameTeacher = currentAssignment.primaryTeacherId == currentTeacherId

        if (sameGroup && sameTeacher) {
          // Already actively registered to this group and teacher
          return@runTransaction currentAssignment
        }

        // Student is already actively assigned elsewhere: cannot be overwritten by teacher
        throw IllegalStateException(
          "Siswa sudah terdaftar pada kelompok/guru lain dalam periode ini. Pemindahan antarkelompok memerlukan otorisasi resmi Admin."
        )
      }

      // 4. Update or create primary assignment lock
      if (currentSnapshot.exists() && currentAssignment != null) {
        // Inactive assignment: teacher can only reactivate if it was their own group
        if (currentAssignment.primaryTeacherId != currentTeacherId || currentAssignment.groupId != groupId) {
          throw IllegalStateException(
            "Siswa sebelumnya terdaftar pada kelompok/guru lain. Pemindahan memerlukan otorisasi resmi Admin."
          )
        }
        // Strict field update for teacher: only ['status', 'updatedAt']
        transaction.update(
          assignmentRef,
          mapOf(
            "status" to AssignmentDocStatus.ACTIVE.name,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      } else {
        // Fresh creation
        val assignmentData = hashMapOf<String, Any?>(
          "id" to docId,
          "periodId" to periodId,
          "studentId" to studentId,
          "groupId" to groupId,
          "primaryTeacherId" to currentTeacherId,
          "status" to AssignmentDocStatus.ACTIVE.name,
          "assignedAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        transaction.set(assignmentRef, assignmentData)
      }

      // 5. Append immutable assignment history
      val historyData = hashMapOf<String, Any?>(
        "id" to historyRef.id,
        "periodId" to periodId,
        "studentId" to studentId,
        "fromTeacherId" to currentAssignment?.primaryTeacherId,
        "fromGroupId" to currentAssignment?.groupId,
        "toTeacherId" to currentTeacherId,
        "toGroupId" to groupId,
        "action" to AssignmentDocAction.ASSIGNED.name,
        "actorId" to currentTeacherId,
        "reason" to reason,
        "createdAt" to FieldValue.serverTimestamp()
      )
      transaction.set(historyRef, historyData)

      StudentAssignmentDocument(
        id = docId,
        periodId = periodId,
        studentId = studentId,
        groupId = groupId,
        primaryTeacherId = currentTeacherId,
        status = AssignmentDocStatus.ACTIVE.name
      )
    }.await()
  }

  /**
   * Administrative transfer of a student across groups or teachers.
   *
   * Business Rules Enforced:
   * 1. Requires non-blank administrative reason.
   * 2. Validates target group exists and belongs to target teacher.
   * 3. Atomically updates the primary lock and appends TRANSFERRED action to history.
   * 4. Firestore Security Rules enforce that only ACTIVE ADMIN can execute this write.
   */
  suspend fun transferStudentAsAdmin(
    periodId: String,
    studentId: String,
    targetGroupId: String,
    targetTeacherId: String,
    reason: String,
    adminActorId: String? = null
  ): Result<StudentAssignmentDocument> = runCatching {
    require(reason.isNotBlank()) { "Alasan transfer siswa oleh Admin tidak boleh kosong." }
    val actorId = auth?.currentUser?.uid ?: adminActorId?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Admin belum diautentikasi.")

    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val assignmentRef = assignmentsCollection.document(docId)
    val targetGroupRef = groupsCollection.document(targetGroupId)
    val periodRef = periodsCollection.document(periodId)
    val historyRef = historyCollection.document()

    firestore.runTransaction { transaction ->
      // 1. Verify period exists and is active
      val periodSnapshot = transaction.get(periodRef)
      if (!periodSnapshot.exists() || periodSnapshot.getString("status") != PeriodDocStatus.ACTIVE.name) {
        throw IllegalStateException("Transfer administratif siswa hanya dapat dilakukan pada periode berstatus ACTIVE.")
      }

      // 2. Verify target group exists and matches target teacher
      val groupSnapshot = transaction.get(targetGroupRef)
      if (!groupSnapshot.exists()) {
        throw IllegalArgumentException("Kelompok target dengan id '$targetGroupId' tidak ditemukan.")
      }
      val targetGroup = groupSnapshot.toObject(GroupDocument::class.java)
        ?: throw IllegalArgumentException("Format data kelompok tidak valid.")

      if (targetGroup.periodId != periodId) {
        throw IllegalStateException("Kelompok target berada pada periode '${targetGroup.periodId}', tidak sesuai periode '$periodId'.")
      }
      if (targetGroup.primaryTeacherId != targetTeacherId) {
        throw IllegalArgumentException("Guru target tidak sesuai dengan guru utama kelompok target.")
      }

      // 3. Read current assignment
      val currentSnapshot = transaction.get(assignmentRef)
      val currentAssignment = if (currentSnapshot.exists()) {
        currentSnapshot.toObject(StudentAssignmentDocument::class.java)
      } else null

      // 4. Update primary lock
      val assignmentData = hashMapOf<String, Any?>(
        "id" to docId,
        "periodId" to periodId,
        "studentId" to studentId,
        "groupId" to targetGroupId,
        "primaryTeacherId" to targetTeacherId,
        "status" to AssignmentDocStatus.ACTIVE.name,
        "assignedAt" to (currentAssignment?.assignedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      transaction.set(assignmentRef, assignmentData)

      // 5. Append immutable transfer history
      val historyData = hashMapOf<String, Any?>(
        "id" to historyRef.id,
        "periodId" to periodId,
        "studentId" to studentId,
        "fromTeacherId" to currentAssignment?.primaryTeacherId,
        "fromGroupId" to currentAssignment?.groupId,
        "toTeacherId" to targetTeacherId,
        "toGroupId" to targetGroupId,
        "action" to AssignmentDocAction.TRANSFERRED.name,
        "actorId" to actorId,
        "reason" to reason.trim(),
        "createdAt" to FieldValue.serverTimestamp()
      )
      transaction.set(historyRef, historyData)

      StudentAssignmentDocument(
        id = docId,
        periodId = periodId,
        studentId = studentId,
        groupId = targetGroupId,
        primaryTeacherId = targetTeacherId,
        status = AssignmentDocStatus.ACTIVE.name
      )
    }.await()
  }

  /**
   * Unassigns a student from their current group/teacher in transaction.
   */
  suspend fun unassignStudent(
    periodId: String,
    studentId: String,
    actorId: String? = null,
    reason: String? = null
  ): Result<Unit> = runCatching {
    val authoritativeActorId = auth?.currentUser?.uid ?: actorId?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Pengguna belum diautentikasi.")
    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val assignmentRef = assignmentsCollection.document(docId)
    val historyRef = historyCollection.document()

    firestore.runTransaction { transaction ->
      val snapshot = transaction.get(assignmentRef)
      if (!snapshot.exists()) {
        return@runTransaction
      }
      val current = snapshot.toObject(StudentAssignmentDocument::class.java) ?: return@runTransaction
      if (current.status == AssignmentDocStatus.INACTIVE.name) {
        return@runTransaction
      }

      transaction.update(
        assignmentRef,
        mapOf(
          "status" to AssignmentDocStatus.INACTIVE.name,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )

      val historyData = hashMapOf<String, Any?>(
        "id" to historyRef.id,
        "periodId" to periodId,
        "studentId" to studentId,
        "fromTeacherId" to current.primaryTeacherId,
        "fromGroupId" to current.groupId,
        "toTeacherId" to null,
        "toGroupId" to null,
        "action" to AssignmentDocAction.UNASSIGNED.name,
        "actorId" to authoritativeActorId,
        "reason" to reason,
        "createdAt" to FieldValue.serverTimestamp()
      )
      transaction.set(historyRef, historyData)
    }.await()
  }

  suspend fun getAssignmentsByPeriod(periodId: String): Result<List<StudentAssignmentDocument>> = runCatching {
    val snapshot = assignmentsCollection
      .whereEqualTo("periodId", periodId)
      .get()
      .await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(StudentAssignmentDocument::class.java)?.copy(id = doc.id)
    }
  }

  fun observeAssignmentsByPeriod(periodId: String): Flow<List<StudentAssignmentDocument>> = callbackFlow {
    val registration = assignmentsCollection
      .whereEqualTo("periodId", periodId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(StudentAssignmentDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }
}
