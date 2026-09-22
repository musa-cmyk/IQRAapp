package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.model.MaterialType
import com.example.ui.components.ProgressBarCustom
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun TeacherHomeScreen(
  onNavigateToSetoran: () -> Unit,
  onNavigateToStudentDetail: (String) -> Unit,
  onNavigateToMaterials: () -> Unit,
  onNavigateToGroups: () -> Unit,
  onNavigateToStudents: () -> Unit,
  onLogout: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val teacher = DataProvider.loggedInTeacher
  // TODO: Transitional - Setoran and Materials remain in DataProvider for Batch 2C
  val recentSetoran = DataProvider.setoranHistory.take(4)
  val materials = DataProvider.materials.take(4)

  val periodRepository = remember { com.example.data.repository.PeriodRepository() }
  val activePeriodDoc by periodRepository.observeActivePeriod().collectAsState(initial = null)
  val hasActivePeriod = activePeriodDoc != null && activePeriodDoc!!.status == com.example.model.firestore.PeriodDocStatus.ACTIVE.name

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp)
  ) {
    // 1. Header Greeting & Active Period
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              color = if (hasActivePeriod) EmeraldLight else Color(0xFFFEF2F2),
              shape = RoundedCornerShape(8.dp)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(
                  Icons.Outlined.CalendarToday,
                  contentDescription = null,
                  tint = if (hasActivePeriod) IslamicGreenPrimary else StatusAlpha,
                  modifier = Modifier.size(12.dp)
                )
                Text(
                  text = if (hasActivePeriod) activePeriodDoc!!.name else "Belum Ada Periode Aktif",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (hasActivePeriod) IslamicGreenDark else StatusAlpha
                )
              }
            }

            Surface(
              color = if (hasActivePeriod) Color(0xFFEFF6FF) else Color(0xFFFEF2F2),
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(
                text = if (hasActivePeriod) "KBM Aktif" else "Tidak Aktif",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (hasActivePeriod) Color(0xFF1D4ED8) else StatusAlpha,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(2.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Assalamu'alaikum,",
                fontSize = 14.sp,
                color = TextSecondary
              )
              Text(
                text = teacher.name,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
            }

            IconButton(
              onClick = onLogout,
              modifier = Modifier.testTag("btn_teacher_logout")
            ) {
              Icon(
                Icons.Default.Logout,
                contentDescription = "Keluar Akun",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
    }

    // 2. Operational Summary Cards (4 stats: Kelompok Saya, Siswa Saya, Setoran Hari Ini, Belum Tercatat)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          StatCard(
            title = "Kelompok Saya",
            value = "2",
            subtitle = "Tahsin 1A & 1B",
            icon = Icons.Outlined.Groups,
            modifier = Modifier
              .weight(1f)
              .testTag("stat_kelompok_saya"),
            onClick = onNavigateToGroups
          )
          StatCard(
            title = "Siswa Saya",
            value = "24",
            subtitle = "Total bimbingan",
            icon = Icons.Outlined.School,
            modifier = Modifier
              .weight(1f)
              .testTag("stat_siswa_saya"),
            onClick = onNavigateToStudents
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          StatCard(
            title = "Setoran Hari Ini",
            value = "18",
            subtitle = "Sudah disimak",
            icon = Icons.Default.CheckCircle,
            iconTint = StatusLanjut,
            iconBg = StatusLanjutBg,
            modifier = Modifier.weight(1f)
          )
          StatCard(
            title = "Belum Tercatat",
            value = "6",
            subtitle = "Perlu disimak",
            icon = Icons.Outlined.PendingActions,
            iconTint = StatusUlang,
            iconBg = StatusUlangBg,
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // 3. Primary CTA: "Mulai Setoran" (Visually prominent!)
    item {
      Surface(
        onClick = onNavigateToSetoran,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("btn_mulai_setoran")
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                colors = listOf(IslamicGreenPrimary, Color(0xFF15803D))
              )
            )
            .padding(18.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Default.MenuBook,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(24.dp)
                )
              }
              Column {
                Text(
                  text = "Mulai Setoran",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
                Text(
                  text = "Input cepat kehadiran & hasil tilawah",
                  fontSize = 12.sp,
                  color = Color.White.copy(alpha = 0.85f)
                )
              }
            }

            Icon(
              Icons.Default.ArrowForwardIos,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }
    }

    // 4. Progress Hari Ini (18 / 24 siswa sudah tercatat)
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
              text = "Progress Setoran Hari Ini",
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            Text(
              text = "Tahsin 1A",
              fontSize = 12.sp,
              color = TextSecondary,
              fontWeight = FontWeight.Medium
            )
          }

          ProgressBarCustom(completed = 18, total = 24)
        }
      }
    }

    // 5. Aktivitas Terbaru
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Aktivitas Terbaru",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Lihat Semua",
            fontSize = 12.sp,
            color = IslamicGreenPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onNavigateToStudents() }
          )
        }

        recentSetoran.forEach { record ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onNavigateToStudentDetail(record.studentId) },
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
                  text = record.studentName,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = if (record.learningType == com.example.model.LearningType.IQRA) {
                    "${record.iqraTahap} • Halaman ${record.iqraHalaman}"
                  } else {
                    "Al-Qur'an • Surah ${record.quranSurah}: ${record.quranAyatMulai}-${record.quranAyatAkhir}"
                  },
                  fontSize = 12.sp,
                  color = TextSecondary
                )
                Text(
                  text = record.timestamp,
                  fontSize = 11.sp,
                  color = TextMuted
                )
              }

              StatusBadge(
                text = record.hasil.label,
                statusType = record.hasil.name
              )
            }
          }
        }
      }
    }

    // 6. Materi Terbaru (Panduan IQRA, Video Tahsin, PDF Pembelajaran, Materi Qur'an)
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
            modifier = Modifier.clickable { onNavigateToMaterials() }
          )
        }

        materials.forEach { mat ->
          Card(
            modifier = Modifier.fillMaxWidth(),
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
                      MaterialType.VIDEO -> Color(0xFFFEE2E2)
                      MaterialType.PDF -> Color(0xFFEFF6FF)
                      else -> EmeraldLight
                    },
                    RoundedCornerShape(8.dp)
                  ),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = when (mat.type) {
                    MaterialType.VIDEO -> Icons.Default.PlayCircle
                    MaterialType.PDF -> Icons.Default.PictureAsPdf
                    MaterialType.LINK -> Icons.Default.Link
                    MaterialType.IQRA_GUIDE -> Icons.Default.MenuBook
                  },
                  contentDescription = null,
                  tint = when (mat.type) {
                    MaterialType.VIDEO -> Color(0xFFDC2626)
                    MaterialType.PDF -> Color(0xFF2563EB)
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
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(6.dp)
              ) {
                Text(
                  text = if (mat.type == MaterialType.PDF) "Lihat PDF" else "Buka",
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

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
