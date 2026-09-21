package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.ui.components.ProgressStageBreakdown
import com.example.ui.components.StudentDevelopmentLineChart
import com.example.ui.theme.*

@Composable
fun PdfReportPreviewScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  var isDownloaded by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFFE2E8F0)) // Canvas background mimicking PDF reader
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = 80.dp),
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
              text = "Halaman 1 / 3",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }

      // Printable Document Paper (White sheet style #34)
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
            // Kop Surat / Header (#34)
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

            // Document Title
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
                text = "Periode: ${DataProvider.currentPeriod.name} • Tahun Ajaran ${DataProvider.currentPeriod.academicYear}",
                fontSize = 11.sp,
                color = TextSecondary
              )
            }

            // Executive Summary Table (#34)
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
                  Text("14 Ustadz/Ustadzah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Total Santri Binaan:", fontSize = 11.sp)
                  Text("${DataProvider.students.size} Santri", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Total Kegiatan Setoran:", fontSize = 11.sp)
                  Text("1,240 Sesi Tilawah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Tingkat Rata-rata Kehadiran:", fontSize = 11.sp)
                  Text("94.2%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusHadir)
                }
              }
            }

            // Distribution Graph inside PDF
            Text("Distribusi Jenjang Tilawah Santri:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            ProgressStageBreakdown()

            // Timeline Trend inside PDF
            StudentDevelopmentLineChart(
              title = "Kurva Tren Kelancaran Santri Semester Ini",
              points = listOf("Juli" to 14, "Agust" to 15, "Sept" to 17, "Okt" to 18)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Signature Block (#34)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Mengetahui,", fontSize = 11.sp, color = TextSecondary)
                Text("Kepala Sekolah", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(48.dp))
                Text("Dr. H. M. Ridwan, M.Pd.", fontSize = 11.sp, fontWeight = FontWeight.Bold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                Text("NIP. 197804152003121002", fontSize = 10.sp, color = TextMuted)
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Jakarta, 20 September 2026", fontSize = 11.sp, color = TextSecondary)
                Text("Koordinator Tahsin & Qur'an", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(48.dp))
                Text("Ustadz Ahmad Fauzi, S.Pd.I", fontSize = 11.sp, fontWeight = FontWeight.Bold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
                Text("NIP. 198509122010011005", fontSize = 10.sp, color = TextMuted)
              }
            }
          }
        }
      }
    }

    // Floating / Sticky Bottom Action: Download PDF (#34)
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

        Button(
          onClick = { isDownloaded = true },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1.5f)
            .testTag("btn_download_pdf")
        ) {
          Icon(Icons.Default.Download, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isDownloaded) "Tersimpan di Unduhan" else "Download PDF Resmi",
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}
