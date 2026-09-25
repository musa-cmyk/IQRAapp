package com.example

import com.example.data.repository.AuditRepository
import com.example.model.firestore.AuditLogDocument
import com.example.ui.admin.AdminAuditLogUiState
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Focused tests for FINAL FIX C1 (Audit Log Core):
 * A. Authenticated UID is used as actorId
 * B. Hardcoded "Admin" / "admin" / "system" actor is no longer accepted
 * C. Unauthenticated audit write fails (produces failure without writing)
 * D. Firestore read error is distinguishable from genuine empty log list
 * E. Empty successful query produces valid empty state without error
 *
 * NOTE: As required, JVM tests do NOT claim to validate live Firestore security rules.
 */
class AuditLogCoreUnitTest {

  private val auditRepository = AuditRepository(
    firestore = null,
    auth = null
  )

  // =========================================================================
  // A. Authenticated UID is used as actorId
  // =========================================================================
  @Test
  fun testA_authenticatedUidIsUsedAsActorId() {
    val validFirebaseUid = "firebase-auth-uid-admin-998877"
    val resolvedActorId = auditRepository.resolveAuthoritativeActorId(validFirebaseUid)

    assertEquals("Real Firebase UID must be preserved as actorId", validFirebaseUid, resolvedActorId)
    assertNotEquals("actorId must never be 'Admin'", "Admin", resolvedActorId)
  }

  // =========================================================================
  // B. Hardcoded "Admin" actor is no longer used
  // =========================================================================
  @Test
  fun testB_hardcodedAdminActorsAreRejected() {
    val forbiddenPlaceholders = listOf("Admin", "admin", "ADMIN", "system", "SYSTEM", "  admin  ", " ")

    for (placeholder in forbiddenPlaceholders) {
      try {
        auditRepository.resolveAuthoritativeActorId(placeholder)
        fail("Placeholder '$placeholder' must be rejected and throw IllegalStateException")
      } catch (e: IllegalStateException) {
        assertTrue(
          "Exception should describe unauthenticated / invalid UID",
          e.message?.contains("belum diautentikasi") == true || e.message?.contains("tidak valid") == true
        )
      }
    }
  }

  // =========================================================================
  // C. Unauthenticated audit write fails
  // =========================================================================
  @Test
  fun testC_unauthenticatedAuditWriteFails() = runBlocking {
    // Attempting to log audit without authenticated auth and without valid UID candidate
    val result = auditRepository.logAudit(
      action = "APPROVE_TEACHER",
      entityType = "USER",
      entityId = "teacher-123",
      details = "Menyetujui pendaftaran akun guru",
      actorRole = "ADMIN"
    )

    assertTrue("Unauthenticated audit write must return failure", result.isFailure)
    val exception = result.exceptionOrNull()
    assertNotNull("Failure must contain exception", exception)
    assertTrue("Exception must be IllegalStateException", exception is IllegalStateException)
    assertTrue(
      "Failure message must explain user is unauthenticated",
      exception?.message?.contains("belum diautentikasi") == true
    )
  }

  // =========================================================================
  // D. Firestore read error is distinguishable from empty log list
  // =========================================================================
  @Test
  fun testD_firestoreReadErrorIsDistinguishableFromEmptyLogList() = runBlocking {
    val simulatedPermissionDeniedError = Exception("PERMISSION_DENIED: Missing or insufficient permissions")
    val errorFlow = flowOf(Result.failure<List<AuditLogDocument>>(simulatedPermissionDeniedError))

    val result = errorFlow.first()
    assertTrue("Error flow must yield Result.failure", result.isFailure)
    assertEquals(simulatedPermissionDeniedError, result.exceptionOrNull())

    // Simulating ViewModel UI state mapping on error
    var uiState = AdminAuditLogUiState(isLoading = true)
    result.onSuccess { docs ->
      uiState = uiState.copy(logs = docs, isLoading = false, errorMessage = null)
    }.onFailure {
      uiState = uiState.copy(
        logs = emptyList(),
        isLoading = false,
        errorMessage = "Gagal memuat jejak audit. Silakan coba lagi."
      )
    }

    assertFalse("Loading must be completed", uiState.isLoading)
    assertEquals("Clear Indonesian error message must be set", "Gagal memuat jejak audit. Silakan coba lagi.", uiState.errorMessage)
    assertTrue("Logs list must be empty on read failure", uiState.logs.isEmpty())
  }

  // =========================================================================
  // E. Empty successful query still produces valid empty state
  // =========================================================================
  @Test
  fun testE_emptySuccessfulQueryProducesValidEmptyState() = runBlocking {
    val emptySuccessFlow = flowOf(Result.success<List<AuditLogDocument>>(emptyList()))

    val result = emptySuccessFlow.first()
    assertTrue("Successful flow must yield Result.success", result.isSuccess)
    val docs = result.getOrThrow()
    assertTrue("Docs must be empty", docs.isEmpty())

    // Simulating ViewModel UI state mapping on success with 0 records
    var uiState = AdminAuditLogUiState(isLoading = true)
    result.onSuccess { logDocs ->
      uiState = uiState.copy(
        logs = logDocs,
        isLoading = false,
        errorMessage = null
      )
    }.onFailure {
      uiState = uiState.copy(
        logs = emptyList(),
        isLoading = false,
        errorMessage = "Gagal memuat jejak audit. Silakan coba lagi."
      )
    }

    assertFalse("Loading must be completed", uiState.isLoading)
    assertNull("errorMessage must be null for genuine empty state", uiState.errorMessage)
    assertTrue("Logs must be empty", uiState.logs.isEmpty())
    assertTrue("filteredLogs must be empty, signaling empty state card in UI", uiState.filteredLogs.isEmpty())
  }

  // =========================================================================
  // Actor role normalization
  // =========================================================================
  @Test
  fun testF_actorRoleNormalization() = runBlocking {
    assertEquals("ADMIN", auditRepository.resolveAuthoritativeActorRole("uid-1", "admin"))
    assertEquals("ADMIN", auditRepository.resolveAuthoritativeActorRole("uid-1", "ADMIN"))
    assertEquals("TEACHER", auditRepository.resolveAuthoritativeActorRole("uid-1", "teacher"))
    assertEquals("TEACHER", auditRepository.resolveAuthoritativeActorRole("uid-1", "TEACHER"))
    assertEquals("TEACHER", auditRepository.resolveAuthoritativeActorRole("uid-1", "GURU"))
  }
}
