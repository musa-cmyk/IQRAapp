package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.StudentRepository
import com.example.model.firestore.StudentDocStatus
import com.example.model.firestore.StudentDocument
import com.example.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class AdminStudentViewModel(
  private val studentRepository: StudentRepository = StudentRepository()
) : ViewModel() {

  private val _studentsState = MutableStateFlow<UiState<List<StudentDocument>>>(UiState.Loading)
  val studentsState: StateFlow<UiState<List<StudentDocument>>> = _studentsState.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  init {
    loadStudents()
  }

  fun loadStudents() {
    viewModelScope.launch {
      _studentsState.value = UiState.Loading
      studentRepository.observeAllStudents()
        .catch { e ->
          _studentsState.value = UiState.Error(e.message ?: "Gagal memuat data siswa.")
        }
        .collect { list ->
          if (list.isEmpty()) {
            _studentsState.value = UiState.Empty("Belum ada siswa terdaftar. Silakan tambah siswa baru.")
          } else {
            _studentsState.value = UiState.Success(list)
          }
        }
    }
  }

  fun createStudent(
    name: String,
    className: String,
    studentNumber: String? = null,
    onComplete: (Boolean) -> Unit = {}
  ) {
    viewModelScope.launch {
      val doc = StudentDocument(
        name = name.trim(),
        className = className.trim(),
        status = StudentDocStatus.ACTIVE.name,
        studentNumber = studentNumber?.trim()?.ifBlank { null }
      )
      studentRepository.createStudent(doc)
        .onSuccess {
          _actionMessage.value = "Siswa '$name' berhasil ditambahkan."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal menambahkan siswa."
          onComplete(false)
        }
    }
  }

  fun updateStudent(
    student: StudentDocument,
    onComplete: (Boolean) -> Unit = {}
  ) {
    viewModelScope.launch {
      studentRepository.updateStudent(student)
        .onSuccess {
          _actionMessage.value = "Data siswa '${student.name}' berhasil diperbarui."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal memperbarui siswa."
          onComplete(false)
        }
    }
  }

  fun toggleStudentStatus(
    student: StudentDocument,
    onComplete: (Boolean) -> Unit = {}
  ) {
    viewModelScope.launch {
      val newStatus = if (student.status == StudentDocStatus.ACTIVE.name) {
        StudentDocStatus.INACTIVE
      } else {
        StudentDocStatus.ACTIVE
      }
      studentRepository.updateStatus(student.id, newStatus)
        .onSuccess {
          _actionMessage.value = "Status siswa '${student.name}' diubah menjadi ${newStatus.name}."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal mengubah status siswa."
          onComplete(false)
        }
    }
  }

  fun clearMessages() {
    _actionMessage.value = null
    _errorMessage.value = null
  }
}
