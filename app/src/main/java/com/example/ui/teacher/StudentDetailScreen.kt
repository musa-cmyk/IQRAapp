package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.firestore.SetoranAttendanceStatus
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.SetoranLearningType
import com.example.model.firestore.SetoranResult
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
  studentId: String,
  onBack: () -> Unit,
  onNavigateToReportCard: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: StudentDetailViewModel = remember(studentId) { StudentDetailViewModel(studentId) }
) {
  val uiState by viewModel.uiState.collectAsState()

  var editingRecord by remember { mutableStateOf<SetoranDocument?>(null) }
  var editAttendance by remember { mutableStateOf(SetoranAttendanceStatus.HADIR) }
  var editLearningType by remember { mutableStateOf(SetoranLearningType.IQRA) }
  var editTahap by remember { mutableStateOf("1") }
  var editHalaman by remember { mutableStateOf("") }
  var editSurah by remember { mutableStateOf("") }
  var editAyatMulai by remember { mutableStateOf("") }
  var editAyatAkhir by remember { mutableStateOf("") }
  var editJuz by remember { mutableStateOf("") }
  var editHasil by remember { mutableStateOf(SetoranResult.LANJUT) }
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
            text = "Detail Perkembangan Siswa",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }

        IconButton(onClick = { onNavigateToReportCard(studentId) }) {
          Icon(Icons.Default.Assessment, contentDescription = "Report Card", tint = IslamicGreenPrimary)
        }
      }
    }

    // Header Card: Avatar, Name, Class, Kelompok, Tutor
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
            val studentName = uiState.student?.name ?: "Siswa"
            StudentAvatar(name = studentName, size = 56.dp)

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = studentName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "Kelas ${uiState.className} • ${uiState.groupName}",
                fontSize = 13.sp,
                color = TextSecondary
              )
              Text(
                text = "Pembimbing: ${uiState.tutorName}",
                fontSize = 12.sp,
                color = IslamicGreenDark,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      }
    }

    // Current Progress Card (Derived from Firestore)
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
              text = uiState.currentStage,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            Text(
              text = uiState.lastProgress,
              fontSize = 14.sp,
              color = TextSecondary
            )
          }

          if (uiState.lastResult.isNotBlank() && uiState.lastResult != "-") {
            StatusBadge(
              text = uiState.lastResult,
              statusType = uiState.lastResult
            )
          }
        }
      }
    }

    // Attendance & Setoran Summary (Calculated from Firestore)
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
              Text("${uiState.attendanceStats.total}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Hadir", fontSize = 11.sp, color = TextSecondary)
              Text("${uiState.attendanceStats.hadir}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Izin", fontSize = 11.sp, color = TextSecondary)
              Text("${uiState.attendanceStats.izin}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusIzin)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Sakit", fontSize = 11.sp, color = TextSecondary)
              Text("${uiState.attendanceStats.sakit}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusSakit)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Alpha", fontSize = 11.sp, color = TextSecondary)
              Text("${uiState.attendanceStats.alpha}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StatusAlpha)
            }
          }
        }
      }
    }

    // Subtle notification banner after saving edit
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
              fontSize = 12.sp,
              color = IslamicGreenDark,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }

    // Learning Timeline Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Riwayat Pembelajaran (Timeline)",
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Text(
          text = "${uiState.records.size} Catatan",
          fontSize = 12.sp,
          color = TextSecondary
        )
      }
    }

    if (uiState.records.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Belum ada riwayat setoran untuk siswa ini.",
              color = TextMuted,
              fontSize = 13.sp
            )
          }
        }
      }
    } else {
      items(uiState.records) { record ->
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = DateUtils.formatDateTime(record.recordedAt),
                  fontSize = 12.sp,
                  color = TextSecondary,
                  fontWeight = FontWeight.Medium
                )
                if (record.isEdited) {
                  Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(4.dp)
                  ) {
                    Text(
                      text = "Diedit",
                      fontSize = 10.sp,
                      color = Color(0xFFB45309),
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                  }
                }
              }

              if (record.attendance == SetoranAttendanceStatus.HADIR.name && record.result != null) {
                StatusBadge(
                  text = record.result,
                  statusType = record.result
                )
              } else {
                StatusBadge(
                  text = record.attendance,
                  statusType = record.attendance
                )
              }
            }

            // Learning description
            if (record.attendance == SetoranAttendanceStatus.HADIR.name) {
              Text(
                text = if (record.learningType == SetoranLearningType.IQRA.name) {
                  "IQRA ${record.iqraLevel ?: 1} • Halaman ${record.iqraPage ?: 1}"
                } else {
                  "Al-Qur'an • Surah ${record.quranSurah ?: "-"}: ${record.quranAyatStart ?: 1}-${record.quranAyatEnd ?: 1}"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
            } else {
              Text(
                text = "Status Kehadiran: ${record.attendance}",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
              )
            }

            if (!record.notes.isNullOrBlank()) {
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
                text = "Penyimak: ${uiState.teacherLabel(record)}",
                fontSize = 11.sp,
                color = TextMuted,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
              )

              // Edit Setoran Action (Enforces: Period ACTIVE & actualTeacherId == current authenticated teacher)
              val isPeriodClosed = uiState.isPeriodClosed
              val isMyRecord = record.actualTeacherId == uiState.currentTeacherUid

              if (isPeriodClosed) {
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
              } else if (isMyRecord) {
                TextButton(
                  onClick = {
                    editingRecord = record
                    editAttendance = try { SetoranAttendanceStatus.valueOf(record.attendance) } catch (_: Exception) { SetoranAttendanceStatus.HADIR }
                    editLearningType = try { SetoranLearningType.valueOf(record.learningType) } catch (_: Exception) { SetoranLearningType.IQRA }
                    editTahap = (record.iqraLevel ?: 1).toString()
                    editHalaman = (record.iqraPage ?: 1).toString()
                    editSurah = record.quranSurah ?: ""
                    editAyatMulai = (record.quranAyatStart ?: 1).toString()
                    editAyatAkhir = (record.quranAyatEnd ?: 1).toString()
                    editJuz = (record.quranJuz ?: 1).toString()
                    editHasil = if (record.result == SetoranResult.ULANG.name) SetoranResult.ULANG else SetoranResult.LANJUT
                    editNotes = record.notes ?: ""
                    editError = null
                  },
                  modifier = Modifier.testTag("btn_edit_setoran_${record.id}")
                ) {
                  Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Edit Setoran", fontSize = 12.sp)
                }
              } else {
                Surface(
                  color = Color(0xFFF8FAFC),
                  shape = RoundedCornerShape(4.dp)
                ) {
                  Text(
                    text = "Dinilai Guru Lain",
                    fontSize = 11.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Edit Setoran Dialog
  if (editingRecord != null) {
    val rec = editingRecord!!
    AlertDialog(
      onDismissRequest = { editingRecord = null },
      title = {
        Column {
          Text("Edit Setoran", fontWeight = FontWeight.Bold, fontSize = 18.sp)
          Text(
            text = "Waktu Asli: ${DateUtils.formatDateTime(rec.recordedAt)}",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Siswa: ${uiState.student?.name ?: "-"}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

          if (editAttendance == SetoranAttendanceStatus.HADIR) {
            if (editLearningType == SetoranLearningType.IQRA) {
              OutlinedTextField(
                value = editTahap,
                onValueChange = { editTahap = it },
                label = { Text("Tingkat IQRA (1-6)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )

              OutlinedTextField(
                value = editHalaman,
                onValueChange = { editHalaman = it },
                label = { Text("Halaman") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
            } else {
              OutlinedTextField(
                value = editSurah,
                onValueChange = { editSurah = it },
                label = { Text("Surah Al-Qur'an") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedTextField(
                  value = editAyatMulai,
                  onValueChange = { editAyatMulai = it },
                  label = { Text("Ayat Mulai") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                  value = editAyatAkhir,
                  onValueChange = { editAyatAkhir = it },
                  label = { Text("Ayat Akhir") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.weight(1f)
                )
              }
            }

            Text("Hasil Penilaian:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilterChip(
                selected = editHasil == SetoranResult.LANJUT,
                onClick = { editHasil = SetoranResult.LANJUT },
                label = { Text("LANJUT") }
              )
              FilterChip(
                selected = editHasil == SetoranResult.ULANG,
                onClick = { editHasil = SetoranResult.ULANG },
                label = { Text("ULANG") }
              )
            }
          }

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
            val lvl = editTahap.toIntOrNull()
            val hal = editHalaman.toIntOrNull()
            val start = editAyatMulai.toIntOrNull()
            val end = editAyatAkhir.toIntOrNull()

            if (editAttendance == SetoranAttendanceStatus.HADIR) {
              if (editLearningType == SetoranLearningType.IQRA) {
                if (lvl == null || lvl !in 1..6) {
                  editError = "Tingkat IQRA harus berupa angka antara 1 sampai 6."
                  return@Button
                }
                if (hal == null || hal < 1) {
                  editError = "Halaman IQRA harus berupa angka positif."
                  return@Button
                }
              } else {
                if (editSurah.isBlank()) {
                  editError = "Nama Surah Al-Qur'an wajib diisi."
                  return@Button
                }
                if (start == null || start < 1) {
                  editError = "Ayat Mulai harus berupa angka positif."
                  return@Button
                }
                if (end == null || end < 1 || end < start) {
                  editError = "Ayat Akhir harus lebih besar atau sama dengan Ayat Mulai."
                  return@Button
                }
              }
            }

            viewModel.updateSetoranRecord(
              recordId = rec.id,
              attendance = editAttendance,
              learningType = editLearningType,
              iqraLevel = if (editAttendance == SetoranAttendanceStatus.HADIR && editLearningType == SetoranLearningType.IQRA) lvl else null,
              iqraPage = if (editAttendance == SetoranAttendanceStatus.HADIR && editLearningType == SetoranLearningType.IQRA) hal else null,
              quranSurah = if (editAttendance == SetoranAttendanceStatus.HADIR && editLearningType == SetoranLearningType.QURAN) editSurah.trim() else null,
              quranAyatStart = if (editAttendance == SetoranAttendanceStatus.HADIR && editLearningType == SetoranLearningType.QURAN) start else null,
              quranAyatEnd = if (editAttendance == SetoranAttendanceStatus.HADIR && editLearningType == SetoranLearningType.QURAN) end else null,
              quranJuz = editJuz.toIntOrNull(),
              result = if (editAttendance == SetoranAttendanceStatus.HADIR) editHasil else null,
              notes = editNotes,
              onSuccess = {
                editingRecord = null
                editError = null
              },
              onError = { err ->
                editError = err
              }
            )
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
