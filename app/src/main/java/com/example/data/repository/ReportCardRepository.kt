package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.ReportCardDocStatus
import com.example.model.firestore.ReportCardDocument
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ReportCardRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) {
  private val collection get() = firestore.collection(FirestoreCollections.REPORT_CARDS)

  suspend fun getReportCard(periodId: String, studentId: String): Result<ReportCardDocument?> = runCatching {
    val docId = ReportCardDocument.buildId(periodId, studentId)
    val snapshot = collection.document(docId).get().await()
    if (snapshot.exists()) snapshot.toObject(ReportCardDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observeReportCard(periodId: String, studentId: String): Flow<ReportCardDocument?> = callbackFlow {
    val docId = ReportCardDocument.buildId(periodId, studentId)
    val registration = collection.document(docId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(ReportCardDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observeReportCardsByTeacher(periodId: String, teacherId: String): Flow<List<ReportCardDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("teacherId", teacherId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(ReportCardDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeReportCardsByPeriod(periodId: String): Flow<List<ReportCardDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(ReportCardDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  /**
   * Saves or updates a student report card.
   *
   * Business & Security Rules:
   * 1. Canonical ID: "{periodId}_{studentId}".
   * 2. Authoritative teacher is the currently active primary teacher assigned to the student.
   * 3. Hard-delete is strictly prohibited.
   */
  suspend fun saveReportCard(reportCard: ReportCardDocument): Result<Unit> = runCatching {
    val docId = ReportCardDocument.buildId(reportCard.periodId, reportCard.studentId)
    val authoritativeTeacher = auth?.currentUser?.uid ?: reportCard.teacherId.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Guru belum diautentikasi.")

    val data = hashMapOf<String, Any?>(
      "id" to docId,
      "periodId" to reportCard.periodId,
      "studentId" to reportCard.studentId,
      "groupId" to reportCard.groupId,
      "teacherId" to authoritativeTeacher,
      "studentNameSnapshot" to reportCard.studentNameSnapshot,
      "classNameSnapshot" to reportCard.classNameSnapshot,
      "groupNameSnapshot" to reportCard.groupNameSnapshot,
      "teacherNameSnapshot" to reportCard.teacherNameSnapshot,
      "attendanceHadir" to reportCard.attendanceHadir,
      "attendanceIzin" to reportCard.attendanceIzin,
      "attendanceSakit" to reportCard.attendanceSakit,
      "attendanceAlpha" to reportCard.attendanceAlpha,
      "makhraj" to reportCard.makhraj,
      "panjangPendek" to reportCard.panjangPendek,
      "kelancaranBaca" to reportCard.kelancaranBaca,
      "kefasihan" to reportCard.kefasihan,
      "catatanGuru" to reportCard.catatanGuru,
      "status" to reportCard.status,
      "createdAt" to (reportCard.createdAt ?: FieldValue.serverTimestamp()),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(docId).set(data, SetOptions.merge()).await()
  }

  suspend fun finalizeReportCard(periodId: String, studentId: String): Result<Unit> = runCatching {
    val docId = ReportCardDocument.buildId(periodId, studentId)
    val updates = hashMapOf<String, Any?>(
      "status" to ReportCardDocStatus.FINAL.name,
      "finalizedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(docId).update(updates).await()
  }
}
