package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.data.user.UserRepository
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.SetoranAttendanceStatus
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.SetoranLearningType
import com.example.model.firestore.SetoranResult
import com.example.model.firestore.StudentDocument
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AttendanceStats(
  val total: Int = 0,
  val hadir: Int = 0,
  val izin: Int = 0,
  val sakit: Int = 0,
  val alpha: Int = 0
)

data class StudentDetailUiState(
  val student: StudentDocument? = null,
  val groupName: String = "-",
  val className: String = "-",
  val tutorName: String = "-",
  val isPeriodClosed: Boolean = false,
  val records: List<SetoranDocument> = emptyList(),
  val currentStage: String = "IQRA 1",
  val lastProgress: String = "Belum ada progres",
  val lastResult: String = "-",
  val attendanceStats: AttendanceStats = AttendanceStats(),
  val currentTeacherUid: String = "",
  /** uid -> nama, hanya untuk profil yang boleh dibaca akun ini. */
  val teacherNames: Map<String, String> = emptyMap(),
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val toastMessage: String? = null
) {
  /**
   * Nama guru penyimak untuk riwayat setoran. Rules hanya mengizinkan guru membaca profilnya
   * sendiri (admin: semua), jadi guru lain ditampilkan menurut perannya, bukan ID-nya.
   */
  fun teacherLabel(record: SetoranDocument): String =
    teacherNames[record.actualTeacherId]
      ?: if (record.actualTeacherId != record.primaryTeacherId) "Guru pengganti" else "Guru kelompok"
}

class StudentDetailViewModel(
  private val studentId: String,
  private val studentRepository: StudentRepository = StudentRepository(),
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val studentAssignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val userRepository: UserRepository = UserRepository(),
  private val setoranRepository: SetoranRepository = SetoranRepository(),
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

  private val _uiState = MutableStateFlow(StudentDetailUiState())
  val uiState: StateFlow<StudentDetailUiState> = _uiState.asStateFlow()

  init {
    loadData()
  }

  fun loadData() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoading = true, currentTeacherUid = auth.currentUser?.uid ?: "")

      val student = studentRepository.getStudent(studentId).getOrNull()
      val activePeriod = periodRepository.observeActivePeriod().firstOrNull()

      val isClosed = activePeriod == null || activePeriod.status == PeriodDocStatus.CLOSED.name

      var groupName = "-"
      var tutorName = "-"
      var className = student?.className ?: "-"

      if (activePeriod != null) {
        val assignment = studentAssignmentRepository.getAssignment(activePeriod.id, studentId).getOrNull()
        if (assignment != null && assignment.status == AssignmentDocStatus.ACTIVE.name) {
          val group = groupRepository.getGroup(assignment.groupId).getOrNull()
          if (group != null) {
            groupName = group.name
          }
          val tutor = userRepository.getUserProfile(assignment.primaryTeacherId).getOrNull()
          if (tutor != null) {
            tutorName = tutor.name
          }
        }
      }

      _uiState.value = _uiState.value.copy(
        student = student,
        groupName = groupName,
        className = className,
        tutorName = tutorName,
        isPeriodClosed = isClosed,
        isLoading = false
      )

      if (activePeriod != null) {
        setoranRepository.observeRecordsByStudent(activePeriod.id, studentId).collect { recordList ->
          // Calculate attendance stats
          var hadirCount = 0
          var izinCount = 0
          var sakitCount = 0
          var alphaCount = 0

          recordList.forEach { rec ->
            when (rec.attendance) {
              SetoranAttendanceStatus.HADIR.name -> hadirCount++
              SetoranAttendanceStatus.IZIN.name -> izinCount++
              SetoranAttendanceStatus.SAKIT.name -> sakitCount++
              SetoranAttendanceStatus.ALPHA.name -> alphaCount++
            }
          }

          val stats = AttendanceStats(
            total = recordList.size,
            hadir = hadirCount,
            izin = izinCount,
            sakit = sakitCount,
            alpha = alphaCount
          )

          // Derive progress from latest HADIR
          val latestHadir = recordList.firstOrNull {
            it.attendance == SetoranAttendanceStatus.HADIR.name &&
              (it.learningType == SetoranLearningType.IQRA.name || it.learningType == SetoranLearningType.QURAN.name)
          }

          val (stage, progress, res) = if (latestHadir != null) {
            if (latestHadir.learningType == SetoranLearningType.IQRA.name) {
              Triple(
                "IQRA ${latestHadir.iqraLevel ?: 1}",
                "Halaman ${latestHadir.iqraPage ?: 1}",
                latestHadir.result ?: "-"
              )
            } else {
              Triple(
                "Al-Qur'an",
                "Surah ${latestHadir.quranSurah ?: "-"}: ${latestHadir.quranAyatStart ?: 1}-${latestHadir.quranAyatEnd ?: 1}",
                latestHadir.result ?: "-"
              )
            }
          } else {
            Triple("IQRA 1", "Belum ada progres", "-")
          }

          _uiState.value = _uiState.value.copy(
            records = recordList,
            attendanceStats = stats,
            currentStage = stage,
            lastProgress = progress,
            lastResult = res
          )
          loadTeacherNames(recordList)
        }
      }
    }
  }

  private val requestedTeacherIds = mutableSetOf<String>()

  private fun loadTeacherNames(records: List<SetoranDocument>) {
    records.map { it.actualTeacherId }.distinct()
      .filter { it.isNotBlank() && requestedTeacherIds.add(it) }
      .forEach { uid ->
        viewModelScope.launch {
          val name = userRepository.getUserProfile(uid).getOrNull()?.name?.takeIf { it.isNotBlank() } ?: return@launch
          _uiState.update { it.copy(teacherNames = it.teacherNames + (uid to name)) }
        }
      }
  }

  fun updateSetoranRecord(
    recordId: String,
    attendance: SetoranAttendanceStatus,
    learningType: SetoranLearningType,
    iqraLevel: Int?,
    iqraPage: Int?,
    quranSurah: String?,
    quranAyatStart: Int?,
    quranAyatEnd: Int?,
    quranJuz: Int?,
    result: SetoranResult?,
    notes: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
  ) {
    viewModelScope.launch {
      try {
        val existing = _uiState.value.records.find { it.id == recordId }
        if (existing == null) {
          onError("Data setoran tidak ditemukan.")
          return@launch
        }

        val myUid = auth.currentUser?.uid ?: ""
        if (existing.actualTeacherId != myUid) {
          onError("Hanya guru penilai asli yang dapat mengubah data setoran ini (BR-EDIT-001).")
          return@launch
        }

        if (_uiState.value.isPeriodClosed) {
          onError("Periode sudah DITUTUP. Tidak dapat mengubah setoran (BR-PERIOD-004).")
          return@launch
        }

        val updatedDoc = existing.copy(
          attendance = attendance.name,
          learningType = learningType.name,
          iqraLevel = iqraLevel,
          iqraPage = iqraPage,
          quranSurah = quranSurah,
          quranAyatStart = quranAyatStart,
          quranAyatEnd = quranAyatEnd,
          quranJuz = quranJuz,
          result = result?.name,
          notes = notes.trim()
        )

        val res = setoranRepository.updateRecord(updatedDoc)
        res.fold(
          onSuccess = {
            _uiState.value = _uiState.value.copy(toastMessage = "Perubahan tersimpan dan tercatat dalam riwayat.")
            onSuccess()
          },
          onFailure = { err ->
            val msg = err.message ?: "Gagal memperbarui setoran."
            onError(msg)
          }
        )
      } catch (e: Exception) {
        onError(e.message ?: "Terjadi kesalahan sistem saat memperbarui setoran.")
      }
    }
  }

  fun dismissToast() {
    _uiState.value = _uiState.value.copy(toastMessage = null)
  }
}
