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
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminReportScreen(
  onNavigateToPdfPreview: () -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedTab by remember { mutableStateOf("Overview") }
  val students = DataProvider.students
  val teachers = DataProvider.teachers

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Header & Export PDF CTA (#31, #34)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
          Text(
            text = "Laporan Rekapitulasi",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "${DataProvider.currentPeriod.name}",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }

        Button(
          onClick = onNavigateToPdfPreview,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("btn_export_pdf_report")
        ) {
          Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Cetak PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    }

    // Summary Section: Guru, Siswa, Kelompok, Total Setoran, Total Attendance (#31)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Total Guru",
            value = "14",
            subtitle = "Pengajar aktif",
            icon = Icons.Default.School,
            modifier = Modifier.weight(1f)
          )
          StatCard(
            title = "Total Siswa",
            value = "${students.size}",
            subtitle = "Santri terdaftar",
            icon = Icons.Default.Groups,
            modifier = Modifier.weight(1f)
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Kelompok Tahsin",
            value = "12",
            subtitle = "Rombongan belajar",
            icon = Icons.Default.FolderShared,
            modifier = Modifier.weight(1f)
          )
          StatCard(
            title = "Total Setoran",
            value = "1,240",
            subtitle = "Tilawah tercatat",
            icon = Icons.Default.MenuBook,
            iconTint = IslamicGreenPrimary,
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // Tabs: Overview, Guru, Siswa, Kehadiran, Report Card (#31)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        listOf("Overview", "Guru", "Siswa", "Kehadiran").forEach { tab ->
          val isSel = selectedTab == tab
          Box(
            modifier = Modifier
              .weight(1f)
              .height(36.dp)
              .background(if (isSel) IslamicGreenPrimary else Color.Transparent, RoundedCornerShape(8.dp))
              .clickable { selectedTab = tab }
              .testTag("tab_report_${tab.lowercase()}"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = tab,
              fontSize = 12.sp,
              fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
              color = if (isSel) Color.White else TextSecondary
            )
          }
        }
      }
    }

    // Tab Content
    when (selectedTab) {
      "Overview" -> {
        item {
          SimpleBarChart(
            title = "Aktivitas Tilawah Mingguan",
            data = listOf("Pekan 1" to 280, "Pekan 2" to 310, "Pekan 3" to 325, "Pekan 4" to 325)
          )
        }
        item {
          ProgressStageBreakdown()
        }
      }

      "Guru" -> {
        // Teacher Activity Report (#32): No ranking! Just activity monitoring
        item {
          Text(
            text = "Laporan Aktivitas Guru Pengajar",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }

        items(teachers.take(3)) { teacher ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(teacher.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                StatusBadge(text = teacher.status.name, statusType = teacher.status.name)
              }
              Text("Kelompok: ${teacher.groupNames.joinToString(", ")}", fontSize = 12.sp, color = TextSecondary)

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Santri Bimbingan: ${teacher.totalStudents}", fontSize = 12.sp)
                Text("Total Setoran: ${teacher.totalSetoran}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IslamicGreenDark)
                Text("Hari Mengajar: ${teacher.activeTeachingDays} hari", fontSize = 12.sp)
              }
            }
          }
        }
      }

      "Siswa" -> {
        // Student Development Report (#33)
        item {
          Text(
            text = "Laporan Progres Belajar Santri",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }

        item {
          StudentDevelopmentLineChart(
            title = "Tren Perkembangan Tilawah Santri",
            points = listOf("10 Sep" to 14, "12 Sep" to 15, "15 Sep" to 16, "18 Sep" to 17, "20 Sep" to 18)
          )
        }

        items(students) { student ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(student.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Kelas ${student.className} • ${student.groupName}", fontSize = 11.sp, color = TextSecondary)
                Text(student.currentLevel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IslamicGreenDark)
              }

              Column(horizontalAlignment = Alignment.End) {
                Text("Kehadiran: ${student.attendance.attendancePercentage}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
                Text("Setoran: ${student.attendance.total}x", fontSize = 11.sp, color = TextSecondary)
                StatusBadge(text = student.lastStatus.label, statusType = student.lastStatus.name)
              }
            }
          }
        }
      }

      "Kehadiran" -> {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("Distribusi Kehadiran Seluruh Santri", fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Hadir", fontSize = 12.sp, color = TextSecondary)
                  Text("92%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Izin", fontSize = 12.sp, color = TextSecondary)
                  Text("4%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusIzin)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Sakit", fontSize = 12.sp, color = TextSecondary)
                  Text("3%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusSakit)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Alpha", fontSize = 12.sp, color = TextSecondary)
                  Text("1%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusAlpha)
                }
              }
            }
          }
        }
      }
    }
  }
}
