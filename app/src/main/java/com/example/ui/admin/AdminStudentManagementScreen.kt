package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import com.example.model.firestore.StudentDocStatus
import com.example.model.firestore.StudentDocument
import com.example.ui.common.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*

@Composable
fun AdminStudentManagementScreen(
  modifier: Modifier = Modifier,
  viewModel: AdminStudentViewModel = viewModel()
) {
  val studentsState by viewModel.studentsState.collectAsState()
  val actionMessage by viewModel.actionMessage.collectAsState()
  val errorMessage by viewModel.errorMessage.collectAsState()

  var searchQuery by remember { mutableStateOf("") }
  var selectedClassFilter by remember { mutableStateOf("Semua") }
  var selectedStatusFilter by remember { mutableStateOf("Semua") }

  var showCreateModal by remember { mutableStateOf(false) }
  var editingStudentTarget by remember { mutableStateOf<StudentDocument?>(null) }

  // Form states
  var studentNameInput by remember { mutableStateOf("") }
  var studentClassInput by remember { mutableStateOf("1A") }
  var studentNumberInput by remember { mutableStateOf("") }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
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
              text = "Master data seluruh santri terdaftar (Firestore)",
              fontSize = 12.sp,
              color = TextSecondary
            )
          }

          Button(
            onClick = {
              studentNameInput = ""
              studentClassInput = "1A"
              studentNumberInput = ""
              showCreateModal = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("btn_tambah_santri")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

      // Search Bar
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Cari nama santri, NIS, atau kelas...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Default.Clear, contentDescription = "Hapus")
              }
            }
          },
          shape = RoundedCornerShape(12.dp),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_search_student")
        )
      }

      // Filters
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("Semua", "1A", "1B", "2A", "2B", "3A").forEach { cls ->
            val isSel = selectedClassFilter == cls
            FilterChip(
              selected = isSel,
              onClick = { selectedClassFilter = cls },
              label = { Text("Kelas: $cls", fontSize = 11.sp) }
            )
          }

          listOf("Semua", "ACTIVE", "INACTIVE").forEach { st ->
            val isSel = selectedStatusFilter == st
            FilterChip(
              selected = isSel,
              onClick = { selectedStatusFilter = st },
              label = { Text(if (st == "Semua") "Semua Status" else st, fontSize = 11.sp) }
            )
          }
        }
      }

      // Students list based on UiState
      when (val state = studentsState) {
        is UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              contentAlignment = Alignment.Center
            ) {
              CircularProgressIndicator(color = IslamicGreenPrimary)
            }
          }
        }
        is UiState.Empty -> {
          item {
            EmptyStateCard(
              title = "Belum Ada Santri Terdaftar",
              description = state.message.ifBlank { "Belum ada santri terdaftar di database. Silakan klik Tambah untuk mendaftarkan santri baru." },
              actionLabel = "Tambah Santri",
              onAction = {
                studentNameInput = ""
                studentClassInput = "1A"
                studentNumberInput = ""
                showCreateModal = true
              }
            )
          }
        }
        is UiState.Error -> {
          item {
            EmptyStateCard(
              title = "Gagal Memuat Data Santri",
              description = state.message,
              actionLabel = "Coba Lagi",
              onAction = { viewModel.loadStudents() }
            )
          }
        }
        is UiState.Success -> {
          val filteredStudents = state.data.filter { st ->
            val matchSearch = st.name.contains(searchQuery, ignoreCase = true) ||
              st.className.contains(searchQuery, ignoreCase = true) ||
              (st.studentNumber ?: "").contains(searchQuery, ignoreCase = true)
            val matchClass = if (selectedClassFilter == "Semua") true else st.className == selectedClassFilter
            val matchStatus = if (selectedStatusFilter == "Semua") true else st.status.equals(selectedStatusFilter, ignoreCase = true)
            matchSearch && matchClass && matchStatus
          }

          if (filteredStudents.isEmpty()) {
            item {
              EmptyStateCard(
                title = "Data Siswa Tidak Ditemukan",
                description = "Tidak ada santri yang cocok dengan kriteria filter yang Anda terapkan."
              )
            }
          } else {
            items(filteredStudents) { student ->
              val isActive = student.status == StudentDocStatus.ACTIVE.name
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
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.weight(1f)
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
                          text = "Kelas ${student.className}${if (!student.studentNumber.isNullOrBlank()) " • NIS: ${student.studentNumber}" else ""}",
                          fontSize = 12.sp,
                          color = TextSecondary
                        )
                      }
                    }

                    StatusBadge(
                      text = student.status,
                      statusType = student.status
                    )
                  }

                  HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    // Edit button
                    TextButton(
                      onClick = {
                        editingStudentTarget = student
                        studentNameInput = student.name
                        studentClassInput = student.className
                        studentNumberInput = student.studentNumber ?: ""
                      }
                    ) {
                      Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Edit", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Toggle Status ACTIVE / INACTIVE button
                    OutlinedButton(
                      onClick = {
                        viewModel.toggleStudentStatus(student)
                      },
                      colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isActive) StatusAlpha else IslamicGreenPrimary
                      ),
                      border = BorderStroke(1.dp, if (isActive) StatusAlpha else IslamicGreenPrimary),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                      Text(
                        text = if (isActive) "Nonaktifkan" else "Aktifkan",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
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

    // Modal: Create Student
    if (showCreateModal) {
      AlertDialog(
        onDismissRequest = { showCreateModal = false },
        title = {
          Text("Tambah Santri Baru", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = studentNameInput,
              onValueChange = { studentNameInput = it },
              label = { Text("Nama Lengkap Santri *") },
              placeholder = { Text("Contoh: Ahmad Fauzan") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = studentClassInput,
              onValueChange = { studentClassInput = it },
              label = { Text("Kelas / Rombel *") },
              placeholder = { Text("Contoh: 1A, 2B") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = studentNumberInput,
              onValueChange = { studentNumberInput = it },
              label = { Text("Nomor Induk Santri (NIS / Opsional)") },
              placeholder = { Text("Contoh: 2026001") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (studentNameInput.isNotBlank() && studentClassInput.isNotBlank()) {
                viewModel.createStudent(
                  name = studentNameInput,
                  className = studentClassInput,
                  studentNumber = studentNumberInput
                ) { success ->
                  if (success) {
                    showCreateModal = false
                  }
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            enabled = studentNameInput.isNotBlank() && studentClassInput.isNotBlank()
          ) {
            Text("Simpan Santri", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showCreateModal = false }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal: Edit Student
    if (editingStudentTarget != null) {
      AlertDialog(
        onDismissRequest = { editingStudentTarget = null },
        title = {
          Text("Edit Data Santri", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = studentNameInput,
              onValueChange = { studentNameInput = it },
              label = { Text("Nama Lengkap Santri *") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = studentClassInput,
              onValueChange = { studentClassInput = it },
              label = { Text("Kelas / Rombel *") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = studentNumberInput,
              onValueChange = { studentNumberInput = it },
              label = { Text("Nomor Induk Santri (NIS / Opsional)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (studentNameInput.isNotBlank() && studentClassInput.isNotBlank()) {
                val updated = editingStudentTarget!!.copy(
                  name = studentNameInput.trim(),
                  className = studentClassInput.trim(),
                  studentNumber = studentNumberInput.trim().ifBlank { null }
                )
                viewModel.updateStudent(updated) { success ->
                  if (success) {
                    editingStudentTarget = null
                  }
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            enabled = studentNameInput.isNotBlank() && studentClassInput.isNotBlank()
          ) {
            Text("Perbarui Data", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { editingStudentTarget = null }) {
            Text("Batal")
          }
        }
      )
    }
  }
}
