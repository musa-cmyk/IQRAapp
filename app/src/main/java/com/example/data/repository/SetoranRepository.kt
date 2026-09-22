package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.SetoranDocument
import com.example.util.await
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SetoranRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
  private val collection get() = firestore.collection(FirestoreCollections.SETORAN_RECORDS)

  suspend fun getRecord(recordId: String): Result<SetoranDocument?> = runCatching {
    val snapshot = collection.document(recordId).get().await()
    if (snapshot.exists()) snapshot.toObject(SetoranDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observeRecord(recordId: String): Flow<SetoranDocument?> = callbackFlow {
    val registration = collection.document(recordId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(SetoranDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeRecordsByStudent(periodId: String, studentId: String): Flow<List<SetoranDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("studentId", studentId)
      .orderBy("recordedAt", Query.Direction.DESCENDING)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(SetoranDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeRecordsByTeacher(periodId: String, teacherId: String): Flow<List<SetoranDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("actualTeacherId", teacherId)
      .orderBy("recordedAt", Query.Direction.DESCENDING)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(SetoranDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  suspend fun createRecord(record: SetoranDocument): Result<String> = runCatching {
    val docRef = if (record.id.isNotBlank()) collection.document(record.id) else collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "periodId" to record.periodId,
      "studentId" to record.studentId,
      "groupId" to record.groupId,
      "primaryTeacherId" to record.primaryTeacherId,
      "actualTeacherId" to record.actualTeacherId,
      "recordedAt" to (record.recordedAt ?: FieldValue.serverTimestamp()),
      "attendance" to record.attendance,
      "learningType" to record.learningType,
      "iqraLevel" to record.iqraLevel,
      "iqraPage" to record.iqraPage,
      "quranJuz" to record.quranJuz,
      "quranSurah" to record.quranSurah,
      "quranAyatStart" to record.quranAyatStart,
      "quranAyatEnd" to record.quranAyatEnd,
      "quranPage" to record.quranPage,
      "result" to record.result,
      "notes" to record.notes,
      "isEdited" to false,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  suspend fun updateRecord(record: SetoranDocument): Result<Unit> = runCatching {
    val updates = hashMapOf<String, Any?>(
      "attendance" to record.attendance,
      "learningType" to record.learningType,
      "iqraLevel" to record.iqraLevel,
      "iqraPage" to record.iqraPage,
      "quranJuz" to record.quranJuz,
      "quranSurah" to record.quranSurah,
      "quranAyatStart" to record.quranAyatStart,
      "quranAyatEnd" to record.quranAyatEnd,
      "quranPage" to record.quranPage,
      "result" to record.result,
      "notes" to record.notes,
      "isEdited" to true,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(record.id).update(updates).await()
  }
}
