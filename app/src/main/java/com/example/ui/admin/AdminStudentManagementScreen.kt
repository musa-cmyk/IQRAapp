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
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*

@Composable
fun AdminStudentManagementScreen(
  modifier: Modifier = Modifier
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedClassFilter by remember { mutableStateOf("Semua") }
  var selectedStageFilter by remember { mutableStateOf("Semua") }

  val allStudents = DataProvider.students
  val filteredStudents = allStudents.filter { st ->
    val matchSearch = st.name.contains(searchQuery, ignoreCase = true) ||
      st.tutorName.contains(searchQuery, ignoreCase = true) ||
      st.groupName.contains(searchQuery, ignoreCase = true)
    val matchClass = if (selectedClassFilter == "Semua") true else st.className == selectedClassFilter
    val matchStage = if (selectedStageFilter == "Semua") true else st.currentStage.startsWith(selectedStageFilter)
    matchSearch && matchClass && matchStage
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
          Text(
            text = "Data Siswa & Kelas",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Master data seluruh santri & rombel",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }

        Surface(
          color = EmeraldLight,
          shape = RoundedCornerShape(8.dp)
        ) {
          Text(
            text = "${filteredStudents.size} Santri",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = IslamicGreenDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }
    }

    // Search Bar (#27)
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Cari nama santri, guru pembimbing, atau kelompok...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_search_student")
      )
    }

    // Filters: Kelas & Stage (#27)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf("Semua", "2A", "2B").forEach { cls ->
          val isSel = selectedClassFilter == cls
          FilterChip(
            selected = isSel,
            onClick = { selectedClassFilter = cls },
            label = { Text("Kelas: $cls", fontSize = 11.sp) }
          )
        }

        listOf("Semua", "IQRA 1", "IQRA 2", "IQRA 3", "Al-Qur'an").forEach { stg ->
          val isSel = selectedStageFilter == stg
          FilterChip(
            selected = isSel,
            onClick = { selectedStageFilter = stg },
            label = { Text(stg, fontSize = 11.sp) }
          )
        }
      }
    }

    // Student Master Table / Cards (#27)
    if (filteredStudents.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Data Siswa Tidak Ditemukan",
          description = "Tidak ada santri yang cocok dengan kriteria filter yang Anda terapkan."
        )
      }
    } else {
      items(filteredStudents) { student ->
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
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                StudentAvatar(name = student.name, size = 42.dp)
                Column {
                  Text(
                    text = student.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                  )
                  Text(
                    text = "Kelas ${student.className} • ${student.groupName}",
                    fontSize = 12.sp,
                    color = TextSecondary
                  )
                }
              }

              StatusBadge(
                text = student.lastStatus.label,
                statusType = student.lastStatus.name
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text("Progres Saat Ini:", fontSize = 11.sp, color = TextSecondary)
                Text(student.currentLevel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = IslamicGreenDark)
              }

              Column(horizontalAlignment = Alignment.End) {
                Text("Pembimbing:", fontSize = 11.sp, color = TextSecondary)
                Text(student.tutorName, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
              }
            }

            Surface(
              color = Color(0xFFF8FAF9),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Total Setoran: ${student.attendance.total}x",
                  fontSize = 11.sp,
                  color = TextSecondary
                )
                Text(
                  text = "Kehadiran: ${student.attendance.attendancePercentage}%",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = StatusHadir
                )
                Text(
                  text = "Update: ${student.lastDate}",
                  fontSize = 11.sp,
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
