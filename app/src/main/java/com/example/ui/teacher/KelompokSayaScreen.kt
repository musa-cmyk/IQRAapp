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
import com.example.model.Group
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelompokSayaScreen(
  onNavigateToStudents: () -> Unit,
  modifier: Modifier = Modifier
) {
  val groups = DataProvider.groups
  val isPeriodClosed = DataProvider.currentPeriod.status == com.example.model.PeriodStatus.CLOSED
  var showCreateModal by remember { mutableStateOf(false) }
  var showAddStudentsModal by remember { mutableStateOf(false) }
  var selectedGroupForAdd by remember { mutableStateOf<Group?>(null) }

  // Create Group state
  var newGroupName by remember { mutableStateOf("") }
  var createGroupError by remember { mutableStateOf<String?>(null) }

  // Add Students state
  var studentSearchQuery by remember { mutableStateOf("") }
  val selectedStudentIds = remember { mutableStateListOf<String>() }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Header & +Buat Kelompok CTA (#8)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)) {
            Text(
              text = "Kelompok Saya",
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

          if (!isPeriodClosed) {
            Button(
              onClick = { showCreateModal = true },
              colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("btn_buat_kelompok")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Buat Kelompok", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          } else {
            Surface(
              color = Color(0xFFF1F5F9),
              shape = RoundedCornerShape(8.dp)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                Text("Periode Ditutup", fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }

      // Group Cards list
      if (groups.isEmpty()) {
        item {
          EmptyStateCard(
            title = "Anda belum memiliki Kelompok Tahsin.",
            description = "Buat kelompok belajar untuk mulai mengelola dan membimbing santri tilawah Anda.",
            actionLabel = "Buat Kelompok",
            onAction = { showCreateModal = true }
          )
        }
      } else {
        items(groups) { group ->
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
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(
                    text = group.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                  )
                  Text(
                    text = "${group.studentCount} santri aktif",
                    fontSize = 13.sp,
                    color = TextSecondary
                  )
                }

                StatusBadge(text = group.status, statusType = "ACTIVE")
              }

              Surface(
                color = Color(0xFFF8FAF9),
                shape = RoundedCornerShape(8.dp)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "Periode: ${group.period}",
                    fontSize = 11.sp,
                    color = TextSecondary
                  )
                  Text(
                    text = group.teacherName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = IslamicGreenDark
                  )
                }
              }

              Divider(color = BorderSubtle, thickness = 0.5.dp)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = onNavigateToStudents,
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = IslamicGreenPrimary),
                  border = BorderStroke(1.dp, IslamicGreenPrimary),
                  modifier = Modifier.weight(1f)
                ) {
                  Text("Lihat Kelompok", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                if (!isPeriodClosed) {
                  Button(
                    onClick = {
                      selectedGroupForAdd = group
                      selectedStudentIds.clear()
                      showAddStudentsModal = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLight, contentColor = IslamicGreenDark),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ Tambah Siswa", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                } else {
                  OutlinedButton(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Terkunci", fontSize = 12.sp)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Modal: Buat Kelompok (#9)
    if (showCreateModal) {
      AlertDialog(
        onDismissRequest = { showCreateModal = false },
        title = {
          Text("Buat Kelompok Baru", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = newGroupName,
              onValueChange = {
                newGroupName = it
                createGroupError = null
              },
              label = { Text("Nama Kelompok *") },
              placeholder = { Text("Contoh: Tahsin 1C") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = DataProvider.currentPeriod.name,
              onValueChange = {},
              readOnly = true,
              label = { Text("Periode Aktif (Otomatis)") },
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = DataProvider.loggedInTeacher.name,
              onValueChange = {},
              readOnly = true,
              label = { Text("Pembimbing (Otomatis)") },
              modifier = Modifier.fillMaxWidth()
            )

            if (createGroupError != null) {
              Text(
                text = createGroupError!!,
                color = StatusAlpha,
                fontSize = 12.sp
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (newGroupName.isBlank()) {
                createGroupError = "Nama kelompok tidak boleh kosong"
                return@Button
              }
              DataProvider.addGroup(newGroupName)
              newGroupName = ""
              showCreateModal = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
          ) {
            Text("Simpan Kelompok", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showCreateModal = false }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal / Screen: Tambah Siswa (#10)
    if (showAddStudentsModal && selectedGroupForAdd != null) {
      val available = DataProvider.availableStudents.filter {
        it.name.contains(studentSearchQuery, ignoreCase = true) ||
          it.className.contains(studentSearchQuery, ignoreCase = true)
      }

      AlertDialog(
        onDismissRequest = { showAddStudentsModal = false },
        title = {
          Column {
            Text("Tambah Siswa", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
              text = "Kelompok: ${selectedGroupForAdd!!.name}",
              fontSize = 12.sp,
              color = TextSecondary
            )
          }
        },
        text = {
          Column(
            modifier = Modifier.heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedTextField(
              value = studentSearchQuery,
              onValueChange = { studentSearchQuery = it },
              placeholder = { Text("Cari nama siswa...") },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              items(available) { student ->
                val isDisabled = student.hasAssignedTutor
                val isChecked = selectedStudentIds.contains(student.id)

                Surface(
                  onClick = {
                    if (!isDisabled) {
                      if (isChecked) selectedStudentIds.remove(student.id)
                      else selectedStudentIds.add(student.id)
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  color = if (isDisabled) Color(0xFFF1F5F9) else if (isChecked) EmeraldLight else Color.White,
                  border = BorderStroke(1.dp, if (isChecked) IslamicGreenPrimary else BorderSubtle),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Checkbox(
                      checked = isChecked,
                      onCheckedChange = {
                        if (!isDisabled) {
                          if (it) selectedStudentIds.add(student.id)
                          else selectedStudentIds.remove(student.id)
                        }
                      },
                      enabled = !isDisabled
                    )

                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = student.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDisabled) TextMuted else TextPrimary
                      )
                      Text(
                        text = "Kelas ${student.className}",
                        fontSize = 12.sp,
                        color = TextSecondary
                      )
                      if (isDisabled) {
                        Text(
                          text = "Sudah memiliki pembimbing (${student.tutorName})",
                          fontSize = 11.sp,
                          color = StatusUlang,
                          fontWeight = FontWeight.Medium
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              DataProvider.addStudentsToGroup(selectedGroupForAdd!!.id, selectedStudentIds.toList())
              showAddStudentsModal = false
            },
            enabled = selectedStudentIds.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            modifier = Modifier.testTag("btn_sticky_tambahkan_siswa")
          ) {
            Text(
              text = if (selectedStudentIds.isNotEmpty()) "Tambahkan ${selectedStudentIds.size} Siswa" else "Pilih Siswa",
              fontWeight = FontWeight.Bold
            )
          }
        },
        dismissButton = {
          TextButton(onClick = { showAddStudentsModal = false }) {
            Text("Batal")
          }
        }
      )
    }
  }
}
