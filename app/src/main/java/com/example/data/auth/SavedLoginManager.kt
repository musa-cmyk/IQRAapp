package com.example.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SavedAccount(val email: String, val name: String)

/**
 * "Simpan login": daftar akun yang pernah masuk di perangkat ini. Tetap ada setelah keluar
 * maupun setelah aplikasi diperbarui; hilang jika aplikasi di-uninstall atau datanya dihapus.
 *
 * Kata sandi dienkripsi AES-GCM dengan kunci Android Keystore yang tidak bisa dikeluarkan dari
 * perangkat, tidak ikut backup, dan tidak pernah ditampilkan di layar.
 */
class SavedLoginManager(
  context: Context,
  private val secretKey: () -> SecretKey = { deviceKey() }
) {
  private val appContext = context.applicationContext
  private val prefs = appContext.getSharedPreferences("iqra_login_prefs", Context.MODE_PRIVATE)
  private val vault = appContext.getSharedPreferences(VAULT_NAME, Context.MODE_PRIVATE)

  var rememberLogin: Boolean
    get() = prefs.getBoolean(KEY_REMEMBER, true)
    set(value) {
      prefs.edit().putBoolean(KEY_REMEMBER, value).apply()
      if (!value) prefs.edit().remove(KEY_LAST_EMAIL).apply()
    }

  val lastEmail: String
    get() = prefs.getString(KEY_LAST_EMAIL, "") ?: ""

  /** Akun tersimpan, yang terakhir dipakai paling atas. */
  fun accounts(): List<SavedAccount> = entries().map { SavedAccount(it.getString("email"), it.optString("name")) }

  /** Mengembalikan false jika perangkat gagal menyimpan (login tetap berhasil). */
  suspend fun save(email: String, name: String, password: String): Boolean = withContext(Dispatchers.IO) {
    val id = normalize(email)
    prefs.edit().putString(KEY_LAST_EMAIL, id).commit()
    try {
      val cipher = Cipher.getInstance(TRANSFORMATION).apply {
        init(Cipher.ENCRYPT_MODE, secretKey())
        updateAAD(id.toByteArray())
      }
      val data = cipher.doFinal(password.toByteArray())
      val entry = JSONObject()
        .put("email", id)
        .put("name", name)
        .put("iv", encode(cipher.iv))
        .put("data", encode(data))
      write((listOf(entry) + entries().filter { it.getString("email") != id }).take(MAX_ACCOUNTS))
    } catch (e: Exception) {
      false
    }
  }

  /** null jika tidak ada atau tidak bisa dibuka lagi (entri rusak langsung dibersihkan). */
  suspend fun password(email: String): String? = withContext(Dispatchers.IO) {
    val id = normalize(email)
    val entry = entries().firstOrNull { it.getString("email") == id } ?: return@withContext null
    try {
      val cipher = Cipher.getInstance(TRANSFORMATION).apply {
        init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, decode(entry.getString("iv"))))
        updateAAD(id.toByteArray())
      }
      String(cipher.doFinal(decode(entry.getString("data"))))
    } catch (e: Exception) {
      remove(id)
      null
    }
  }

  fun remove(email: String) {
    val id = normalize(email)
    write(entries().filter { it.getString("email") != id })
  }

  private fun entries(): List<JSONObject> = try {
    val array = JSONArray(vault.getString(KEY_ACCOUNTS, "[]"))
    (0 until array.length()).map { array.getJSONObject(it) }.filter { it.optString("email").isNotEmpty() }
  } catch (e: Exception) {
    emptyList()
  }

  // commit (bukan apply): pastikan sudah tertulis walaupun aplikasi langsung ditutup atau diperbarui.
  private fun write(entries: List<JSONObject>): Boolean =
    vault.edit().putString(KEY_ACCOUNTS, JSONArray(entries).toString()).commit()

  private fun normalize(email: String) = email.trim().lowercase()
  private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
  private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

  companion object {
    const val MAX_ACCOUNTS = 5

    /** Nama berkas ini juga dikecualikan dari backup di res/xml. */
    private const val VAULT_NAME = "iqra_saved_login"
    private const val KEY_ACCOUNTS = "accounts"
    private const val KEY_REMEMBER = "remember_login"
    private const val KEY_LAST_EMAIL = "last_email"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "iqra_saved_login_key"

    private fun deviceKey(): SecretKey {
      val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
      (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
      return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
        init(
          KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        )
      }.generateKey()
    }
  }
}
