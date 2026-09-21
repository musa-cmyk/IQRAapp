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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.model.ResultStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*

@Composable
fun SiswaSayaScreen(
  onNavigateToStudentDetail: (String) -> Unit,
  onNavigateToSetoran: () -> Unit,
  modifier: Modifier = Modifier
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedClassFilter by remember { mutableStateOf("Semua") }

  val myStudents = DataProvider.students
  val filteredStudents = myStudents.filter { st ->
    val matchSearch = st.name.contains(searchQuery, ignoreCase = true) ||
      st.className.contains(searchQuery, ignoreCase = true) ||
      st.currentStage.contains(searchQuery, ignoreCase = true)
    val matchClass = if (selectedClassFilter == "Semua") true else st.className == selectedClassFilter
    matchSearch && matchClass
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header & Total Count
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
          Text(
            text = "Siswa Saya",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "${myStudents.size} santri aktif dalam bimbingan",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }

        Surface(
          color = EmeraldLight,
          shape = RoundedCornerShape(8.dp)
        ) {
          Text(
            text = "${DataProvider.currentPeriod.name.take(10)}...",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = IslamicGreenDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }
    }

    // Search Bar (#11)
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Cari nama siswa atau tahapan...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Clear, contentDescription = null)
            }
          }
        },
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_search_siswa")
      )
    }

    // Class Filter Chips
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
            label = { Text(cls, fontSize = 12.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = IslamicGreenPrimary,
              selectedLabelColor = Color.White
            )
          )
        }
      }
    }

    // Student List Cards (#11)
    if (filteredStudents.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Belum ada siswa yang sesuai",
          description = "Coba gunakan kata kunci pencarian lain atau pilih filter kelas yang berbeda."
        )
      }
    } else {
      items(filteredStudents) { student ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToStudentDetail(student.id) }
            .testTag("student_card_${student.id}"),
          shape = RoundedCornerShape(14.dp),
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
            StudentAvatar(name = student.name, size = 48.dp)

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = student.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "${student.className} • ${student.groupName}",
                fontSize = 12.sp,
                color = TextSecondary
              )

              Spacer(modifier = Modifier.height(4.dp))

              Text(
                text = student.currentLevel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslamicGreenDark
              )

              Text(
                text = "Terakhir: ${student.lastDate}",
                fontSize = 11.sp,
                color = TextMuted
              )
            }

            Column(
              horizontalAlignment = Alignment.End,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              StatusBadge(
                text = student.lastStatus.label,
                statusType = student.lastStatus.name
              )

              Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}
