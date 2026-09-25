package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.firestore.MaterialDocType
import com.example.ui.components.ProgressBarCustom
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.DateUtils

@Composable
fun TeacherHomeScreen(
  onNavigateToSetoran: () -> Unit,
  onNavigateToStudentDetail: (String) -> Unit,
  onNavigateToMaterials: () -> Unit,
  onNavigateToGroups: () -> Unit,
  onNavigateToStudents: () -> Unit,
  onLogout: () -> Unit = {},
  teacherUid: String? = null,
  viewModel: TeacherHomeViewModel = viewModel(key = teacherUid ?: "teacher_home"),
  modifier: Modifier = Modifier
) {
  LaunchedEffect(teacherUid) {
    if (teacherUid != null) {
      viewModel.bindTeacher(teacherUid)
    }
  }

  val uiState by viewModel.uiState.collectAsState()

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // 1. Welcome Card (#28)
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("teacher_welcome_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              brush = Brush.horizontalGradient(
                colors = listOf(IslamicGreenPrimary, IslamicGreenDark)
              )
            )
            .padding(18.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "Assalamu'alaikum,",
                  fontSize = 13.sp,
                  color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                  text = uiState.teacherProfile?.name ?: "Ustadz / Ustadzah",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
              }

              Surface(
                color = GoldPrimary,
                shape = RoundedCornerShape(20.dp)
              ) {
                Text(
                  text = if (uiState.hasActivePeriod) uiState.activePeriod?.name ?: "Periode Aktif" else "Tidak Ada Periode Aktif",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF2C2000),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
            }

            Text(
              text = "Kelompok Saya: ${uiState.groupsSubtitle}",
              fontSize = 12.sp,
              color = Color.White.copy(alpha = 0.9f)
            )

            // Reminder jika ada siswa yang belum setor hari ini
            if (uiState.belumTercatatCount > 0) {
              Surface(
                color = Color.White.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(14.dp)
                  )
                  Text(
                    text = "${uiState.belumTercatatCount} siswa belum dicatat tilawah/kehadiran hari ini",
                    fontSize = 11.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                  )
                }
              }
            }
          }
        }
      }
    }

    // 2. Ringkasan Aktivitas / Stat Cards (#28)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        StatCard(
          title = "Kelompok Binaan",
          value = "${uiState.groupsCount}",
          subtitle = "Semester ini",
          icon = Icons.Default.Groups,
          iconBg = EmeraldLight,
          iconTint = IslamicGreenPrimary,
          modifier = Modifier
            .weight(1f)
            .clickable { onNavigateToGroups() }
            .testTag("stat_card_kelompok")
        )

        StatCard(
          title = "Total Siswa",
          value = "${uiState.studentsCount}",
          subtitle = "Teralokasi",
          icon = Icons.Default.Person,
          iconBg = Color(0xFFEFF6FF),
          iconTint = Color(0xFF2563EB),
          modifier = Modifier
            .weight(1f)
            .clickable { onNavigateToStudents() }
            .testTag("stat_card_santri")
        )

        StatCard(
          title = "Setoran Hari Ini",
          value = "${uiState.todaySetoranCount}",
          subtitle = "Tercatat",
          icon = Icons.Default.CheckCircle,
          iconBg = Color(0xFFFEF3C7),
          iconTint = GoldDark,
          modifier = Modifier
            .weight(1f)
            .clickable { onNavigateToSetoran() }
            .testTag("stat_card_setoran")
        )
      }
    }

    // 3. Status Periode (#28)
    item {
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
              text = "Status Periode Akademik",
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            StatusBadge(
              text = if (uiState.hasActivePeriod) "Aktif" else "Tutup",
              statusType = if (uiState.hasActivePeriod) "Aktif" else "Tutup"
            )
          }

          if (uiState.hasActivePeriod) {
            val period = uiState.activePeriod!!
            Text(
              text = "${period.name} (${period.academicYear})",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = IslamicGreenDark
            )
            val startText = DateUtils.formatDisplay(period.startAt) ?: "-"
            val endText = DateUtils.formatDisplay(period.endAt) ?: "-"
            Text(
              text = "Berlangsung: $startText s.d. $endText",
              fontSize = 12.sp,
              color = TextSecondary
            )
          } else {
            Text(
              text = "Tidak ada periode aktif saat ini. Pengisian setoran baru dibatasi.",
              fontSize = 12.sp,
              color = StatusAlpha
            )
          }
        }
      }
    }

    // 4. Shortcut Input Cepat Setoran & Navigasi Utama (#28)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Aksi Cepat",
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )

        Button(
          onClick = { onNavigateToSetoran() },
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("btn_shortcut_setoran"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
        ) {
          Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.White)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Input Setoran & Kehadiran Cepat",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = { onNavigateToGroups() },
            modifier = Modifier
              .weight(1f)
              .testTag("btn_quick_kelompok"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
          ) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = IslamicGreenPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Kelompok", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }

          OutlinedButton(
            onClick = { onNavigateToStudents() },
            modifier = Modifier
              .weight(1f)
              .testTag("btn_quick_santri"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
          ) {
            Icon(Icons.Default.People, contentDescription = null, tint = IslamicGreenPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Siswa", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }

          OutlinedButton(
            onClick = { onNavigateToMaterials() },
            modifier = Modifier
              .weight(1f)
              .testTag("btn_quick_materi"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
          ) {
            Icon(Icons.Default.MenuBook, contentDescription = null, tint = IslamicGreenPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Materi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    // 5. Riwayat Setoran Terbaru (#28)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Aktivitas Setoran Terbaru",
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Text(
          text = "Lihat Semua",
          fontSize = 12.sp,
          color = IslamicGreenPrimary,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier
            .clickable { onNavigateToSetoran() }
            .testTag("btn_lihat_semua_setoran")
        )
      }
    }

    if (uiState.recentActivities.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Default.HistoryEdu, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
            Text("Belum ada aktivitas setoran.", fontSize = 13.sp, color = TextSecondary)
          }
        }
      }
    } else {
      items(uiState.recentActivities) { item ->
        val record = item.record
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToStudentDetail(record.studentId) }
            .testTag("recent_setoran_item_${record.id}"),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(
                text = item.studentName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = if (record.learningType == "IQRA") {
                  "IQRA ${record.iqraLevel ?: 1} • Halaman ${record.iqraPage ?: 1}"
                } else if (record.learningType == "QURAN") {
                  "Al-Qur'an • Surah ${record.quranSurah ?: "-"}: ${record.quranAyatStart ?: 1}-${record.quranAyatEnd ?: 1}"
                } else {
                  "Kehadiran: ${record.attendance}"
                },
                fontSize = 12.sp,
                color = TextSecondary
              )
              Text(
                text = DateUtils.formatDateTime(record.recordedAt),
                fontSize = 11.sp,
                color = TextMuted
              )
            }

            StatusBadge(
              text = record.result ?: record.attendance,
              statusType = record.result ?: record.attendance
            )
          }
        }
      }
    }

    // 6. Materi Terbaru dari Firestore
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Materi Pembelajaran",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Buka Modul",
            fontSize = 12.sp,
            color = IslamicGreenPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
              .clickable { onNavigateToMaterials() }
              .testTag("btn_buka_modul_materi")
          )
        }

        if (uiState.materials.isEmpty()) {
          Text(
            text = "Belum ada materi pembelajaran yang dipublikasikan.",
            fontSize = 12.sp,
            color = TextMuted,
            modifier = Modifier.padding(vertical = 8.dp)
          )
        } else {
          uiState.materials.take(3).forEach { mat ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateToMaterials() }
                .testTag("home_material_item_${mat.id}"),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = AppSurface),
              border = BorderStroke(1.dp, BorderSubtle)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .background(
                      when (mat.type) {
                        MaterialDocType.VIDEO.name -> Color(0xFFFEE2E2)
                        MaterialDocType.PDF.name -> Color(0xFFEFF6FF)
                        else -> EmeraldLight
                      },
                      RoundedCornerShape(8.dp)
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = when (mat.type) {
                      MaterialDocType.VIDEO.name -> Icons.Default.PlayCircle
                      MaterialDocType.PDF.name -> Icons.Default.PictureAsPdf
                      MaterialDocType.LINK.name -> Icons.Default.Link
                      else -> Icons.Default.MenuBook
                    },
                    contentDescription = null,
                    tint = when (mat.type) {
                      MaterialDocType.VIDEO.name -> Color(0xFFDC2626)
                      MaterialDocType.PDF.name -> Color(0xFF2563EB)
                      else -> IslamicGreenPrimary
                    },
                    modifier = Modifier.size(20.dp)
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = mat.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1
                  )
                  Text(
                    text = mat.category,
                    fontSize = 11.sp,
                    color = TextSecondary
                  )
                }

                Surface(
                  onClick = onNavigateToMaterials,
                  color = Color(0xFFF1F5F9),
                  shape = RoundedCornerShape(6.dp)
                ) {
                  Text(
                    text = if (mat.type == MaterialDocType.PDF.name) "Lihat PDF" else "Buka",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = IslamicGreenPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
