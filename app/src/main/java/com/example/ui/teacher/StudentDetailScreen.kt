package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.example.model.ResultStatus
import com.example.model.SetoranRecord
import com.example.ui.components.ResultSegmentedControl
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*

@Composable
fun StudentDetailScreen(
  studentId: String,
  onBack: () -> Unit,
  onNavigateToReportCard: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val student = DataProvider.students.find { it.id == studentId } ?: DataProvider.students.first()
  val timeline = DataProvider.setoranHistory.filter { it.studentId == student.id }

  var editingRecord by remember { mutableStateOf<SetoranRecord?>(null) }
  var editToastMessage by remember { mutableStateOf<String?>(null) }

  // Edit fields
  var editTahap by remember { mutableStateOf("") }
  var editHalaman by remember { mutableStateOf("") }
  var editHasil by remember { mutableStateOf(ResultStatus.LANJUT) }
  var editNotes by remember { mutableStateOf("") }
  var editError by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Top Bar Back Navigation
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
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("btn_back_student_detail")
          ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
          }
          Text(
            text = "Detail Perkembangan Santri",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }

        IconButton(onClick = { onNavigateToReportCard(student.id) }) {
          Icon(Icons.Default.Assessment, contentDescription = "Report Card", tint = IslamicGreenPrimary)
        }
      }
    }

    // Header Card: Avatar, Name, Class, Kelompok, Tutor (#12)
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            StudentAvatar(name = student.name, size = 56.dp)

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = student.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "Kelas ${student.className} • ${student.groupName}",
                fontSize = 13.sp,
                color = TextSecondary
              )
              Text(
                text = "Pembimbing: ${student.tutorName}",
                fontSize = 12.sp,
                color = IslamicGreenDark,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      }
    }

    // Current Progress Card (#12)
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
        border = BorderStroke(1.dp, Color(0xFFBBF7D0))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "PROGRES SAAT INI",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = IslamicGreenDark,
              letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = student.currentStage,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            Text(
              text = student.lastProgress,
              fontSize = 14.sp,
              color = TextSecondary
            )
          }

          StatusBadge(
            text = student.lastStatus.label,
            statusType = student.lastStatus.name
          )
        }
      }
    }

    // Attendance & Setoran Summary (#12)
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = "Statistik Kehadiran & Setoran",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Total Setoran", fontSize = 11.sp, color = TextSecondary)
              Text("${student.attendance.total}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Hadir", fontSize = 11.sp, color = TextSecondary)
              Text("${student.attendance.hadir}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Izin", fontSize = 11.sp, color = TextSecondary)
              Text("${student.attendance.izin}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusIzin)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Sakit", fontSize = 11.sp, color = TextSecondary)
              Text("${student.attendance.sakit}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusSakit)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Alpha", fontSize = 11.sp, color = TextSecondary)
              Text("${student.attendance.alpha}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusAlpha)
            }
          }
        }
      }
    }

    // Subtle notification banner after saving edit (#21)
    if (editToastMessage != null) {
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
              text = editToastMessage!!,
              fontSize = 12.sp,
              color = IslamicGreenDark,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }

    // Learning Timeline (#12)
    item {
      Text(
        text = "Riwayat Pembelajaran (Timeline)",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
      )
    }

    items(timeline) { record ->
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = record.timestamp,
              fontSize = 12.sp,
              color = TextSecondary,
              fontWeight = FontWeight.Medium
            )
            StatusBadge(
              text = record.hasil.label,
              statusType = record.hasil.name
            )
          }

          Text(
            text = if (record.learningType == com.example.model.LearningType.IQRA) {
              "${record.iqraTahap} • Halaman ${record.iqraHalaman}"
            } else {
              "Al-Qur'an • Surah ${record.quranSurah}: ${record.quranAyatMulai}-${record.quranAyatAkhir}"
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )

          if (record.notes.isNotEmpty()) {
            Text(
              text = "Catatan: \"${record.notes}\"",
              fontSize = 12.sp,
              color = TextSecondary
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Guru: ${record.teacherName}",
              fontSize = 11.sp,
              color = TextMuted
            )

            // Edit Setoran Action (#21, BR-EDIT-001, BR-PERIOD-004)
            val isPeriodClosed = DataProvider.currentPeriod.status == com.example.model.PeriodStatus.CLOSED
            if (!isPeriodClosed) {
              TextButton(
                onClick = {
                  editingRecord = record
                  editTahap = record.iqraTahap
                  editHalaman = record.iqraHalaman.toString()
                  editHasil = record.hasil
                  editNotes = record.notes
                },
                modifier = Modifier.testTag("btn_edit_setoran_${record.id}")
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Edit Setoran", fontSize = 12.sp)
              }
            } else {
              Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(4.dp)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                  Text("Terkunci (Periode Ditutup)", fontSize = 11.sp, color = TextMuted)
                }
              }
            }
          }
        }
      }
    }
  }

  // Edit Setoran Dialog / Sheet (#21)
  if (editingRecord != null) {
    val rec = editingRecord!!
    AlertDialog(
      onDismissRequest = { editingRecord = null },
      title = {
        Column {
          Text("Edit Setoran", fontWeight = FontWeight.Bold, fontSize = 18.sp)
          Text(
            text = "Waktu Asli: ${rec.timestamp}",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Santri: ${rec.studentName}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

          OutlinedTextField(
            value = editTahap,
            onValueChange = { editTahap = it },
            label = { Text("Tahap") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = editHalaman,
            onValueChange = { editHalaman = it },
            label = { Text("Halaman") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Text("Hasil Penilaian:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
          ResultSegmentedControl(
            selected = editHasil,
            onSelected = { editHasil = it }
          )

          OutlinedTextField(
            value = editNotes,
            onValueChange = { editNotes = it },
            label = { Text("Catatan Guru") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
          )

          if (editError != null) {
            Text(
              text = editError!!,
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
            if (rec.learningType == com.example.model.LearningType.IQRA) {
              val hal = editHalaman.toIntOrNull()
              if (hal == null || hal < 1 || hal > 32) {
                editError = "Halaman IQRA harus berupa angka valid antara 1 - 32"
                return@Button
              }
            }
            val hal = editHalaman.toIntOrNull() ?: rec.iqraHalaman
            DataProvider.updateSetoran(rec.id, editTahap, hal, editHasil, editNotes)
            editingRecord = null
            editError = null
            editToastMessage = "Perubahan tersimpan dan tercatat dalam riwayat."
          },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
        ) {
          Text("Simpan Perubahan", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = {
          editingRecord = null
          editError = null
        }) {
          Text("Batal")
        }
      }
    )
  }
}
