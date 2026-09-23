package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.ReportCardRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.data.user.UserRepository
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.ReportCardDocStatus
import com.example.model.firestore.ReportCardDocument
import com.example.model.firestore.SetoranAttendanceStatus
import com.example.model.firestore.StudentDocument
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

data class ReportCardAttendance(
  val total: Int = 0,
  val hadir: Int = 0,
  val izin: Int = 0,
  val sakit: Int = 0,
  val alpha: Int = 0
) {
  val attendancePercentage: Int
    get() = if (total > 0) (hadir * 100) / total else 0
}

data class TeacherReportCardUiState(
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val toastMessage: String? = null,

  // Student & Period details
  val student: StudentDocument? = null,
  val period: PeriodDocument? = null,
  val studentName: String = "",
  val className: String = "",
  val groupName: String = "",
  val teacherName: String = "",
  val periodName: String = "",
  val periodId: String = "",
  val groupId: String = "",
  val primaryTeacherId: String = "",

  val isPeriodClosed: Boolean = false,
  val isAuthorizedPrimaryTeacher: Boolean = false,
  val existingReport: ReportCardDocument? = null,

  // Attendance aggregates calculated from SetoranRecords
  val attendance: ReportCardAttendance = ReportCardAttendance(),

  // Assessment Grades (strictly A, B, C, D)
  val makhraj: String = "B",
  val panjangPendek: String = "B",
  val kelancaranBaca: String = "B",
  val kefasihan: String = "B",
  val catatanGuru: String = "",

  val status: String = ReportCardDocStatus.DRAFT.name,
  val isSaving: Boolean = false
) {
  val isFinal: Boolean get() = status == ReportCardDocStatus.FINAL.name
  val isLocked: Boolean get() = isPeriodClosed || isFinal || !isAuthorizedPrimaryTeacher
}

class TeacherReportCardViewModel(
  private val studentId: String,
  private val reportCardRepository: ReportCardRepository = ReportCardRepository(),
  private val studentRepository: StudentRepository = StudentRepository(),
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val studentAssignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val userRepository: UserRepository = UserRepository(),
  private val setoranRepository: SetoranRepository = SetoranRepository(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) : ViewModel() {

  private val _uiState = MutableStateFlow(TeacherReportCardUiState())
  val uiState: StateFlow<TeacherReportCardUiState> = _uiState.asStateFlow()

  companion object {
    val VALID_GRADES = setOf("A", "B", "C", "D")
  }

  init {
    loadData()
  }

  fun loadData() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
      val currentUserId = auth?.currentUser?.uid ?: ""

      // 1. Fetch student
      val studentResult = studentRepository.getStudent(studentId)
      val student = studentResult.getOrNull()
      if (student == null) {
        _uiState.value = _uiState.value.copy(
          isLoading = false,
          errorMessage = "Data santri tidak ditemukan."
        )
        return@launch
      }

      // 2. Fetch active period
      val activePeriod = periodRepository.observeActivePeriod().firstOrNull()
      if (activePeriod == null) {
        _uiState.value = _uiState.value.copy(
          isLoading = false,
          student = student,
          studentName = student.name,
          className = student.className,
          errorMessage = "Tidak ada periode aktif yang ditemukan."
        )
        return@launch
      }

      val isClosed = activePeriod.status == PeriodDocStatus.CLOSED.name

      // 3. Fetch canonical assignment for activePeriod + studentId
      val assignment = studentAssignmentRepository.getAssignment(activePeriod.id, studentId).getOrNull()
      val isAssigned = assignment != null && assignment.status == AssignmentDocStatus.ACTIVE.name
      val isAuthorized = isAssigned && assignment!!.primaryTeacherId == currentUserId

      var groupName = "-"
      var teacherName = "-"
      var groupId = ""
      var primaryTeacherId = ""

      if (isAssigned && assignment != null) {
        groupId = assignment.groupId
        primaryTeacherId = assignment.primaryTeacherId

        val group = groupRepository.getGroup(assignment.groupId).getOrNull()
        if (group != null) {
          groupName = group.name
        }

        val teacherProfile = userRepository.getUserProfile(assignment.primaryTeacherId).getOrNull()
        if (teacherProfile != null) {
          teacherName = teacherProfile.name
        }
      }

      // 4. Calculate attendance from setoranRecords
      val setoranRecords = setoranRepository.getRecordsByStudent(activePeriod.id, studentId).getOrDefault(emptyList())
      val hadirCount = setoranRecords.count { it.attendance.equals(SetoranAttendanceStatus.HADIR.name, ignoreCase = true) }
      val izinCount = setoranRecords.count { it.attendance.equals(SetoranAttendanceStatus.IZIN.name, ignoreCase = true) }
      val sakitCount = setoranRecords.count { it.attendance.equals(SetoranAttendanceStatus.SAKIT.name, ignoreCase = true) }
      val alphaCount = setoranRecords.count { it.attendance.equals(SetoranAttendanceStatus.ALPHA.name, ignoreCase = true) }
      val totalCount = hadirCount + izinCount + sakitCount + alphaCount
      val calculatedAttendance = ReportCardAttendance(
        total = totalCount,
        hadir = hadirCount,
        izin = izinCount,
        sakit = sakitCount,
        alpha = alphaCount
      )

      // 5. Fetch existing Report Card from Firestore
      val existingReport = reportCardRepository.getReportCard(activePeriod.id, studentId).getOrNull()

      val finalMakhraj = existingReport?.makhraj?.takeIf { it in VALID_GRADES } ?: "B"
      val finalPanjangPendek = existingReport?.panjangPendek?.takeIf { it in VALID_GRADES } ?: "B"
      val finalKelancaranBaca = existingReport?.kelancaranBaca?.takeIf { it in VALID_GRADES } ?: "B"
      val finalKefasihan = existingReport?.kefasihan?.takeIf { it in VALID_GRADES } ?: "B"
      val finalCatatan = existingReport?.catatanGuru ?: ""
      val finalStatus = existingReport?.status ?: ReportCardDocStatus.DRAFT.name

      // If existing report is finalized, use the stored attendance snapshot; otherwise use current calculated attendance
      val displayAttendance = if (finalStatus == ReportCardDocStatus.FINAL.name && existingReport != null) {
        val totalStored = existingReport.attendanceHadir + existingReport.attendanceIzin +
          existingReport.attendanceSakit + existingReport.attendanceAlpha
        ReportCardAttendance(
          total = totalStored,
          hadir = existingReport.attendanceHadir,
          izin = existingReport.attendanceIzin,
          sakit = existingReport.attendanceSakit,
          alpha = existingReport.attendanceAlpha
        )
      } else {
        calculatedAttendance
      }

      _uiState.value = _uiState.value.copy(
        isLoading = false,
        student = student,
        period = activePeriod,
        studentName = student.name,
        className = student.className,
        groupName = groupName,
        teacherName = teacherName,
        periodName = activePeriod.name,
        periodId = activePeriod.id,
        groupId = groupId,
        primaryTeacherId = primaryTeacherId,
        isPeriodClosed = isClosed,
        isAuthorizedPrimaryTeacher = isAuthorized,
        existingReport = existingReport,
        attendance = displayAttendance,
        makhraj = finalMakhraj,
        panjangPendek = finalPanjangPendek,
        kelancaranBaca = finalKelancaranBaca,
        kefasihan = finalKefasihan,
        catatanGuru = finalCatatan,
        status = finalStatus
      )
    }
  }

  fun updateMakhraj(grade: String) {
    if (_uiState.value.isLocked || grade !in VALID_GRADES) return
    _uiState.value = _uiState.value.copy(makhraj = grade)
  }

  fun updatePanjangPendek(grade: String) {
    if (_uiState.value.isLocked || grade !in VALID_GRADES) return
    _uiState.value = _uiState.value.copy(panjangPendek = grade)
  }

  fun updateKelancaranBaca(grade: String) {
    if (_uiState.value.isLocked || grade !in VALID_GRADES) return
    _uiState.value = _uiState.value.copy(kelancaranBaca = grade)
  }

  fun updateKefasihan(grade: String) {
    if (_uiState.value.isLocked || grade !in VALID_GRADES) return
    _uiState.value = _uiState.value.copy(kefasihan = grade)
  }

  fun updateCatatanGuru(catatan: String) {
    if (_uiState.value.isLocked) return
    _uiState.value = _uiState.value.copy(catatanGuru = catatan)
  }

  fun clearToast() {
    _uiState.value = _uiState.value.copy(toastMessage = null)
  }

  fun saveDraft() {
    val state = _uiState.value
    if (state.isLocked) {
      val reason = when {
        state.isPeriodClosed -> "Periode telah ditutup."
        state.isFinal -> "Report Card telah difinalisasi."
        !state.isAuthorizedPrimaryTeacher -> "Anda bukan guru pembimbing aktif untuk santri ini."
        else -> "Report Card terkunci."
      }
      _uiState.value = _uiState.value.copy(errorMessage = "Tidak dapat menyimpan: $reason")
      return
    }

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, toastMessage = null)

      val reportDoc = ReportCardDocument(
        id = ReportCardDocument.buildId(state.periodId, studentId),
        periodId = state.periodId,
        studentId = studentId,
        groupId = state.groupId,
        teacherId = state.primaryTeacherId,
        studentNameSnapshot = state.studentName,
        classNameSnapshot = state.className,
        groupNameSnapshot = state.groupName,
        teacherNameSnapshot = state.teacherName,
        attendanceHadir = state.attendance.hadir,
        attendanceIzin = state.attendance.izin,
        attendanceSakit = state.attendance.sakit,
        attendanceAlpha = state.attendance.alpha,
        makhraj = state.makhraj,
        panjangPendek = state.panjangPendek,
        kelancaranBaca = state.kelancaranBaca,
        kefasihan = state.kefasihan,
        catatanGuru = state.catatanGuru,
        status = ReportCardDocStatus.DRAFT.name
      )

      val result = reportCardRepository.saveReportCard(reportDoc)
      if (result.isSuccess) {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          status = ReportCardDocStatus.DRAFT.name,
          existingReport = reportDoc,
          toastMessage = "Report card berhasil disimpan sebagai Draft."
        )
      } else {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          errorMessage = result.exceptionOrNull()?.message ?: "Gagal menyimpan draft report card."
        )
      }
    }
  }

  fun finalizeReport() {
    val state = _uiState.value
    if (state.isLocked) {
      val reason = when {
        state.isPeriodClosed -> "Periode telah ditutup."
        state.isFinal -> "Report Card telah difinalisasi."
        !state.isAuthorizedPrimaryTeacher -> "Anda bukan guru pembimbing aktif untuk santri ini."
        else -> "Report Card terkunci."
      }
      _uiState.value = _uiState.value.copy(errorMessage = "Tidak dapat finalisasi: $reason")
      return
    }

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, toastMessage = null)

      val reportDoc = ReportCardDocument(
        id = ReportCardDocument.buildId(state.periodId, studentId),
        periodId = state.periodId,
        studentId = studentId,
        groupId = state.groupId,
        teacherId = state.primaryTeacherId,
        studentNameSnapshot = state.studentName,
        classNameSnapshot = state.className,
        groupNameSnapshot = state.groupName,
        teacherNameSnapshot = state.teacherName,
        attendanceHadir = state.attendance.hadir,
        attendanceIzin = state.attendance.izin,
        attendanceSakit = state.attendance.sakit,
        attendanceAlpha = state.attendance.alpha,
        makhraj = state.makhraj,
        panjangPendek = state.panjangPendek,
        kelancaranBaca = state.kelancaranBaca,
        kefasihan = state.kefasihan,
        catatanGuru = state.catatanGuru,
        status = ReportCardDocStatus.FINAL.name
      )

      val saveResult = reportCardRepository.saveReportCard(reportDoc)
      if (saveResult.isSuccess) {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          status = ReportCardDocStatus.FINAL.name,
          existingReport = reportDoc,
          toastMessage = "Report Card telah difinalisasi."
        )
      } else {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          errorMessage = saveResult.exceptionOrNull()?.message ?: "Gagal memfinalisasi report card."
        )
      }
    }
  }
}
