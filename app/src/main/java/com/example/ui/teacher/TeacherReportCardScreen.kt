package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.firestore.ReportCardDocStatus
import com.example.ui.components.GradeChipSelector
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun TeacherReportCardScreen(
  studentId: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  periodId: String? = null,
  viewModel: TeacherReportCardViewModel = remember(studentId, periodId) {
    TeacherReportCardViewModel(studentId = studentId, periodId = periodId)
  }
) {
  val uiState by viewModel.uiState.collectAsState()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    if (uiState.isLoading) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
      ) {
        CircularProgressIndicator(color = IslamicGreenPrimary)
      }
    } else if (uiState.student == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Warning,
              contentDescription = null,
              tint = StatusAlpha,
              modifier = Modifier.size(48.dp)
            )
            Text(
              text = uiState.errorMessage ?: "Data santri tidak ditemukan.",
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
              color = TextPrimary
            )
            Button(
              onClick = onBack,
              colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
            ) {
              Text("Kembali")
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(bottom = 88.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Locked / Read-Only Banners
        if (uiState.isPeriodClosed) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = StatusAlpha)
                Column {
                  Text(
                    text = "Periode Telah Ditutup (Read-Only)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = StatusAlpha
                  )
                  Text(
                    text = "Report card ini terkunci dan tidak dapat diubah karena periode telah ditutup.",
                    fontSize = 12.sp,
                    color = Color(0xFF7F1D1D)
                  )
                }
              }
            }
          }
        } else if (uiState.isFinal) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = EmeraldLight),
              border = BorderStroke(1.dp, EmeraldBorder)
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenPrimary)
                Column {
                  Text(
                    text = "Report Card Telah Difinalisasi (FINAL)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = IslamicGreenDark
                  )
                  Text(
                    text = "Status terkunci. Nilai rapor telah sah dan siap dicetak / dibagikan.",
                    fontSize = 12.sp,
                    color = IslamicGreenDark.copy(alpha = 0.8f)
                  )
                }
              }
            }
          }
        } else if (!uiState.isAuthorizedPrimaryTeacher) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
              border = BorderStroke(1.dp, Color(0xFFFDE68A))
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = StatusPending)
                Column {
                  Text(
                    text = "Akses Read-Only",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E)
                  )
                  Text(
                    text = "Hanya guru pembimbing utama aktif yang memiliki hak menyimpan atau memfinalisasi report card.",
                    fontSize = 12.sp,
                    color = Color(0xFF92400E)
                  )
                }
              }
            }
          }
        }

        // Top Navigation
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
              }
              Text(
                text = "STUDENT REPORT CARD",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = 0.5.sp
              )
            }

            StatusBadge(
              text = uiState.status,
              statusType = uiState.status
            )
          }
        }

        // Period & Identity Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                color = EmeraldLight,
                shape = RoundedCornerShape(6.dp)
              ) {
                Text(
                  text = "Periode: ${uiState.periodName.ifBlank { "-" }}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = IslamicGreenDark,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }

              Text(
                text = uiState.studentName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Kelas: ${uiState.className} • ${uiState.groupName}",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
                Text(
                  text = "Tutor: ${uiState.teacherName}",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
              }
            }
          }
        }

        // Attendance Section (Calculated from Firestore setoranRecords)
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Rekapitulasi Kehadiran Santri",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = "Otomatis dari Setoran",
                  fontSize = 11.sp,
                  color = TextMuted
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Hadir", fontSize = 11.sp, color = TextSecondary)
                  Text("${uiState.attendance.hadir}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Izin", fontSize = 11.sp, color = TextSecondary)
                  Text("${uiState.attendance.izin}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusIzin)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Sakit", fontSize = 11.sp, color = TextSecondary)
                  Text("${uiState.attendance.sakit}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusSakit)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Alpha", fontSize = 11.sp, color = TextSecondary)
                  Text("${uiState.attendance.alpha}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusAlpha)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Total", fontSize = 11.sp, color = TextSecondary)
                  Text("${uiState.attendance.total}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Persentase", fontSize = 11.sp, color = TextSecondary)
                  Text("${uiState.attendance.attendancePercentage}%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IslamicGreenPrimary)
                }
              }
            }
          }
        }

        // Assessment Section with Grade Chips
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              Text(
                text = "Penilaian Aspek Tilawah",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )

              GradeChipSelector(
                label = "1. Makhraj Huruf",
                selectedGrade = uiState.makhraj,
                onGradeSelected = { if (!uiState.isLocked) viewModel.updateMakhraj(it) }
              )

              GradeChipSelector(
                label = "2. Panjang - Pendek (Mad)",
                selectedGrade = uiState.panjangPendek,
                onGradeSelected = { if (!uiState.isLocked) viewModel.updatePanjangPendek(it) }
              )

              GradeChipSelector(
                label = "3. Kelancaran Baca",
                selectedGrade = uiState.kelancaranBaca,
                onGradeSelected = { if (!uiState.isLocked) viewModel.updateKelancaranBaca(it) }
              )

              GradeChipSelector(
                label = "4. Kefasihan & Tartil",
                selectedGrade = uiState.kefasihan,
                onGradeSelected = { if (!uiState.isLocked) viewModel.updateKefasihan(it) }
              )
            }
          }
        }

        // Catatan Guru
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "Catatan Pembimbing",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )

              OutlinedTextField(
                value = uiState.catatanGuru,
                onValueChange = { if (!uiState.isLocked) viewModel.updateCatatanGuru(it) },
                readOnly = uiState.isLocked,
                placeholder = { Text("Tulis evaluasi dan pesan motivasi untuk santri...") },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_catatan_report"),
                minLines = 3
              )
            }
          }
        }

        // Grade Legend
        item {
          Surface(
            color = Color(0xFFF1F5F9),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Pedoman Nilai (Grade Legend):",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("A = Sangat Baik", fontSize = 11.sp, color = GradeA, fontWeight = FontWeight.SemiBold)
                Text("B = Baik", fontSize = 11.sp, color = GradeB, fontWeight = FontWeight.SemiBold)
                Text("C = Cukup", fontSize = 11.sp, color = GradeC, fontWeight = FontWeight.SemiBold)
                Text("D = Perlu Bimbingan", fontSize = 11.sp, color = GradeD, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }

        // Error message banner
        if (uiState.errorMessage != null) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.Error, contentDescription = null, tint = StatusAlpha)
                Text(
                  text = uiState.errorMessage!!,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                  color = StatusAlpha
                )
              }
            }
          }
        }

        // Success toast message banner
        if (uiState.toastMessage != null) {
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
                  text = uiState.toastMessage!!,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = IslamicGreenDark
                )
              }
            }
          }
        }
      }

      // Bottom Sticky Actions: Simpan Draft & Finalisasi
      Surface(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth(),
        color = AppSurface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = { viewModel.saveDraft() },
            enabled = !uiState.isLocked && !uiState.isSaving,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = IslamicGreenPrimary),
            border = BorderStroke(1.dp, if (!uiState.isLocked) IslamicGreenPrimary else BorderSubtle),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("btn_simpan_draft_report")
          ) {
            if (uiState.isSaving) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = IslamicGreenPrimary, strokeWidth = 2.dp)
            } else {
              Text("Simpan Draft", fontWeight = FontWeight.Bold)
            }
          }

          Button(
            onClick = { viewModel.finalizeReport() },
            enabled = !uiState.isLocked && !uiState.isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("btn_finalisasi_report")
          ) {
            if (uiState.isSaving) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
              Text(
                if (uiState.isFinal) "Telah Difinalisasi" else "Finalisasi Report",
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}
