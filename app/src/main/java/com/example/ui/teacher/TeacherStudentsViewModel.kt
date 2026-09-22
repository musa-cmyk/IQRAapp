package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentDocument
import com.example.ui.common.UiState
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TeacherStudentItem(
  val assignment: StudentAssignmentDocument,
  val student: StudentDocument,
  val groupName: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class TeacherStudentsViewModel(
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val assignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val studentRepository: StudentRepository = StudentRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) : ViewModel() {

  private val teacherUid: String
    get() = auth?.currentUser?.uid ?: ""

  private val _activePeriodState = MutableStateFlow<UiState<PeriodDocument?>>(UiState.Loading)
  val activePeriodState: StateFlow<UiState<PeriodDocument?>> = _activePeriodState.asStateFlow()

  private val activePeriodFlow = periodRepository.observeActivePeriod()
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  val studentsState: StateFlow<UiState<List<TeacherStudentItem>>> = activePeriodFlow
    .flatMapLatest { period ->
      if (period == null || period.status != PeriodDocStatus.ACTIVE.name) {
        flowOf(UiState.Empty("Belum ada periode aktif."))
      } else {
        combine(
          assignmentRepository.observeAssignmentsByTeacher(period.id, teacherUid),
          studentRepository.observeAllStudents(),
          groupRepository.observeGroupsByTeacher(period.id, teacherUid)
        ) { assignments, allStudents, groups ->
          val activeAssignments = assignments.filter { it.status == AssignmentDocStatus.ACTIVE.name }
          if (activeAssignments.isEmpty()) {
            UiState.Empty("Belum ada santri aktif dalam bimbingan Anda pada periode ini.")
          } else {
            val studentMap = allStudents.associateBy { it.id }
            val groupMap = groups.associateBy { it.id }

            val items = activeAssignments.mapNotNull { assignment ->
              val student = studentMap[assignment.studentId]
              if (student != null) {
                TeacherStudentItem(
                  assignment = assignment,
                  student = student,
                  groupName = groupMap[assignment.groupId]?.name ?: "Kelompok"
                )
              } else null
            }

            if (items.isEmpty()) {
              UiState.Empty("Belum ada santri aktif dalam bimbingan Anda pada periode ini.")
            } else {
              UiState.Success(items)
            }
          }
        }
      }
    }
    .catch { e -> emit(UiState.Error(e.message ?: "Gagal memuat data santri bimbingan.")) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

  init {
    viewModelScope.launch {
      periodRepository.observeActivePeriod()
        .catch { e -> _activePeriodState.value = UiState.Error(e.message ?: "Gagal memuat periode aktif.") }
        .collect { period ->
          if (period == null || period.status != PeriodDocStatus.ACTIVE.name) {
            _activePeriodState.value = UiState.Empty("Belum ada periode aktif.")
          } else {
            _activePeriodState.value = UiState.Success(period)
          }
        }
    }
  }
}
