package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.FirestoreCollections
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.data.repository.SubstituteRepository
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.GroupDocStatus
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.SetoranAttendanceStatus
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.SetoranLearningType
import com.example.model.firestore.SetoranResult
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentDocStatus
import com.example.model.firestore.StudentDocument
import com.example.model.firestore.SubstituteAccessDocStatus
import com.example.model.firestore.SubstituteAccessDocument
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.Calendar

data class AccessibleGroupItem(
  val group: GroupDocument,
  val isSubstitute: Boolean = false,
  val primaryTeacherId: String = group.primaryTeacherId,
  val substituteAccess: SubstituteAccessDocument? = null
)

data class GroupStudentItem(
  val student: StudentDocument,
  val assignment: StudentAssignmentDocument,
  val hasRecordedToday: Boolean = false
)

data class DerivedProgress(
  val summaryText: String,
  val learningType: String,
  val iqraLevel: Int? = null,
  val iqraPage: Int? = null,
  val quranSurah: String? = null,
  val quranAyatStart: Int? = null,
  val quranAyatEnd: Int? = null,
  val quranJuz: Int? = null,
  val result: String? = null
)

data class SetoranFormState(
  val attendance: SetoranAttendanceStatus = SetoranAttendanceStatus.HADIR,
  val learningType: SetoranLearningType = SetoranLearningType.IQRA,
  val iqraLevel: Int = 1,
  val iqraPage: String = "1",
  val quranSurah: String = "Al-Fatihah",
  val quranAyatMulai: String = "1",
  val quranAyatAkhir: String = "7",
  val quranJuz: Int = 1,
  val quranHalaman: String = "1",
  val hasil: SetoranResult = SetoranResult.LANJUT,
  val notes: String = ""
)

class SetoranViewModel(
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val studentRepository: StudentRepository = StudentRepository(),
  private val studentAssignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val substituteRepository: SubstituteRepository = SubstituteRepository(),
  private val setoranRepository: SetoranRepository = SetoranRepository(),
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

  private val _activePeriod = MutableStateFlow<PeriodDocument?>(null)
  val activePeriod: StateFlow<PeriodDocument?> = _activePeriod.asStateFlow()

  private val _accessibleGroups = MutableStateFlow<List<AccessibleGroupItem>>(emptyList())
  val accessibleGroups: StateFlow<List<AccessibleGroupItem>> = _accessibleGroups.asStateFlow()

  private val _selectedGroup = MutableStateFlow<AccessibleGroupItem?>(null)
  val selectedGroup: StateFlow<AccessibleGroupItem?> = _selectedGroup.asStateFlow()

  private val _groupStudents = MutableStateFlow<List<GroupStudentItem>>(emptyList())
  val groupStudents: StateFlow<List<GroupStudentItem>> = _groupStudents.asStateFlow()

  private val _selectedStudent = MutableStateFlow<GroupStudentItem?>(null)
  val selectedStudent: StateFlow<GroupStudentItem?> = _selectedStudent.asStateFlow()

  private val _studentRecords = MutableStateFlow<List<SetoranDocument>>(emptyList())
  val studentRecords: StateFlow<List<SetoranDocument>> = _studentRecords.asStateFlow()

  private val _previousProgress = MutableStateFlow<DerivedProgress?>(null)
  val previousProgress: StateFlow<DerivedProgress?> = _previousProgress.asStateFlow()

  private val _formState = MutableStateFlow(SetoranFormState())
  val formState: StateFlow<SetoranFormState> = _formState.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  private val _successMessage = MutableStateFlow<String?>(null)
  val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

  private val _savedRecordId = MutableStateFlow<String?>(null)
  val savedRecordId: StateFlow<String?> = _savedRecordId.asStateFlow()

  private var recordsJob: Job? = null
  private var studentsJob: Job? = null

  init {
    loadActivePeriodAndGroups()
  }

  fun loadActivePeriodAndGroups() {
    viewModelScope.launch {
      periodRepository.observeActivePeriod().collect { period ->
        _activePeriod.value = period
        if (period == null || period.status != PeriodDocStatus.ACTIVE.name) {
          _accessibleGroups.value = emptyList()
          _selectedGroup.value = null
          _groupStudents.value = emptyList()
          _selectedStudent.value = null
          _errorMessage.value = "Belum ada periode aktif. Hubungi administrator."
          return@collect
        }

        _errorMessage.value = null
        val teacherUid = auth.currentUser?.uid
        if (teacherUid.isNullOrBlank()) {
          _errorMessage.value = "Sesi login guru tidak valid."
          return@collect
        }

        // Combine primary teacher groups with active substitute groups
        combine(
          groupRepository.observeGroupsByTeacher(period.id, teacherUid),
          substituteRepository.observeActiveSubstitutesForTeacher(teacherUid)
        ) { primaryGroups, substitutes ->
          val now = Timestamp.now().seconds
          val primaryItems = primaryGroups
            .filter { it.status == GroupDocStatus.ACTIVE.name }
            .map { AccessibleGroupItem(group = it, isSubstitute = false, primaryTeacherId = it.primaryTeacherId) }

          val substituteItems = substitutes.filter { access ->
            access.periodId == period.id &&
              access.status == SubstituteAccessDocStatus.ACTIVE.name &&
              (access.startAt == null || now >= access.startAt.seconds) &&
              (access.endAt == null || now <= access.endAt.seconds)
          }.mapNotNull { access ->
            val group = groupRepository.getGroup(access.groupId).getOrNull()
            if (group != null && group.status == GroupDocStatus.ACTIVE.name) {
              AccessibleGroupItem(
                group = group,
                isSubstitute = true,
                primaryTeacherId = access.primaryTeacherId.ifBlank { group.primaryTeacherId },
                substituteAccess = access
              )
            } else null
          }

          // Combine without duplicates
          val allGroups = (primaryItems + substituteItems).distinctBy { it.group.id }
          allGroups
        }.collect { groups ->
          _accessibleGroups.value = groups
          if (groups.isNotEmpty() && _selectedGroup.value == null) {
            selectGroup(groups.first())
          } else if (groups.isEmpty()) {
            _selectedGroup.value = null
            _groupStudents.value = emptyList()
            _selectedStudent.value = null
          }
        }
      }
    }
  }

  fun selectGroup(groupItem: AccessibleGroupItem) {
    _selectedGroup.value = groupItem
    _selectedStudent.value = null
    _previousProgress.value = null
    _studentRecords.value = emptyList()

    val period = _activePeriod.value ?: return
    studentsJob?.cancel()
    studentsJob = viewModelScope.launch {
      // Observe assignments for group
      combine(
        studentAssignmentRepository.observeAssignmentsByGroup(period.id, groupItem.group.id),
        studentRepository.observeAllStudents()
      ) { assignments, allStudents ->
        val activeAssignments = assignments.filter { it.status == AssignmentDocStatus.ACTIVE.name }
        val studentMap = allStudents.associateBy { it.id }

        activeAssignments.mapNotNull { assignment ->
          val student = studentMap[assignment.studentId]
          if (student != null && student.status == StudentDocStatus.ACTIVE.name) {
            GroupStudentItem(
              student = student,
              assignment = assignment,
              hasRecordedToday = false
            )
          } else null
        }.sortedBy { it.student.name }
      }.collect { students ->
        _groupStudents.value = students
        if (students.isNotEmpty() && _selectedStudent.value == null) {
          selectStudent(students.first())
        }
      }
    }
  }

  fun selectStudent(studentItem: GroupStudentItem) {
    _selectedStudent.value = studentItem
    _errorMessage.value = null
    _successMessage.value = null
    val period = _activePeriod.value ?: return

    recordsJob?.cancel()
    recordsJob = viewModelScope.launch {
      setoranRepository.observeRecordsByStudent(period.id, studentItem.student.id).collect { records ->
        _studentRecords.value = records
        deriveProgressAndPopulateForm(records)
      }
    }
  }

  fun selectNextStudent() {
    val current = _selectedStudent.value ?: return
    val list = _groupStudents.value
    val currentIndex = list.indexOfFirst { it.student.id == current.student.id }
    if (currentIndex != -1 && currentIndex < list.size - 1) {
      selectStudent(list[currentIndex + 1])
    }
  }

  private fun deriveProgressAndPopulateForm(records: List<SetoranDocument>) {
    val latestHadir = records.firstOrNull {
      it.attendance == SetoranAttendanceStatus.HADIR.name &&
        (it.learningType == SetoranLearningType.IQRA.name || it.learningType == SetoranLearningType.QURAN.name)
    }

    if (latestHadir == null) {
      _previousProgress.value = DerivedProgress(
        summaryText = "Belum ada riwayat setoran",
        learningType = "IQRA"
      )
      // Keep or reset default IQRA 1
      _formState.value = _formState.value.copy(
        learningType = SetoranLearningType.IQRA,
        iqraLevel = 1,
        iqraPage = "1",
        hasil = SetoranResult.LANJUT
      )
      return
    }

    if (latestHadir.learningType == SetoranLearningType.IQRA.name) {
      val lvl = latestHadir.iqraLevel ?: 1
      val page = latestHadir.iqraPage ?: 1
      val res = latestHadir.result ?: SetoranResult.LANJUT.name

      _previousProgress.value = DerivedProgress(
        summaryText = "Terakhir: IQRA $lvl • Halaman $page • $res",
        learningType = "IQRA",
        iqraLevel = lvl,
        iqraPage = page,
        result = res
      )

      val nextLvl = lvl
      val nextPage = if (res == SetoranResult.LANJUT.name) {
        minOf(page + 1, 32)
      } else {
        page
      }

      _formState.value = _formState.value.copy(
        learningType = SetoranLearningType.IQRA,
        iqraLevel = nextLvl,
        iqraPage = nextPage.toString(),
        hasil = SetoranResult.LANJUT
      )
    } else {
      val surah = latestHadir.quranSurah ?: "Al-Baqarah"
      val start = latestHadir.quranAyatStart ?: 1
      val end = latestHadir.quranAyatEnd ?: 1
      val juz = latestHadir.quranJuz ?: 1
      val res = latestHadir.result ?: SetoranResult.LANJUT.name

      _previousProgress.value = DerivedProgress(
        summaryText = "Terakhir: $surah • Ayat $start–$end • $res",
        learningType = "QURAN",
        quranSurah = surah,
        quranAyatStart = start,
        quranAyatEnd = end,
        quranJuz = juz,
        result = res
      )

      val nextStart = if (res == SetoranResult.LANJUT.name) end + 1 else start
      val nextEnd = if (res == SetoranResult.LANJUT.name) end + 5 else end

      _formState.value = _formState.value.copy(
        learningType = SetoranLearningType.QURAN,
        quranSurah = surah,
        quranAyatMulai = nextStart.toString(),
        quranAyatAkhir = nextEnd.toString(),
        quranJuz = juz,
        hasil = SetoranResult.LANJUT
      )
    }
  }

  fun updateAttendance(status: SetoranAttendanceStatus) {
    _formState.value = _formState.value.copy(attendance = status)
  }

  fun updateLearningType(type: SetoranLearningType) {
    _formState.value = _formState.value.copy(learningType = type)
  }

  fun updateIqra(level: Int, page: String) {
    _formState.value = _formState.value.copy(iqraLevel = level, iqraPage = page)
  }

  fun updateQuran(surah: String, ayatMulai: String, ayatAkhir: String, juz: Int, page: String) {
    _formState.value = _formState.value.copy(
      quranSurah = surah,
      quranAyatMulai = ayatMulai,
      quranAyatAkhir = ayatAkhir,
      quranJuz = juz,
      quranHalaman = page
    )
  }

  fun updateHasil(result: SetoranResult) {
    _formState.value = _formState.value.copy(hasil = result)
  }

  fun updateNotes(notes: String) {
    _formState.value = _formState.value.copy(notes = notes)
  }

  fun dismissMessage() {
    _errorMessage.value = null
    _successMessage.value = null
  }

  fun submitSetoran() {
    if (_isSubmitting.value) return

    val period = _activePeriod.value
    if (period == null || period.status != PeriodDocStatus.ACTIVE.name) {
      _errorMessage.value = "Periode sudah DITUTUP. Tidak dapat menambah setoran baru (BR-PERIOD-004)."
      return
    }

    val groupItem = _selectedGroup.value
    if (groupItem == null) {
      _errorMessage.value = "Pilih kelompok terlebih dahulu."
      return
    }

    // Check if substitute access has expired
    if (groupItem.isSubstitute) {
      val access = groupItem.substituteAccess
      val now = Timestamp.now().seconds
      if (access != null && access.endAt != null && now > access.endAt.seconds) {
        _errorMessage.value = "Akses guru pengganti telah kedaluwarsa. Tidak dapat menambah setoran baru."
        return
      }
    }

    val studentItem = _selectedStudent.value
    if (studentItem == null) {
      _errorMessage.value = "Pilih santri terlebih dahulu."
      return
    }

    val form = _formState.value
    val isHadir = form.attendance == SetoranAttendanceStatus.HADIR

    var validatedIqraLevel: Int? = null
    var validatedIqraPage: Int? = null
    var validatedQuranSurah: String? = null
    var validatedAyatStart: Int? = null
    var validatedAyatEnd: Int? = null
    var validatedQuranJuz: Int? = null
    var validatedQuranPage: Int? = null
    var validatedResult: String? = null

    if (isHadir) {
      if (form.learningType == SetoranLearningType.IQRA) {
        if (form.iqraLevel !in 1..6) {
          _errorMessage.value = "Tingkat IQRA harus berupa angka 1 sampai 6."
          return
        }
        val page = form.iqraPage.toIntOrNull()
        if (page == null || page < 1 || page > 32) {
          _errorMessage.value = "Halaman IQRA harus berupa angka valid (1-32)."
          return
        }
        validatedIqraLevel = form.iqraLevel
        validatedIqraPage = page
        validatedResult = form.hasil.name
      } else {
        if (form.quranSurah.isBlank()) {
          _errorMessage.value = "Nama Surah Al-Qur'an wajib diisi (BR-DEPOSIT-007)."
          return
        }
        val start = form.quranAyatMulai.toIntOrNull()
        val end = form.quranAyatAkhir.toIntOrNull()
        if (start == null || start < 1) {
          _errorMessage.value = "Ayat Mulai harus berupa angka positif minimal 1 (BR-DEPOSIT-008)."
          return
        }
        if (end == null || end < 1) {
          _errorMessage.value = "Ayat Akhir harus berupa angka positif minimal 1 (BR-DEPOSIT-008)."
          return
        }
        if (start > end) {
          _errorMessage.value = "Rentang ayat tidak valid: Ayat Mulai ($start) tidak boleh lebih besar dari Ayat Akhir ($end)."
          return
        }
        validatedQuranSurah = form.quranSurah.trim()
        validatedAyatStart = start
        validatedAyatEnd = end
        validatedQuranJuz = form.quranJuz
        validatedQuranPage = form.quranHalaman.toIntOrNull()
        validatedResult = form.hasil.name
      }
    }

    _isSubmitting.value = true
    _errorMessage.value = null

    viewModelScope.launch {
      try {
        val currentUserId = auth.currentUser?.uid ?: ""
        val canonicalPrimaryTeacher = studentItem.assignment.primaryTeacherId.ifBlank {
          groupItem.primaryTeacherId
        }

        val recordDoc = SetoranDocument(
          periodId = period.id,
          studentId = studentItem.student.id,
          groupId = groupItem.group.id,
          primaryTeacherId = canonicalPrimaryTeacher,
          actualTeacherId = currentUserId,
          recordedAt = Timestamp.now(),
          attendance = form.attendance.name,
          learningType = form.learningType.name,
          iqraLevel = validatedIqraLevel,
          iqraPage = validatedIqraPage,
          quranJuz = validatedQuranJuz,
          quranSurah = validatedQuranSurah,
          quranAyatStart = validatedAyatStart,
          quranAyatEnd = validatedAyatEnd,
          quranPage = validatedQuranPage,
          result = validatedResult,
          notes = form.notes.trim()
        )

        val result = setoranRepository.createRecord(recordDoc)
        result.fold(
          onSuccess = { recordId ->
            _savedRecordId.value = recordId
            _successMessage.value = if (isHadir) {
              "Setoran ${studentItem.student.name} berhasil disimpan."
            } else {
              "Kehadiran (${form.attendance.name}) ${studentItem.student.name} berhasil dicatat."
            }
          },
          onFailure = { err ->
            _errorMessage.value = err.message ?: "Gagal menyimpan setoran santri."
          }
        )
      } catch (e: Exception) {
        _errorMessage.value = e.message ?: "Terjadi kesalahan sistem saat menyimpan setoran."
      } finally {
        _isSubmitting.value = false
      }
    }
  }
}
