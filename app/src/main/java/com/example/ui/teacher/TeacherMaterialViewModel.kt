package com.example.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MaterialRepository
import com.example.model.firestore.MaterialDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class TeacherMaterialUiState(
  val isLoading: Boolean = true,
  val materials: List<MaterialDocument> = emptyList(),
  val categories: List<String> = listOf("Semua"),
  val selectedCategory: String = "Semua",
  val errorMessage: String? = null
)

class TeacherMaterialViewModel(
  private val materialRepository: MaterialRepository = MaterialRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(TeacherMaterialUiState())
  val uiState: StateFlow<TeacherMaterialUiState> = _uiState.asStateFlow()

  init {
    loadMaterials()
  }

  fun loadMaterials() {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
      materialRepository.observePublishedMaterials()
        .catch { e ->
          _uiState.value = _uiState.value.copy(
            isLoading = false,
            errorMessage = e.message ?: "Gagal memuat materi."
          )
        }
        .collect { list ->
          val distinctCategories = mutableListOf("Semua")
          val fromItems = list.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
          // Include default standard categories if needed, then items
          val defaults = listOf("Pedoman Guru", "Video Tahsin", "Buku Panduan", "Materi Qur'an")
          defaults.forEach { if (!distinctCategories.contains(it)) distinctCategories.add(it) }
          fromItems.forEach { if (!distinctCategories.contains(it)) distinctCategories.add(it) }

          _uiState.value = _uiState.value.copy(
            isLoading = false,
            materials = list,
            categories = distinctCategories
          )
        }
    }
  }

  fun selectCategory(category: String) {
    _uiState.value = _uiState.value.copy(selectedCategory = category)
  }

  fun clearError() {
    _uiState.value = _uiState.value.copy(errorMessage = null)
  }
}
