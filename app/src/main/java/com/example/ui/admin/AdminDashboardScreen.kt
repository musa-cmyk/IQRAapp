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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.model.TeacherStatus
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminDashboardScreen(
  onNavigateToTeachers: () -> Unit,
  onNavigateToStudents: () -> Unit,
  onNavigateToPeriods: () -> Unit,
  onNavigateToReports: () -> Unit,
  onLogout: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val pendingTeachers = DataProvider.teachers.filter { it.status == TeacherStatus.PENDING }
  val recentLogs = DataProvider.auditLogs.take(5)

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
              Icon(Icons.Default.DateRange, contentDescription = null, tint = IslamicGreenPrimary, modifier = Modifier.size(14.dp))
              Text(
                text = DataProvider.currentPeriod.name,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenDark,
                maxLines = 1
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

    // Summary Cards Grid (8 stats: Guru Aktif, Guru Pending, Siswa Aktif, Kelompok Aktif, Total Setoran, Setoran Hari Ini, Report Card Final, Report Card Draft) (#24)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Guru Aktif",
            value = "14",
            subtitle = "Terverifikasi",
            icon = Icons.Default.School,
            modifier = Modifier.weight(1f),
            onClick = onNavigateToTeachers
          )
          StatCard(
            title = "Guru Pending",
            value = "${pendingTeachers.size}",
            subtitle = "Perlu verifikasi",
            icon = Icons.Default.PersonAdd,
            iconTint = StatusPending,
            iconBg = StatusUlangBg,
            modifier = Modifier.weight(1f),
            onClick = onNavigateToTeachers
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Siswa Aktif",
            value = "148",
            subtitle = "Santri terdaftar",
            icon = Icons.Default.Groups,
            modifier = Modifier.weight(1f),
            onClick = onNavigateToStudents
          )
          StatCard(
            title = "Kelompok Aktif",
            value = "12",
            subtitle = "Kelompok tahsin",
            icon = Icons.Default.FolderShared,
            modifier = Modifier.weight(1f)
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Total Setoran",
            value = "1,240",
            subtitle = "Semester ini",
            icon = Icons.Default.MenuBook,
            modifier = Modifier.weight(1f),
            onClick = onNavigateToReports
          )
          StatCard(
            title = "Setoran Hari Ini",
            value = "86",
            subtitle = "Input hari ini",
            icon = Icons.Default.CheckCircle,
            iconTint = StatusLanjut,
            iconBg = StatusLanjutBg,
            modifier = Modifier.weight(1f)
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Report Card Final",
            value = "92",
            subtitle = "Selesai dinilai",
            icon = Icons.Default.Verified,
            iconTint = StatusFinal,
            iconBg = StatusLanjutBg,
            modifier = Modifier.weight(1f)
          )
          StatCard(
            title = "Report Card Draft",
            value = "56",
            subtitle = "Menunggu finalisasi",
            icon = Icons.Default.EditNote,
            iconTint = StatusDraft,
            iconBg = StatusUlangBg,
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // Teacher Activity Chart (#24)
    item {
      SimpleBarChart(
        title = "Aktivitas Input Setoran Guru (7 Hari Terakhir)",
        data = listOf(
          "Sen" to 78,
          "Sel" to 82,
          "Rab" to 90,
          "Kam" to 84,
          "Jum" to 95,
          "Sab" to 68,
          "Min" to 86
        ),
        barColor = IslamicGreenPrimary
      )
    }

    // Student Progress Stage Breakdown (#24)
    item {
      ProgressStageBreakdown()
    }

    // Pending Teacher Registrations with "Lihat Detail" (#24, #25)
    if (pendingTeachers.isNotEmpty()) {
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
                modifier = Modifier.clickable { onNavigateToTeachers() }
              )
            }

            pendingTeachers.forEach { teacher ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(Color.White, RoundedCornerShape(8.dp))
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(teacher.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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

          recentLogs.forEach { log ->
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
                  text = "${log.actor} (${log.role}): ${log.action}",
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
