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

sealed class AuthResult<out T> {
  data class Success<T>(val data: T) : AuthResult<T>()
  data class Error(val message: String) : AuthResult<Nothing>()
  object Loading : AuthResult<Nothing>()
}

class AuthRepository(
  private val userRepository: UserRepository = UserRepository()
) {
  private val auth: FirebaseAuth?
    get() = try {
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
      AuthResult.Error(mapFirebaseError(e))
    }
  }

  suspend fun restoreSession(): UserProfile? {
    val firebaseUser = auth?.currentUser ?: return null
    return try {
      val profile = userRepository.getUserProfile(firebaseUser.uid).getOrNull()
      if (profile != null && profile.isActive) {
        profile
      } else {
        auth?.signOut()
        null
      }
    } catch (e: Exception) {
      null
    }
  }

  fun signOut() {
    try {
      auth?.signOut()
    } catch (_: Exception) {}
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
