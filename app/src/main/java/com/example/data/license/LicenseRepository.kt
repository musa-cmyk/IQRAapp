package com.example.data.license

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Status lisensi aplikasi, dibaca dari Firestore `appConfig/license`.
 *
 * Dokumen ini hanya bisa diubah developer (Firebase Console); aplikasi hanya membaca.
 * Penegakan sebenarnya ada di firestore.rules: saat SUSPENDED semua penulisan ditolak server.
 * Di aplikasi status ini dipakai untuk memberi tahu pengguna dan menahan fitur lokal
 * (misalnya membuat PDF) yang tidak melewati server.
 */
object LicenseStatus {
  private val _isSuspended = MutableStateFlow(false)
  val isSuspended: StateFlow<Boolean> = _isSuspended.asStateFlow()

  const val SUSPENDED_MESSAGE =
    "Lisensi aplikasi sedang ditangguhkan. Data hanya dapat dilihat; menyimpan, mengubah, dan membuat PDF dinonaktifkan. Hubungi pengembang aplikasi."

  internal fun update(suspended: Boolean) {
    _isSuspended.value = suspended
  }
}

class LicenseRepository {
  private val firestore: FirebaseFirestore?
    get() = try {
      FirebaseFirestore.getInstance()
    } catch (_: Exception) {
      null
    }

  /**
   * Memantau status lisensi secara real-time dan memperbarui [LicenseStatus].
   * Dokumen tidak ada / gagal dibaca => dianggap aktif (sama dengan aturan di firestore.rules),
   * sehingga gangguan jaringan tidak mengunci pengguna yang sah.
   */
  fun observe(): Flow<Boolean> = callbackFlow {
    val db = firestore
    if (db == null) {
      LicenseStatus.update(false)
      trySend(false)
      close()
      return@callbackFlow
    }
    val registration = db.collection("appConfig").document("license")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          return@addSnapshotListener
        }
        val suspended = snapshot != null && snapshot.exists() &&
          snapshot.getString("status").equals("SUSPENDED", ignoreCase = true)
        LicenseStatus.update(suspended)
        trySend(suspended)
      }
    awaitClose {
      registration.remove()
      LicenseStatus.update(false)
    }
  }
}
