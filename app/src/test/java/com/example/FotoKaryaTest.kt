package com.example

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.model.UserProfile
import com.example.model.firestore.GroupDocument
import com.example.model.firestore.PeriodDocument
import com.example.model.firestore.SetoranDocument
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentDocument
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.admin.AdminDashboardUiState
import com.example.ui.admin.AdminDashboardViewModel
import com.example.ui.teacher.AttendanceStats
import com.example.ui.teacher.StudentDetailScreen
import com.example.ui.teacher.StudentDetailUiState
import com.example.ui.teacher.StudentDetailViewModel
import com.example.ui.teacher.TeacherHomeScreen
import com.example.ui.teacher.TeacherHomeUiState
import com.example.ui.teacher.TeacherHomeViewModel
import com.example.ui.teacher.TeacherRecentActivityItem
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.Timestamp
import java.util.Date
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Portfolio pictures: the real screens with invented people. Firebase points at a project that does not exist. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "in-w412dp-h880dp-420dpi", sdk = [36])
class FotoKaryaTest {
  @get:Rule val rule = createComposeRule()

  @Before
  fun firebase() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context, FirebaseOptions.Builder().setProjectId("contoh-foto").setApplicationId("1:1:android:1").setApiKey("contoh").build())
    }
  }

  private val period = PeriodDocument(id = "p", name = "Semester Contoh", academicYear = "2026/2027", status = "ACTIVE",
    startAt = Timestamp(java.util.GregorianCalendar(2026, 6, 13).time), endAt = Timestamp(java.util.GregorianCalendar(2026, 11, 31).time))
  private fun ago(minutes: Long) = Timestamp(Date(System.currentTimeMillis() - minutes * 60_000))
  private fun iqra(level: Int, page: Int, result: String, minutes: Long, notes: String? = null) =
    SetoranDocument(id = "s$minutes", periodId = "p", studentId = "a", actualTeacherId = "g", primaryTeacherId = "g", recordedAt = ago(minutes), iqraLevel = level, iqraPage = page, result = result, notes = notes)

  @Suppress("UNCHECKED_CAST")
  private fun <T> fill(viewModel: Any, state: T) {
    val field = viewModel.javaClass.getDeclaredField("_uiState").apply { isAccessible = true }
    (field.get(viewModel) as MutableStateFlow<T>).value = state
  }

  private fun <T> shoot(name: String, viewModel: Any, state: T, screen: @Composable () -> Unit) {
    rule.setContent { MyApplicationTheme { screen() } }
    rule.waitForIdle()
    fill(viewModel, state)
    rule.waitForIdle()
    rule.onRoot().captureRoboImage(filePath = "build/foto/$name.png")
  }

  @Test
  fun dashboard() {
    val vm = AdminDashboardViewModel()
    shoot("iqraapp-1", vm, AdminDashboardUiState(
      isLoading = false, activePeriod = period, activeTeachersCount = 6, activeStudentsCount = 84, activeGroupsCount = 8,
      totalSetoranCount = 912, todaySetoranCount = 47, reportCardFinalCount = 30, reportCardDraftCount = 54,
      weeklySetoranChart = listOf("Sen" to 41, "Sel" to 52, "Rab" to 38, "Kam" to 60, "Jum" to 22, "Sab" to 45, "Min" to 0),
      stageCounts = mapOf("Iqra 1" to 9, "Iqra 2" to 14, "Iqra 3" to 18, "Iqra 4" to 16, "Iqra 5" to 11, "Iqra 6" to 7, "Al-Qur'an" to 9),
    )) { AdminDashboardScreen({}, {}, {}, {}, viewModel = vm) }
  }

  @Test
  fun teacherHome() {
    val vm = TeacherHomeViewModel()
    shoot("iqraapp-2", vm, TeacherHomeUiState(
      isLoading = false, teacherProfile = UserProfile(uid = "g", name = "Ustadzah Contoh", role = "TEACHER", status = "ACTIVE"), activePeriod = period,
      myGroups = listOf(GroupDocument(id = "k", name = "Kelompok Melati", periodId = "p"), GroupDocument(id = "l", name = "Kelompok Kenanga", periodId = "p")),
      myAssignments = List(18) { StudentAssignmentDocument(id = "$it", studentId = "$it") },
      recentActivities = listOf(
        TeacherRecentActivityItem(iqra(4, 12, "LANJUT", 8), "Siswa Contoh A"),
        TeacherRecentActivityItem(iqra(3, 27, "ULANG", 19), "Siswa Contoh B"),
        TeacherRecentActivityItem(iqra(5, 6, "LANJUT", 31), "Siswa Contoh C"),
      ),
      todaySetoranCount = 11, belumTercatatCount = 7,
    )) { TeacherHomeScreen({}, {}, {}, {}, {}, viewModel = vm) }
  }

  @Test
  fun studentDetail() {
    val vm = StudentDetailViewModel("a")
    shoot("iqraapp-3", vm, StudentDetailUiState(
      student = StudentDocument(id = "a", name = "Siswa Contoh A", className = "2"), groupName = "Kelompok Melati", className = "2", tutorName = "Ustadzah Contoh",
      records = listOf(iqra(4, 12, "LANJUT", 8, "Bacaan lancar"), iqra(4, 11, "LANJUT", 1500), iqra(4, 11, "ULANG", 2900, "Ulangi panjang pendek")),
      teacherNames = mapOf("g" to "Ustadzah Contoh"), currentStage = "IQRA 4", lastProgress = "Halaman 12", lastResult = "LANJUT",
      attendanceStats = AttendanceStats(total = 40, hadir = 36, izin = 2, sakit = 2, alpha = 0), isLoading = false,
    )) { StudentDetailScreen("a", {}, {}, viewModel = vm) }
  }
}
