package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuditRepository
import com.example.model.firestore.AuditLogDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

data class AdminAuditLogUiState(
  val isLoading: Boolean = true,
  val logs: List<AuditLogDocument> = emptyList(),
  val searchQuery: String = "",
  val selectedRoleFilter: String = "Semua",
  val selectedLogForDetail: AuditLogDocument? = null,
  val errorMessage: String? = null
) {
  val filteredLogs: List<AuditLogDocument>
    get() = logs.filter { log ->
      val matchesSearch = searchQuery.isBlank() ||
        log.actorId.contains(searchQuery, ignoreCase = true) ||
        log.action.contains(searchQuery, ignoreCase = true) ||
        log.entityType.contains(searchQuery, ignoreCase = true) ||
        log.details.contains(searchQuery, ignoreCase = true) ||
        (log.periodId?.contains(searchQuery, ignoreCase = true) == true)

      val matchesRole = when (selectedRoleFilter.uppercase()) {
        "SEMUA" -> true
        "ADMIN" -> log.actorRole.equals("ADMIN", ignoreCase = true)
        "GURU" -> log.actorRole.equals("TEACHER", ignoreCase = true) || log.actorRole.equals("GURU", ignoreCase = true)
        else -> log.actorRole.equals(selectedRoleFilter, ignoreCase = true)
      }

      matchesSearch && matchesRole
    }
}

class AdminAuditLogViewModel(
  private val auditRepository: AuditRepository = AuditRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(AdminAuditLogUiState())
  val uiState: StateFlow<AdminAuditLogUiState> = _uiState.asStateFlow()

  private var auditLogJob: kotlinx.coroutines.Job? = null

  init {
    loadAuditLogs()
  }

  fun retry() {
    loadAuditLogs()
  }

  private fun loadAuditLogs() {
    auditLogJob?.cancel()
    _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
    auditLogJob = auditRepository.observeAuditLogs(limit = 100).onEach { result ->
      result.onSuccess { logDocs ->
        _uiState.value = _uiState.value.copy(
          logs = logDocs,
          isLoading = false,
          errorMessage = null
        )
      }.onFailure { _ ->
        _uiState.value = _uiState.value.copy(
          logs = emptyList(),
          isLoading = false,
          errorMessage = "Gagal memuat jejak audit. Silakan coba lagi."
        )
      }
    }.launchIn(viewModelScope)
  }

  fun updateSearchQuery(query: String) {
    _uiState.value = _uiState.value.copy(searchQuery = query)
  }

  fun updateRoleFilter(role: String) {
    _uiState.value = _uiState.value.copy(selectedRoleFilter = role)
  }

  fun selectLogForDetail(log: AuditLogDocument?) {
    _uiState.value = _uiState.value.copy(selectedLogForDetail = log)
  }
}
