package com.example.ui.update

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.BuildConfig
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateManager.CheckResult
import com.example.data.update.UpdateManifest
import com.example.ui.theme.AppBackground
import com.example.ui.theme.IslamicGreenPrimary
import com.example.ui.theme.StatusAlpha
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private const val CHECK_INTERVAL_MS = 30 * 60_000L
private const val RETRY_INTERVAL_MS = 60_000L

/**
 * Ikon info (i) dengan titik merah bila ada versi baru. Memeriksa pembaruan setiap kali aplikasi
 * dibuka, termasuk kembali dari latar belakang, dan berkala selama tetap terbuka.
 * Gagal/offline tidak mengganggu pengguna. Ketuk untuk melihat info dan memperbarui.
 *
 * @param onlyWhenAvailable sembunyikan ikon selama tidak ada versi baru (untuk header yang sempit).
 * @param check pemeriksa pembaruan; hanya diganti oleh tes.
 */
@Composable
fun AppUpdateInfoButton(
  modifier: Modifier = Modifier,
  onlyWhenAvailable: Boolean = false,
  check: (suspend () -> CheckResult)? = null
) {
  val context = LocalContext.current
  val manager = remember { AppUpdateManager(context) }
  val scope = rememberCoroutineScope()

  var showDialog by rememberSaveable { mutableStateOf(false) }
  var checkTrigger by remember { mutableIntStateOf(0) }
  // null = sedang memeriksa
  var result by remember { mutableStateOf<CheckResult?>(null) }
  var isDownloading by remember { mutableStateOf(false) }
  var progress by remember { mutableFloatStateOf(0f) }
  var error by remember { mutableStateOf<String?>(null) }
  var pendingApk by remember { mutableStateOf<File?>(null) }

  val lifecycleOwner = LocalLifecycleOwner.current
  LaunchedEffect(checkTrigger, lifecycleOwner) {
    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      while (true) {
        val latest = check?.invoke() ?: manager.check()
        // Gangguan jaringan sesaat tidak menghapus kabar pembaruan yang sudah diketahui.
        if (latest != CheckResult.Failed || result !is CheckResult.Available) result = latest
        delay(if (latest == CheckResult.Failed) RETRY_INTERVAL_MS else CHECK_INTERVAL_MS)
      }
    }
  }

  fun openInstaller(apk: File) {
    try {
      manager.launchInstaller(context, apk)
    } catch (e: Exception) {
      error = "Layar pemasangan tidak dapat dibuka di perangkat ini."
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    val apk = pendingApk
    if (apk != null && manager.canInstall()) {
      openInstaller(apk)
    } else {
      error = "Izin belum diberikan. Aktifkan \"Izinkan dari sumber ini\" untuk IQRAapp, lalu ketuk Perbarui lagi."
    }
  }

  fun startUpdate(manifest: UpdateManifest) {
    if (isDownloading) return
    scope.launch {
      isDownloading = true
      error = null
      progress = 0f
      try {
        val apk = manager.download(manifest) { progress = it }
        pendingApk = apk
        if (manager.canInstall()) openInstaller(apk) else permissionLauncher.launch(manager.installPermissionIntent())
      } catch (e: CancellationException) {
        throw e
      } catch (e: AppUpdateManager.UpdateException) {
        error = e.message
      } catch (e: Exception) {
        error = "Pembaruan gagal. Coba lagi nanti."
      } finally {
        isDownloading = false
      }
    }
  }

  val available = (result as? CheckResult.Available)?.manifest

  if (available != null || !onlyWhenAvailable) Box(modifier = modifier) {
    IconButton(onClick = { showDialog = true }, modifier = Modifier.testTag("btn_app_info")) {
      Icon(
        Icons.Outlined.Info,
        contentDescription = if (available != null) "Info aplikasi, ada pembaruan" else "Info aplikasi",
        tint = IslamicGreenPrimary,
        modifier = Modifier.size(24.dp)
      )
    }
    if (available != null) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 9.dp, end = 9.dp)
          .size(11.dp)
          .background(StatusAlpha, CircleShape)
          .border(1.5.dp, AppBackground, CircleShape)
          .testTag("badge_update_available")
      )
    }
  }

  if (showDialog) {
    AlertDialog(
      onDismissRequest = { if (!isDownloading) showDialog = false },
      title = {
        Text(
          if (available != null) "Pembaruan tersedia" else "Info aplikasi",
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp
        )
      },
      text = {
        Column(
          modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          InfoRow("Versi terpasang", BuildConfig.VERSION_NAME)
          when (result) {
            null -> Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = IslamicGreenPrimary)
              Text("Memeriksa pembaruan...", fontSize = 13.sp, color = TextSecondary)
            }
            CheckResult.UpToDate ->
              Text("Aplikasi Anda sudah versi terbaru.", fontSize = 13.sp, color = TextPrimary)
            CheckResult.NothingPublished ->
              Text("Belum ada pembaruan yang diterbitkan.", fontSize = 13.sp, color = TextPrimary)
            CheckResult.Failed ->
              Text("Tidak dapat memeriksa pembaruan. Periksa koneksi internet.", fontSize = 13.sp, color = StatusAlpha)
            is CheckResult.Available -> if (available != null) {
              InfoRow("Versi baru", available.versionName)
              if (available.date.isNotBlank()) InfoRow("Tanggal", available.date)
              InfoRow("Ukuran", formatSize(available.sizeBytes))
              if (available.notes.isNotEmpty()) {
                Text("Yang baru:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                available.notes.forEach { Text("•  $it", fontSize = 13.sp, color = TextPrimary) }
              }
              if (BuildConfig.DEBUG) {
                Text(
                  "Ini versi uji coba (debug), jadi tidak bisa diperbarui dari sini.",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
              }
            }
          }
          if (isDownloading) {
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth(),
              color = IslamicGreenPrimary
            )
            Text("Mengunduh ${(progress * 100).toInt()}%", fontSize = 12.sp, color = TextSecondary)
          }
          error?.let { Text(it, fontSize = 12.sp, color = StatusAlpha) }
        }
      },
      confirmButton = {
        if (available != null) {
          Button(
            onClick = { startUpdate(available) },
            enabled = !isDownloading && !BuildConfig.DEBUG,
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            modifier = Modifier.testTag("btn_update_now")
          ) { Text(if (isDownloading) "Mengunduh..." else "Perbarui sekarang") }
        } else {
          TextButton(
            onClick = {
              result = null
              checkTrigger++
            },
            enabled = result != null,
            modifier = Modifier.testTag("btn_check_update")
          ) { Text("Periksa lagi") }
        }
      },
      dismissButton = {
        TextButton(onClick = { showDialog = false }, enabled = !isDownloading) {
          Text(if (available != null) "Nanti" else "Tutup")
        }
      }
    )
  }
}

@Composable
private fun InfoRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, fontSize = 13.sp, color = TextSecondary)
    Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
  }
}

private fun formatSize(bytes: Long): String =
  String.format(Locale("id", "ID"), "%.1f MB", bytes / 1_048_576.0)
