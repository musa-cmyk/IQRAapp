package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminDashboardScreen(
  onNavigateToTeachers: () -> Unit,
  onNavigateToStudents: () -> Unit,
  onNavigateToPeriods: () -> Unit,
  onNavigateToReports: () -> Unit,
  onLogout: () -> Unit = {},
  viewModel: AdminDashboardViewModel = viewModel(),
  modifier: Modifier = Modifier
) {
  val uiState by viewModel.uiState.collectAsState()

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Header & Period Selector (#24)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
          Text(
            text = "Dashboard IQRAapp",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Monitoring KBM Qur'an Sekolah",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Surface(
            onClick = onNavigateToPeriods,
            color = EmeraldLight,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, EmeraldBorder)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                tint = IslamicGreenPrimary,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = uiState.activePeriod?.name ?: "Pilih Periode",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenDark,
                // Dibatasi agar judul di kiri tidak patah di tengah kata pada huruf besar.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 92.dp)
              )
            }
          }

          IconButton(
            onClick = onLogout,
            modifier = Modifier.testTag("btn_admin_logout")
          ) {
            Icon(
              Icons.Default.Logout,
              contentDescription = "Keluar Admin",
              tint = TextSecondary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }

    // Summary Cards Grid (8 real stats from Firestore)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Guru Aktif",
            value = "${uiState.activeTeachersCount}",
            subtitle = "Terverifikasi",
            icon = Icons.Default.School,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_guru_aktif"),
            onClick = onNavigateToTeachers
          )
          StatCard(
            title = "Guru Pending",
            value = "${uiState.pendingTeachersCount}",
            subtitle = if (uiState.pendingTeachersCount > 0) "Perlu verifikasi" else "Semua diverifikasi",
            icon = Icons.Default.PersonAdd,
            iconTint = if (uiState.pendingTeachersCount > 0) StatusPending else IslamicGreenPrimary,
            iconBg = if (uiState.pendingTeachersCount > 0) StatusUlangBg else EmeraldLight,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_guru_pending"),
            onClick = onNavigateToTeachers
          )
        }

        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Siswa Aktif",
            value = "${uiState.activeStudentsCount}",
            subtitle = "Siswa aktif terdaftar",
            icon = Icons.Default.Groups,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_siswa_aktif"),
            onClick = onNavigateToStudents
          )
          StatCard(
            title = "Kelompok Aktif",
            value = "${uiState.activeGroupsCount}",
            subtitle = "Kelompok tahsin aktif",
            icon = Icons.Default.FolderShared,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_kelompok_aktif")
          )
        }

        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Total Setoran",
            value = "${uiState.totalSetoranCount}",
            subtitle = "Periode berjalan",
            icon = Icons.Default.MenuBook,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_total_setoran"),
            onClick = onNavigateToReports
          )
          StatCard(
            title = "Setoran Hari Ini",
            value = "${uiState.todaySetoranCount}",
            subtitle = "Sudah disimak",
            icon = Icons.Default.CheckCircle,
            iconTint = StatusLanjut,
            iconBg = StatusLanjutBg,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_setoran_hari_ini")
          )
        }

        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Rapor Final",
            value = "${uiState.reportCardFinalCount}",
            subtitle = "Selesai difinalisasi",
            icon = Icons.Default.Checklist,
            iconTint = StatusHadir,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_rapor_final"),
            onClick = onNavigateToReports
          )
          StatCard(
            title = "Rapor Draf",
            value = "${uiState.reportCardDraftCount}",
            subtitle = "Perlu finalisasi guru",
            icon = Icons.Outlined.HourglassEmpty,
            iconTint = StatusPending,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_rapor_draft"),
            onClick = onNavigateToReports
          )
        }
      }
    }

    // Weekly Setoran Bar Chart from real Firestore records
    item {
      SimpleBarChart(
        title = "Aktivitas Tilawah 7 Hari Terakhir",
        data = uiState.weeklySetoranChart,
        barColor = IslamicGreenPrimary
      )
    }

    // Student Progress Stage Breakdown
    item {
      val stagesList = listOf(
        Triple("IQRA 1 - 2", (uiState.stageCounts["Iqra 1"] ?: 0) + (uiState.stageCounts["Iqra 2"] ?: 0), Color(0xFF38BDF8)),
        Triple("IQRA 3 - 4", (uiState.stageCounts["Iqra 3"] ?: 0) + (uiState.stageCounts["Iqra 4"] ?: 0), Color(0xFF34D399)),
        Triple("IQRA 5 - 6", (uiState.stageCounts["Iqra 5"] ?: 0) + (uiState.stageCounts["Iqra 6"] ?: 0), IslamicGreenPrimary),
        Triple("Al-Qur'an", uiState.stageCounts["Al-Qur'an"] ?: 0, EmeraldSecondary)
      )
      ProgressStageBreakdown(stages = stagesList)
    }

    // Pending Teacher Registrations with "Lihat Detail" (#24, #25)
    if (uiState.pendingTeachers.isNotEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
          border = BorderStroke(1.dp, Color(0xFFFDE68A))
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = StatusPending)
                Text(
                  text = "Pendaftaran Guru Menunggu Persetujuan",
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  color = TextPrimary
                )
              }

              Text(
                text = "Lihat Detail",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenPrimary,
                modifier = Modifier
                  .clickable { onNavigateToTeachers() }
                  .testTag("btn_lihat_detail_guru_pending")
              )
            }

            uiState.pendingTeachers.forEach { teacher ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color.White, RoundedCornerShape(8.dp))
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(teacher.name.ifBlank { "Guru Baru" }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                  Text(teacher.email, fontSize = 11.sp, color = TextSecondary)
                }

                StatusBadge(text = "PENDING", statusType = "PENDING")
              }
            }
          }
        }
      }
    }

    // Recent Activities Stream (#24)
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
            text = "Aktivitas & Log Terkini",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )

          if (uiState.recentLogs.isEmpty()) {
            Text(
              text = "Belum ada aktivitas tercatat pada sistem.",
              fontSize = 12.sp,
              color = TextMuted
            )
          } else {
            uiState.recentLogs.forEach { log ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .background(IslamicGreenPrimary, RoundedCornerShape(4.dp))
                )

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${log.role.uppercase()}: ${log.action}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                  )
                  Text(
                    text = log.details,
                    fontSize = 11.sp,
                    color = TextSecondary
                  )
                }

                Text(
                  text = log.timestamp.split("•").lastOrNull()?.trim() ?: "",
                  fontSize = 10.sp,
                  color = TextMuted
                )
              }
            }
          }
        }
      }
    }
  }
}
