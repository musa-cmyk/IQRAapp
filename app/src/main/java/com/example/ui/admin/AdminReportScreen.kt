package com.example.ui.admin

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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminReportScreen(
  onNavigateToPdfPreview: (String) -> Unit,
  viewModel: AdminReportViewModel = viewModel(),
  modifier: Modifier = Modifier
) {
  val uiState by viewModel.uiState.collectAsState()
  var showPeriodDropdown by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Header & Period Selector & Export PDF CTA
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
              text = "${uiState.selectedPeriod?.name ?: "Pilih Periode"} (${uiState.selectedPeriod?.academicYear ?: "-"})",
              fontSize = 12.sp,
              color = TextSecondary
            )
          }

          Button(
            onClick = {
              val pid = uiState.selectedPeriod?.id ?: ""
              onNavigateToPdfPreview(pid)
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("btn_export_pdf_report")
          ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Cetak PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }

        // Period Selection Chips (Active & Closed support)
        if (uiState.periods.isNotEmpty()) {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(uiState.periods) { period ->
              val isSel = uiState.selectedPeriod?.id == period.id
              FilterChip(
                selected = isSel,
                onClick = { viewModel.selectPeriod(period) },
                label = {
                  Text(
                    text = "${period.name} (${period.status})",
                    fontSize = 11.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                  )
                },
                leadingIcon = {
                  if (period.status == "ACTIVE") {
                    Icon(
                      Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = IslamicGreenPrimary,
                      modifier = Modifier.size(12.dp)
                    )
                  }
                },
                modifier = Modifier.testTag("chip_period_${period.id}")
              )
            }
          }
        }
      }
    }

    // Summary Section: Guru, Siswa, Kelompok, Total Setoran
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Total Guru",
            value = "${uiState.totalTeachers}",
            subtitle = "Pengajar terlibat",
            icon = Icons.Default.School,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_report_guru")
          )
          StatCard(
            title = "Total Siswa",
            value = "${uiState.totalStudents}",
            subtitle = "Siswa aktif terdaftar",
            icon = Icons.Default.Groups,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_report_siswa")
          )
        }

        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = "Kelompok Tahsin",
            value = "${uiState.totalGroups}",
            subtitle = "Rombongan belajar",
            icon = Icons.Default.FolderShared,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_report_kelompok")
          )
          StatCard(
            title = "Total Setoran",
            value = "${uiState.totalSetoran}",
            subtitle = "Tilawah tercatat",
            icon = Icons.Default.MenuBook,
            iconTint = IslamicGreenPrimary,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("stat_report_setoran")
          )
        }
      }
    }

    // Tabs: Overview, Guru, Siswa, Kehadiran
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        listOf("Overview", "Guru", "Siswa", "Kehadiran").forEach { tab ->
          val isSel = uiState.selectedTab == tab
          Box(
            modifier = Modifier
              .weight(1f)
              .height(36.dp)
              .background(if (isSel) IslamicGreenPrimary else Color.Transparent, RoundedCornerShape(8.dp))
              .clickable { viewModel.selectTab(tab) }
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
    when (uiState.selectedTab) {
      "Overview" -> {
        item {
          SimpleBarChart(
            title = "Aktivitas Tilawah Berkala",
            data = uiState.weeklyTrend,
            barColor = IslamicGreenPrimary
          )
        }
        item {
          val stagesList = listOf(
            Triple("IQRA 1 - 2", (uiState.stageCounts["Iqra 1"] ?: 0) + (uiState.stageCounts["Iqra 2"] ?: 0), Color(0xFF38BDF8)),
            Triple("IQRA 3 - 4", (uiState.stageCounts["Iqra 3"] ?: 0) + (uiState.stageCounts["Iqra 4"] ?: 0), Color(0xFF34D399)),
            Triple("IQRA 5 - 6", (uiState.stageCounts["Iqra 5"] ?: 0) + (uiState.stageCounts["Iqra 6"] ?: 0), IslamicGreenPrimary),
            Triple("Al-Qur'an", uiState.stageCounts["Al-Qur'an"] ?: 0, EmeraldSecondary)
          )
          ProgressStageBreakdown(stages = stagesList)
        }
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Status Rapor KBM Siswa", fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rapor FINAL (Selesai):", fontSize = 12.sp, color = TextSecondary)
                Text("${uiState.reportCardFinal} siswa", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rapor DRAFT (Belum Final):", fontSize = 12.sp, color = TextSecondary)
                Text("${uiState.reportCardDraft} siswa", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusPending)
              }
            }
          }
        }
      }

      "Guru" -> {
        // Teacher Activity Report (#32): No ranking! Just descriptive activity monitoring
        item {
          Text(
            text = "Laporan Aktivitas Guru Pengajar (Deskriptif)",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }

        if (uiState.teacherActivities.isEmpty()) {
          item {
            EmptyStateCard(
              title = "Belum Ada Aktivitas Guru",
              description = "Belum ada pengajar yang tercatat mengajar atau membimbing pada periode ini."
            )
          }
        } else {
          items(uiState.teacherActivities) { teacher ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = AppSurface),
              border = BorderStroke(1.dp, BorderSubtle)
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(teacher.teacherName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                  Surface(
                    color = EmeraldLight,
                    shape = RoundedCornerShape(4.dp)
                  ) {
                    Text(
                      text = "${teacher.activeTeachingDays} hari aktif",
                      fontSize = 11.sp,
                      color = IslamicGreenDark,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = "Kelompok: ${teacher.groupNames.joinToString(", ").ifEmpty { "-" }}",
                  fontSize = 12.sp,
                  color = TextSecondary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Siswa Bimbingan: ${teacher.assignedStudentsCount}", fontSize = 12.sp)
                  Text(
                    text = "Total Setoran: ${teacher.totalSetoran}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IslamicGreenDark
                  )
                }
              }
            }
          }
        }
      }

      "Siswa" -> {
        // Student Development Report (#33)
        item {
          Text(
            text = "Laporan Progres Belajar Siswa",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }

        if (uiState.studentProgresses.isEmpty()) {
          item {
            EmptyStateCard(
              title = "Belum Ada Siswa",
              description = "Tidak ada siswa terdaftar pada periode yang dipilih."
            )
          }
        } else {
          items(uiState.studentProgresses) { student ->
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
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(student.studentName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                  Text("Kelas ${student.className} • ${student.groupName}", fontSize = 11.sp, color = TextSecondary)
                  Text(
                    text = student.latestStage,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IslamicGreenDark
                  )
                }

                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "Kehadiran: ${student.attendancePercentage}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = StatusHadir
                  )
                  Text("Setoran: ${student.totalSetoran}x", fontSize = 11.sp, color = TextSecondary)
                  val statusLabel = student.reportCardStatus ?: student.latestResult ?: "AKTIF"
                  StatusBadge(text = statusLabel, statusType = statusLabel)
                }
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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("Distribusi Kehadiran Seluruh Siswa", fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Hadir", fontSize = 12.sp, color = TextSecondary)
                  Text("${uiState.hadirPercentage}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
                  Text("(${uiState.attendanceHadir})", fontSize = 11.sp, color = TextMuted)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Izin", fontSize = 12.sp, color = TextSecondary)
                  Text("${uiState.izinPercentage}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusIzin)
                  Text("(${uiState.attendanceIzin})", fontSize = 11.sp, color = TextMuted)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Sakit", fontSize = 12.sp, color = TextSecondary)
                  Text("${uiState.sakitPercentage}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusSakit)
                  Text("(${uiState.attendanceSakit})", fontSize = 11.sp, color = TextMuted)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text("Alpha", fontSize = 12.sp, color = TextSecondary)
                  Text("${uiState.alphaPercentage}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = StatusAlpha)
                  Text("(${uiState.attendanceAlpha})", fontSize = 11.sp, color = TextMuted)
                }
              }
            }
          }
        }
      }
    }
  }
}
