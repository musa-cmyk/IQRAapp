package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Memeriksa, mengunduh, dan memasang versi baru aplikasi (tanpa Play Store).
 *
 * Keamanan: APK hanya diambil dari repo rilis resmi lewat HTTPS, dicocokkan sha256-nya,
 * lalu dicek nama paket & nomor versinya. Android sendiri menolak APK yang tidak
 * ditandatangani keystore yang sama dengan aplikasi terpasang.
 */
class AppUpdateManager(context: Context) {
  private val appContext = context.applicationContext

  sealed interface CheckResult {
    data class Available(val manifest: UpdateManifest) : CheckResult
    object UpToDate : CheckResult
    /** Belum pernah ada versi yang diterbitkan. */
    object NothingPublished : CheckResult
    object Failed : CheckResult
  }

  class UpdateException(message: String) : Exception(message)

  suspend fun check(): CheckResult = withContext(Dispatchers.IO) {
    try {
      val connection = open(UpdateConfig.MANIFEST_URL)
      try {
        when (connection.responseCode) {
          HttpURLConnection.HTTP_OK -> {
            val manifest = UpdateManifest.parse(connection.inputStream.bufferedReader().use { it.readText() })
            if (manifest.isNewerThan(BuildConfig.VERSION_CODE)) CheckResult.Available(manifest) else CheckResult.UpToDate
          }
          HttpURLConnection.HTTP_NOT_FOUND -> CheckResult.NothingPublished
          else -> CheckResult.Failed
        }
      } finally {
        connection.disconnect()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      CheckResult.Failed
    }
  }

  /** Mengunduh APK dan memverifikasinya. [onProgress] bernilai 0..1. */
  suspend fun download(manifest: UpdateManifest, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
    val dir = File(appContext.cacheDir, "update").apply { mkdirs() }
    val target = File(dir, "IQRAapp-build${manifest.versionCode}.apk")
    // Sudah pernah diunduh (mis. kembali dari halaman izin): pakai lagi.
    if (target.exists() && sha256(target) == manifest.sha256) {
      onProgress(1f)
      return@withContext target
    }
    dir.listFiles()?.forEach { it.delete() }

    val part = File(dir, "unduhan-sementara.apk")
    try {
      val connection = open(manifest.apkUrl)
      try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
          throw UpdateException("File pembaruan tidak dapat diunduh. Coba lagi nanti.")
        }
        connection.inputStream.use { input ->
          part.outputStream().use { output ->
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
              ensureActive()
              val n = input.read(buffer)
              if (n < 0) break
              total += n
              if (total > manifest.sizeBytes) throw UpdateException("Ukuran file pembaruan tidak sesuai.")
              output.write(buffer, 0, n)
              onProgress(total.toFloat() / manifest.sizeBytes)
            }
          }
        }
      } finally {
        connection.disconnect()
      }
      if (sha256(part) != manifest.sha256) {
        throw UpdateException("File pembaruan rusak atau tidak lengkap. Silakan unduh ulang.")
      }
      verifyPackage(part)
      if (!part.renameTo(target)) throw UpdateException("Gagal menyimpan file pembaruan.")
      target
    } catch (e: IOException) {
      throw UpdateException("Koneksi terputus saat mengunduh. Periksa internet lalu coba lagi.")
    } finally {
      part.delete()
    }
  }

  /** false jika Android masih melarang aplikasi ini memasang APK. */
  fun canInstall(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.O || appContext.packageManager.canRequestPackageInstalls()

  /** Halaman pengaturan "Izinkan dari sumber ini" khusus IQRAapp. */
  fun installPermissionIntent(): Intent =
    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${appContext.packageName}"))

  /**
   * Membuka layar pemasangan bawaan Android. NEW_TASK memisahkannya dari jendela IQRAapp; tanpa itu tombol
   * "Buka" setelah selesai hanya memunculkan jendela pemasang yang sama, sehingga aplikasi tidak terbuka.
   */
  fun launchInstaller(activityContext: Context, apk: File) {
    val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apk)
    activityContext.startActivity(
      Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }

  private fun verifyPackage(apk: File) {
    val info = appContext.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
      ?: throw UpdateException("File pembaruan tidak dapat dibaca.")
    if (info.packageName != appContext.packageName ||
      PackageInfoCompat.getLongVersionCode(info) <= BuildConfig.VERSION_CODE
    ) {
      throw UpdateException("File pembaruan bukan versi baru IQRAapp.")
    }
  }

  private fun open(url: String): HttpURLConnection =
    (URL(url).openConnection() as HttpURLConnection).apply {
      connectTimeout = 10_000
      readTimeout = 20_000
      instanceFollowRedirects = true
      useCaches = false
    }

  private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
      val buffer = ByteArray(64 * 1024)
      while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        digest.update(buffer, 0, n)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }
}
