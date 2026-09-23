package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.PeriodDocStatus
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

  suspend fun getReportCardsForStudent(studentId: String): Result<List<ReportCardDocument>> = runCatching {
    val snapshot = collection
      .whereEqualTo("studentId", studentId)
      .get()
      .await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(ReportCardDocument::class.java)?.copy(id = doc.id)
    }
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
   * 3. Closed period blocks report card changes.
   * 4. FINAL report card is immutable for teacher.
   * 5. Hard-delete is strictly prohibited.
   */
  suspend fun saveReportCard(reportCard: ReportCardDocument): Result<Unit> = runCatching {
    val docId = ReportCardDocument.buildId(reportCard.periodId, reportCard.studentId)
    val authoritativeTeacher = auth?.currentUser?.uid
      ?: throw IllegalStateException("Guru belum diautentikasi.")

    // 1. Authoritative check: period must not be CLOSED
    val periodDoc = firestore.collection(FirestoreCollections.PERIODS).document(reportCard.periodId).get().await()
    if (periodDoc.exists() && periodDoc.getString("status") == PeriodDocStatus.CLOSED.name) {
      throw IllegalStateException("Periode telah ditutup. Report card tidak dapat diubah.")
    }

    // 2. Authoritative check: existing report card must not be FINAL
    val existingDoc = collection.document(docId).get().await()
    if (existingDoc.exists() && existingDoc.getString("status") == ReportCardDocStatus.FINAL.name) {
      throw IllegalStateException("Report card telah difinalisasi dan tidak dapat diubah.")
    }

    // 3. Authoritative check: canonical assignment must exist and belong to authoritative teacher
    val assignmentDoc = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENTS)
      .document("${reportCard.periodId}_${reportCard.studentId}").get().await()
    if (!assignmentDoc.exists()) {
      throw IllegalStateException("Penetapan pembimbing santri tidak ditemukan.")
    }
    val assignmentStatus = assignmentDoc.getString("status")
    if (assignmentStatus != AssignmentDocStatus.ACTIVE.name) {
      throw IllegalStateException("Penetapan pembimbing santri tidak aktif.")
    }
    val primaryTeacher = assignmentDoc.getString("primaryTeacherId")
    if (primaryTeacher != authoritativeTeacher) {
      throw IllegalStateException("Hanya guru pembimbing aktif yang berhak menyimpan report card.")
    }

    val isFinal = reportCard.status == ReportCardDocStatus.FINAL.name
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
      "createdAt" to (if (existingDoc.exists()) existingDoc.get("createdAt") else FieldValue.serverTimestamp()),
      "updatedAt" to FieldValue.serverTimestamp(),
      "finalizedAt" to (if (isFinal) FieldValue.serverTimestamp() else null)
    )
    collection.document(docId).set(data, SetOptions.merge()).await()
  }

  suspend fun finalizeReportCard(periodId: String, studentId: String): Result<Unit> = runCatching {
    val authoritativeTeacher = auth?.currentUser?.uid
      ?: throw IllegalStateException("Guru belum diautentikasi.")
    val docId = ReportCardDocument.buildId(periodId, studentId)

    // Check period status
    val periodDoc = firestore.collection(FirestoreCollections.PERIODS).document(periodId).get().await()
    if (periodDoc.exists() && periodDoc.getString("status") == PeriodDocStatus.CLOSED.name) {
      throw IllegalStateException("Periode telah ditutup. Report card tidak dapat difinalisasi.")
    }

    // Check assignment
    val assignmentDoc = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENTS)
      .document("${periodId}_${studentId}").get().await()
    if (!assignmentDoc.exists()) {
      throw IllegalStateException("Penetapan pembimbing santri tidak ditemukan.")
    }
    val assignmentStatus = assignmentDoc.getString("status")
    if (assignmentStatus != AssignmentDocStatus.ACTIVE.name) {
      throw IllegalStateException("Penetapan pembimbing santri tidak aktif.")
    }
    val primaryTeacher = assignmentDoc.getString("primaryTeacherId")
    if (primaryTeacher != authoritativeTeacher) {
      throw IllegalStateException("Hanya guru pembimbing aktif yang berhak memfinalisasi report card.")
    }

    // Check existing
    val existingDoc = collection.document(docId).get().await()
    if (existingDoc.exists() && existingDoc.getString("status") == ReportCardDocStatus.FINAL.name) {
      throw IllegalStateException("Report card sudah dalam status FINAL.")
    }

    val updates = hashMapOf<String, Any?>(
      "status" to ReportCardDocStatus.FINAL.name,
      "finalizedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(docId).update(updates).await()
  }

  suspend fun getReportCardsForPeriod(periodId: String): Result<List<ReportCardDocument>> = runCatching {
    val snapshot = collection
      .whereEqualTo("periodId", periodId)
      .get()
      .await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(ReportCardDocument::class.java)?.copy(id = doc.id)
    }
  }

  fun observeReportCardsForPeriod(periodId: String): Flow<List<ReportCardDocument>> = callbackFlow {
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
}
