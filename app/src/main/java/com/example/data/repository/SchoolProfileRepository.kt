package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.SchoolProfile
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Identitas sekolah untuk laporan. Dibaca semua pengguna yang login, ditulis admin aktif saja. */
class SchoolProfileRepository(
  private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) {
  private val document
    get() = firestore?.collection(FirestoreCollections.APP_CONFIG)?.document(FirestoreCollections.SCHOOL_DOCUMENT)

  fun observe(): Flow<SchoolProfile> = callbackFlow {
    val registration = document?.addSnapshotListener { snapshot, error ->
      if (error == null) trySend(SchoolProfile.fromMap(snapshot?.data))
    }
    awaitClose { registration?.remove() }
  }

  suspend fun save(profile: SchoolProfile): Result<Unit> = runCatching {
    val uid = auth?.currentUser?.uid ?: throw IllegalStateException("Admin belum diautentikasi.")
    val doc = document ?: throw IllegalStateException("Layanan basis data belum siap.")
    doc.set(profile.toMap() + mapOf("updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())).await()
  }
}
