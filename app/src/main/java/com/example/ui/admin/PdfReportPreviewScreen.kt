package com.example.ui.admin

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.license.LicenseStatus
import com.example.data.report.PdfReportGenerator
import com.example.data.report.PeriodReportData
import com.example.ui.components.ProgressStageBreakdown
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfReportPreviewScreen(
  periodId: String,
  onBack: () -> Unit,
  viewModel: AdminReportViewModel = viewModel(),
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val uiState by viewModel.uiState.collectAsState()

  // Ensure the requested period is selected
  LaunchedEffect(periodId) {
    if (periodId.isNotEmpty()) {
      val found = uiState.periods.find { it.id == periodId }
      if (found != null) {
        viewModel.selectPeriod(found)
      }
    }
  }

  val reportData = remember(uiState) {
    uiState.toPeriodReportData(adminName = "Administrator IQRA")
  }

  var isGeneratingPdf by remember { mutableStateOf(false) }
  var generatedPdfFile by remember { mutableStateOf<File?>(null) }
  var exportMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFFE2E8F0)) // Canvas background mimicking PDF reader
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = 88.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // PDF Toolbar
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            IconButton(onClick = onBack) {
              Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
            }
            Text(
              text = "PDF Preview — Laporan Resmi",
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              color = TextPrimary
            )
          }

          Surface(
            color = Color.White,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Text(
              text = "Halaman 1 / 2",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      // Success / Error Notice Banner
      if (exportMessage != null) {
        item {
          Surface(
            color = EmeraldLight,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, EmeraldBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenDark, modifier = Modifier.size(16.dp))
              Text(
                text = exportMessage!!,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslamicGreenDark,
                modifier = Modifier.weight(1f)
              )
              IconButton(onClick = { exportMessage = null }, modifier = Modifier.size(16.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = IslamicGreenDark, modifier = Modifier.size(12.dp))
              }
            }
          }
        }
      }

      // Printable Document Paper (White sheet style)
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(4.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            // Kop Surat / Header
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "SEKOLAH ISLAM TERPADU IQRA",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = IslamicGreenDark,
                letterSpacing = 1.sp
              )
              Text(
                text = "UNIT PENDIDIKAN AL-QUR'AN & METODE IQRA TERPADU",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "Jl. Pendidikan Islam No. 12, Kompleks Bina Insani • Telp: (021) 7890123",
                fontSize = 10.sp,
                color = TextSecondary
              )
              Spacer(modifier = Modifier.height(8.dp))
              Divider(thickness = 2.dp, color = IslamicGreenDark)
              Divider(thickness = 0.5.dp, color = IslamicGreenDark, modifier = Modifier.padding(top = 2.dp))
            }

            // Document Title & Metadata
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "LAPORAN REKAPITULASI HASIL PEMBELAJARAN TILAWAH",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
              )
              Text(
                text = "Periode: ${reportData.periodName} (${reportData.periodStatus}) • Tahun Ajaran ${reportData.academicYear}",
                fontSize = 11.sp,
                color = TextSecondary
              )
              Text(
                text = "Snapshot: ${reportData.periodId} • Versi: ${reportData.reportVersion} • Dibuat: ${reportData.generatedAt}",
                fontSize = 10.sp,
                color = TextMuted
              )
            }

            // Executive Summary Table from real period data
            Surface(
              shape = RoundedCornerShape(4.dp),
              border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
              color = Color(0xFFF8FAFC),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("RINGKASAN EKSEKUTIF KBM:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IslamicGreenDark)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Total Tenaga Pendidik (Guru):", fontSize = 11.sp)
                  Text("${reportData.totalTeachers} Ustadz/Ustadzah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Total Kelompok Belajar:", fontSize = 11.sp)
                  Text("${reportData.totalGroups} Rombongan Belajar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Total Siswa Binaan:", fontSize = 11.sp)
                  Text("${reportData.totalStudents} Siswa", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Total Sesi Setoran Tilawah:", fontSize = 11.sp)
                  Text("${reportData.totalSetoran} Sesi Tilawah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Tingkat Rata-rata Kehadiran:", fontSize = 11.sp)
                  Text(
                    "${reportData.hadirPercentage}% (H:${reportData.attendanceHadir}, I:${reportData.attendanceIzin}, S:${reportData.attendanceSakit}, A:${reportData.attendanceAlpha})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = StatusHadir
                  )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Status Rapor Siswa:", fontSize = 11.sp)
                  Text(
                    "FINAL: ${reportData.reportCardFinal} | DRAFT: ${reportData.reportCardDraft}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = IslamicGreenDark
                  )
                }
              }
            }

            // Distribution Graph inside PDF
            Text("Distribusi Jenjang Tilawah Siswa:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            val stagesList = listOf(
              Triple("IQRA 1 - 2", (reportData.stageCounts["Iqra 1"] ?: 0) + (reportData.stageCounts["Iqra 2"] ?: 0), Color(0xFF38BDF8)),
              Triple("IQRA 3 - 4", (reportData.stageCounts["Iqra 3"] ?: 0) + (reportData.stageCounts["Iqra 4"] ?: 0), Color(0xFF34D399)),
              Triple("IQRA 5 - 6", (reportData.stageCounts["Iqra 5"] ?: 0) + (reportData.stageCounts["Iqra 6"] ?: 0), IslamicGreenPrimary),
              Triple("Al-Qur'an", reportData.stageCounts["Al-Qur'an"] ?: 0, EmeraldSecondary)
            )
            ProgressStageBreakdown(stages = stagesList)

            // Teacher Activity Table
            Text("Laporan Aktivitas Guru Pengajar:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (reportData.teacherActivities.isEmpty()) {
              Text("Belum ada aktivitas guru pada periode ini.", fontSize = 11.sp, color = TextMuted)
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                reportData.teacherActivities.take(5).forEach { t ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(Color(0xFFF8FAFC), RoundedCornerShape(4.dp))
                      .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(t.teacherName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("Kelompok: ${t.groupNames.joinToString(", ").take(16).ifEmpty { "-" }}", fontSize = 11.sp, color = TextSecondary)
                    Text("${t.totalSetoran} setoran", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IslamicGreenDark)
                    Text("${t.activeTeachingDays} hari", fontSize = 11.sp, color = TextMuted)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Signature Block
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Mengetahui,", fontSize = 11.sp, color = TextSecondary)
                Text("Kepala Sekolah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(48.dp))
                Text(
                  "Dr. H. M. Ridwan, M.Pd.",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                )
                Text("NIP. 197804152003121002", fontSize = 10.sp, color = TextMuted)
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(reportData.generatedAt.split("•").firstOrNull()?.trim() ?: "Jakarta", fontSize = 11.sp, color = TextSecondary)
                Text("Koordinator Tahsin & Qur'an", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(48.dp))
                Text(
                  "Ustadz Ahmad Fauzi, S.Pd.I",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                )
                Text("NIP. 198509122010011005", fontSize = 10.sp, color = TextMuted)
              }
            }
          }
        }
      }
    }

    // Sticky Bottom Actions: Generate, Share, Open PDF
    Surface(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth(),
      color = Color.White,
      shadowElevation = 8.dp,
      border = BorderStroke(1.dp, BorderSubtle)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onBack,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("Kembali")
        }

        // Real PDF Generation & Share CTA
        val isLicenseSuspended by LicenseStatus.isSuspended.collectAsState()
        Button(
          onClick = {
            if (isLicenseSuspended) {
              exportMessage = LicenseStatus.SUSPENDED_MESSAGE
              Toast.makeText(context, LicenseStatus.SUSPENDED_MESSAGE, Toast.LENGTH_LONG).show()
            } else coroutineScope.launch {
              isGeneratingPdf = true
              try {
                val file = withContext(Dispatchers.IO) {
                  PdfReportGenerator.generatePdf(context, reportData)
                }
                generatedPdfFile = file
                exportMessage = "PDF resmi berhasil dibuat: ${file.name}"
                PdfReportGenerator.sharePdf(context, file)
              } catch (e: Exception) {
                exportMessage = "Gagal mencetak dokumen PDF: ${e.localizedMessage ?: "Terjadi kesalahan sistem"}"
                Toast.makeText(context, exportMessage, Toast.LENGTH_LONG).show()
              } finally {
                isGeneratingPdf = false
              }
            }
          },
          enabled = !isGeneratingPdf,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1.8f)
            .testTag("btn_download_pdf")
        ) {
          if (isGeneratingPdf) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Memproses PDF...", fontSize = 12.sp)
          } else {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (generatedPdfFile != null) "Bagikan PDF Resmi" else "Cetak & Bagikan PDF",
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp
            )
          }
        }
      }
    }
  }
}
