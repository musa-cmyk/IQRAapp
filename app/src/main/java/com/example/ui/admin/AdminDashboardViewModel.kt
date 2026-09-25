package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuditRepository
import com.example.data.repository.GroupRepository
import com.example.data.repository.PeriodRepository
import com.example.data.repository.ReportCardRepository
import com.example.data.repository.SetoranRepository
import com.example.data.repository.StudentRepository
import com.example.data.user.UserRepository
import com.example.model.AuditLog
import com.example.model.UserProfile
import com.example.model.firestore.AuditLogDocument
import com.example.model.firestore.GroupDocStatus
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.ReportCardDocStatus
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.StudentDocStatus
import com.example.util.DateUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AdminDashboardUiState(
  val isLoading: Boolean = true,
  val activePeriod: PeriodDocument? = null,
  val activeTeachersCount: Int = 0,
  val pendingTeachersCount: Int = 0,
  val activeStudentsCount: Int = 0,
  val activeGroupsCount: Int = 0,
  val totalSetoranCount: Int = 0,
  val todaySetoranCount: Int = 0,
  val reportCardFinalCount: Int = 0,
  val reportCardDraftCount: Int = 0,
  val weeklySetoranChart: List<Pair<String, Int>> = emptyList(),
  val stageCounts: Map<String, Int> = emptyMap(),
  val pendingTeachers: List<UserProfile> = emptyList(),
  val recentLogs: List<AuditLogItem> = emptyList(),
  val errorMessage: String? = null
)

data class AuditLogItem(
  val id: String,
  val actor: String,
  val role: String,
  val action: String,
  val entity: String,
  val details: String,
  val timestamp: String
)

class AdminDashboardViewModel(
  private val periodRepository: PeriodRepository = PeriodRepository(),
  private val userRepository: UserRepository = UserRepository(),
  private val studentRepository: StudentRepository = StudentRepository(),
  private val groupRepository: GroupRepository = GroupRepository(),
  private val setoranRepository: SetoranRepository = SetoranRepository(),
  private val reportCardRepository: ReportCardRepository = ReportCardRepository(),
  private val auditRepository: AuditRepository = AuditRepository()
) : ViewModel() {

  private val _uiState = MutableStateFlow(AdminDashboardUiState())
  val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

  init {
    loadDashboardData()
  }

  private fun loadDashboardData() {
    // 1. Observe active period
    periodRepository.observeActivePeriod().onEach { period ->
      _uiState.value = _uiState.value.copy(
        activePeriod = period,
        isLoading = false
      )
      if (period != null) {
        listenToPeriodSpecificData(period.id)
      } else {
        _uiState.value = _uiState.value.copy(
          totalSetoranCount = 0,
          todaySetoranCount = 0,
          reportCardFinalCount = 0,
          reportCardDraftCount = 0,
          activeGroupsCount = 0,
          weeklySetoranChart = getDefaultEmptyWeeklyChart()
        )
      }
    }.launchIn(viewModelScope)

    // 2. Observe teachers
    userRepository.observeAllTeachers().onEach { teachers ->
      val activeCount = teachers.count { it.status.equals("ACTIVE", ignoreCase = true) }
      val pending = teachers.filter { it.status.equals("PENDING", ignoreCase = true) }
      _uiState.value = _uiState.value.copy(
        activeTeachersCount = activeCount,
        pendingTeachersCount = pending.size,
        pendingTeachers = pending
      )
    }.launchIn(viewModelScope)

    // 3. Observe active students
    studentRepository.observeActiveStudents().onEach { students ->
      _uiState.value = _uiState.value.copy(
        activeStudentsCount = students.size
      )
    }.launchIn(viewModelScope)

    // 4. Observe recent audit logs
    auditRepository.observeAuditLogs(limit = 6).onEach { result ->
      val logs = result.getOrElse { emptyList() }
      val mappedLogs = logs.map { doc ->
        AuditLogItem(
          id = doc.id,
          actor = doc.actorId.take(8).ifEmpty { "Sistem" },
          role = doc.actorRole,
          action = doc.action,
          entity = doc.entityType,
          details = doc.details,
          timestamp = DateUtils.formatDateTime(doc.createdAt)
        )
      }
      _uiState.value = _uiState.value.copy(recentLogs = mappedLogs)
    }.launchIn(viewModelScope)
  }

  private fun listenToPeriodSpecificData(periodId: String) {
    // Groups
    groupRepository.observeGroupsByPeriod(periodId).onEach { groups ->
      val activeCount = groups.count { it.status == GroupDocStatus.ACTIVE.name }
      _uiState.value = _uiState.value.copy(activeGroupsCount = activeCount)
    }.launchIn(viewModelScope)

    // Setoran
    setoranRepository.observeRecordsByPeriod(periodId).onEach { records ->
      val total = records.size
      val today = records.count { DateUtils.isToday(it.recordedAt) }
      val chartData = computeLast7DaysChart(records)
      val stageDistribution = computeStageDistribution(records)

      _uiState.value = _uiState.value.copy(
        totalSetoranCount = total,
        todaySetoranCount = today,
        weeklySetoranChart = chartData,
        stageCounts = stageDistribution
      )
    }.launchIn(viewModelScope)

    // Report cards
    reportCardRepository.observeReportCardsForPeriod(periodId).onEach { cards ->
      val finalCount = cards.count { it.status == ReportCardDocStatus.FINAL.name }
      val draftCount = cards.count { it.status == ReportCardDocStatus.DRAFT.name }
      _uiState.value = _uiState.value.copy(
        reportCardFinalCount = finalCount,
        reportCardDraftCount = draftCount
      )
    }.launchIn(viewModelScope)
  }

  private fun computeLast7DaysChart(records: List<SetoranDocument>): List<Pair<String, Int>> {
    val dayFormat = SimpleDateFormat("EEE", Locale("id", "ID"))
    val cal = Calendar.getInstance()
    // Prepare the last 7 calendar days ending today
    val days = mutableListOf<Calendar>()
    for (i in 6 downTo 0) {
      val c = Calendar.getInstance()
      c.add(Calendar.DAY_OF_YEAR, -i)
      days.add(c)
    }

    return days.map { dayCal ->
      val label = dayFormat.format(dayCal.time)
      val count = records.count { rec ->
        val recTs = rec.recordedAt ?: return@count false
        val rCal = Calendar.getInstance()
        rCal.time = recTs.toDate()
        rCal.get(Calendar.YEAR) == dayCal.get(Calendar.YEAR) &&
          rCal.get(Calendar.DAY_OF_YEAR) == dayCal.get(Calendar.DAY_OF_YEAR)
      }
      label to count
    }
  }

  private fun computeStageDistribution(records: List<SetoranDocument>): Map<String, Int> {
    // Find latest record per student
    val studentLatest = records
      .filter { it.studentId.isNotEmpty() }
      .groupBy { it.studentId }
      .mapValues { entry ->
        entry.value.maxByOrNull { it.recordedAt?.seconds ?: 0L }
      }

    val stages = mutableMapOf<String, Int>()
    studentLatest.values.filterNotNull().forEach { rec ->
      val label = when (rec.learningType) {
        "IQRA" -> "Iqra ${rec.iqraLevel ?: 1}"
        "QURAN" -> "Al-Qur'an"
        else -> "Iqra 1"
      }
      stages[label] = (stages[label] ?: 0) + 1
    }
    return stages
  }

  private fun getDefaultEmptyWeeklyChart(): List<Pair<String, Int>> {
    val dayFormat = SimpleDateFormat("EEE", Locale("id", "ID"))
    val days = mutableListOf<Calendar>()
    for (i in 6 downTo 0) {
      val c = Calendar.getInstance()
      c.add(Calendar.DAY_OF_YEAR, -i)
      days.add(c)
    }
    return days.map { dayFormat.format(it.time) to 0 }
  }
}
