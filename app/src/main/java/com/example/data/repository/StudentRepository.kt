package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.StudentDocStatus
import com.example.model.firestore.StudentDocument
import com.example.util.await
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class StudentRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  private val collection get() = firestore.collection(FirestoreCollections.STUDENTS)

  suspend fun getStudent(studentId: String): Result<StudentDocument?> = runCatching {
    val snapshot = collection.document(studentId).get().await()
    if (snapshot.exists()) snapshot.toObject(StudentDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observeStudent(studentId: String): Flow<StudentDocument?> = callbackFlow {
    val registration = collection.document(studentId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(StudentDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeAllStudents(): Flow<List<StudentDocument>> = callbackFlow {
    val registration = collection.orderBy("name").addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(emptyList())
        return@addSnapshotListener
      }
      val items = snapshot?.documents?.mapNotNull { doc ->
        doc.toObject(StudentDocument::class.java)?.copy(id = doc.id)
      } ?: emptyList()
      trySend(items)
    }
    awaitClose { registration.remove() }
  }

  fun observeActiveStudents(): Flow<List<StudentDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("status", StudentDocStatus.ACTIVE.name)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(StudentDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  suspend fun createStudent(student: StudentDocument): Result<String> = runCatching {
    val docRef = if (student.id.isNotBlank()) collection.document(student.id) else collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "name" to student.name.trim(),
      "className" to student.className.trim(),
      "status" to student.status,
      "studentNumber" to student.studentNumber?.trim(),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  suspend fun updateStudent(student: StudentDocument): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "name" to student.name.trim(),
      "className" to student.className.trim(),
      "status" to student.status,
      "studentNumber" to student.studentNumber?.trim(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(student.id).update(updates).await()
  }

  suspend fun updateStatus(studentId: String, status: StudentDocStatus): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "status" to status.name,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(studentId).update(updates).await()
  }

  suspend fun getAllStudentsOnce(): Result<List<StudentDocument>> = runCatching {
    val snapshot = collection.get().await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(StudentDocument::class.java)?.copy(id = doc.id)
    }
  }
}
