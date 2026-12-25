package com.example.ui.teacher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AttendanceStatus
import com.example.model.ResultStatus
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.SetoranAttendanceStatus
import com.example.model.firestore.SetoranLearningType
import com.example.model.firestore.SetoranResult
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.DateUtils
import com.google.firebase.Timestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetoranScreen(
  onNavigateToStudentDetail: (String) -> Unit,
  onNavigateToHome: () -> Unit,
  modifier: Modifier = Modifier,
  teacherUid: String? = null,
  viewModel: SetoranViewModel = viewModel(key = teacherUid ?: "teacher_setoran")
) {
  val activePeriod by viewModel.activePeriod.collectAsState()
  val accessibleGroups by viewModel.accessibleGroups.collectAsState()
  val selectedGroup by viewModel.selectedGroup.collectAsState()
  val groupStudents by viewModel.groupStudents.collectAsState()
  val selectedStudent by viewModel.selectedStudent.collectAsState()
  val studentRecords by viewModel.studentRecords.collectAsState()
  val previousProgress by viewModel.previousProgress.collectAsState()
  val formState by viewModel.formState.collectAsState()
  val isSubmitting by viewModel.isSubmitting.collectAsState()
  val errorMessage by viewModel.errorMessage.collectAsState()
  val successMessage by viewModel.successMessage.collectAsState()

  val isPeriodClosed = activePeriod == null || activePeriod?.status != PeriodDocStatus.ACTIVE.name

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
      // 1. Period Status Banner
      if (activePeriod == null) {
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
              Icon(Icons.Default.Info, contentDescription = null, tint = StatusAlpha)
              Column {
                Text(
                  text = "Belum Ada Periode Aktif",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = StatusAlpha
                )
                Text(
                  text = "Saat ini tidak ada periode KBM yang berstatus aktif. Hubungi administrator.",
                  fontSize = 12.sp,
                  color = Color(0xFF7F1D1D)
                )
              }
            }
          }
        }
      } else if (isPeriodClosed) {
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
                  text = "Periode ${activePeriod?.name} berstatus DITUTUP. Penambahan atau pengubahan data setoran dikunci (BR-PERIOD-004).",
                  fontSize = 12.sp,
                  color = Color(0xFF7F1D1D)
                )
              }
            }
          }
        }
      }

      // 2. Context Header: Period, Active/Substitute Group, Timestamp
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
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
                  text = DateUtils.formatDateTime(Timestamp.now()),
                  fontSize = 11.sp,
                  color = TextSecondary,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }

            if (selectedGroup != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      text = selectedGroup!!.group.name,
                      fontSize = 18.sp,
                      fontWeight = FontWeight.Bold,
                      color = TextPrimary
                    )
                    if (selectedGroup!!.isSubstitute) {
                      Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                      ) {
                        Text(
                          text = "Guru Pengganti",
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                          color = Color(0xFFB45309),
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                      }
                    }
                  }
                  Text(
                    text = "${activePeriod?.name ?: "-"} • Kelompok Bimbingan",
                    fontSize = 12.sp,
                    color = TextSecondary
                  )
                }
              }
            }

            // Accessible Group Selector Chips
            if (accessibleGroups.isNotEmpty()) {
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
              ) {
                items(accessibleGroups) { grpItem ->
                  val isSel = grpItem.group.id == selectedGroup?.group?.id
                  Surface(
                    onClick = { viewModel.selectGroup(grpItem) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSel) IslamicGreenPrimary else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, if (isSel) IslamicGreenPrimary else BorderSubtle),
                    modifier = Modifier.testTag("select_grp_${grpItem.group.name.replace(" ", "_")}")
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Text(
                        text = grpItem.group.name,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSel) Color.White else TextPrimary
                      )
                      if (grpItem.isSubstitute) {
                        Text(
                          text = "(Pengganti)",
                          fontSize = 10.sp,
                          color = if (isSel) Color.White.copy(alpha = 0.9f) else Color(0xFFB45309)
                        )
                      }
                    }
                  }
                }
              }
            } else if (activePeriod != null) {
              Text(
                text = "Anda tidak memiliki kelompok aktif atau penugasan pengganti pada periode ini.",
                fontSize = 12.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
              )
            }
          }
        }
      }

      // 3. Select Student
      if (selectedGroup != null) {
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
                  text = "Pilih Siswa",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = "${groupStudents.size} siswa di kelompok",
                  fontSize = 12.sp,
                  color = IslamicGreenPrimary,
                  fontWeight = FontWeight.SemiBold
                )
              }

              if (groupStudents.isNotEmpty()) {
                LazyRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  items(groupStudents) { stItem ->
                    val isSel = stItem.student.id == selectedStudent?.student?.id
                    Surface(
                      onClick = { viewModel.selectStudent(stItem) },
                      shape = RoundedCornerShape(10.dp),
                      color = if (isSel) EmeraldLight else Color(0xFFF8FAFC),
                      border = BorderStroke(1.dp, if (isSel) IslamicGreenPrimary else BorderSubtle),
                      modifier = Modifier
                        .widthIn(min = 90.dp)
                        .testTag("student_chip_${stItem.student.id}")
                    ) {
                      Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        StudentAvatar(name = stItem.student.name, size = 32.dp)
                        Text(
                          text = stItem.student.name.split(" ").first(),
                          fontSize = 12.sp,
                          fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                          color = TextPrimary,
                          maxLines = 1
                        )
                        Text(
                          text = "Kelas ${stItem.student.className}",
                          fontSize = 10.sp,
                          color = TextSecondary
                        )
                      }
                    }
                  }
                }
              } else {
                Text(
                  text = "Belum ada siswa yang ditugaskan ke kelompok ini.",
                  fontSize = 12.sp,
                  color = TextMuted
                )
              }
            }
          }
        }
      }

      // 4. Previous Progress Info Card
      if (selectedStudent != null && previousProgress != null) {
        val prog = previousProgress!!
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
                modifier = Modifier.weight(1f).padding(end = 8.dp),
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
                    text = "Progres Terakhir",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                  )
                  Text(
                    text = prog.summaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                  )
                  Text(
                    text = "Siswa: ${selectedStudent!!.student.name}",
                    fontSize = 11.sp,
                    color = TextMuted
                  )
                }
              }

              if (prog.result != null) {
                StatusBadge(
                  text = prog.result,
                  statusType = prog.result
                )
              }
            }
          }
        }
      }

      // 5. Attendance Segmented Control (HADIR, IZIN, SAKIT, ALPHA)
      if (selectedStudent != null) {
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

              // 4 segmented buttons: HADIR, IZIN, SAKIT, ALPHA
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                  .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                SetoranAttendanceStatus.values().forEach { att ->
                  val isSel = formState.attendance == att
                  val selColor = when (att) {
                    SetoranAttendanceStatus.HADIR -> StatusHadir
                    SetoranAttendanceStatus.IZIN -> StatusIzin
                    SetoranAttendanceStatus.SAKIT -> StatusSakit
                    SetoranAttendanceStatus.ALPHA -> StatusAlpha
                  }
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(38.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) selColor else Color.Transparent)
                      .clickable { viewModel.updateAttendance(att) }
                      .testTag("attendance_${att.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = when (att) {
                        SetoranAttendanceStatus.HADIR -> "Hadir"
                        SetoranAttendanceStatus.IZIN -> "Izin"
                        SetoranAttendanceStatus.SAKIT -> "Sakit"
                        SetoranAttendanceStatus.ALPHA -> "Alpha"
                      },
                      color = if (isSel) Color.White else TextSecondary,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 12.sp
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 6. Learning Record Form (IQRA or Qur'an) - only when HADIR
      if (selectedStudent != null && formState.attendance == SetoranAttendanceStatus.HADIR) {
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
                SetoranLearningType.values().forEach { lt ->
                  val isSel = formState.learningType == lt
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(40.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) IslamicGreenPrimary else Color.Transparent)
                      .clickable { viewModel.updateLearningType(lt) }
                      .testTag("toggle_learning_${lt.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = if (lt == SetoranLearningType.IQRA) "IQRA" else "Al-Qur'an",
                      color = if (isSel) Color.White else TextSecondary,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 13.sp
                    )
                  }
                }
              }

              // IQRA Form: Levels 1-6 and Page 1-32
              if (formState.learningType == SetoranLearningType.IQRA) {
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
                  (1..6).forEach { lvl ->
                    val isSel = formState.iqraLevel == lvl
                    Surface(
                      onClick = { viewModel.updateIqra(lvl, formState.iqraPage) },
                      shape = RoundedCornerShape(8.dp),
                      color = if (isSel) IslamicGreenPrimary else Color(0xFFF8FAFC),
                      border = BorderStroke(1.dp, if (isSel) IslamicGreenPrimary else BorderSubtle),
                      modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = lvl.toString(),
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
                  value = formState.iqraPage,
                  onValueChange = { viewModel.updateIqra(formState.iqraLevel, it) },
                  label = { Text("Halaman") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_iqra_halaman")
                )
              } else {
                // Al-Qur'an Form: Surah, Ayat Mulai, Ayat Akhir, Juz, Halaman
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
                    value = formState.quranSurah,
                    onValueChange = {
                      viewModel.updateQuran(
                        surah = it,
                        ayatMulai = formState.quranAyatMulai,
                        ayatAkhir = formState.quranAyatAkhir,
                        juz = formState.quranJuz,
                        page = formState.quranHalaman
                      )
                    },
                    label = { Text("Surah *") },
                    singleLine = true,
                    modifier = Modifier
                      .weight(1.5f)
                      .testTag("input_quran_surah")
                  )
                  OutlinedTextField(
                    value = formState.quranJuz.toString(),
                    onValueChange = {
                      val j = it.toIntOrNull() ?: formState.quranJuz
                      viewModel.updateQuran(
                        surah = formState.quranSurah,
                        ayatMulai = formState.quranAyatMulai,
                        ayatAkhir = formState.quranAyatAkhir,
                        juz = j,
                        page = formState.quranHalaman
                      )
                    },
                    label = { Text("Juz (Ops)") },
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
                    value = formState.quranAyatMulai,
                    onValueChange = {
                      viewModel.updateQuran(
                        surah = formState.quranSurah,
                        ayatMulai = it,
                        ayatAkhir = formState.quranAyatAkhir,
                        juz = formState.quranJuz,
                        page = formState.quranHalaman
                      )
                    },
                    label = { Text("Ayat Mulai *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("input_quran_ayat_mulai")
                  )
                  OutlinedTextField(
                    value = formState.quranAyatAkhir,
                    onValueChange = {
                      viewModel.updateQuran(
                        surah = formState.quranSurah,
                        ayatMulai = formState.quranAyatMulai,
                        ayatAkhir = it,
                        juz = formState.quranJuz,
                        page = formState.quranHalaman
                      )
                    },
                    label = { Text("Ayat Akhir *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("input_quran_ayat_akhir")
                  )
                  OutlinedTextField(
                    value = formState.quranHalaman,
                    onValueChange = {
                      viewModel.updateQuran(
                        surah = formState.quranSurah,
                        ayatMulai = formState.quranAyatMulai,
                        ayatAkhir = formState.quranAyatAkhir,
                        juz = formState.quranJuz,
                        page = it
                      )
                    },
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

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
                  .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                SetoranResult.values().forEach { res ->
                  val isSel = formState.hasil == res
                  val selColor = if (res == SetoranResult.LANJUT) StatusLanjut else StatusUlang
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(38.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isSel) selColor else Color.Transparent)
                      .clickable { viewModel.updateHasil(res) }
                      .testTag("result_${res.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = if (res == SetoranResult.LANJUT) "LANJUT" else "ULANG",
                      color = if (isSel) Color.White else TextSecondary,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 12.sp
                    )
                  }
                }
              }

              // Catatan Guru
              OutlinedTextField(
                value = formState.notes,
                onValueChange = { viewModel.updateNotes(it) },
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
      } else if (selectedStudent != null) {
        // When Izin / Sakit / Alpha - only show optional notes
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
                text = "Keterangan Ketidakhadiran (${formState.attendance.name})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )

              OutlinedTextField(
                value = formState.notes,
                onValueChange = { viewModel.updateNotes(it) },
                label = { Text("Catatan Izin/Sakit/Alasan (Opsional)") },
                placeholder = { Text("Contoh: Ada surat keterangan dokter") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
              )
            }
          }
        }
      }

      // Validation Error Message
      if (errorMessage != null) {
        item {
          ErrorStateBanner(message = errorMessage!!)
        }
      }

      // Success Confirmation State with "Siswa Berikutnya"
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
                    viewModel.selectNextStudent()
                    viewModel.dismissMessage()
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
                    selectedStudent?.let { onNavigateToStudentDetail(it.student.id) }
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

    // Sticky Bottom Save Button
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
          onClick = { viewModel.submitSetoran() },
          enabled = !isSubmitting && !isPeriodClosed && selectedStudent != null,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("btn_simpan_setoran")
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Menyimpan...", fontSize = 15.sp, fontWeight = FontWeight.Bold)
          } else {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (formState.attendance == SetoranAttendanceStatus.HADIR) {
                "Simpan Setoran"
              } else {
                "Simpan Kehadiran (${formState.attendance.name})"
              },
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}
