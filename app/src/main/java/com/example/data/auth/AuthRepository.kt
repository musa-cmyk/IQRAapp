package com.example.data.auth

import android.util.Patterns
import com.example.data.user.UserRepository
import com.example.model.UserProfile
import com.example.util.await
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

class AuthException(message: String) : Exception(message)

enum class AuthValidationStatus {
  VALID,
  INVALID_ACCOUNT,
  TEMPORARY_NETWORK_ERROR,
  NO_USER
}

data class AuthValidationResult(
  val status: AuthValidationStatus,
  val message: String? = null
) {
  val isValid: Boolean get() = status == AuthValidationStatus.VALID
  val isInvalidAccount: Boolean get() = status == AuthValidationStatus.INVALID_ACCOUNT
  val isNetworkError: Boolean get() = status == AuthValidationStatus.TEMPORARY_NETWORK_ERROR
  val isNoUser: Boolean get() = status == AuthValidationStatus.NO_USER

  companion object {
    val VALID = AuthValidationResult(AuthValidationStatus.VALID)
    val NO_USER = AuthValidationResult(AuthValidationStatus.NO_USER, "Tidak ada sesi pengguna aktif.")
    fun invalidAccount(reason: String = "Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.") =
      AuthValidationResult(AuthValidationStatus.INVALID_ACCOUNT, reason)
    fun networkError(reason: String = "Koneksi jaringan terputus. Pastikan perangkat terhubung ke internet.") =
      AuthValidationResult(AuthValidationStatus.TEMPORARY_NETWORK_ERROR, reason)
  }
}

sealed interface SessionRestoreResult {
  data class Success(val profile: UserProfile) : SessionRestoreResult
  data class InvalidAccount(val reason: String = "Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.") : SessionRestoreResult
  data class InactiveProfile(val reason: String) : SessionRestoreResult
  data class NetworkError(val cachedUid: String? = null, val message: String = "Koneksi jaringan terputus. Tidak dapat memverifikasi status akun.") : SessionRestoreResult
  object NoSession : SessionRestoreResult
}

sealed class AuthResult<out T> {
  data class Success<T>(val data: T) : AuthResult<T>()
  data class Error(
    val message: String,
    /** true jika server menolak email/kata sandinya, bukan karena jaringan atau status akun. */
    val isWrongCredential: Boolean = false
  ) : AuthResult<Nothing>()
  object Loading : AuthResult<Nothing>()
}

class AuthRepository(
  private val userRepository: UserRepository = UserRepository(),
  private val customAuth: FirebaseAuth? = null
) {
  private val auth: FirebaseAuth?
    get() = customAuth ?: try {
      FirebaseAuth.getInstance()
    } catch (_: Exception) {
      null
    }

  val currentFirebaseUser
    get() = auth?.currentUser

  suspend fun registerTeacher(
    name: String,
    nip: String,
    email: String,
    phone: String,
    password: String
  ): AuthResult<Unit> {
    // Client-side validations
    if (name.isBlank()) {
      return AuthResult.Error("Nama lengkap tidak boleh kosong.")
    }
    if (nip.isBlank()) {
      return AuthResult.Error("NIP / Nomor Induk Guru tidak boleh kosong.")
    }
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
      return AuthResult.Error("Format alamat email tidak valid.")
    }
    if (phone.isBlank()) {
      return AuthResult.Error("Nomor WhatsApp/telepon tidak boleh kosong.")
    }
    if (password.length < 6) {
      return AuthResult.Error("Kata sandi minimal harus terdiri dari 6 karakter.")
    }

    val currentAuth = auth ?: return AuthResult.Error("Layanan autentikasi belum siap. Periksa konfigurasi perangkat.")

    return try {
      val authResult = currentAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
      val uid = authResult.user?.uid
        ?: return AuthResult.Error("Gagal mendapatkan identitas akun pendaftaran.")

      // Save document in Firestore users/{uid}
      val profileResult = userRepository.createTeacherProfile(
        uid = uid,
        name = name,
        nip = nip,
        email = cleanEmail,
        phone = phone
      )

      if (profileResult.isFailure) {
        // If profile creation failed, sign out and report error
        currentAuth.signOut()
        return AuthResult.Error("Gagal menyimpan profil pendaftaran: ${profileResult.exceptionOrNull()?.localizedMessage}")
      }

      // CRITICAL: Immediately sign the new user out so they cannot enter the app!
      currentAuth.signOut()

      AuthResult.Success(Unit)
    } catch (e: Exception) {
      currentAuth.signOut()
      AuthResult.Error(mapFirebaseError(e))
    }
  }

  suspend fun signIn(email: String, password: String): AuthResult<UserProfile> {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || password.isBlank()) {
      return AuthResult.Error("Email dan kata sandi tidak boleh kosong.")
    }

    val currentAuth = auth ?: return AuthResult.Error("Layanan autentikasi belum siap. Periksa konfigurasi perangkat.")

    return try {
      val authResult = currentAuth.signInWithEmailAndPassword(cleanEmail, password).await()
      val uid = authResult.user?.uid
        ?: return AuthResult.Error("Gagal mengautentikasi pengguna.")

      val profileResult = userRepository.getUserProfile(uid)
      val profile = profileResult.getOrNull()

      if (profile == null) {
        currentAuth.signOut()
        return AuthResult.Error("Profil akun tidak ditemukan dalam sistem. Hubungi Administrator.")
      }

      // Teacher login rules
      when {
        profile.isPending -> {
          currentAuth.signOut()
          AuthResult.Error("Akun Anda masih menunggu persetujuan Administrator.")
        }
        profile.isRejected -> {
          currentAuth.signOut()
          AuthResult.Error("Pendaftaran akun Anda tidak disetujui. Hubungi Administrator jika diperlukan.")
        }
        profile.isInactive -> {
          currentAuth.signOut()
          AuthResult.Error("Akun Anda telah dinonaktifkan. Hubungi Administrator.")
        }
        !profile.isActive -> {
          currentAuth.signOut()
          AuthResult.Error("Status akun tidak valid (${profile.status}). Hubungi Administrator.")
        }
        else -> {
          AuthResult.Success(profile)
        }
      }
    } catch (e: Exception) {
      currentAuth.signOut()
      AuthResult.Error(
        mapFirebaseError(e),
        isWrongCredential = e is FirebaseAuthInvalidCredentialsException || e is FirebaseAuthInvalidUserException
      )
    }
  }

  /**
   * Authoritative Firebase Authentication user validation (FINAL FIX B1).
   * 1. Get current Firebase user (if null -> NO_USER).
   * 2. Call currentUser.reload().
   * 3. If reload succeeds -> VALID (account still exists and is enabled).
   * 4. If authoritative invalid-user error (FirebaseAuthInvalidUserException, user-not-found, user-disabled):
   *    Sign out and return INVALID_ACCOUNT.
   * 5. If reload fails due to network/timeout/connectivity:
   *    DO NOT sign out. Return TEMPORARY_NETWORK_ERROR.
   */
  suspend fun validateCurrentFirebaseUser(): AuthValidationResult {
    val currentAuth = auth ?: return AuthValidationResult.NO_USER
    val firebaseUser = currentAuth.currentUser ?: return AuthValidationResult.NO_USER

    return try {
      firebaseUser.reload().await()
      AuthValidationResult.VALID
    } catch (e: Exception) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      val result = classifyAuthReloadException(e)
      if (result.isInvalidAccount) {
        try {
          currentAuth.signOut()
        } catch (_: Exception) {}
      }
      result
    }
  }

  /**
   * Validates both Firebase Auth account validity AND Firestore users/{uid} profile validity.
   * If Firebase Auth account is deleted/disabled -> InvalidAccount (signs out).
   * If Firestore profile missing/inactive -> InactiveProfile (signs out).
   * If network unavailable -> NetworkError (DO NOT sign out).
   */
  suspend fun restoreSessionDetailed(): SessionRestoreResult {
    val currentAuth = auth ?: return SessionRestoreResult.NoSession
    val firebaseUser = currentAuth.currentUser ?: return SessionRestoreResult.NoSession

    // 1. Authoritative Firebase Auth validation
    val authValidation = validateCurrentFirebaseUser()
    if (authValidation.isInvalidAccount) {
      return SessionRestoreResult.InvalidAccount(
        authValidation.message ?: "Akun tidak lagi aktif atau telah dihapus. Silakan login kembali."
      )
    }
    if (authValidation.isNoUser) {
      return SessionRestoreResult.NoSession
    }
    if (authValidation.isNetworkError) {
      return SessionRestoreResult.NetworkError(
        cachedUid = firebaseUser.uid,
        message = authValidation.message ?: "Koneksi jaringan terputus. Tidak dapat memverifikasi status akun."
      )
    }

    // 2. Validate Firestore users/{uid} profile
    return try {
      val profileResult = userRepository.getUserProfile(firebaseUser.uid)
      val profile = profileResult.getOrNull()

      if (profile == null) {
        val ex = profileResult.exceptionOrNull()
        if (ex != null) {
          // Gagal MEMUAT profil bukan bukti akun tidak ada: jangan keluarkan pengguna.
          SessionRestoreResult.NetworkError(
            cachedUid = firebaseUser.uid,
            message = "Profil akun belum dapat dimuat. Periksa koneksi internet lalu coba lagi."
          )
        } else {
          currentAuth.signOut()
          SessionRestoreResult.InactiveProfile("Profil akun tidak ditemukan dalam sistem.")
        }
      } else if (!profile.isActive) {
        currentAuth.signOut()
        val reason = when {
          profile.isPending -> "Akun Anda sedang dalam status Menunggu Verifikasi."
          profile.isRejected -> "Pendaftaran akun Anda tidak disetujui oleh Administrator."
          profile.isInactive -> "Akun Anda telah dinonaktifkan oleh Administrator."
          else -> "Status akun tidak aktif (${profile.status})."
        }
        SessionRestoreResult.InactiveProfile(reason)
      } else {
        SessionRestoreResult.Success(profile)
      }
    } catch (e: Exception) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      SessionRestoreResult.NetworkError(
        cachedUid = firebaseUser.uid,
        message = "Profil akun belum dapat dimuat. Periksa koneksi internet lalu coba lagi."
      )
    }
  }

  suspend fun restoreSession(): UserProfile? {
    return when (val res = restoreSessionDetailed()) {
      is SessionRestoreResult.Success -> res.profile
      else -> null
    }
  }

  /**
   * Mengirim email "atur ulang kata sandi" dari Firebase Authentication.
   * Demi keamanan, pesan sukses sama walaupun email tidak terdaftar
   * (agar orang lain tidak bisa menebak email mana yang terdaftar).
   */
  suspend fun sendPasswordReset(email: String): AuthResult<String> {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
      return AuthResult.Error("Masukkan alamat email yang valid.")
    }
    val currentAuth = auth ?: return AuthResult.Error("Layanan autentikasi belum siap. Periksa konfigurasi perangkat.")
    val successMessage =
      "Jika email $cleanEmail terdaftar, link untuk membuat kata sandi baru sudah dikirim. " +
        "Periksa kotak masuk dan folder Spam, lalu ikuti link tersebut."
    return try {
      currentAuth.setLanguageCode("id")
      currentAuth.sendPasswordResetEmail(cleanEmail).await()
      AuthResult.Success(successMessage)
    } catch (e: Exception) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      when (e) {
        is FirebaseAuthInvalidUserException -> AuthResult.Success(successMessage)
        is FirebaseNetworkException -> AuthResult.Error("Koneksi jaringan terputus. Pastikan perangkat terhubung ke internet.")
        is FirebaseAuthInvalidCredentialsException -> AuthResult.Error("Format alamat email tidak valid.")
        else -> AuthResult.Error("Gagal mengirim email atur ulang kata sandi. Coba lagi beberapa saat lagi.")
      }
    }
  }

  fun signOut() {
    try {
      auth?.signOut()
    } catch (_: Exception) {}
  }

  companion object {
    /**
     * Pure classification function for reload exceptions.
     * Guaranteed to separate authoritative user deletion/disablement from network connectivity errors.
     */
    fun classifyAuthReloadException(e: Throwable): AuthValidationResult {
      if (e is kotlinx.coroutines.CancellationException) {
        throw e
      }

      // 1. Authoritative invalid-user errors
      if (e is FirebaseAuthInvalidUserException) {
        val msg = when (e.errorCode) {
          "ERROR_USER_DISABLED" -> "Akun Anda telah dinonaktifkan. Silakan hubungi Administrator."
          "ERROR_USER_NOT_FOUND" -> "Akun tidak lagi terdaftar dalam sistem autentikasi."
          else -> "Akun tidak lagi aktif atau telah dihapus. Silakan login kembali."
        }
        return AuthValidationResult.invalidAccount(msg)
      }

      val msgLower = (e.message ?: "").lowercase()
      if (msgLower.contains("user-not-found") ||
        msgLower.contains("user_not_found") ||
        msgLower.contains("user-disabled") ||
        msgLower.contains("user_disabled") ||
        msgLower.contains("has been disabled") ||
        msgLower.contains("no user record")
      ) {
        return AuthValidationResult.invalidAccount("Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.")
      }

      // 2. Network / temporary connectivity errors (DO NOT SIGN OUT)
      if (e is FirebaseNetworkException ||
        e is java.io.IOException ||
        e is java.net.SocketTimeoutException ||
        e is java.net.UnknownHostException ||
        e is java.net.ConnectException ||
        msgLower.contains("network") ||
        msgLower.contains("timeout") ||
        msgLower.contains("unreachable") ||
        msgLower.contains("connection") ||
        msgLower.contains("offline")
      ) {
        return AuthValidationResult.networkError("Koneksi jaringan terputus. Pastikan perangkat terhubung ke internet.")
      }

      // 3. Fallback: treat non-authoritative failure as temporary network/unverified (DO NOT sign out)
      return AuthValidationResult.networkError("Tidak dapat memverifikasi status akun saat ini. Periksa koneksi internet Anda.")
    }
  }

  private fun mapFirebaseError(e: Exception): String {
    return when (e) {
      is FirebaseAuthInvalidUserException -> "Akun dengan email tersebut tidak ditemukan."
      is FirebaseAuthInvalidCredentialsException -> "Email atau kata sandi salah. Silakan coba kembali."
      is FirebaseAuthUserCollisionException -> "Alamat email ini sudah terdaftar pada akun lain."
      is FirebaseAuthWeakPasswordException -> "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
      is FirebaseNetworkException -> "Koneksi jaringan terputus. Pastikan perangkat terhubung ke internet."
      is AuthException -> e.message ?: "Terjadi kesalahan autentikasi."
      else -> e.localizedMessage ?: "Terjadi kesalahan pada sistem. Silakan coba lagi."
    }
  }
}
