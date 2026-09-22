package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.SetoranDocument
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SetoranRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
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

  /**
   * Observes setoran records where the given teacher was the ACTUAL teacher who evaluated the setoran.
   */
  fun observeRecordsByActualTeacher(periodId: String, teacherId: String): Flow<List<SetoranDocument>> = callbackFlow {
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

  /**
   * Observes setoran records belonging to the group of a PRIMARY teacher.
   */
  fun observeRecordsByPrimaryTeacher(periodId: String, teacherId: String): Flow<List<SetoranDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("primaryTeacherId", teacherId)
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

  // Alias for backward compatibility
  fun observeRecordsByTeacher(periodId: String, teacherId: String): Flow<List<SetoranDocument>> =
    observeRecordsByActualTeacher(periodId, teacherId)

  /**
   * Creates a new setoran evaluation record.
   *
   * Business Rules:
   * 1. actualTeacherId must be the currently authenticated teacher.
   * 2. Hard-delete of setoran records is prohibited.
   */
  suspend fun createRecord(record: SetoranDocument): Result<String> = runCatching {
    val docRef = if (record.id.isNotBlank()) collection.document(record.id) else collection.document()
    val authoritativeActualTeacher = auth?.currentUser?.uid ?: record.actualTeacherId.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Guru belum diautentikasi.")

    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "periodId" to record.periodId,
      "studentId" to record.studentId,
      "groupId" to record.groupId,
      "primaryTeacherId" to record.primaryTeacherId,
      "actualTeacherId" to authoritativeActualTeacher,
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

  /**
   * Updates an existing setoran record.
   *
   * Security & Business Rules:
   * 1. Only the actualTeacherId who listened to the recitation can edit the evaluation.
   * 2. Identity fields (id, periodId, studentId, groupId, primaryTeacherId, actualTeacherId, createdAt, recordedAt)
   *    remain strictly immutable.
   * 3. Explicit changed-field allowlist enforced via affectedKeys() in Firestore Rules.
   * 4. Hard-delete is strictly prohibited.
   */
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
