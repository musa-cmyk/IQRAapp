package com.example.data.user

import com.example.model.UserProfile
import com.example.util.await
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class UserRepository {
  private val firestore: FirebaseFirestore?
    get() = try {
      FirebaseFirestore.getInstance()
    } catch (_: Exception) {
      null
    }

  private val usersCollection
    get() = firestore?.collection("users")

  suspend fun getUserProfile(uid: String): Result<UserProfile?> = runCatching {
    val collection = usersCollection ?: return Result.failure(Exception("Layanan basis data belum siap."))
    val snapshot = collection.document(uid).get().await()
    if (snapshot.exists()) {
      mapSnapshotToUserProfile(snapshot)
    } else {
      null
    }
  }

  suspend fun createTeacherProfile(
    uid: String,
    name: String,
    nip: String,
    email: String,
    phone: String
  ): Result<Unit> = runCatching {
    val collection = usersCollection ?: return Result.failure(Exception("Layanan basis data belum siap."))
    val data = hashMapOf(
      "uid" to uid,
      "name" to name.trim(),
      "nip" to nip.trim(),
      "email" to email.trim().lowercase(),
      "phone" to phone.trim(),
      "role" to "TEACHER",
      "status" to "PENDING",
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(uid).set(data).await()
  }

  suspend fun updateUserStatus(uid: String, newStatus: String): Result<Unit> = runCatching {
    val collection = usersCollection ?: return Result.failure(Exception("Layanan basis data belum siap."))
    val updates = hashMapOf<String, Any>(
      "status" to newStatus.uppercase(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(uid).update(updates).await()
  }

  /** Mengubah peran pengguna (hanya bisa dilakukan admin aktif — dijaga firestore.rules). */
  suspend fun updateUserRole(uid: String, newRole: String): Result<Unit> = runCatching {
    val role = newRole.trim().uppercase()
    require(role == "ADMIN" || role == "TEACHER") { "Peran tidak dikenal: $newRole" }
    val collection = usersCollection ?: return Result.failure(Exception("Layanan basis data belum siap."))
    val updates = hashMapOf<String, Any>(
      "role" to role,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(uid).update(updates).await()
  }

  fun observeUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
    val collection = usersCollection
    if (collection == null) {
      trySend(null)
      close()
      return@callbackFlow
    }
    val registration = collection.document(uid).addSnapshotListener { snapshot, error ->
      if (error != null) {
        return@addSnapshotListener
      }
      if (snapshot != null && snapshot.exists()) {
        trySend(mapSnapshotToUserProfile(snapshot))
      } else if (snapshot?.metadata?.isFromCache != true) {
        // Hanya server yang bisa memastikan profil tidak ada; cache kosong saat offline bukan bukti.
        trySend(null)
      }
    }
    awaitClose { registration.remove() }
  }

  fun observeAllTeachers(): Flow<List<UserProfile>> = callbackFlow {
    val collection = usersCollection
    if (collection == null) {
      trySend(emptyList())
      close()
      return@callbackFlow
    }
    val registration = collection
      .whereEqualTo("role", "TEACHER")
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          return@addSnapshotListener
        }
        val teachers = snapshot?.documents?.mapNotNull { mapSnapshotToUserProfile(it) } ?: emptyList()
        trySend(teachers)
      }
    awaitClose { registration.remove() }
  }

  suspend fun getAllTeachersOnce(): Result<List<UserProfile>> = runCatching {
    val collection = usersCollection ?: return Result.failure(Exception("Layanan basis data belum siap."))
    val snapshot = collection.whereEqualTo("role", "TEACHER").get().await()
    snapshot.documents.mapNotNull { mapSnapshotToUserProfile(it) }
  }

  private fun mapSnapshotToUserProfile(doc: DocumentSnapshot): UserProfile {
    return UserProfile(
      uid = doc.getString("uid") ?: doc.id,
      name = doc.getString("name") ?: "",
      email = doc.getString("email") ?: "",
      nip = doc.getString("nip") ?: "",
      phone = doc.getString("phone") ?: "",
      role = doc.getString("role") ?: "TEACHER",
      status = doc.getString("status") ?: "PENDING",
      createdAt = doc.getTimestamp("createdAt"),
      updatedAt = doc.getTimestamp("updatedAt")
    )
  }
}
