package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.GroupDocStatus
import com.example.model.firestore.GroupDocument
import com.example.util.await
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class GroupRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  private val collection get() = firestore.collection(FirestoreCollections.GROUPS)

  suspend fun getGroup(groupId: String): Result<GroupDocument?> = runCatching {
    val snapshot = collection.document(groupId).get().await()
    if (snapshot.exists()) snapshot.toObject(GroupDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observeGroup(groupId: String): Flow<GroupDocument?> = callbackFlow {
    val registration = collection.document(groupId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(GroupDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeGroupsByPeriod(periodId: String): Flow<List<GroupDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(GroupDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeGroupsByTeacher(periodId: String, teacherId: String): Flow<List<GroupDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("primaryTeacherId", teacherId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(GroupDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  suspend fun createGroup(group: GroupDocument): Result<String> = runCatching {
    val docRef = if (group.id.isNotBlank()) collection.document(group.id) else collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "periodId" to group.periodId,
      "name" to group.name.trim(),
      "primaryTeacherId" to group.primaryTeacherId,
      "status" to group.status,
      "createdBy" to group.createdBy,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  suspend fun updateGroup(group: GroupDocument): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "name" to group.name.trim(),
      "status" to group.status,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(group.id).update(updates).await()
  }
}
