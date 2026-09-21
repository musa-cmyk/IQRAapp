package com.example.ui.teacher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetoranScreen(
  onNavigateToStudentDetail: (String) -> Unit,
  onNavigateToHome: () -> Unit,
  modifier: Modifier = Modifier
) {
  val groups = DataProvider.groups
  var selectedGroupId by remember { mutableStateOf(groups.firstOrNull()?.id ?: "G1") }
  val activeGroup = groups.find { it.id == selectedGroupId } ?: groups.first()

  // Students in active group
  val groupStudents = DataProvider.students.filter { it.groupId == activeGroup.id }
  var selectedStudentId by remember { mutableStateOf<String?>(groupStudents.firstOrNull()?.id) }
  val selectedStudent = groupStudents.find { it.id == selectedStudentId }

  // Attendance state
  var attendance by remember { mutableStateOf(AttendanceStatus.HADIR) }

  // Learning Type state
  var learningType by remember { mutableStateOf(LearningType.IQRA) }

  // IQRA fields
  var iqraTahap by remember { mutableStateOf("IQRA 3") }
  var iqraHalaman by remember { mutableStateOf("18") }

  // Qur'an fields
  var quranSurah by remember { mutableStateOf("Al-Baqarah") }
  var quranJuz by remember { mutableStateOf("1") }
  var quranAyatMulai by remember { mutableStateOf("1") }
  var quranAyatAkhir by remember { mutableStateOf("15") }
  var quranHalaman by remember { mutableStateOf("2") }

  // Result & Notes
  var hasil by remember { mutableStateOf(ResultStatus.LANJUT) }
  var notes by remember { mutableStateOf("") }

  // Form Validation & Success State
  var validationError by remember { mutableStateOf<String?>(null) }
  var successMessage by remember { mutableStateOf<String?>(null) }
  var savedRecordId by remember { mutableStateOf<String?>(null) }

  // Auto-sync form when student changes
  LaunchedEffect(selectedStudentId) {
    selectedStudent?.let { st ->
      if (st.currentStage.startsWith("IQRA")) {
        learningType = LearningType.IQRA
        iqraTahap = st.currentStage
        val pageNum = st.lastProgress.filter { it.isDigit() }
        val nextNum = (pageNum.toIntOrNull() ?: 1) + if (st.lastStatus == ResultStatus.LANJUT) 1 else 0
        iqraHalaman = nextNum.toString()
      } else {
        learningType = LearningType.QURAN
      }
      attendance = AttendanceStatus.HADIR
      hasil = ResultStatus.LANJUT
      notes = ""
      validationError = null
      successMessage = null
    }
  }

  val isPeriodClosed = DataProvider.currentPeriod.status == PeriodStatus.CLOSED

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = 84.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Period CLOSED Read-Only Banner (BR-PERIOD-004)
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
                  text = "Periode ${DataProvider.currentPeriod.name} berstatus DITUTUP. Penambahan atau pengubahan data setoran dikunci.",
                  fontSize = 12.sp,
                  color = Color(0xFF7F1D1D)
                )
              }
            }
          }
        }
      }

      // 1. Context Header (#14)
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "PENCATATAN SETORAN KBM",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenPrimary,
                letterSpacing = 1.sp
              )
              Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(6.dp)
              ) {
                Text(
                  text = "20 Sep 2026 • 09:42",
                  fontSize = 11.sp,
                  color = TextSecondary,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = activeGroup.name,
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = "${DataProvider.currentPeriod.name} • ${DataProvider.loggedInTeacher.name}",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
              }

              // Group Selector Dropdown / Pills
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                groups.forEach { grp ->
                  val isSel = grp.id == selectedGroupId
                  Surface(
                    onClick = { selectedGroupId = grp.id },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSel) IslamicGreenPrimary else Color(0xFFF1F5F9),
                    modifier = Modifier.testTag("select_grp_${grp.name.replace(" ", "_")}")
                  ) {
                    Text(
                      text = grp.name,
                      fontSize = 12.sp,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                      color = if (isSel) Color.White else TextPrimary,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 2. Select Student (#15)
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Pilih Santri",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "${groupStudents.count { it.isRecordedToday }} / ${groupStudents.size} tercatat",
                fontSize = 12.sp,
                color = IslamicGreenPrimary,
                fontWeight = FontWeight.SemiBold
              )
            }

            // Quick horizontal student selector scroll
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              groupStudents.take(4).forEach { st ->
                val isSel = st.id == selectedStudentId
                Surface(
                  onClick = { selectedStudentId = st.id },
                  shape = RoundedCornerShape(10.dp),
                  color = if (isSel) EmeraldLight else Color(0xFFF8FAFC),
                  border = BorderStroke(1.dp, if (isSel) IslamicGreenPrimary else BorderSubtle),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("student_chip_${st.id}")
                ) {
                  Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    StudentAvatar(name = st.name, size = 32.dp)
                    Text(
                      text = st.name.split(" ").first(),
                      fontSize = 12.sp,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                      color = TextPrimary,
                      maxLines = 1
                    )
                    Text(
                      text = if (st.isRecordedToday) "Tercatat" else "Belum",
                      fontSize = 10.sp,
                      color = if (st.isRecordedToday) StatusLanjut else StatusUlang,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 3. Previous Progress Info Card (#16)
      if (selectedStudent != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAF9)),
            border = BorderStroke(1.dp, Color(0xFFD1FAE5))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .background(Color.White, CircleShape)
                    .border(1.dp, EmeraldBorder, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    Icons.Default.History,
                    contentDescription = null,
                    tint = IslamicGreenPrimary,
                    modifier = Modifier.size(20.dp)
                  )
                }

                Column {
                  Text(
                    text = "Progress Terakhir (Read-only)",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                  )
                  Text(
                    text = selectedStudent.currentLevel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                  )
                  Text(
                    text = "${selectedStudent.lastDate} • 10:13",
                    fontSize = 11.sp,
                    color = TextMuted
                  )
                }
              }

              StatusBadge(
                text = "Hasil: ${selectedStudent.lastStatus.label}",
                statusType = selectedStudent.lastStatus.name
              )
            }
          }
        }
      }

      // 4. Attendance Segmented Control (#17)
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = "Status Kehadiran Hari Ini",
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )

            AttendanceSegmentedControl(
              selected = attendance,
              onSelected = { attendance = it }
            )
          }
        }
      }

      // 5. Learning Record Form (IQRA or Qur'an) - only when HADIR (#17, #18, #19)
      if (attendance == AttendanceStatus.HADIR) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              // Toggle: IQRA vs Qur'an
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                  .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                LearningType.values().forEach { lt ->
                  val isSel = learningType == lt
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(40.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) IslamicGreenPrimary else Color.Transparent)
                      .clickable { learningType = lt }
                      .testTag("toggle_learning_${lt.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = lt.label,
                      color = if (isSel) Color.White else TextSecondary,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 13.sp
                    )
                  }
                }
              }

              // IQRA Form (#18)
              if (learningType == LearningType.IQRA) {
                Text(
                  text = "Tahap IQRA",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = TextPrimary
                )

                // Large readable selector pills for IQRA 1 - 6
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  listOf("IQRA 1", "IQRA 2", "IQRA 3", "IQRA 4", "IQRA 5", "IQRA 6").forEach { tahap ->
                    val isSel = iqraTahap == tahap
                    Surface(
                      onClick = { iqraTahap = tahap },
                      shape = RoundedCornerShape(8.dp),
                      color = if (isSel) IslamicGreenPrimary else Color(0xFFF8FAFC),
                      border = BorderStroke(1.dp, if (isSel) IslamicGreenPrimary else BorderSubtle),
                      modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = tahap.takeLast(1),
                          fontSize = 13.sp,
                          fontWeight = FontWeight.Bold,
                          color = if (isSel) Color.White else TextPrimary
                        )
                      }
                    }
                  }
                }

                // Halaman numeric input
                OutlinedTextField(
                  value = iqraHalaman,
                  onValueChange = { iqraHalaman = it },
                  label = { Text("Halaman (1 - 32)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_iqra_halaman")
                )
              } else {
                // Al-Qur'an Form (#19)
                Text(
                  text = "Detail Tilawah Al-Qur'an",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = TextPrimary
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  OutlinedTextField(
                    value = quranSurah,
                    onValueChange = { quranSurah = it },
                    label = { Text("Surah *") },
                    singleLine = true,
                    modifier = Modifier
                      .weight(1.5f)
                      .testTag("input_quran_surah")
                  )
                  OutlinedTextField(
                    value = quranJuz,
                    onValueChange = { quranJuz = it },
                    label = { Text("Juz (Opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  OutlinedTextField(
                    value = quranAyatMulai,
                    onValueChange = { quranAyatMulai = it },
                    label = { Text("Ayat Mulai *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("input_quran_ayat_mulai")
                  )
                  OutlinedTextField(
                    value = quranAyatAkhir,
                    onValueChange = { quranAyatAkhir = it },
                    label = { Text("Ayat Akhir *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("input_quran_ayat_akhir")
                  )
                  OutlinedTextField(
                    value = quranHalaman,
                    onValueChange = { quranHalaman = it },
                    label = { Text("Hal (Ops)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                  )
                }
              }

              // Hasil LANJUT / ULANG
              Text(
                text = "Hasil Setoran",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
              )

              ResultSegmentedControl(
                selected = hasil,
                onSelected = { hasil = it }
              )

              // Catatan Guru
              OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Guru (Opsional)") },
                placeholder = { Text("Contoh: Perhatikan makhraj Ha' dan Kho'") },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_catatan_setoran"),
                minLines = 2
              )
            }
          }
        }
      } else {
        // When Izin / Sakit / Alpha - only show optional notes (#17)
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
                text = "Keterangan Ketidakhadiran (${attendance.label})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )

              OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Izin/Sakit/Alasan (Opsional)") },
                placeholder = { Text("Contoh: Ada surat keterangan dokter") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
              )
            }
          }
        }
      }

      // Validation Error
      if (validationError != null) {
        item {
          ErrorStateBanner(message = validationError!!)
        }
      }

      // Success State (#20)
      if (successMessage != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = StatusLanjutBg),
            border = BorderStroke(1.dp, StatusLanjut)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = StatusLanjut,
                  modifier = Modifier.size(24.dp)
                )
                Text(
                  text = successMessage!!,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = IslamicGreenDark
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = {
                    // Advance to next student
                    val currentIndex = groupStudents.indexOfFirst { it.id == selectedStudentId }
                    if (currentIndex != -1 && currentIndex + 1 < groupStudents.size) {
                      selectedStudentId = groupStudents[currentIndex + 1].id
                    } else {
                      selectedStudentId = groupStudents.firstOrNull()?.id
                    }
                    successMessage = null
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("btn_siswa_berikutnya")
                ) {
                  Icon(Icons.Default.NavigateNext, contentDescription = null)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Siswa Berikutnya", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                  onClick = {
                    selectedStudent?.let { onNavigateToStudentDetail(it.id) }
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = IslamicGreenPrimary),
                  border = BorderStroke(1.dp, IslamicGreenPrimary),
                  modifier = Modifier.weight(1f)
                ) {
                  Text("Lihat Detail", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    }

    // Sticky Bottom Save Button (#18, #41)
    Surface(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth(),
      color = AppSurface,
      shadowElevation = 8.dp,
      border = BorderStroke(1.dp, BorderSubtle)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Button(
          onClick = {
            if (isPeriodClosed) {
              validationError = "Periode sudah DITUTUP. Tidak dapat menambah setoran baru (BR-PERIOD-004)."
              return@Button
            }

            if (selectedStudent == null) {
              validationError = "Pilih santri terlebih dahulu"
              return@Button
            }

            if (attendance == AttendanceStatus.HADIR) {
              if (learningType == LearningType.IQRA) {
                val hal = iqraHalaman.toIntOrNull()
                if (hal == null || hal < 1 || hal > 32) {
                  validationError = "Halaman IQRA harus berupa angka valid (1-32)"
                  return@Button
                }
              } else {
                if (quranSurah.isBlank()) {
                  validationError = "Nama Surah Al-Qur'an wajib diisi (BR-DEPOSIT-007)"
                  return@Button
                }
                val start = quranAyatMulai.toIntOrNull()
                val end = quranAyatAkhir.toIntOrNull()
                if (start == null || start < 1) {
                  validationError = "Ayat Mulai harus berupa angka positif minimal 1 (BR-DEPOSIT-008)"
                  return@Button
                }
                if (end == null || end < 1) {
                  validationError = "Ayat Akhir harus berupa angka positif minimal 1 (BR-DEPOSIT-008)"
                  return@Button
                }
                if (start > end) {
                  validationError = "Rentang ayat tidak valid: Ayat Mulai ($start) tidak boleh lebih besar dari Ayat Akhir ($end)"
                  return@Button
                }
              }
            }

            validationError = null
            val newRecord = SetoranRecord(
              id = "REC-${System.currentTimeMillis() % 10000}",
              studentId = selectedStudent.id,
              studentName = selectedStudent.name,
              className = selectedStudent.className,
              groupName = selectedStudent.groupName,
              timestamp = "20 Sep 2026 • 09:42",
              teacherName = DataProvider.loggedInTeacher.name,
              attendance = attendance,
              learningType = learningType,
              iqraTahap = iqraTahap,
              iqraHalaman = iqraHalaman.toIntOrNull() ?: 1,
              quranSurah = quranSurah,
              quranJuz = quranJuz,
              quranAyatMulai = quranAyatMulai.toIntOrNull() ?: 1,
              quranAyatAkhir = quranAyatAkhir.toIntOrNull() ?: 1,
              quranHalaman = quranHalaman.toIntOrNull() ?: 1,
              hasil = hasil,
              notes = notes
            )
            DataProvider.addSetoran(newRecord)
            savedRecordId = newRecord.id
            successMessage = "Setoran ${selectedStudent.name} berhasil disimpan."
          },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("btn_simpan_setoran")
        ) {
          Icon(Icons.Default.Check, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (attendance == AttendanceStatus.HADIR) "Simpan Setoran" else "Simpan Kehadiran (${attendance.label})",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}
