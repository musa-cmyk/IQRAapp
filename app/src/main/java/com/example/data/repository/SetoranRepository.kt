package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.SetoranAttendanceStatus
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.SetoranLearningType
import com.example.model.firestore.SubstituteAccessDocStatus
import com.example.model.firestore.SubstituteAccessDocument
import com.example.util.await
import com.google.firebase.Timestamp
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

  suspend fun getRecordsByStudent(periodId: String, studentId: String): Result<List<SetoranDocument>> = runCatching {
    val snapshot = collection
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("studentId", studentId)
      .orderBy("recordedAt", Query.Direction.DESCENDING)
      .get()
      .await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(SetoranDocument::class.java)?.copy(id = doc.id)
    }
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
   * 2. Period must be ACTIVE.
   * 3. If actualTeacherId != primaryTeacherId, valid substitute access is required.
   * 4. Academic validation for HADIR (IQRA 1..6, page > 0, result; Quran surah, start > 0, end >= start, result).
   * 5. Non-HADIR (IZIN, SAKIT, ALPHA) saves with academic fields and result as null.
   * 6. Hard-delete of setoran records is prohibited.
   */
  suspend fun createRecord(record: SetoranDocument): Result<String> = runCatching {
    val authoritativeActualTeacher = auth?.currentUser?.uid
      ?: throw IllegalStateException("Guru belum diautentikasi.")

    // 1. Authoritative check: period must be ACTIVE (BR-PERIOD-004)
    val periodSnap = firestore.collection(FirestoreCollections.PERIODS).document(record.periodId).get().await()
    if (!periodSnap.exists() || periodSnap.getString("status") != PeriodDocStatus.ACTIVE.name) {
      throw IllegalStateException("Periode KBM tidak aktif atau sudah ditutup. Data tidak dapat ditambahkan.")
    }

    // 2. If actual teacher != primary teacher, check substitute access
    if (authoritativeActualTeacher != record.primaryTeacherId) {
      val accessId = SubstituteAccessDocument.buildId(record.groupId, authoritativeActualTeacher)
      val accessSnap = firestore.collection(FirestoreCollections.SUBSTITUTE_ACCESS).document(accessId).get().await()
      if (!accessSnap.exists()) {
        throw IllegalStateException("Akses guru pengganti tidak ditemukan.")
      }
      val status = accessSnap.getString("status")
      val startAt = accessSnap.getTimestamp("startAt")
      val endAt = accessSnap.getTimestamp("endAt")
      val now = Timestamp.now().seconds
      if (status != SubstituteAccessDocStatus.ACTIVE.name) {
        throw IllegalStateException("Akses guru pengganti tidak berstatus aktif.")
      }
      if (startAt != null && now < startAt.seconds) {
        throw IllegalStateException("Akses guru pengganti belum dimulai.")
      }
      if (endAt != null && now > endAt.seconds) {
        throw IllegalStateException("Akses guru pengganti telah kedaluwarsa.")
      }
    }

    // 3. Academic validation vs attendance
    val isHadir = record.attendance == SetoranAttendanceStatus.HADIR.name
    if (isHadir) {
      if (record.learningType == SetoranLearningType.IQRA.name) {
        val lvl = record.iqraLevel ?: throw IllegalArgumentException("Tingkat IQRA wajib diisi.")
        require(lvl in 1..6) { "Tingkat IQRA harus antara 1 sampai 6." }
        val page = record.iqraPage ?: throw IllegalArgumentException("Halaman IQRA wajib diisi.")
        require(page > 0) { "Halaman IQRA harus angka positif." }
        require(!record.result.isNullOrBlank()) { "Hasil setoran IQRA wajib dipilih." }
      } else if (record.learningType == SetoranLearningType.QURAN.name) {
        require(!record.quranSurah.isNullOrBlank()) { "Nama Surah Al-Qur'an wajib diisi." }
        val start = record.quranAyatStart ?: throw IllegalArgumentException("Ayat mulai Al-Qur'an wajib diisi.")
        val end = record.quranAyatEnd ?: throw IllegalArgumentException("Ayat akhir Al-Qur'an wajib diisi.")
        require(start > 0) { "Ayat mulai harus lebih besar dari 0." }
        require(end >= start) { "Ayat akhir harus lebih besar atau sama dengan ayat mulai." }
        require(!record.result.isNullOrBlank()) { "Hasil setoran Al-Qur'an wajib dipilih." }
      }
    }

    val docRef = if (record.id.isNotBlank()) collection.document(record.id) else collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "periodId" to record.periodId,
      "studentId" to record.studentId,
      "groupId" to record.groupId,
      "primaryTeacherId" to record.primaryTeacherId,
      "actualTeacherId" to authoritativeActualTeacher,
      "recordedAt" to FieldValue.serverTimestamp(),
      "attendance" to record.attendance,
      "learningType" to (if (isHadir) record.learningType else null),
      "iqraLevel" to (if (isHadir && record.learningType == SetoranLearningType.IQRA.name) record.iqraLevel else null),
      "iqraPage" to (if (isHadir && record.learningType == SetoranLearningType.IQRA.name) record.iqraPage else null),
      "quranJuz" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranJuz else null),
      "quranSurah" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranSurah else null),
      "quranAyatStart" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranAyatStart else null),
      "quranAyatEnd" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranAyatEnd else null),
      "quranPage" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranPage else null),
      "result" to (if (isHadir) record.result else null),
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
   * 2. Period must be ACTIVE.
   * 3. Identity fields (id, periodId, studentId, groupId, primaryTeacherId, actualTeacherId, createdAt, recordedAt)
   *    remain strictly immutable.
   * 4. Explicit changed-field allowlist enforced via affectedKeys() in Firestore Rules.
   * 5. Hard-delete is strictly prohibited.
   */
  suspend fun updateRecord(record: SetoranDocument): Result<Unit> = runCatching {
    val authoritativeActualTeacher = auth?.currentUser?.uid
      ?: throw IllegalStateException("Guru belum diautentikasi.")

    // Fetch existing record
    val existingSnap = collection.document(record.id).get().await()
    if (!existingSnap.exists()) {
      throw IllegalArgumentException("Data setoran '${record.id}' tidak ditemukan.")
    }
    val existingDoc = existingSnap.toObject(SetoranDocument::class.java)
      ?: throw IllegalStateException("Format data setoran tidak valid.")

    // Validate period is ACTIVE
    val periodSnap = firestore.collection(FirestoreCollections.PERIODS).document(existingDoc.periodId).get().await()
    if (!periodSnap.exists() || periodSnap.getString("status") != PeriodDocStatus.ACTIVE.name) {
      throw IllegalStateException("Periode KBM tidak aktif atau sudah ditutup. Data tidak dapat diubah.")
    }

    // Security Rule: Only the actualTeacherId who listened to the recitation can edit the evaluation
    if (existingDoc.actualTeacherId != authoritativeActualTeacher) {
      throw IllegalStateException("Hanya guru penilai asli yang dapat mengubah data setoran ini.")
    }

    val isHadir = record.attendance == SetoranAttendanceStatus.HADIR.name
    if (isHadir) {
      if (record.learningType == SetoranLearningType.IQRA.name) {
        val lvl = record.iqraLevel ?: throw IllegalArgumentException("Tingkat IQRA wajib diisi.")
        require(lvl in 1..6) { "Tingkat IQRA harus antara 1 sampai 6." }
        val page = record.iqraPage ?: throw IllegalArgumentException("Halaman IQRA wajib diisi.")
        require(page > 0) { "Halaman IQRA harus angka positif." }
        require(!record.result.isNullOrBlank()) { "Hasil setoran IQRA wajib dipilih." }
      } else if (record.learningType == SetoranLearningType.QURAN.name) {
        require(!record.quranSurah.isNullOrBlank()) { "Nama Surah Al-Qur'an wajib diisi." }
        val start = record.quranAyatStart ?: throw IllegalArgumentException("Ayat mulai Al-Qur'an wajib diisi.")
        val end = record.quranAyatEnd ?: throw IllegalArgumentException("Ayat akhir Al-Qur'an wajib diisi.")
        require(start > 0) { "Ayat mulai harus lebih besar dari 0." }
        require(end >= start) { "Ayat akhir harus lebih besar atau sama dengan ayat mulai." }
        require(!record.result.isNullOrBlank()) { "Hasil setoran Al-Qur'an wajib dipilih." }
      }
    }

    val updates = hashMapOf<String, Any?>(
      "attendance" to record.attendance,
      "learningType" to (if (isHadir) record.learningType else null),
      "iqraLevel" to (if (isHadir && record.learningType == SetoranLearningType.IQRA.name) record.iqraLevel else null),
      "iqraPage" to (if (isHadir && record.learningType == SetoranLearningType.IQRA.name) record.iqraPage else null),
      "quranJuz" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranJuz else null),
      "quranSurah" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranSurah else null),
      "quranAyatStart" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranAyatStart else null),
      "quranAyatEnd" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranAyatEnd else null),
      "quranPage" to (if (isHadir && record.learningType == SetoranLearningType.QURAN.name) record.quranPage else null),
      "result" to (if (isHadir) record.result else null),
      "notes" to record.notes,
      "isEdited" to true,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(record.id).update(updates).await()
  }

  suspend fun getRecordsByPeriod(periodId: String): Result<List<SetoranDocument>> = runCatching {
    val snapshot = collection
      .whereEqualTo("periodId", periodId)
      .get()
      .await()
    snapshot.documents.mapNotNull { doc ->
      doc.toObject(SetoranDocument::class.java)?.copy(id = doc.id)
    }
  }

  fun observeRecordsByPeriod(periodId: String): Flow<List<SetoranDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("periodId", periodId)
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
}
