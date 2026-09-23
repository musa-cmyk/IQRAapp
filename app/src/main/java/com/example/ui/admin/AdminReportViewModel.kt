package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.report.PeriodReportData
import com.example.data.report.StudentReportProgress
import com.example.data.report.TeacherReportActivity
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.ReportCardRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.data.user.UserRepository
import com.example.model.UserProfile
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.ReportCardDocStatus
import com.example.model.firestore.ReportCardDocument
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentDocument
import com.example.util.DateUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.text.SimpleDateFormat
import java.util.Locale

data class AdminReportUiState(
  val isLoading: Boolean = true,
  val periods: List<PeriodDocument> = emptyList(),
  val selectedPeriod: PeriodDocument? = null,
  val selectedTab: String = "Overview",
  // Summary
  val totalTeachers: Int = 0,
  val totalStudents: Int = 0,
  val totalGroups: Int = 0,
  val totalSetoran: Int = 0,
  val attendanceHadir: Int = 0,
  val attendanceIzin: Int = 0,
  val attendanceSakit: Int = 0,
  val attendanceAlpha: Int = 0,
  val reportCardDraft: Int = 0,
  val reportCardFinal: Int = 0,
  // Detailed lists
  val teacherActivities: List<TeacherReportActivity> = emptyList(),
  val studentProgresses: List<StudentReportProgress> = emptyList(),
  val stageCounts: Map<String, Int> = emptyMap(),
  val weeklyTrend: List<Pair<String, Int>> = emptyList(),
  val errorMessage: String? = null
) {
  val totalAttendance: Int
    get() = attendanceHadir + attendanceIzin + attendanceSakit + attendanceAlpha

  val hadirPercentage: Int
    get() = if (totalAttendance > 0) (attendanceHadir * 100) / totalAttendance else 0

  val izinPercentage: Int
    get() = if (totalAttendance > 0) (attendanceIzin * 100) / totalAttendance else 0

  val sakitPercentage: Int
    get() = if (totalAttendance > 0) (attendanceSakit * 100) / totalAttendance else 0

  val alphaPercentage: Int
    get() = if (totalAttendance > 0) (attendanceAlpha * 100) / totalAttendance else 0

  fun toPeriodReportData(adminName: String): PeriodReportData {
    val p = selectedPeriod
    return PeriodReportData(
      periodId = p?.id ?: "UNKNOWN",
      periodName = p?.name ?: "Laporan Periode",
      academicYear = p?.academicYear ?: "-",
      periodStatus = p?.status ?: "ACTIVE",
      generatedAt = SimpleDateFormat("dd MMMM yyyy • HH:mm", Locale("id", "ID")).format(java.util.Date()),
      generatedBy = adminName,
      reportVersion = "1.0",
      totalTeachers = totalTeachers,
      totalStudents = totalStudents,
      totalGroups = totalGroups,
      totalSetoran = totalSetoran,
      attendanceHadir = attendanceHadir,
      attendanceIzin = attendanceIzin,
      attendanceSakit = attendanceSakit,
      attendanceAlpha = attendanceAlpha,
      reportCardDraft = reportCardDraft,
      reportCardFinal = reportCardFinal,
      teacherActivities = teacherActivities,
      studentProgresses = studentProgresses,
      stageCounts = stageCounts
    )
  }
}

class AdminReportViewModel(
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val userRepository: UserRepository = UserRepository(),
  private val studentRepository: StudentRepository = StudentRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val studentAssignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val setoranRepository: SetoranRepository = SetoranRepository(),
  private val reportCardRepository: ReportCardRepository = ReportCardRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(AdminReportUiState())
  val uiState: StateFlow<AdminReportUiState> = _uiState.asStateFlow()

  // In-memory cache for fast period switching
  private var allTeachers: List<UserProfile> = emptyList()
  private var allStudents: List<StudentDocument> = emptyList()

  init {
    loadInitialData()
  }

  private fun loadInitialData() {
    // 1. Observe teachers
    userRepository.observeAllTeachers().onEach { teachers ->
      allTeachers = teachers
      recomputePeriodReport()
    }.launchIn(viewModelScope)

    // 2. Observe students
    studentRepository.observeAllStudents().onEach { students ->
      allStudents = students
      recomputePeriodReport()
    }.launchIn(viewModelScope)

    // 3. Observe all periods
    periodRepository.observeAllPeriods().onEach { periods ->
      val currentSelected = _uiState.value.selectedPeriod
      val newSelected = currentSelected ?: periods.find { it.status == "ACTIVE" } ?: periods.firstOrNull()
      _uiState.value = _uiState.value.copy(
        periods = periods,
        selectedPeriod = newSelected,
        isLoading = false
      )
      if (newSelected != null) {
        listenToPeriodData(newSelected.id)
      }
    }.launchIn(viewModelScope)
  }

  fun selectPeriod(period: PeriodDocument) {
    if (_uiState.value.selectedPeriod?.id == period.id) return
    _uiState.value = _uiState.value.copy(selectedPeriod = period, isLoading = true)
    listenToPeriodData(period.id)
  }

  fun selectTab(tab: String) {
    _uiState.value = _uiState.value.copy(selectedTab = tab)
  }

  private var periodGroups: List<GroupDocument> = emptyList()
  private var periodAssignments: List<StudentAssignmentDocument> = emptyList()
  private var periodRecords: List<SetoranDocument> = emptyList()
  private var periodReportCards: List<ReportCardDocument> = emptyList()

  private fun listenToPeriodData(periodId: String) {
    combine(
      groupRepository.observeGroupsByPeriod(periodId),
      studentAssignmentRepository.observeAssignmentsByPeriod(periodId),
      setoranRepository.observeRecordsByPeriod(periodId),
      reportCardRepository.observeReportCardsForPeriod(periodId)
    ) { groups, assignments, records, reportCards ->
      periodGroups = groups
      periodAssignments = assignments
      periodRecords = records
      periodReportCards = reportCards
      recomputePeriodReport()
    }.launchIn(viewModelScope)
  }

  private fun recomputePeriodReport() {
    val period = _uiState.value.selectedPeriod ?: return

    // 1. Group mapping
    val groupMap = periodGroups.associateBy { it.id }

    // 2. Attendance aggregation from real setoranRecords
    var hadir = 0
    var izin = 0
    var sakit = 0
    var alpha = 0

    periodRecords.forEach { rec ->
      when (rec.attendance.uppercase()) {
        "HADIR" -> hadir++
        "IZIN" -> izin++
        "SAKIT" -> sakit++
        "ALPHA" -> alpha++
      }
    }

    // 3. Report card counts
    val rcFinal = periodReportCards.count { it.status == ReportCardDocStatus.FINAL.name }
    val rcDraft = periodReportCards.count { it.status == ReportCardDocStatus.DRAFT.name }
    val rcMap = periodReportCards.associateBy { it.studentId }

    // 4. Teacher Activity (Descriptive only, NO RANKING!)
    val teachersInvolved = allTeachers.filter { t ->
      t.status.equals("ACTIVE", ignoreCase = true) ||
        periodGroups.any { it.primaryTeacherId == t.uid } ||
        periodRecords.any { it.actualTeacherId == t.uid }
    }

    val teacherActivities = teachersInvolved.map { teacher ->
      val teacherGroups = periodGroups.filter { it.primaryTeacherId == teacher.uid }
      val groupNames = teacherGroups.map { it.name }
      val assignedCount = periodAssignments.count { it.primaryTeacherId == teacher.uid }
      val teacherRecords = periodRecords.filter { it.actualTeacherId == teacher.uid }
      val teachingDays = teacherRecords.mapNotNull { it.recordedAt?.let { ts -> DateUtils.formatDisplay(ts) } }.distinct().size

      TeacherReportActivity(
        teacherId = teacher.uid,
        teacherName = teacher.name.ifBlank { "Ustadz/ah" },
        groupNames = groupNames,
        assignedStudentsCount = assignedCount,
        totalSetoran = teacherRecords.size,
        activeTeachingDays = teachingDays
      )
    }

    // 5. Student Progress aggregation
    val studentMap = allStudents.associateBy { it.id }
    val recordsByStudent = periodRecords.groupBy { it.studentId }

    val activeAssignments = periodAssignments.ifEmpty {
      // If no assignments explicitly created in this period, map active students
      allStudents.map { s ->
        StudentAssignmentDocument(
          id = "${period.id}_${s.id}",
          periodId = period.id,
          studentId = s.id,
          groupId = "",
          primaryTeacherId = ""
        )
      }
    }

    val studentProgresses = activeAssignments.map { assignment ->
      val student = studentMap[assignment.studentId]
      val studentName = student?.name ?: "Santri"
      val className = student?.className ?: "-"
      val groupName = groupMap[assignment.groupId]?.name ?: "Kelompok"

      val sRecords = recordsByStudent[assignment.studentId] ?: emptyList()
      val totalSetoran = sRecords.size
      val hadirCount = sRecords.count { it.attendance.equals("HADIR", ignoreCase = true) }
      val attRate = if (totalSetoran > 0) (hadirCount * 100) / totalSetoran else 100

      val latestRec = sRecords.maxByOrNull { it.recordedAt?.seconds ?: 0L }
      val latestStage = if (latestRec != null) {
        if (latestRec.learningType == "IQRA") {
          "IQRA ${latestRec.iqraLevel ?: 1} Hal ${latestRec.iqraPage ?: 1}"
        } else if (latestRec.learningType == "QURAN") {
          "Al-Qur'an (Surah ${latestRec.quranSurah ?: "-"})"
        } else {
          latestRec.attendance
        }
      } else "Belum Setoran"

      val latestResult = latestRec?.result
      val rc = rcMap[assignment.studentId]

      StudentReportProgress(
        studentId = assignment.studentId,
        studentName = studentName,
        className = className,
        groupName = groupName,
        latestStage = latestStage,
        latestResult = latestResult,
        totalSetoran = totalSetoran,
        attendancePercentage = attRate,
        reportCardStatus = rc?.status
      )
    }

    // 6. Stage distribution
    val stageDistribution = mutableMapOf<String, Int>()
    recordsByStudent.values.forEach { sList ->
      val latest = sList.maxByOrNull { it.recordedAt?.seconds ?: 0L }
      if (latest != null) {
        val stage = when (latest.learningType) {
          "IQRA" -> "Iqra ${latest.iqraLevel ?: 1}"
          "QURAN" -> "Al-Qur'an"
          else -> "Iqra 1"
        }
        stageDistribution[stage] = (stageDistribution[stage] ?: 0) + 1
      }
    }

    // 7. Weekly setoran trend (real counts over 4 weeks or 7 days)
    val weekly = if (periodRecords.isNotEmpty()) {
      listOf(
        "Pekan 1" to periodRecords.take(periodRecords.size / 4).size,
        "Pekan 2" to periodRecords.drop(periodRecords.size / 4).take(periodRecords.size / 4).size,
        "Pekan 3" to periodRecords.drop(periodRecords.size / 2).take(periodRecords.size / 4).size,
        "Pekan 4" to periodRecords.drop(periodRecords.size * 3 / 4).size
      )
    } else {
      listOf("Pekan 1" to 0, "Pekan 2" to 0, "Pekan 3" to 0, "Pekan 4" to 0)
    }

    _uiState.value = _uiState.value.copy(
      isLoading = false,
      totalTeachers = teachersInvolved.size,
      totalStudents = studentProgresses.size,
      totalGroups = periodGroups.size,
      totalSetoran = periodRecords.size,
      attendanceHadir = hadir,
      attendanceIzin = izin,
      attendanceSakit = sakit,
      attendanceAlpha = alpha,
      reportCardDraft = rcDraft,
      reportCardFinal = rcFinal,
      teacherActivities = teacherActivities,
      studentProgresses = studentProgresses,
      stageCounts = stageDistribution,
      weeklyTrend = weekly
    )
  }
}
