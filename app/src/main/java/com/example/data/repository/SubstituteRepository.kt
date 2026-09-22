package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.SubstituteAccessDocStatus
import com.example.model.firestore.SubstituteAccessDocument
import com.example.model.firestore.SubstituteAssignmentDocStatus
import com.example.model.firestore.SubstituteAssignmentDocument
import com.example.util.await
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SubstituteRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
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

  suspend fun grantSubstituteAccess(
    periodId: String,
    groupId: String,
    primaryTeacherId: String,
    substituteTeacherId: String,
    startAt: Timestamp,
    endAt: Timestamp,
    reason: String? = null,
    actorId: String
  ): Result<String> = runCatching {
    val accessDocId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val accessRef = accessCollection.document(accessDocId)
    val assignmentRef = assignmentsCollection.document()

    firestore.runTransaction { transaction ->
      // Update/set current access document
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

      // Append immutable assignment history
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
        "createdBy" to actorId,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      transaction.set(assignmentRef, assignmentData)

      assignmentRef.id
    }.await()
  }

  suspend fun revokeSubstituteAccess(
    groupId: String,
    substituteTeacherId: String
  ): Result<Unit> = runCatching {
    val accessDocId = SubstituteAccessDocument.buildId(groupId, substituteTeacherId)
    val accessRef = accessCollection.document(accessDocId)

    accessRef.update(
      mapOf(
        "status" to SubstituteAccessDocStatus.CANCELLED.name,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()
  }
}
