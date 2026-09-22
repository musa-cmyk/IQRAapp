package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.PeriodRepository
import com.example.model.firestore.PeriodDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.ui.common.UiState
import com.example.util.DateUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class AdminPeriodViewModel(
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) : ViewModel() {

  private val _periodsState = MutableStateFlow<UiState<List<PeriodDocument>>>(UiState.Loading)
  val periodsState: StateFlow<UiState<List<PeriodDocument>>> = _periodsState.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  init {
    loadPeriods()
  }

  fun loadPeriods() {
    viewModelScope.launch {
      _periodsState.value = UiState.Loading
      periodRepository.observeAllPeriods()
        .catch { e ->
          _periodsState.value = UiState.Error(e.message ?: "Gagal memuat data periode.")
        }
        .collect { list ->
          if (list.isEmpty()) {
            _periodsState.value = UiState.Empty("Belum ada periode. Silakan tambah periode baru.")
          } else {
            _periodsState.value = UiState.Success(list)
          }
        }
    }
  }

  fun createPeriod(
    name: String,
    academicYear: String,
    startDateStr: String,
    endDateStr: String,
    onComplete: (Boolean) -> Unit = {}
  ) {
    viewModelScope.launch {
      val period = PeriodDocument(
        name = name.trim(),
        academicYear = academicYear.trim(),
        startAt = DateUtils.parseToTimestamp(startDateStr),
        endAt = DateUtils.parseToTimestamp(endDateStr),
        status = PeriodDocStatus.DRAFT.name,
        createdBy = auth?.currentUser?.uid ?: ""
      )
      periodRepository.createPeriod(period)
        .onSuccess {
          _actionMessage.value = "Periode '$name' berhasil ditambahkan."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal menambahkan periode."
          onComplete(false)
        }
    }
  }

  fun activatePeriod(periodId: String, periodName: String = "", onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      periodRepository.setActivePeriod(periodId)
        .onSuccess {
          _actionMessage.value = "Periode ${if (periodName.isNotBlank()) "'$periodName' " else ""}berhasil diaktifkan."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal mengaktifkan periode."
          onComplete(false)
        }
    }
  }

  fun closePeriod(periodId: String, periodName: String = "", reason: String? = null, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      periodRepository.closePeriod(periodId = periodId, reason = reason)
        .onSuccess {
          _actionMessage.value = "Periode ${if (periodName.isNotBlank()) "'$periodName' " else ""}berhasil ditutup."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal menutup periode."
          onComplete(false)
        }
    }
  }

  fun reopenPeriod(periodId: String, reason: String, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      val actorId = auth?.currentUser?.uid ?: ""
      periodRepository.reopenPeriod(periodId = periodId, actorId = actorId, reason = reason)
        .onSuccess {
          _actionMessage.value = "Periode berhasil dibuka kembali."
          onComplete(true)
        }
        .onFailure { e ->
          _errorMessage.value = e.message ?: "Gagal membuka kembali periode."
          onComplete(false)
        }
    }
  }

  fun clearMessages() {
    _actionMessage.value = null
    _errorMessage.value = null
  }
}
