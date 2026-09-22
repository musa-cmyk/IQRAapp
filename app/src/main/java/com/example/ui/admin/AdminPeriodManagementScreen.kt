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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.ui.common.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.DateUtils

@Composable
fun AdminPeriodManagementScreen(
  modifier: Modifier = Modifier,
  viewModel: AdminPeriodViewModel = viewModel()
) {
  val periodsState by viewModel.periodsState.collectAsState()
  val actionMessage by viewModel.actionMessage.collectAsState()
  val errorMessage by viewModel.errorMessage.collectAsState()

  var showCreateModal by remember { mutableStateOf(false) }
  var closingPeriodTarget by remember { mutableStateOf<PeriodDocument?>(null) }
  var reopeningPeriodTarget by remember { mutableStateOf<PeriodDocument?>(null) }
  var reopenReason by remember { mutableStateOf("") }
  var reopenReasonError by remember { mutableStateOf<String?>(null) }

  // New period form state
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
              text = "Kelola status aktif & semester KBM (Firestore)",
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

      // Success notification toast
      if (actionMessage != null) {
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
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenPrimary)
                Text(
                  text = actionMessage!!,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = IslamicGreenDark
                )
              }
              IconButton(
                onClick = { viewModel.clearMessages() },
                modifier = Modifier.size(24.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = IslamicGreenDark, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Error notification toast
      if (errorMessage != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
            border = BorderStroke(1.dp, Color(0xFFFECACA))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = StatusAlpha)
                Text(
                  text = errorMessage!!,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = StatusAlpha
                )
              }
              IconButton(
                onClick = { viewModel.clearMessages() },
                modifier = Modifier.size(24.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = StatusAlpha, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Main content based on UiState
      when (val state = periodsState) {
        is UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              contentAlignment = Alignment.Center
            ) {
              CircularProgressIndicator(color = IslamicGreenPrimary)
            }
          }
        }
        is UiState.Empty -> {
          item {
            EmptyStateCard(
              title = "Belum Ada Periode",
              description = state.message.ifBlank { "Belum ada periode yang terdaftar di Firestore. Klik Tambah untuk membuat periode baru." },
              actionLabel = "Tambah Periode",
              onAction = { showCreateModal = true }
            )
          }
        }
        is UiState.Error -> {
          item {
            EmptyStateCard(
              title = "Gagal Memuat Periode",
              description = state.message,
              actionLabel = "Coba Lagi",
              onAction = { viewModel.loadPeriods() }
            )
          }
        }
        is UiState.Success -> {
          items(state.data) { period ->
            val isActive = period.status == PeriodDocStatus.ACTIVE.name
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
                    text = period.status,
                    statusType = period.status
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "Durasi: ${DateUtils.formatDisplay(period.startAt)} — ${DateUtils.formatDisplay(period.endAt)}",
                    fontSize = 12.sp,
                    color = TextSecondary
                  )
                }

                HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  when (period.status) {
                    PeriodDocStatus.DRAFT.name -> {
                      Button(
                        onClick = {
                          viewModel.activatePeriod(period.id, period.name)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                      ) {
                        Text("Aktifkan Periode", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                      }
                    }
                    PeriodDocStatus.ACTIVE.name -> {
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
                    PeriodDocStatus.CLOSED.name -> {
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
      }
    }

    // Modal: Reopen Period with Mandatory Reason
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
              color = TextSecondary
            )
            OutlinedTextField(
              value = reopenReason,
              onValueChange = {
                reopenReason = it
                reopenReasonError = null
              },
              label = { Text("Alasan Pembukaan Kembali *") },
              placeholder = { Text("Contoh: Perbaikan data nilai santri gelombang 1") },
              isError = reopenReasonError != null,
              supportingText = {
                if (reopenReasonError != null) {
                  Text(reopenReasonError!!, color = StatusAlpha)
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_alasan_buka_kembali")
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (reopenReason.trim().isBlank()) {
                reopenReasonError = "Alasan wajib diisi"
                return@Button
              }
              viewModel.reopenPeriod(reopeningPeriodTarget!!.id, reopenReason.trim()) { success ->
                if (success) {
                  reopeningPeriodTarget = null
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            modifier = Modifier.testTag("btn_konfirmasi_buka_kembali")
          ) {
            Text("Konfirmasi Buka", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { reopeningPeriodTarget = null }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal: Close Period Confirmation
    if (closingPeriodTarget != null) {
      AlertDialog(
        onDismissRequest = { closingPeriodTarget = null },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAlpha)
            Text("Tutup Periode Ini?", fontWeight = FontWeight.Bold, fontSize = 16.sp)
          }
        },
        text = {
          Text(
            text = "Menutup periode ${closingPeriodTarget!!.name} akan mengunci penambahan & pengubahan data setoran serta rapor oleh guru. Tindakan ini dicatat dalam audit log.",
            fontSize = 13.sp,
            color = TextSecondary
          )
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.closePeriod(closingPeriodTarget!!.id, closingPeriodTarget!!.name) { success ->
                if (success) {
                  closingPeriodTarget = null
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = StatusAlpha),
            modifier = Modifier.testTag("btn_konfirmasi_tutup_periode")
          ) {
            Text("Ya, Tutup Periode", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { closingPeriodTarget = null }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal: Create Period
    if (showCreateModal) {
      AlertDialog(
        onDismissRequest = { showCreateModal = false },
        title = {
          Text("Tambah Periode Baru", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = newPeriodName,
              onValueChange = { newPeriodName = it },
              label = { Text("Nama Periode *") },
              placeholder = { Text("Contoh: Semester 1 — 2027/2028") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = newAcademicYear,
              onValueChange = { newAcademicYear = it },
              label = { Text("Tahun Ajaran *") },
              placeholder = { Text("Contoh: 2027/2028") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = newStartDate,
              onValueChange = { newStartDate = it },
              label = { Text("Tanggal Mulai") },
              placeholder = { Text("10 Januari 2027") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = newEndDate,
              onValueChange = { newEndDate = it },
              label = { Text("Tanggal Selesai") },
              placeholder = { Text("20 Juni 2027") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (newPeriodName.isNotBlank() && newAcademicYear.isNotBlank()) {
                viewModel.createPeriod(newPeriodName, newAcademicYear, newStartDate, newEndDate) { success ->
                  if (success) {
                    newPeriodName = ""
                    showCreateModal = false
                  }
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            enabled = newPeriodName.isNotBlank() && newAcademicYear.isNotBlank()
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
