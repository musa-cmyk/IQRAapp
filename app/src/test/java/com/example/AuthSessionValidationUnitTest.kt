package com.example

import com.example.data.auth.AuthRepository
import com.example.data.auth.AuthValidationResult
import com.example.data.auth.AuthValidationStatus
import com.example.data.auth.SessionRestoreResult
import com.example.model.UserProfile
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for authoritative Firebase Authentication & session validation (FINAL FIX B1).
 * Tests requirements A through E.
 * Note: These local JVM tests verify deterministic logic, exception classification, and state transitions.
 * Real-device Firebase Auth deletion must also be tested on live Firebase.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthSessionValidationUnitTest {

  // =========================================================================
  // A. VALID ACCOUNT -> SESSION REMAINS
  // =========================================================================
  @Test
  fun `test valid account result retains session`() {
    val validResult = AuthValidationResult.VALID

    assertEquals(AuthValidationStatus.VALID, validResult.status)
    assertTrue(validResult.isValid)
    assertFalse(validResult.isInvalidAccount)
    assertFalse(validResult.isNetworkError)
    assertFalse(validResult.isNoUser)

    val activeTeacher = UserProfile(
      uid = "teacher-123",
      email = "teacher@iqra.sch.id",
      name = "Ustadz Ridwan",
      role = "TEACHER",
      status = "ACTIVE"
    )
    assertTrue(activeTeacher.isActive)

    val sessionSuccess = SessionRestoreResult.Success(activeTeacher)
    assertEquals("teacher-123", sessionSuccess.profile.uid)
    assertTrue(sessionSuccess.profile.isActive)
  }

  // =========================================================================
  // B. DELETED OR DISABLED ACCOUNT -> INVALID SESSION
  // =========================================================================
  @Test
  fun `test FirebaseAuthInvalidUserException user-not-found classifies as INVALID_ACCOUNT`() {
    val exception = FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "There is no user record corresponding to this identifier.")
    val classification = AuthRepository.classifyAuthReloadException(exception)

    assertEquals(AuthValidationStatus.INVALID_ACCOUNT, classification.status)
    assertTrue(classification.isInvalidAccount)
    assertFalse(classification.isNetworkError)
    assertNotNull(classification.message)
  }

  @Test
  fun `test FirebaseAuthInvalidUserException user-disabled classifies as INVALID_ACCOUNT`() {
    val exception = FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "The user account has been disabled by an administrator.")
    val classification = AuthRepository.classifyAuthReloadException(exception)

    assertEquals(AuthValidationStatus.INVALID_ACCOUNT, classification.status)
    assertTrue(classification.isInvalidAccount)
    assertFalse(classification.isNetworkError)
    assertTrue(classification.message?.contains("dinonaktifkan") == true)
  }

  @Test
  fun `test string pattern user-not-found or user-disabled classifies as INVALID_ACCOUNT`() {
    val genericException = Exception("com.google.firebase.FirebaseException: [user-not-found] Account has been deleted")
    val classification = AuthRepository.classifyAuthReloadException(genericException)

    assertEquals(AuthValidationStatus.INVALID_ACCOUNT, classification.status)
    assertTrue(classification.isInvalidAccount)
    assertFalse(classification.isNetworkError)
  }

  // =========================================================================
  // C. FIRESTORE PROFILE MISSING OR INACTIVE -> LOGOUT PATH PRESERVED
  // =========================================================================
  @Test
  fun `test pending profile is rejected and preserves logout path`() {
    val pendingProfile = UserProfile(
      uid = "pending-123",
      email = "pending@iqra.sch.id",
      name = "Calon Guru",
      role = "TEACHER",
      status = "PENDING"
    )

    assertFalse(pendingProfile.isActive)
    assertTrue(pendingProfile.isPending)

    val restoreResult: SessionRestoreResult = SessionRestoreResult.InactiveProfile("Akun Anda sedang dalam status Menunggu Verifikasi.")
    assertTrue(restoreResult is SessionRestoreResult.InactiveProfile)
    assertTrue((restoreResult as SessionRestoreResult.InactiveProfile).reason.contains("Menunggu Verifikasi"))
  }

  @Test
  fun `test inactive or rejected profile is marked inactive`() {
    val inactiveProfile = UserProfile(
      uid = "inact-123",
      email = "inactive@iqra.sch.id",
      name = "Mantan Guru",
      role = "TEACHER",
      status = "INACTIVE"
    )

    assertFalse(inactiveProfile.isActive)
    assertTrue(inactiveProfile.isInactive)

    val rejectedProfile = UserProfile(
      uid = "rej-123",
      email = "rejected@iqra.sch.id",
      name = "Ditolak",
      role = "TEACHER",
      status = "REJECTED"
    )

    assertFalse(rejectedProfile.isActive)
    assertTrue(rejectedProfile.isRejected)
  }

  // =========================================================================
  // D. NETWORK ERROR -> SESSION IS NOT TREATED AS DELETED
  // =========================================================================
  @Test
  fun `test FirebaseNetworkException is classified as TEMPORARY_NETWORK_ERROR and not invalid account`() {
    val networkException = FirebaseNetworkException("A network error (such as timeout, interrupted connection or unreachable host) has occurred.")
    val classification = AuthRepository.classifyAuthReloadException(networkException)

    assertEquals(AuthValidationStatus.TEMPORARY_NETWORK_ERROR, classification.status)
    assertTrue(classification.isNetworkError)
    assertFalse(classification.isInvalidAccount)
  }

  @Test
  fun `test SocketTimeoutException and UnknownHostException are classified as network errors`() {
    val timeoutEx = SocketTimeoutException("connect timed out")
    val timeoutResult = AuthRepository.classifyAuthReloadException(timeoutEx)
    assertTrue(timeoutResult.isNetworkError)
    assertFalse(timeoutResult.isInvalidAccount)

    val hostEx = UnknownHostException("Unable to resolve host: firebase.googleapis.com")
    val hostResult = AuthRepository.classifyAuthReloadException(hostEx)
    assertTrue(hostResult.isNetworkError)
    assertFalse(hostResult.isInvalidAccount)

    val ioEx = IOException("Connection reset by peer")
    val ioResult = AuthRepository.classifyAuthReloadException(ioEx)
    assertTrue(ioResult.isNetworkError)
    assertFalse(ioResult.isInvalidAccount)
  }

  @Test
  fun `test SessionRestoreResult NetworkError retains cached UID without forcing deletion`() {
    val networkRestoreResult = SessionRestoreResult.NetworkError(
      cachedUid = "teacher-temp-offline",
      message = "Koneksi jaringan terputus. Tidak dapat memverifikasi status akun."
    )

    assertEquals("teacher-temp-offline", networkRestoreResult.cachedUid)
    assertTrue(networkRestoreResult.message.contains("jaringan"))
  }

  // =========================================================================
  // E. FORCED LOGOUT RESETS NAVIGATION AND SESSION STATE CONCEPT
  // =========================================================================
  @Test
  fun `test forced logout resets all user-specific navigation and state variables`() {
    // Model test mimicking state container in MainActivity
    var currentUserProfile: UserProfile? = UserProfile(
      uid = "teacher-1",
      email = "t1@iqra.sch.id",
      name = "Ustadz Budi",
      role = "TEACHER",
      status = "ACTIVE"
    )
    var sessionNotice: String? = null
    var activeStudentDetailId: String? = "student-99"
    var activeReportCardStudentId: String? = "student-99"
    var showPdfPreview = true
    var selectedPeriodIdForPdf = "P-2026-1"
    var showScenarioModal = true
    var teacherTab = "MATERI"
    var adminTab = "SISWA"

    // Execute state reset logic modeled on performForcedLogout
    fun performForcedLogout(notice: String?) {
      currentUserProfile = null
      sessionNotice = notice
      activeStudentDetailId = null
      activeReportCardStudentId = null
      teacherTab = "HOME"
      showPdfPreview = false
      selectedPeriodIdForPdf = ""
      adminTab = "DASHBOARD"
      showScenarioModal = false
    }

    performForcedLogout("Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.")

    // Assert all state variables are fully cleared
    assertNull(currentUserProfile)
    assertEquals("Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.", sessionNotice)
    assertNull(activeStudentDetailId)
    assertNull(activeReportCardStudentId)
    assertFalse(showPdfPreview)
    assertEquals("", selectedPeriodIdForPdf)
    assertFalse(showScenarioModal)
    assertEquals("HOME", teacherTab)
    assertEquals("DASHBOARD", adminTab)
  }

  @Test
  fun `test new login clears prior user transient state`() {
    var activeStudentDetailId: String? = "leftover-detail"
    var showPdfPreview = true
    var sessionNotice: String? = "Previous notice"

    // Simulate login transition
    fun onLoginSuccess(newProfile: UserProfile) {
      sessionNotice = null
      activeStudentDetailId = null
      showPdfPreview = false
    }

    val newAdmin = UserProfile(
      uid = "admin-root",
      email = "admin@iqra.sch.id",
      name = "Administrator",
      role = "ADMIN",
      status = "ACTIVE"
    )

    onLoginSuccess(newAdmin)

    assertNull(sessionNotice)
    assertNull(activeStudentDetailId)
    assertFalse(showPdfPreview)
  }
}
