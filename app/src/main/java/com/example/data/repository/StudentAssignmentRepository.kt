package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AssignmentDocAction
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentAssignmentHistoryDocument
import com.example.util.await
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class StudentAssignmentRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  private val assignmentsCollection get() = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENTS)
  private val historyCollection get() = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENT_HISTORY)
  private val groupsCollection get() = firestore.collection(FirestoreCollections.GROUPS)

  suspend fun getAssignment(periodId: String, studentId: String): Result<StudentAssignmentDocument?> = runCatching {
    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val snapshot = assignmentsCollection.document(docId).get().await()
    if (snapshot.exists()) snapshot.toObject(StudentAssignmentDocument::class.java)?.copy(id = snapshot.id) else null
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
   * Transaction-safe assignment of a student to a group/primary teacher.
   * Enforces:
   * 1. Reads current assignment document at "{periodId}_{studentId}".
   * 2. Rejects if student is already actively assigned to another group/teacher unless admin override.
   * 3. Verifies target group exists.
   * 4. Verifies group.periodId matches periodId.
   * 5. Atomically creates or updates assignment to ACTIVE.
   * 6. Appends audit/history record to studentAssignmentHistory.
   */
  suspend fun assignStudent(
    periodId: String,
    studentId: String,
    groupId: String,
    teacherId: String,
    actorId: String,
    reason: String? = null,
    isAdminOverride: Boolean = false
  ): Result<StudentAssignmentDocument> = runCatching {
    val docId = StudentAssignmentDocument.buildId(periodId, studentId)
    val assignmentRef = assignmentsCollection.document(docId)
    val groupRef = groupsCollection.document(groupId)
    val historyRef = historyCollection.document()

    firestore.runTransaction { transaction ->
      // Step 1: Read current assignment document
      val currentSnapshot = transaction.get(assignmentRef)
      val currentAssignment = if (currentSnapshot.exists()) {
        currentSnapshot.toObject(StudentAssignmentDocument::class.java)
      } else null

      // Step 2: Check for existing active assignment to another teacher/group
      if (currentAssignment != null && currentAssignment.status == AssignmentDocStatus.ACTIVE.name) {
        val sameGroup = currentAssignment.groupId == groupId
        val sameTeacher = currentAssignment.primaryTeacherId == teacherId

        if (sameGroup && sameTeacher) {
          // Already actively assigned to this target
          return@runTransaction currentAssignment
        }

        if (!isAdminOverride) {
          throw IllegalStateException(
            "Siswa sudah terdaftar di kelompok/guru lain pada periode ini. Pengalihan memerlukan otorisasi Admin."
          )
        }
      }

      // Step 3: Verify target group exists
      val groupSnapshot = transaction.get(groupRef)
      if (!groupSnapshot.exists()) {
        throw IllegalArgumentException("Kelompok dengan id '$groupId' tidak ditemukan.")
      }
      val targetGroup = groupSnapshot.toObject(GroupDocument::class.java)
        ?: throw IllegalArgumentException("Format data kelompok tidak valid.")

      // Step 4: Verify group.periodId matches periodId
      if (targetGroup.periodId != periodId) {
        throw IllegalStateException(
          "Kelompok target '${targetGroup.name}' berada pada periode '${targetGroup.periodId}', tidak cocok dengan periode aktif '$periodId'."
        )
      }

      val isTransfer = currentAssignment != null && currentAssignment.status == AssignmentDocStatus.ACTIVE.name
      val action = if (isTransfer) AssignmentDocAction.TRANSFERRED.name else AssignmentDocAction.ASSIGNED.name

      // Step 5: Update/create primary assignment lock
      val assignmentData = hashMapOf<String, Any?>(
        "id" to docId,
        "periodId" to periodId,
        "studentId" to studentId,
        "groupId" to groupId,
        "primaryTeacherId" to teacherId,
        "status" to AssignmentDocStatus.ACTIVE.name,
        "assignedAt" to (currentAssignment?.assignedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      transaction.set(assignmentRef, assignmentData)

      // Step 6: Append immutable assignment history
      val historyData = hashMapOf<String, Any?>(
        "id" to historyRef.id,
        "periodId" to periodId,
        "studentId" to studentId,
        "fromTeacherId" to currentAssignment?.primaryTeacherId,
        "fromGroupId" to currentAssignment?.groupId,
        "toTeacherId" to teacherId,
        "toGroupId" to groupId,
        "action" to action,
        "actorId" to actorId,
        "reason" to reason,
        "createdAt" to FieldValue.serverTimestamp()
      )
      transaction.set(historyRef, historyData)

      StudentAssignmentDocument(
        id = docId,
        periodId = periodId,
        studentId = studentId,
        groupId = groupId,
        primaryTeacherId = teacherId,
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
    actorId: String,
    reason: String? = null
  ): Result<Unit> = runCatching {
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
        "actorId" to actorId,
        "reason" to reason,
        "createdAt" to FieldValue.serverTimestamp()
      )
      transaction.set(historyRef, historyData)
    }.await()
  }
}
