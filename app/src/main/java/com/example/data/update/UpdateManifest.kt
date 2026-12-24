package com.example.data.update

import org.json.JSONObject

/** Alamat sumber pembaruan: daftar rilis repo IQRAapp (repo harus publik agar bisa dibaca aplikasi). */
object UpdateConfig {
  private const val RELEASES = "https://github.com/musa-cmyk/IQRAapp/releases"
  const val MANIFEST_URL = "$RELEASES/latest/download/update.json"
  const val APK_URL_PREFIX = "$RELEASES/download/"
}

/** Isi update.json yang diterbitkan workflow "2. Rilis APK". */
data class UpdateManifest(
  val versionCode: Int,
  val versionName: String,
  val date: String,
  val notes: List<String>,
  val apkUrl: String,
  val sha256: String,
  val sizeBytes: Long
) {
  fun isNewerThan(installedVersionCode: Int): Boolean = versionCode > installedVersionCode

  companion object {
    private val SHA256 = Regex("[0-9a-f]{64}")

    /** Melempar IllegalArgumentException / JSONException jika isinya tidak sah. */
    fun parse(json: String): UpdateManifest {
      val o = JSONObject(json)
      val notesArray = o.optJSONArray("notes")
      val notes = (0 until (notesArray?.length() ?: 0))
        .map { notesArray!!.getString(it).trim() }
        .filter { it.isNotEmpty() }
      val manifest = UpdateManifest(
        versionCode = o.getInt("versionCode"),
        versionName = o.getString("versionName"),
        date = o.optString("date"),
        notes = notes,
        apkUrl = o.getString("apkUrl"),
        sha256 = o.getString("sha256").lowercase(),
        sizeBytes = o.getLong("sizeBytes")
      )
      require(manifest.versionCode > 0) { "versionCode tidak sah" }
      require(manifest.apkUrl.startsWith(UpdateConfig.APK_URL_PREFIX)) { "Alamat APK tidak dikenal" }
      require(SHA256.matches(manifest.sha256)) { "sha256 tidak sah" }
      require(manifest.sizeBytes in 1..MAX_APK_BYTES) { "Ukuran APK tidak wajar" }
      return manifest
    }

    const val MAX_APK_BYTES = 200L * 1024 * 1024
  }
}
