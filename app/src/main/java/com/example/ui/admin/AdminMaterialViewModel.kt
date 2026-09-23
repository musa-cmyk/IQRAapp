package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MaterialRepository
import com.example.model.firestore.MaterialDocStatus
import com.example.model.firestore.MaterialDocType
import com.example.model.firestore.MaterialDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class AdminMaterialUiState(
  val isLoading: Boolean = true,
  val materials: List<MaterialDocument> = emptyList(),
  val isSaving: Boolean = false,
  val errorMessage: String? = null,
  val successMessage: String? = null,
  val editingMaterial: MaterialDocument? = null,
  val showDialog: Boolean = false
)

class AdminMaterialViewModel(
  private val materialRepository: MaterialRepository = MaterialRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(AdminMaterialUiState())
  val uiState: StateFlow<AdminMaterialUiState> = _uiState.asStateFlow()

  init {
    loadMaterials()
  }

  fun loadMaterials() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
      materialRepository.observeAllMaterials()
        .catch { e ->
          _uiState.value = _uiState.value.copy(
            isLoading = false,
            errorMessage = e.message ?: "Gagal memuat daftar materi."
          )
        }
        .collect { list ->
          _uiState.value = _uiState.value.copy(
            isLoading = false,
            materials = list
          )
        }
    }
  }

  fun openCreateDialog() {
    _uiState.value = _uiState.value.copy(
      editingMaterial = null,
      showDialog = true,
      errorMessage = null,
      successMessage = null
    )
  }

  fun openEditDialog(material: MaterialDocument) {
    _uiState.value = _uiState.value.copy(
      editingMaterial = material,
      showDialog = true,
      errorMessage = null,
      successMessage = null
    )
  }

  fun dismissDialog() {
    _uiState.value = _uiState.value.copy(
      editingMaterial = null,
      showDialog = false
    )
  }

  fun saveMaterial(
    id: String?,
    title: String,
    description: String,
    category: String,
    type: String,
    url: String,
    status: String,
    order: Int
  ) {
    val cleanTitle = title.trim()
    val cleanCategory = category.trim()
    val cleanUrl = url.trim()

    if (cleanTitle.isBlank()) {
      _uiState.value = _uiState.value.copy(errorMessage = "Judul materi tidak boleh kosong.")
      return
    }
    if (cleanCategory.isBlank()) {
      _uiState.value = _uiState.value.copy(errorMessage = "Kategori tidak boleh kosong.")
      return
    }
    if (cleanUrl.isBlank()) {
      _uiState.value = _uiState.value.copy(errorMessage = "URL materi tidak boleh kosong.")
      return
    }
    if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
      _uiState.value = _uiState.value.copy(errorMessage = "URL harus diawali http:// atau https://")
      return
    }

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, successMessage = null)

      val isNew = id.isNullOrBlank()
      val materialToSave = MaterialDocument(
        id = id ?: "",
        title = cleanTitle,
        description = description.trim(),
        category = cleanCategory,
        type = type,
        url = cleanUrl,
        status = status,
        order = order
      )

      val result = if (isNew) {
        materialRepository.createMaterial(materialToSave)
      } else {
        materialRepository.updateMaterial(materialToSave)
      }

      if (result.isSuccess) {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          showDialog = false,
          editingMaterial = null,
          successMessage = if (isNew) "Materi berhasil ditambahkan." else "Materi berhasil diperbarui."
        )
      } else {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          errorMessage = result.exceptionOrNull()?.message ?: "Gagal menyimpan materi."
        )
      }
    }
  }

  fun deleteMaterial(materialId: String) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, successMessage = null)
      val result = materialRepository.deleteMaterial(materialId)
      if (result.isSuccess) {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          successMessage = "Materi berhasil dihapus."
        )
      } else {
        _uiState.value = _uiState.value.copy(
          isSaving = false,
          errorMessage = result.exceptionOrNull()?.message ?: "Gagal menghapus materi."
        )
      }
    }
  }

  fun clearMessages() {
    _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
  }
}
