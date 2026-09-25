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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.firestore.GroupDocument
import com.example.ui.common.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@Composable
fun KelompokSayaScreen(
  onNavigateToStudents: () -> Unit,
  modifier: Modifier = Modifier,
  teacherUid: String? = null,
  viewModel: TeacherGroupViewModel = viewModel(key = teacherUid ?: "teacher_groups")
) {
  val activePeriodState by viewModel.activePeriodState.collectAsState()
  val groupsState by viewModel.groupsState.collectAsState()
  val availableStudentsState by viewModel.availableStudentsState.collectAsState()
  val actionMessage by viewModel.actionMessage.collectAsState()
  val errorMessage by viewModel.errorMessage.collectAsState()

  var showCreateModal by remember { mutableStateOf(false) }
  var showAddStudentsModal by remember { mutableStateOf(false) }
  var selectedGroupForAdd by remember { mutableStateOf<GroupDocument?>(null) }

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
      // 1. Header
      item {
        val periodName = when (val p = activePeriodState) {
          is UiState.Success -> p.data?.name ?: "Periode Aktif"
          is UiState.Empty -> "Tidak Ada Periode Aktif"
          is UiState.Error -> "Gagal memuat periode"
          is UiState.Loading -> "Memeriksa periode..."
        }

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
              text = periodName,
              fontSize = 12.sp,
              color = TextSecondary
            )
          }

          if (activePeriodState is UiState.Success) {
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
          }
        }
      }

      // Success notification toast
      if (actionMessage != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldLight),
            border = BorderStroke(1.dp, EmeraldBorder)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenPrimary)
                Text(
                  text = actionMessage!!,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = IslamicGreenDark
                )
              }
              IconButton(
                onClick = { viewModel.clearMessages() },
                modifier = Modifier.size(24.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = IslamicGreenDark, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Error notification toast
      if (errorMessage != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
            border = BorderStroke(1.dp, Color(0xFFFECACA))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = StatusAlpha)
                Text(
                  text = errorMessage!!,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = StatusAlpha
                )
              }
              IconButton(
                onClick = { viewModel.clearMessages() },
                modifier = Modifier.size(24.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = StatusAlpha, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Active period check
      when (val pState = activePeriodState) {
        is UiState.Loading -> {
          item {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(color = IslamicGreenPrimary)
            }
          }
        }
        is UiState.Empty -> {
          item {
            EmptyStateCard(
              title = "Belum Ada Periode Aktif",
              description = "Saat ini belum ada periode KBM yang dibuka oleh Admin. Pembuatan kelompok dan bimbingan akan aktif setelah Admin mengaktifkan periode."
            )
          }
        }
        is UiState.Error -> {
          item {
            EmptyStateCard(
              title = "Gagal Memeriksa Periode",
              description = pState.message
            )
          }
        }
        is UiState.Success -> {
          // Display Groups based on groupsState
          when (val gState = groupsState) {
            is UiState.Loading -> {
              item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(color = IslamicGreenPrimary)
                }
              }
            }
            is UiState.Empty -> {
              item {
                EmptyStateCard(
                  title = "Belum ada kelompok.",
                  description = "Buat kelompok belajar untuk mulai mengelola dan membimbing siswa tilawah Anda pada periode ini.",
                  actionLabel = "Buat Kelompok",
                  onAction = { showCreateModal = true }
                )
              }
            }
            is UiState.Error -> {
              item {
                EmptyStateCard(
                  title = "Gagal Memuat Kelompok",
                  description = gState.message
                )
              }
            }
            is UiState.Success -> {
              items(gState.data) { itemUi ->
                val group = itemUi.group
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
                          text = "${itemUi.studentCount} siswa aktif",
                          fontSize = 13.sp,
                          color = TextSecondary
                        )
                      }

                      StatusBadge(text = group.status, statusType = group.status)
                    }

                    HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)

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
                        Text("Lihat Siswa", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                      }

                      Button(
                        onClick = {
                          selectedGroupForAdd = group
                          selectedStudentIds.clear()
                          studentSearchQuery = ""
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
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Modal: Buat Kelompok
    if (showCreateModal) {
      val activePeriodName = (activePeriodState as? UiState.Success)?.data?.name ?: ""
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
              placeholder = { Text("Contoh: Tahsin 1A, Tilawah Sore") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = activePeriodName,
              onValueChange = {},
              readOnly = true,
              label = { Text("Periode Aktif (Otomatis)") },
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
              if (newGroupName.trim().isBlank()) {
                createGroupError = "Nama kelompok tidak boleh kosong"
                return@Button
              }
              viewModel.createGroup(newGroupName.trim()) { success ->
                if (success) {
                  newGroupName = ""
                  showCreateModal = false
                }
              }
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

    // Modal: Tambah Siswa ke Kelompok
    if (showAddStudentsModal && selectedGroupForAdd != null) {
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
              placeholder = { Text("Cari nama siswa atau kelas...") },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            when (val studState = availableStudentsState) {
              is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(color = IslamicGreenPrimary)
                }
              }
              is UiState.Empty -> {
                Text(
                  text = "Belum ada data siswa aktif.",
                  fontSize = 13.sp,
                  color = TextSecondary,
                  modifier = Modifier.padding(16.dp)
                )
              }
              is UiState.Error -> {
                Text(
                  text = studState.message,
                  fontSize = 13.sp,
                  color = StatusAlpha,
                  modifier = Modifier.padding(16.dp)
                )
              }
              is UiState.Success -> {
                val filtered = studState.data.filter {
                  it.student.name.contains(studentSearchQuery, ignoreCase = true) ||
                    it.student.className.contains(studentSearchQuery, ignoreCase = true)
                }

                if (filtered.isEmpty()) {
                  Text(
                    text = "Tidak ada siswa yang sesuai pencarian.",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp)
                  )
                } else {
                  LazyColumn(
                    modifier = Modifier
                      .fillMaxWidth()
                      .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    items(filtered) { item ->
                      val isDisabled = item.isAssignedInPeriod
                      val isChecked = selectedStudentIds.contains(item.student.id)

                      Surface(
                        onClick = {
                          if (!isDisabled) {
                            if (isChecked) selectedStudentIds.remove(item.student.id)
                            else selectedStudentIds.add(item.student.id)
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
                                if (it) selectedStudentIds.add(item.student.id)
                                else selectedStudentIds.remove(item.student.id)
                              }
                            },
                            enabled = !isDisabled
                          )

                          Column(modifier = Modifier.weight(1f)) {
                            Text(
                              text = item.student.name,
                              fontSize = 14.sp,
                              fontWeight = FontWeight.SemiBold,
                              color = if (isDisabled) TextMuted else TextPrimary
                            )
                            Text(
                              text = "Kelas ${item.student.className}",
                              fontSize = 12.sp,
                              color = TextSecondary
                            )
                            if (isDisabled) {
                              Text(
                                text = "Sudah memiliki pembimbing aktif pada periode ini",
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
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.assignStudentsToGroup(
                groupId = selectedGroupForAdd!!.id,
                studentIds = selectedStudentIds.toList()
              ) { success ->
                if (success) {
                  showAddStudentsModal = false
                }
              }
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
