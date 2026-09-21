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
import com.example.data.DataProvider
import com.example.model.ReportCard
import com.example.model.ReportStatus
import com.example.ui.components.GradeChipSelector
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun TeacherReportCardScreen(
  studentId: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val student = DataProvider.students.find { it.id == studentId } ?: DataProvider.students.first()
  val existingReport = DataProvider.reportCards.find { it.studentId == student.id } ?: ReportCard(
    id = "RC-${student.id}",
    studentId = student.id,
    studentName = student.name,
    className = student.className,
    groupName = student.groupName,
    tutorName = student.tutorName,
    period = DataProvider.currentPeriod.name,
    hadir = student.attendance.hadir,
    izin = student.attendance.izin,
    sakit = student.attendance.sakit,
    alpha = student.attendance.alpha,
    makhraj = "B",
    panjangPendek = "B",
    kelancaranBaca = "A",
    kefasihan = "B",
    catatanGuru = "Alhamdulillah bacaan makhraj huruf hijaiyyah sudah baik, teruskan latihan panjang-pendek mad thabi'i.",
    status = ReportStatus.DRAFT
  )

  var makhraj by remember { mutableStateOf(existingReport.makhraj) }
  var panjangPendek by remember { mutableStateOf(existingReport.panjangPendek) }
  var kelancaranBaca by remember { mutableStateOf(existingReport.kelancaranBaca) }
  var kefasihan by remember { mutableStateOf(existingReport.kefasihan) }
  var catatanGuru by remember { mutableStateOf(existingReport.catatanGuru) }
  var reportStatus by remember { mutableStateOf(existingReport.status) }
  var toastMessage by remember { mutableStateOf<String?>(null) }

  val isPeriodClosed = DataProvider.currentPeriod.status == com.example.model.PeriodStatus.CLOSED
  val isReportFinal = reportStatus == ReportStatus.FINAL
  val isLocked = isPeriodClosed || isReportFinal

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = 88.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      if (isPeriodClosed) {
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
      } else if (isReportFinal) {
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
            text = reportStatus.name,
            statusType = reportStatus.name
          )
        }
      }

      // Period & Identity Card (#22)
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
                text = "Periode: ${DataProvider.currentPeriod.name}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenDark,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }

            Text(
              text = student.name,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Kelas: ${student.className} • ${student.groupName}",
                fontSize = 12.sp,
                color = TextSecondary
              )
              Text(
                text = "Tutor: ${student.tutorName}",
                fontSize = 12.sp,
                color = TextSecondary
              )
            }
          }
        }
      }

      // Attendance Section (#22)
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
            Text(
              text = "Rekapitulasi Kehadiran Santri",
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Hadir", fontSize = 11.sp, color = TextSecondary)
                Text("${student.attendance.hadir}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Izin", fontSize = 11.sp, color = TextSecondary)
                Text("${student.attendance.izin}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusIzin)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sakit", fontSize = 11.sp, color = TextSecondary)
                Text("${student.attendance.sakit}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusSakit)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Alpha", fontSize = 11.sp, color = TextSecondary)
                Text("${student.attendance.alpha}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StatusAlpha)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Total", fontSize = 11.sp, color = TextSecondary)
                Text("${student.attendance.total}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Persentase", fontSize = 11.sp, color = TextSecondary)
                Text("${student.attendance.attendancePercentage}%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = IslamicGreenPrimary)
              }
            }
          }
        }
      }

      // Assessment Section with Grade Chips (#22)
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
              selectedGrade = makhraj,
              onGradeSelected = { if (!isLocked) makhraj = it }
            )

            GradeChipSelector(
              label = "2. Panjang - Pendek (Mad)",
              selectedGrade = panjangPendek,
              onGradeSelected = { if (!isLocked) panjangPendek = it }
            )

            GradeChipSelector(
              label = "3. Kelancaran Baca",
              selectedGrade = kelancaranBaca,
              onGradeSelected = { if (!isLocked) kelancaranBaca = it }
            )

            GradeChipSelector(
              label = "4. Kefasihan & Tartil",
              selectedGrade = kefasihan,
              onGradeSelected = { if (!isLocked) kefasihan = it }
            )
          }
        }
      }

      // Catatan Guru (#22)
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
              value = catatanGuru,
              onValueChange = { if (!isLocked) catatanGuru = it },
              readOnly = isLocked,
              placeholder = { Text("Tulis evaluasi dan pesan motivasi untuk santri...") },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_catatan_report"),
              minLines = 3
            )
          }
        }
      }

      // Grade Legend (#22)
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
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenDark
              )
            }
          }
        }
      }
    }

    // Bottom Sticky Actions: Simpan Draft & Finalisasi (#22, #41)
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
          onClick = {
            if (isLocked) {
              toastMessage = "Report Card berstatus ${reportStatus.name}. Tidak dapat diubah."
              return@OutlinedButton
            }
            val updated = existingReport.copy(
              makhraj = makhraj,
              panjangPendek = panjangPendek,
              kelancaranBaca = kelancaranBaca,
              kefasihan = kefasihan,
              catatanGuru = catatanGuru,
              status = ReportStatus.DRAFT
            )
            DataProvider.saveReportCard(updated, isFinal = false)
            reportStatus = ReportStatus.DRAFT
            toastMessage = "Report card berhasil disimpan sebagai Draft."
          },
          enabled = !isLocked,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = IslamicGreenPrimary),
          border = BorderStroke(1.dp, if (!isLocked) IslamicGreenPrimary else BorderSubtle),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("btn_simpan_draft_report")
        ) {
          Text("Simpan Draft", fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = {
            if (isLocked) {
              toastMessage = "Report Card berstatus ${reportStatus.name}. Tidak dapat diubah."
              return@Button
            }
            val updated = existingReport.copy(
              makhraj = makhraj,
              panjangPendek = panjangPendek,
              kelancaranBaca = kelancaranBaca,
              kefasihan = kefasihan,
              catatanGuru = catatanGuru,
              status = ReportStatus.FINAL
            )
            DataProvider.saveReportCard(updated, isFinal = true)
            reportStatus = ReportStatus.FINAL
            toastMessage = "Report card berhasil difinalisasi!"
          },
          enabled = !isLocked,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("btn_finalisasi_report")
        ) {
          Text(if (isReportFinal) "Telah Difinalisasi" else "Finalisasi Report", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
