package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException

/**
 * "Simpan login di perangkat".
 *
 * - Email terakhir disimpan di SharedPreferences (bukan data rahasia).
 * - Kata sandi TIDAK disimpan oleh aplikasi. Kata sandi disimpan oleh
 *   Google Password Manager (Credential Manager) yang terenkripsi dan
 *   dikendalikan pengguna; aplikasi hanya meminta izin menyimpan/mengambilnya.
 */
class SavedLoginManager(context: Context) {
  private val appContext = context.applicationContext
  private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var rememberLogin: Boolean
    get() = prefs.getBoolean(KEY_REMEMBER, true)
    set(value) {
      prefs.edit().putBoolean(KEY_REMEMBER, value).apply()
      if (!value) prefs.edit().remove(KEY_LAST_EMAIL).apply()
    }

  val lastEmail: String
    get() = prefs.getString(KEY_LAST_EMAIL, "") ?: ""

  fun rememberEmail(email: String) {
    prefs.edit().putString(KEY_LAST_EMAIL, email.trim()).apply()
  }

  /**
   * Menawarkan penyimpanan kata sandi ke Google Password Manager.
   * Muncul jendela konfirmasi dari Android; jika pengguna menolak atau
   * perangkat tidak mendukung, diabaikan tanpa error.
   */
  suspend fun offerToSavePassword(activityContext: Context, email: String, password: String) {
    val activity = activityContext.findActivity() ?: return
    try {
      CredentialManager.create(activity)
        .createCredential(activity, CreatePasswordRequest(id = email.trim(), password = password))
    } catch (e: Exception) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      // Dibatalkan pengguna / tidak didukung: abaikan.
    }
  }

  sealed interface LoadResult {
    data class Found(val email: String, val password: String) : LoadResult
    object NoneSaved : LoadResult
    object Cancelled : LoadResult
    data class Failed(val message: String) : LoadResult
  }

  /** Meminta login tersimpan dari Google Password Manager (pengguna memilih akun). */
  suspend fun loadSavedPassword(activityContext: Context): LoadResult {
    val activity = activityContext.findActivity()
      ?: return LoadResult.Failed("Tidak dapat membuka pengelola kata sandi.")
    return try {
      val response = CredentialManager.create(activity).getCredential(
        activity,
        GetCredentialRequest(listOf(GetPasswordOption()))
      )
      val credential = response.credential
      if (credential is PasswordCredential) {
        LoadResult.Found(credential.id, credential.password)
      } else {
        LoadResult.NoneSaved
      }
    } catch (e: NoCredentialException) {
      LoadResult.NoneSaved
    } catch (e: GetCredentialCancellationException) {
      LoadResult.Cancelled
    } catch (e: Exception) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      LoadResult.Failed("Pengelola kata sandi tidak tersedia di perangkat ini.")
    }
  }

  companion object {
    private const val PREFS_NAME = "iqra_login_prefs"
    private const val KEY_REMEMBER = "remember_login"
    private const val KEY_LAST_EMAIL = "last_email"
  }
}

private fun Context.findActivity(): Activity? {
  var ctx: Context? = this
  while (ctx is ContextWrapper) {
    if (ctx is Activity) return ctx
    ctx = ctx.baseContext
  }
  return null
}
