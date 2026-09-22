package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.FirestoreCollections
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.StudentAssignmentRepository
import com.example.data.repository.StudentRepository
import com.example.model.firestore.AssignmentDocStatus
import com.example.model.firestore.GroupDocStatus
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentDocStatus
import com.example.model.firestore.StudentDocument
import com.example.ui.common.UiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class GroupWithStudentCount(
  val group: GroupDocument,
  val studentCount: Int
)

data class SelectableStudentItem(
  val student: StudentDocument,
  val isAssignedInPeriod: Boolean,
  val assignedTeacherId: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class TeacherGroupViewModel(
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val studentRepository: StudentRepository = StudentRepository(),
  private val assignmentRepository: StudentAssignmentRepository = StudentAssignmentRepository(),
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) : ViewModel() {

  private val teacherUid: String
    get() = auth?.currentUser?.uid ?: ""

  // Active period observation
  private val _activePeriodState = MutableStateFlow<UiState<PeriodDocument?>>(UiState.Loading)
  val activePeriodState: StateFlow<UiState<PeriodDocument?>> = _activePeriodState.asStateFlow()

  // Current active period document
  private val activePeriodFlow = periodRepository.observeActivePeriod()
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  // Groups with count for current teacher in active period
  val groupsState: StateFlow<UiState<List<GroupWithStudentCount>>> = activePeriodFlow
    .flatMapLatest { period ->
      if (period == null) {
        flowOf(UiState.Empty("Belum ada periode aktif."))
      } else {
        combine(
          groupRepository.observeGroupsByTeacher(period.id, teacherUid),
          observeAllActiveAssignmentsInPeriod(period.id)
        ) { groups, assignments ->
          if (groups.isEmpty()) {
            UiState.Empty("Anda belum memiliki Kelompok Tahsin pada periode ini.")
          } else {
            val countsByGroup = assignments.groupingBy { it.groupId }.eachCount()
            val result = groups.map { g ->
              GroupWithStudentCount(
                group = g,
                studentCount = countsByGroup[g.id] ?: 0
              )
            }
            UiState.Success(result)
          }
        }
      }
    }
    .catch { e -> emit(UiState.Error(e.message ?: "Gagal memuat kelompok.")) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

  // Students available for assignment in current period
  val availableStudentsState: StateFlow<UiState<List<SelectableStudentItem>>> = activePeriodFlow
    .flatMapLatest { period ->
      if (period == null) {
        flowOf(UiState.Empty("Belum ada periode aktif."))
      } else {
        combine(
          studentRepository.observeActiveStudents(),
          observeAllActiveAssignmentsInPeriod(period.id)
        ) { students, assignments ->
          if (students.isEmpty()) {
            UiState.Empty("Belum ada data santri aktif.")
          } else {
            val assignmentByStudent = assignments.associateBy { it.studentId }
            val items = students.map { s ->
              val assignment = assignmentByStudent[s.id]
              SelectableStudentItem(
                student = s,
                isAssignedInPeriod = assignment != null && assignment.status == AssignmentDocStatus.ACTIVE.name,
                assignedTeacherId = assignment?.primaryTeacherId
              )
            }
            UiState.Success(items)
          }
        }
      }
    }
    .catch { e -> emit(UiState.Error(e.message ?: "Gagal memuat daftar santri.")) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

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

  fun createGroup(name: String, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      val period = activePeriodFlow.value
      if (period == null || period.status != PeriodDocStatus.ACTIVE.name) {
        _errorMessage.value = "Tidak ada periode aktif untuk membuat kelompok."
        onComplete(false)
        return@launch
      }
      if (teacherUid.isBlank()) {
        _errorMessage.value = "Guru belum diautentikasi."
        onComplete(false)
        return@launch
      }

      val newGroup = GroupDocument(
        periodId = period.id,
        name = name.trim(),
        primaryTeacherId = teacherUid,
        status = GroupDocStatus.ACTIVE.name
      )

      groupRepository.createGroup(newGroup)
        .onSuccess {
          _actionMessage.value = "Kelompok '${name.trim()}' berhasil dibuat."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal membuat kelompok."
          onComplete(false)
        }
    }
  }

  fun updateGroup(group: GroupDocument, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      groupRepository.updateGroup(group)
        .onSuccess {
          _actionMessage.value = "Kelompok '${group.name}' berhasil diperbarui."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal memperbarui kelompok."
          onComplete(false)
        }
    }
  }

  /**
   * Assigns students to the selected group in the active period using StudentAssignmentRepository.
   */
  fun assignStudentsToGroup(
    groupId: String,
    studentIds: List<String>,
    onComplete: (Boolean) -> Unit = {}
  ) {
    viewModelScope.launch {
      val period = activePeriodFlow.value
      if (period == null || period.status != PeriodDocStatus.ACTIVE.name) {
        _errorMessage.value = "Tidak ada periode aktif untuk menetapkan siswa."
        onComplete(false)
        return@launch
      }

      var successCount = 0
      var failureError: String? = null

      for (studentId in studentIds) {
        val result = assignmentRepository.assignStudentToOwnGroup(
          periodId = period.id,
          studentId = studentId,
          groupId = groupId
        )

        result.onSuccess {
          successCount++
        }.onFailure { e ->
          val msg = if (e.message?.contains("sudah terdaftar") == true || e.message?.contains("sudah memiliki") == true) {
            "Siswa sudah memiliki pembimbing/kelompok aktif pada periode ini."
          } else {
            e.message ?: "Gagal menetapkan siswa."
          }
          failureError = msg
        }
      }

      if (successCount > 0 && failureError == null) {
        _actionMessage.value = "Berhasil menambahkan $successCount santri ke kelompok."
        onComplete(true)
      } else if (successCount > 0 && failureError != null) {
        _actionMessage.value = "Berhasil menambahkan $successCount santri. Catatan: $failureError"
        onComplete(true)
      } else {
        _errorMessage.value = failureError ?: "Gagal menambahkan santri ke kelompok."
        onComplete(false)
      }
    }
  }

  fun clearMessages() {
    _actionMessage.value = null
    _errorMessage.value = null
  }

  /**
   * Helper flow to listen to all active assignments in the given period.
   */
  private fun observeAllActiveAssignmentsInPeriod(periodId: String): Flow<List<StudentAssignmentDocument>> = callbackFlow {
    val registration = firestore.collection(FirestoreCollections.STUDENT_ASSIGNMENTS)
      .whereEqualTo("periodId", periodId)
      .whereEqualTo("status", AssignmentDocStatus.ACTIVE.name)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          trySend(emptyList())
          return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
          doc.toObject(StudentAssignmentDocument::class.java)?.copy(id = doc.id)
        } ?: emptyList()
        trySend(items)
      }
    awaitClose { registration.remove() }
  }
}
