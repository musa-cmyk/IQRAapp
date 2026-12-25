package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.license.LicenseStatus
import com.example.data.repository.AuditRepository
import com.example.data.repository.SchoolProfileRepository
import com.example.model.SchoolProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class SchoolProfileUiState(
  val isLoaded: Boolean = false,
  val profile: SchoolProfile = SchoolProfile(),
  val isEditing: Boolean = false,
  val isSaving: Boolean = false,
  val errorMessage: String? = null
)

class SchoolProfileViewModel(
  private val repository: SchoolProfileRepository = SchoolProfileRepository(),
  private val auditRepository: AuditRepository = AuditRepository()
) : ViewModel() {
  private val _uiState = MutableStateFlow(SchoolProfileUiState())
  val uiState: StateFlow<SchoolProfileUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      repository.observe().collect { profile -> _uiState.update { it.copy(isLoaded = true, profile = profile) } }
    }
  }

  fun openEditor() = _uiState.update { it.copy(isEditing = true, errorMessage = null) }

  fun closeEditor() = _uiState.update { if (it.isSaving) it else it.copy(isEditing = false, errorMessage = null) }

  fun save(input: SchoolProfile) {
    if (_uiState.value.isSaving) return
    val profile = input.cleaned()
    if (!profile.isFilled) {
      _uiState.update { it.copy(errorMessage = "Nama sekolah wajib diisi.") }
      return
    }
    if (LicenseStatus.isSuspended.value) {
      _uiState.update { it.copy(errorMessage = LicenseStatus.SUSPENDED_MESSAGE) }
      return
    }
    _uiState.update { it.copy(isSaving = true, errorMessage = null) }
    viewModelScope.launch {
      // Tanpa internet Firestore menunggu terus, jadi dibatasi supaya tombolnya tidak berputar selamanya.
      val result = withTimeoutOrNull(SAVE_TIMEOUT_MS) { repository.save(profile) }
      val error = result?.exceptionOrNull()
      _uiState.update {
        when {
          result == null -> it.copy(
            isSaving = false,
            errorMessage = "Server belum menjawab. Periksa internet Anda. Perubahan dikirim otomatis setelah tersambung lagi."
          )
          error != null -> it.copy(isSaving = false, errorMessage = message(error))
          else -> it.copy(isSaving = false, isEditing = false, profile = profile)
        }
      }
      if (result?.isSuccess == true) {
        auditRepository.logAudit(
          action = "UPDATE_SCHOOL_PROFILE",
          entityType = "APP_CONFIG",
          entityId = "school",
          details = "Mengubah identitas sekolah untuk laporan: ${profile.name}"
        )
      }
    }
  }

  private fun message(error: Throwable) =
    if (error is FirebaseFirestoreException && error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
      "Server belum mengizinkan perubahan ini. Hubungi pengembang aplikasi."
    } else {
      "Identitas sekolah gagal disimpan. Coba lagi."
    }

  private companion object {
    const val SAVE_TIMEOUT_MS = 15_000L
  }
}
