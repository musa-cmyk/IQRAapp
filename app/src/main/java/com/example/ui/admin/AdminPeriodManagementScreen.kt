package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.model.Period
import com.example.model.PeriodStatus
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun AdminPeriodManagementScreen(
  modifier: Modifier = Modifier
) {
  val periods = DataProvider.periods
  var showCreateModal by remember { mutableStateOf(false) }
  var closingPeriodTarget by remember { mutableStateOf<Period?>(null) }
  var reopeningPeriodTarget by remember { mutableStateOf<Period?>(null) }
  var reopenReason by remember { mutableStateOf("") }
  var reopenReasonError by remember { mutableStateOf<String?>(null) }
  var toastMessage by remember { mutableStateOf<String?>(null) }

  // New period state
  var newPeriodName by remember { mutableStateOf("") }
  var newAcademicYear by remember { mutableStateOf("2027/2028") }
  var newStartDate by remember { mutableStateOf("10 Januari 2027") }
  var newEndDate by remember { mutableStateOf("20 Juni 2027") }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
            Text(
              text = "Manajemen Periode",
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            Text(
              text = "Kelola status aktif & semester KBM",
              fontSize = 12.sp,
              color = TextSecondary
            )
          }

          Button(
            onClick = { showCreateModal = true },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("btn_tambah_periode")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      if (toastMessage != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldLight),
            border = BorderStroke(1.dp, EmeraldBorder)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenPrimary)
              Text(
                text = toastMessage!!,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslamicGreenDark
              )
            }
          }
        }
      }

      // Period List (#28)
      items(periods) { period ->
        val isActive = period.status == PeriodStatus.ACTIVE
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFFF0FDF4) else AppSurface
          ),
          border = BorderStroke(1.dp, if (isActive) Color(0xFF86EFAC) else BorderSubtle)
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text = period.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                  )
                  if (isActive) {
                    Surface(color = IslamicGreenPrimary, shape = RoundedCornerShape(4.dp)) {
                      Text(
                        text = "AKTIF",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                      )
                    }
                  }
                }
                Text(
                  text = "Tahun Ajaran: ${period.academicYear}",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
              }

              StatusBadge(
                text = period.status.name,
                statusType = period.status.name
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Durasi: ${period.startDate} — ${period.endDate}",
                fontSize = 12.sp,
                color = TextSecondary
              )
            }

            Divider(color = BorderSubtle, thickness = 0.5.dp)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
              verticalAlignment = Alignment.CenterVertically
            ) {
              when (period.status) {
                PeriodStatus.DRAFT -> {
                  Button(
                    onClick = {
                      DataProvider.activatePeriod(period.id)
                      toastMessage = "Periode ${period.name} berhasil diaktifkan."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                  ) {
                    Text("Aktifkan Periode", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                }
                PeriodStatus.ACTIVE -> {
                  OutlinedButton(
                    onClick = { closingPeriodTarget = period },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAlpha),
                    border = BorderStroke(1.dp, StatusAlpha),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_tutup_periode_${period.id}")
                  ) {
                    Text("Tutup Periode", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                }
                PeriodStatus.CLOSED -> {
                  OutlinedButton(
                    onClick = {
                      reopeningPeriodTarget = period
                      reopenReason = ""
                      reopenReasonError = null
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IslamicGreenPrimary),
                    border = BorderStroke(1.dp, IslamicGreenPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_buka_kembali_${period.id}")
                  ) {
                    Text("Buka Kembali", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Modal: Reopen Period with Mandatory Reason (BR-PERIOD-005)
    if (reopeningPeriodTarget != null) {
      AlertDialog(
        onDismissRequest = { reopeningPeriodTarget = null },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.LockOpen, contentDescription = null, tint = IslamicGreenPrimary)
            Text("Buka Kembali Periode", fontWeight = FontWeight.Bold, fontSize = 16.sp)
          }
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Membuka kembali ${reopeningPeriodTarget!!.name} akan mengizinkan guru mengedit kembali setoran dan report card.",
              fontSize = 13.sp,
              color = TextPrimary
            )
            Text(
              text = "Sesuai aturan (BR-PERIOD-005), Admin WAJIB memasukkan alasan pembukaan kembali untuk dicatat dalam Audit Log resmi:",
              fontSize = 12.sp,
              color = TextSecondary
            )
            OutlinedTextField(
              value = reopenReason,
              onValueChange = {
                reopenReason = it
                reopenReasonError = null
              },
              label = { Text("Alasan Pembukaan Kembali *") },
              placeholder = { Text("Contoh: Koreksi nilai makhraj dan penambahan setoran santri pindahan") },
              isError = reopenReasonError != null,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_alasan_reopen"),
              minLines = 2
            )
            if (reopenReasonError != null) {
              Text(
                text = reopenReasonError!!,
                color = StatusAlpha,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (reopenReason.trim().length < 5) {
                reopenReasonError = "Alasan wajib diisi minimal 5 karakter (BR-PERIOD-005)"
                return@Button
              }
              DataProvider.reopenPeriod(reopeningPeriodTarget!!.id, reopenReason.trim())
              toastMessage = "Periode ${reopeningPeriodTarget!!.name} berhasil dibuka kembali. Alasan tercatat di Audit Log."
              reopeningPeriodTarget = null
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            modifier = Modifier.testTag("btn_confirm_reopen_period")
          ) {
            Text("Konfirmasi Buka Periode", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { reopeningPeriodTarget = null }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal: Close Period Warning (#28)
    if (closingPeriodTarget != null) {
      val draftReportsCount = 56
      AlertDialog(
        onDismissRequest = { closingPeriodTarget = null },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAlpha)
            Text("Konfirmasi Tutup Periode", fontWeight = FontWeight.Bold, fontSize = 16.sp)
          }
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Apakah Anda yakin ingin menutup ${closingPeriodTarget!!.name}?",
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp
            )
            Text(
              text = "PERINGATAN: Masih terdapat $draftReportsCount Report Card berstatus Draft. Setelah periode ditutup, pengajar tidak dapat lagi menginput setoran baru.",
              fontSize = 12.sp,
              color = Color(0xFFB91C1C),
              lineHeight = 16.sp
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              DataProvider.closePeriod(closingPeriodTarget!!.id)
              closingPeriodTarget = null
              toastMessage = "Periode berhasil ditutup. Laporan tersimpan permanen."
            },
            colors = ButtonDefaults.buttonColors(containerColor = StatusAlpha)
          ) {
            Text("Ya, Tetap Tutup", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { closingPeriodTarget = null }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal: Add Period (#28)
    if (showCreateModal) {
      AlertDialog(
        onDismissRequest = { showCreateModal = false },
        title = { Text("Tambah Periode Belajar Baru", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = newPeriodName,
              onValueChange = { newPeriodName = it },
              label = { Text("Nama Periode *") },
              placeholder = { Text("Contoh: Semester 2 — 2026/2027") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = newAcademicYear,
              onValueChange = { newAcademicYear = it },
              label = { Text("Tahun Ajaran") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = newStartDate,
                onValueChange = { newStartDate = it },
                label = { Text("Tanggal Mulai") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
              OutlinedTextField(
                value = newEndDate,
                onValueChange = { newEndDate = it },
                label = { Text("Tanggal Selesai") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (newPeriodName.isNotBlank()) {
                DataProvider.addPeriod(newPeriodName, newAcademicYear, newStartDate, newEndDate)
                newPeriodName = ""
                showCreateModal = false
                toastMessage = "Periode baru berhasil ditambahkan sebagai Draft."
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
          ) {
            Text("Simpan Periode", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showCreateModal = false }) {
            Text("Batal")
          }
        }
      )
    }
  }
}
