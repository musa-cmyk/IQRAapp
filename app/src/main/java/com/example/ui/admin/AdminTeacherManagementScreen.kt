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
import com.example.data.repository.AuditRepository
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.user.UserRepository
import com.example.model.Teacher
import com.example.model.TeacherStatus
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.GroupDocStatus
import com.example.ui.components.SimpleBarChart
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.*
import com.example.util.DateUtils
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTeacherManagementScreen(
  modifier: Modifier = Modifier,
  userRepository: UserRepository = remember { UserRepository() },
  auditRepository: AuditRepository = remember { AuditRepository() },
  periodRepository: PeriodRepository = remember { PeriodRepository() },
  groupRepository: GroupRepository = remember { GroupRepository() },
  studentAssignmentRepository: StudentAssignmentRepository = remember { StudentAssignmentRepository() },
  setoranRepository: SetoranRepository = remember { SetoranRepository() }
) {
  var selectedTab by remember { mutableStateOf("Pending") }
  val coroutineScope = rememberCoroutineScope()

  // Real data sources
  val activePeriod by periodRepository.observeActivePeriod().collectAsState(initial = null)
  val periodId = activePeriod?.id ?: ""

  val allGroups by remember(periodId) {
    if (periodId.isNotBlank()) groupRepository.observeGroupsByPeriod(periodId)
    else flowOf(emptyList())
  }.collectAsState(initial = emptyList())

  val allAssignments by remember(periodId) {
    if (periodId.isNotBlank()) studentAssignmentRepository.observeAssignmentsByPeriod(periodId)
    else flowOf(emptyList())
  }.collectAsState(initial = emptyList())

  val allRecords by remember(periodId) {
    if (periodId.isNotBlank()) setoranRepository.observeRecordsByPeriod(periodId)
    else flowOf(emptyList())
  }.collectAsState(initial = emptyList())

  // Sync teachers registered in Firestore and derive real stats
  val firestoreTeachers by userRepository.observeAllTeachers().collectAsState(initial = emptyList())
  val teachers = remember(firestoreTeachers, allGroups, allAssignments, allRecords) {
    firestoreTeachers.map { ft ->
      val mappedStatus = when (ft.status.uppercase()) {
        "ACTIVE" -> TeacherStatus.ACTIVE
        "PENDING" -> TeacherStatus.PENDING
        "REJECTED" -> TeacherStatus.REJECTED
        "INACTIVE" -> TeacherStatus.INACTIVE
        else -> TeacherStatus.PENDING
      }

      val teacherGroups = allGroups.filter {
        it.primaryTeacherId == ft.uid && it.status == GroupDocStatus.ACTIVE.name
      }
      val teacherAssignments = allAssignments.filter {
        it.primaryTeacherId == ft.uid && it.status == AssignmentDocStatus.ACTIVE.name
      }
      val teacherRecords = allRecords.filter { it.actualTeacherId == ft.uid }

      val uniqueTeachingDays = teacherRecords
        .mapNotNull { it.recordedAt?.let { ts -> DateUtils.formatDisplay(ts) } }
        .filter { it != "-" }
        .distinct()
        .size

      val lastRecord = teacherRecords.maxByOrNull { it.recordedAt?.seconds ?: 0L }
      val lastActivityText = when {
        mappedStatus == TeacherStatus.PENDING -> "Menunggu Verifikasi"
        lastRecord?.recordedAt != null -> DateUtils.formatDateTime(lastRecord.recordedAt)
        else -> "Belum ada"
      }

      Teacher(
        id = ft.uid,
        name = ft.name.ifBlank { "Ustadz/ah" },
        email = ft.email,
        status = mappedStatus,
        registeredDate = DateUtils.formatDisplay(ft.createdAt).takeIf { it != "-" } ?: "Terdaftar",
        groupsCount = teacherGroups.size,
        studentsCount = teacherAssignments.size,
        setoranCount = teacherRecords.size,
        activeDays = uniqueTeachingDays,
        lastActivity = lastActivityText,
        nip = ft.nip,
        phone = ft.phone,
        groupNames = teacherGroups.map { it.name }
      )
    }
  }

  var selectedTeacherForDetail by remember { mutableStateOf<Teacher?>(null) }
  var showSubstituteModal by remember { mutableStateOf(false) }
  var rejectingTeacherTarget by remember { mutableStateOf<Teacher?>(null) }
  var rejectReason by remember { mutableStateOf("") }

  // Substitute modal states
  var subGroupName by remember { mutableStateOf("Tahsin 1A") }
  var subMainTeacher by remember { mutableStateOf("Ustadz Ahmad Fauzi") }
  var subReplacementTeacher by remember { mutableStateOf("Ustadz Farhan") }
  var subStartDate by remember { mutableStateOf("21 Sep 2026") }
  var subEndDate by remember { mutableStateOf("25 Sep 2026") }
  var subReason by remember { mutableStateOf("Izin dinas luar kota") }
  var substituteSuccessMessage by remember { mutableStateOf<String?>(null) }

  val filteredTeachers = when (selectedTab) {
    "Pending" -> teachers.filter { it.status == TeacherStatus.PENDING }
    "Active" -> teachers.filter { it.status == TeacherStatus.ACTIVE }
    "Rejected" -> teachers.filter { it.status == TeacherStatus.REJECTED }
    "Inactive" -> teachers.filter { it.status == TeacherStatus.INACTIVE }
    else -> teachers
  }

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
      // Header
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Manajemen & Registrasi Guru",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Persetujuan akun pengajar dan pemantauan aktivitas bimbingan tilawah",
            fontSize = 12.sp,
            color = TextSecondary
          )
        }
      }

      // Tabs: Pending, Active, Rejected, Inactive (#25)
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          listOf("Pending", "Active", "Rejected", "Inactive").forEach { tab ->
            val isSel = selectedTab == tab
            val count = when (tab) {
              "Pending" -> teachers.count { it.status == TeacherStatus.PENDING }
              "Active" -> teachers.count { it.status == TeacherStatus.ACTIVE }
              "Rejected" -> teachers.count { it.status == TeacherStatus.REJECTED }
              "Inactive" -> teachers.count { it.status == TeacherStatus.INACTIVE }
              else -> 0
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .background(if (isSel) IslamicGreenPrimary else Color.Transparent, RoundedCornerShape(8.dp))
                .clickable { selectedTab = tab }
                .testTag("tab_teacher_${tab.lowercase()}"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "$tab ($count)",
                fontSize = 12.sp,
                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                color = if (isSel) Color.White else TextSecondary
              )
            }
          }
        }
      }

      if (substituteSuccessMessage != null) {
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
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenPrimary)
              Text(
                text = substituteSuccessMessage!!,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslamicGreenDark
              )
            }
          }
        }
      }

      // Teacher Cards / List (#25)
      items(filteredTeachers) { teacher ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { selectedTeacherForDetail = teacher }
            .testTag("teacher_item_${teacher.id}"),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                StudentAvatar(name = teacher.name, size = 44.dp)
                Column {
                  Text(
                    text = teacher.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                  )
                  Text(
                    text = "${teacher.nip} • ${teacher.email}",
                    fontSize = 12.sp,
                    color = TextSecondary
                  )
                }
              }

              StatusBadge(
                text = teacher.status.name,
                statusType = teacher.status.name
              )
            }

            if (teacher.status == TeacherStatus.ACTIVE) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                val groupsText = if (teacher.groupNames.isEmpty()) "Belum ada" else teacher.groupNames.joinToString(", ")
                Text(
                  text = "Kelompok: $groupsText",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
                Text(
                  text = "${teacher.totalStudents} Siswa • ${teacher.totalSetoran} Setoran",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = IslamicGreenDark
                )
              }
            }

            Divider(color = BorderSubtle, thickness = 0.5.dp)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Daftar: ${teacher.joinDate}",
                fontSize = 11.sp,
                color = TextMuted
              )

              if (teacher.status == TeacherStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = {
                      rejectingTeacherTarget = teacher
                      rejectReason = ""
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAlpha),
                    border = BorderStroke(1.dp, StatusAlpha),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("btn_reject_${teacher.id}")
                  ) {
                    Text("Tolak", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                  }

                  Button(
                    onClick = {
                      coroutineScope.launch {
                        userRepository.updateUserStatus(teacher.id, "ACTIVE")
                        auditRepository.logAudit(
                          actorId = "Admin",
                          actorRole = "ADMIN",
                          action = "APPROVE_TEACHER",
                          entityType = "USER",
                          entityId = teacher.id,
                          details = "Menyetujui pendaftaran akun guru ${teacher.name}"
                        )
                      }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("btn_approve_${teacher.id}")
                  ) {
                    Text("Setujui", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                  }
                }
              } else {
                TextButton(
                  onClick = { selectedTeacherForDetail = teacher },
                  contentPadding = PaddingValues(0.dp)
                ) {
                  Text("Lihat Detail & Aktivitas", fontSize = 12.sp, color = IslamicGreenPrimary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }

    // Teacher Detail Dialog (#26)
    if (selectedTeacherForDetail != null) {
      val t = selectedTeacherForDetail!!
      AlertDialog(
        onDismissRequest = { selectedTeacherForDetail = null },
        title = {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Detail Guru", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            StatusBadge(text = t.status.name, statusType = t.status.name)
          }
        },
        text = {
          Column(
            modifier = Modifier.heightIn(max = 480.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              StudentAvatar(name = t.name, size = 50.dp)
              Column {
                Text(t.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("NIP: ${t.nip}", fontSize = 12.sp, color = TextSecondary)
                Text("Email: ${t.email}", fontSize = 12.sp, color = TextSecondary)
                Text("Telepon: ${t.phone}", fontSize = 12.sp, color = TextSecondary)
              }
            }

            Divider()

            Text("Statistik Pembelajaran:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text("Total Siswa", fontSize = 11.sp, color = TextSecondary)
                Text("${t.totalStudents}", fontSize = 15.sp, fontWeight = FontWeight.Bold)
              }
              Column {
                Text("Total Setoran", fontSize = 11.sp, color = TextSecondary)
                Text("${t.totalSetoran}", fontSize = 15.sp, fontWeight = FontWeight.Bold)
              }
              Column {
                Text("Hari Mengajar", fontSize = 11.sp, color = TextSecondary)
                Text("${t.activeTeachingDays} hari", fontSize = 15.sp, fontWeight = FontWeight.Bold)
              }
              Column {
                Text("Terakhir", fontSize = 11.sp, color = TextSecondary)
                Text(t.lastActive.ifBlank { "Belum ada" }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
              }
            }

            Surface(
              color = Color(0xFFF8FAF9),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val groupNamesText = if (t.groupNames.isEmpty()) "Belum ada" else t.groupNames.joinToString(", ")
                Text(
                  text = "Kelompok Bimbingan: $groupNamesText",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = IslamicGreenDark
                )
                Text(
                  text = "Guru Pengganti: ${if (t.hasSubstitute) "Aktif (${t.substituteName})" else "Tidak Ada"}",
                  fontSize = 12.sp,
                  color = TextSecondary
                )
              }
            }

            // Real 7-day activity derived from setoran records where actualTeacherId == teacher UID
            val teacherRecordsForSelected = remember(t.id, allRecords) {
              allRecords.filter { it.actualTeacherId == t.id }
            }

            val sevenDaysActivity = remember(teacherRecordsForSelected) {
              val dayFormat = java.text.SimpleDateFormat("EEE", java.util.Locale("id", "ID"))
              val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)

              (6 downTo 0).map { offset ->
                val c = java.util.Calendar.getInstance()
                c.add(java.util.Calendar.DAY_OF_YEAR, -offset)
                val dayKey = dateFormat.format(c.time)
                val label = dayFormat.format(c.time).take(1).uppercase()
                val count = teacherRecordsForSelected.count { record ->
                  record.recordedAt?.toDate()?.let { dateFormat.format(it) == dayKey } == true
                }
                label to count
              }
            }

            val hasRealActivity = sevenDaysActivity.any { it.second > 0 }

            if (hasRealActivity) {
              SimpleBarChart(
                title = "Aktivitas 7 Hari Terakhir",
                data = sevenDaysActivity
              )
            } else {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAF9)),
                border = BorderStroke(1.dp, BorderSubtle)
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Belum ada aktivitas mengajar.",
                    fontSize = 13.sp,
                    color = TextSecondary
                  )
                }
              }
            }

            // Reminder: NO ranking or performance score!
          }
        },
        confirmButton = {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                subMainTeacher = t.name
                showSubstituteModal = true
              },
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldLight, contentColor = IslamicGreenDark)
            ) {
              Text("Tetapkan Pengganti", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            if (t.status == TeacherStatus.ACTIVE) {
              OutlinedButton(
                onClick = {
                  coroutineScope.launch {
                    userRepository.updateUserStatus(t.id, "INACTIVE")
                    auditRepository.logAudit(
                      actorId = "Admin",
                      actorRole = "ADMIN",
                      action = "DEACTIVATE_TEACHER",
                      entityType = "USER",
                      entityId = t.id,
                      details = "Menonaktifkan akun guru ${t.name}"
                    )
                  }
                  selectedTeacherForDetail = null
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAlpha),
                border = BorderStroke(1.dp, StatusAlpha)
              ) {
                Text("Nonaktifkan", fontSize = 12.sp)
              }
            }
          }
        },
        dismissButton = {
          TextButton(onClick = { selectedTeacherForDetail = null }) {
            Text("Tutup")
          }
        }
      )
    }

    // Modal: Substitute Teacher Assignment (#29)
    if (showSubstituteModal) {
      AlertDialog(
        onDismissRequest = { showSubstituteModal = false },
        title = {
          Text("Tetapkan Guru Pengganti", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = subGroupName,
              onValueChange = { subGroupName = it },
              label = { Text("Kelompok") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = subMainTeacher,
              onValueChange = { subMainTeacher = it },
              label = { Text("Guru Utama") },
              readOnly = true,
              modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
              value = subReplacementTeacher,
              onValueChange = { subReplacementTeacher = it },
              label = { Text("Guru Pengganti *") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = subStartDate,
                onValueChange = { subStartDate = it },
                label = { Text("Mulai") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
              OutlinedTextField(
                value = subEndDate,
                onValueChange = { subEndDate = it },
                label = { Text("Selesai") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
            }

            OutlinedTextField(
              value = subReason,
              onValueChange = { subReason = it },
              label = { Text("Alasan / Catatan Administrasi") },
              modifier = Modifier.fillMaxWidth(),
              minLines = 2
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              coroutineScope.launch {
                auditRepository.logAudit(
                  actorId = "Admin",
                  actorRole = "ADMIN",
                  action = "ASSIGN_SUBSTITUTE",
                  entityType = "GROUP",
                  entityId = "G1",
                  details = "Menetapkan guru pengganti $subReplacementTeacher untuk $subMainTeacher. Alasan: $subReason"
                )
              }
              substituteSuccessMessage = "Guru pengganti $subReplacementTeacher berhasil ditetapkan untuk $subMainTeacher dan dicatat di Audit Log."
              showSubstituteModal = false
              selectedTeacherForDetail = null
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
          ) {
            Text("Tetapkan Guru Pengganti", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showSubstituteModal = false }) {
            Text("Batal")
          }
        }
      )
    }

    // Modal: Reject Teacher Registration with Reason (BR-TEACHER-003)
    if (rejectingTeacherTarget != null) {
      AlertDialog(
        onDismissRequest = { rejectingTeacherTarget = null },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Cancel, contentDescription = null, tint = StatusAlpha)
            Text("Tolak Pendaftaran Guru", fontWeight = FontWeight.Bold, fontSize = 16.sp)
          }
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Apakah Anda yakin ingin menolak pendaftaran ${rejectingTeacherTarget!!.name}?",
              fontSize = 14.sp,
              color = TextPrimary
            )
            Text(
              text = "Alasan penolakan akan dicatat di Audit Log dan dapat disampaikan kepada pendaftar:",
              fontSize = 12.sp,
              color = TextSecondary
            )
            OutlinedTextField(
              value = rejectReason,
              onValueChange = { rejectReason = it },
              label = { Text("Alasan Penolakan") },
              placeholder = { Text("Contoh: Berkas sertifikat tahsin belum memenuhi standar") },
              modifier = Modifier.fillMaxWidth(),
              minLines = 2
            )
          }
        },
        confirmButton = {
          Button(
            onClick = {
              val reason = if (rejectReason.isNotBlank()) rejectReason.trim() else "Berkas belum memenuhi syarat kualifikasi"
              val targetTeacher = rejectingTeacherTarget
              if (targetTeacher != null) {
                coroutineScope.launch {
                  userRepository.updateUserStatus(targetTeacher.id, "REJECTED")
                  auditRepository.logAudit(
                    actorId = "Admin",
                    actorRole = "ADMIN",
                    action = "REJECT_TEACHER",
                    entityType = "USER",
                    entityId = targetTeacher.id,
                    details = "Menolak pendaftaran guru ${targetTeacher.name}. Alasan: $reason"
                  )
                }
                substituteSuccessMessage = "Pendaftaran ${targetTeacher.name} telah ditolak dan dicatat di Audit Log."
              }
              rejectingTeacherTarget = null
            },
            colors = ButtonDefaults.buttonColors(containerColor = StatusAlpha),
            modifier = Modifier.testTag("btn_confirm_reject_teacher")
          ) {
            Text("Tolak Pendaftaran", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { rejectingTeacherTarget = null }) {
            Text("Batal")
          }
        }
      )
    }
  }
}
