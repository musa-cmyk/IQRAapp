package com.example.data.repository

import com.example.data.firestore.FirestoreCollections
import com.example.model.firestore.MaterialDocStatus
import com.example.model.firestore.MaterialDocument
import com.example.util.await
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MaterialRepository(
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) {
  private val collection get() = firestore.collection(FirestoreCollections.MATERIALS)

  suspend fun getMaterial(materialId: String): Result<MaterialDocument?> = runCatching {
    val snapshot = collection.document(materialId).get().await()
    if (snapshot.exists()) snapshot.toObject(MaterialDocument::class.java)?.copy(id = snapshot.id) else null
  }

  fun observeMaterial(materialId: String): Flow<MaterialDocument?> = callbackFlow {
    val registration = collection.document(materialId).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(null)
        return@addSnapshotListener
      }
      val doc = if (snapshot != null && snapshot.exists()) {
        snapshot.toObject(MaterialDocument::class.java)?.copy(id = snapshot.id)
      } else null
      trySend(doc)
    }
    awaitClose { registration.remove() }
  }

  fun observePublishedMaterials(): Flow<List<MaterialDocument>> = callbackFlow {
    val registration = collection
      .whereEqualTo("status", MaterialDocStatus.PUBLISHED.name)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(MaterialDocument::class.java)?.copy(id = doc.id)
        }?.sortedBy { it.order } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }

  fun observeAllMaterials(): Flow<List<MaterialDocument>> = callbackFlow {
    val registration = collection.addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(emptyList())
        return@addSnapshotListener
      }
      val items = snapshot?.documents?.mapNotNull { doc ->
        doc.toObject(MaterialDocument::class.java)?.copy(id = doc.id)
      }?.sortedBy { it.order } ?: emptyList()
      trySend(items)
    }
    awaitClose { registration.remove() }
  }

  suspend fun createMaterial(material: MaterialDocument): Result<String> = runCatching {
    val adminId = auth?.currentUser?.uid
      ?: throw IllegalStateException("Admin belum diautentikasi.")

    val docRef = if (material.id.isNotBlank()) collection.document(material.id) else collection.document()
    val data = hashMapOf<String, Any?>(
      "id" to docRef.id,
      "title" to material.title.trim(),
      "description" to material.description.trim(),
      "category" to material.category.trim(),
      "type" to material.type,
      "url" to material.url.trim(),
      "status" to material.status,
      "order" to material.order,
      "createdBy" to adminId,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    docRef.set(data).await()
    docRef.id
  }

  suspend fun updateMaterial(material: MaterialDocument): Result<Unit> = runCatching {
    val adminId = auth?.currentUser?.uid
      ?: throw IllegalStateException("Admin belum diautentikasi.")

    val updates = hashMapOf<String, Any?>(
      "title" to material.title.trim(),
      "description" to material.description.trim(),
      "category" to material.category.trim(),
      "type" to material.type,
      "url" to material.url.trim(),
      "status" to material.status,
      "order" to material.order,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    collection.document(material.id).update(updates).await()
  }

  suspend fun deleteMaterial(materialId: String): Result<Unit> = runCatching {
    val adminId = auth?.currentUser?.uid
      ?: throw IllegalStateException("Admin belum diautentikasi.")

    collection.document(materialId).delete().await()
  }
}
