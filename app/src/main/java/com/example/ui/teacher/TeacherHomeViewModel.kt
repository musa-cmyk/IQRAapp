package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GroupRepository
import com.example.data.repository.MaterialRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.data.user.UserRepository
import com.example.model.UserProfile
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.MaterialDocument
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.StudentAssignmentDocument
import com.example.util.DateUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

data class TeacherRecentActivityItem(
  val record: SetoranDocument,
  val studentName: String
)

data class TeacherHomeUiState(
  val isLoading: Boolean = true,
  val teacherProfile: UserProfile? = null,
  val activePeriod: PeriodDocument? = null,
  val myGroups: List<GroupDocument> = emptyList(),
  val myAssignments: List<StudentAssignmentDocument> = emptyList(),
  val recentActivities: List<TeacherRecentActivityItem> = emptyList(),
  val materials: List<MaterialDocument> = emptyList(),
  val todaySetoranCount: Int = 0,
  val belumTercatatCount: Int = 0,
  val errorMessage: String? = null
) {
  val hasActivePeriod: Boolean
    get() = activePeriod != null && activePeriod.status == PeriodDocStatus.ACTIVE.name

  val groupsCount: Int
    get() = myGroups.size

  val studentsCount: Int
    get() = myAssignments.size

  val groupsSubtitle: String
    get() = if (myGroups.isEmpty()) "Belum ada kelompok" else myGroups.joinToString(", ") { it.name }
}

class TeacherHomeViewModel(
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
  private val userRepository: UserRepository = UserRepository(),
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val studentAssignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val setoranRepository: SetoranRepository = SetoranRepository(),
  private val materialRepository: MaterialRepository = MaterialRepository(),
  private val studentRepository: StudentRepository = StudentRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(TeacherHomeUiState())
  val uiState: StateFlow<TeacherHomeUiState> = _uiState.asStateFlow()

  private var studentNameCache: Map<String, String> = emptyMap()

  init {
    loadInitialData()
  }

  private fun loadInitialData() {
    val uid = auth?.currentUser?.uid

    // 1. Observe logged-in teacher profile
    if (uid != null) {
      userRepository.observeUserProfile(uid).onEach { profile ->
        _uiState.value = _uiState.value.copy(teacherProfile = profile)
      }.launchIn(viewModelScope)
    }

    // 2. Observe materials
    materialRepository.observePublishedMaterials().onEach { mats ->
      _uiState.value = _uiState.value.copy(materials = mats)
    }.launchIn(viewModelScope)

    // 3. Observe all students to have name lookup
    studentRepository.observeAllStudents().onEach { students ->
      studentNameCache = students.associate { it.id to it.name }
      refreshActivities()
    }.launchIn(viewModelScope)

    // 4. Observe active period
    periodRepository.observeActivePeriod().onEach { period ->
      _uiState.value = _uiState.value.copy(
        activePeriod = period,
        isLoading = false
      )
      if (period != null && uid != null) {
        listenToTeacherPeriodData(period.id, uid)
      } else {
        _uiState.value = _uiState.value.copy(
          myGroups = emptyList(),
          myAssignments = emptyList(),
          recentActivities = emptyList(),
          todaySetoranCount = 0,
          belumTercatatCount = 0
        )
      }
    }.launchIn(viewModelScope)
  }

  private var rawRecentRecords: List<SetoranDocument> = emptyList()

  private fun refreshActivities() {
    val items = rawRecentRecords.map { r ->
      TeacherRecentActivityItem(
        record = r,
        studentName = studentNameCache[r.studentId]?.ifBlank { "Santri" } ?: "Santri"
      )
    }
    _uiState.value = _uiState.value.copy(recentActivities = items)
  }

  private fun listenToTeacherPeriodData(periodId: String, teacherId: String) {
    // 1. Observe Groups
    groupRepository.observeGroupsByTeacher(periodId, teacherId).onEach { groups ->
      _uiState.value = _uiState.value.copy(myGroups = groups)
    }.launchIn(viewModelScope)

    // 2. Observe Student Assignments
    studentAssignmentRepository.observeAssignmentsByTeacher(periodId, teacherId).onEach { assignments ->
      val todayStudentIds = rawRecentRecords
        .filter { DateUtils.isToday(it.recordedAt) }
        .map { it.studentId }
        .toSet()
      val belumTercatat = assignments.count { it.studentId !in todayStudentIds }

      _uiState.value = _uiState.value.copy(
        myAssignments = assignments,
        belumTercatatCount = belumTercatat
      )
    }.launchIn(viewModelScope)

    // 3. Observe Setoran Records evaluated by this teacher
    setoranRepository.observeRecordsByActualTeacher(periodId, teacherId).onEach { records ->
      rawRecentRecords = records.take(5)
      val todayRecords = records.filter { DateUtils.isToday(it.recordedAt) }
      val todayStudentIds = todayRecords.map { it.studentId }.toSet()
      val assignments = _uiState.value.myAssignments
      val belumTercatat = assignments.count { it.studentId !in todayStudentIds }

      refreshActivities()

      _uiState.value = _uiState.value.copy(
        todaySetoranCount = todayRecords.size,
        belumTercatatCount = belumTercatat
      )
    }.launchIn(viewModelScope)
  }
}
