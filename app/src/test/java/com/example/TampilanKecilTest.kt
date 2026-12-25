package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.ui.admin.AdminReportScreen
import com.example.ui.admin.AdminReportUiState
import com.example.ui.admin.AdminReportViewModel
import com.example.ui.components.SimpleBarChart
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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SEMPIT = "in-w360dp-h1500dp-xhdpi"
private const val LEBAR = "in-w412dp-h1500dp-xhdpi"

/** Tata letak beranda guru, dashboard admin, dan laporan pada layar sempit & huruf besar. Semua data karangan. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SEMPIT, sdk = [36])
class TampilanKecilTest {
  @get:Rule val rule = createComposeRule()

  @Before
  fun firebase() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(
        context,
        FirebaseOptions.Builder().setProjectId("contoh").setApplicationId("1:1:android:1").setApiKey("contoh").build()
      )
    }
  }

  private val hari = listOf("Sen" to 41, "Sel" to 52, "Rab" to 38, "Kam" to 60, "Jum" to 22, "Sab" to 45, "Min" to 0)
  private val period = PeriodDocument(id = "p", name = "Semester Contoh", academicYear = "2026/2027", status = "ACTIVE")

  @Suppress("UNCHECKED_CAST")
  private fun <T> isi(viewModel: Any, state: T) {
    val field = viewModel.javaClass.getDeclaredField("_uiState").apply { isAccessible = true }
    (field.get(viewModel) as MutableStateFlow<T>).value = state
  }

  private fun tampil(skala: Float, layar: @Composable () -> Unit) = rule.setContent {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, skala)) { MyApplicationTheme { layar() } }
  }

  private fun <T> gambar(nama: String, skala: Float, vm: Any, state: T, layar: @Composable () -> Unit) {
    tampil(skala, layar)
    rule.waitForIdle()
    // Pengamat Firestore dihentikan dulu supaya data karangan tidak tertimpa di tengah tes.
    (vm as ViewModel).viewModelScope.cancel()
    isi(vm, state)
    rule.waitForIdle()
    rule.onRoot().captureRoboImage(filePath = "build/foto/$nama.png")
  }

  private fun tinggi(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().height.value

  private fun samaTinggi(vararg tag: String) =
    tag.forEach { assertEquals("tinggi $it", tinggi(tag[0]), tinggi(it), 0.6f) }

  private fun ikonUtuh(jumlah: Int) {
    val ikon = rule.onAllNodesWithTag("stat_card_icon", useUnmergedTree = true)
    assertEquals(jumlah, ikon.fetchSemanticsNodes().size)
    repeat(jumlah) {
      val b = ikon[it].getUnclippedBoundsInRoot()
      assertEquals(32f, b.width.value, 0.6f)
      assertEquals(32f, b.height.value, 0.6f)
    }
  }

  private fun SemanticsNodeInteraction.tataLetak(): TextLayoutResult {
    val hasil = mutableListOf<TextLayoutResult>()
    fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(hasil)
    return hasil.first()
  }

  /** Semua nama hari utuh dan berada di ketinggian yang sama (berarti dasar batang juga sejajar). */
  private fun grafikRapi() {
    val batas = hari.map { (label, _) -> rule.onNodeWithText(label, useUnmergedTree = true) }.map {
      val teks = it.tataLetak()
      assertEquals(1, teks.lineCount)
      val b = it.getUnclippedBoundsInRoot()
      assertTrue("nama hari terpotong", b.height.value > 9f && !teks.didOverflowHeight)
      b
    }
    batas.forEach {
      assertEquals(batas[0].top.value, it.top.value, 0.6f)
      assertEquals(batas[0].height.value, it.height.value, 0.6f)
    }
  }

  private fun guru(nama: String, skala: Float) {
    val vm = TeacherHomeViewModel()
    fun baru(menit: Long, hasil: String, siswa: String) = TeacherRecentActivityItem(
      SetoranDocument(
        id = "s$menit", periodId = "p", studentId = "a", iqraLevel = 4, iqraPage = 12, result = hasil,
        recordedAt = Timestamp(Date(System.currentTimeMillis() - menit * 60_000))
      ),
      siswa
    )
    gambar(
      "guru-$nama", skala, vm,
      TeacherHomeUiState(
        isLoading = false,
        teacherProfile = UserProfile(uid = "g", name = "Ustadzah Contoh", role = "TEACHER", status = "ACTIVE"),
        activePeriod = period,
        myGroups = listOf(GroupDocument(id = "k", name = "Kelompok Melati", periodId = "p")),
        myAssignments = List(18) { StudentAssignmentDocument(id = "$it", studentId = "$it") },
        recentActivities = listOf(baru(8, "LANJUT", "Siswa Contoh A"), baru(19, "ULANG", "Siswa Contoh B")),
        todaySetoranCount = 11, belumTercatatCount = 7
      )
    ) { TeacherHomeScreen({}, {}, {}, {}, {}, viewModel = vm) }

    val setoran = rule.onNodeWithText("Input Setoran & Kehadiran Cepat", useUnmergedTree = true)
    val tombolSetoran = rule.onNodeWithTag("btn_shortcut_setoran").getUnclippedBoundsInRoot()
    val tinggiTeks = with(rule.density) { setoran.tataLetak().multiParagraph.height.toDp() }
    assertTrue("tombol setoran terpotong", tinggiTeks <= tombolSetoran.height)
    ikonUtuh(3)
    samaTinggi("stat_card_kelompok", "stat_card_santri", "stat_card_setoran")
    samaTinggi("btn_quick_kelompok", "btn_quick_santri", "btn_quick_materi")
    mapOf("Kelompok" to "btn_quick_kelompok", "Siswa" to "btn_quick_santri", "Materi" to "btn_quick_materi")
      .forEach { (label, tag) ->
        val teks = rule.onNodeWithText(label, useUnmergedTree = true)
        val layout = teks.tataLetak()
        val lebarHuruf = with(rule.density) { (layout.getLineRight(0) - layout.getLineLeft(0)).toDp() }
        val tombol = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        assertEquals("$label satu baris", 1, layout.lineCount)
        assertTrue("$label ($lebarHuruf) muat di tombol (${tombol.width})", lebarHuruf <= tombol.width - 8.dp)
      }
  }

  private fun admin(nama: String, skala: Float) {
    val vm = AdminDashboardViewModel()
    gambar(
      "admin-$nama", skala, vm,
      AdminDashboardUiState(
        isLoading = false, activePeriod = period, activeTeachersCount = 6, activeStudentsCount = 84, activeGroupsCount = 8,
        totalSetoranCount = 912, todaySetoranCount = 47, reportCardFinalCount = 30, reportCardDraftCount = 54,
        weeklySetoranChart = hari, stageCounts = mapOf("Iqra 1" to 9, "Iqra 2" to 14, "Iqra 3" to 18)
      )
    ) { AdminDashboardScreen({}, {}, {}, {}, viewModel = vm) }
    val judul = rule.onNodeWithText("Dashboard IQRAapp").tataLetak()
    assertTrue("judul patah di tengah kata", judul.getLineEnd(0, visibleEnd = true) in listOf(9, 17))
    rule.onNodeWithText("Al-Qur'an (0)", useUnmergedTree = true).let { assertEquals(1, it.tataLetak().lineCount) }
    ikonUtuh(8)
    samaTinggi("stat_guru_aktif", "stat_guru_pending")
    samaTinggi("stat_siswa_aktif", "stat_kelompok_aktif")
    samaTinggi("stat_total_setoran", "stat_setoran_hari_ini")
    samaTinggi("stat_rapor_final", "stat_rapor_draft")
    grafikRapi()
  }

  private fun laporan(nama: String, skala: Float) {
    val vm = AdminReportViewModel()
    gambar(
      "laporan-$nama", skala, vm,
      AdminReportUiState(
        isLoading = false, periods = listOf(period), selectedPeriod = period, totalTeachers = 6, totalStudents = 84,
        totalGroups = 8, totalSetoran = 912, attendanceHadir = 90, attendanceIzin = 5, weeklyTrend = hari
      )
    ) { AdminReportScreen({}, viewModel = vm) }
    ikonUtuh(4)
    samaTinggi("stat_report_guru", "stat_report_siswa")
    samaTinggi("stat_report_kelompok", "stat_report_setoran")
    grafikRapi()
  }

  @Test
  fun riwayatMenampilkanNamaGuru() {
    fun rekam(id: String, guru: String) = SetoranDocument(
      id = id, periodId = "p", studentId = "a", primaryTeacherId = "g1", actualTeacherId = guru,
      iqraLevel = 4, iqraPage = 12, result = "LANJUT", recordedAt = Timestamp(Date())
    )
    val vm = StudentDetailViewModel("a")
    gambar(
      "riwayat-360-besar", 1.3f, vm,
      StudentDetailUiState(
        student = StudentDocument(id = "a", name = "Siswa Contoh A", className = "2"), groupName = "Kelompok Melati",
        records = listOf(rekam("1", "g1"), rekam("2", "g2")), teacherNames = mapOf("g1" to "Ustadzah Contoh"),
        isLoading = false
      )
    ) { StudentDetailScreen("a", {}, {}, viewModel = vm) }
    rule.onNodeWithText("Penyimak: Ustadzah Contoh", useUnmergedTree = true).assertExists()
    rule.onNodeWithText("Penyimak: Guru pengganti", useUnmergedTree = true).assertExists()
  }

  @Test fun guru360() = guru("360", 1f)
  @Test fun guru360Besar() = guru("360-besar", 1.3f)
  @Test @Config(qualifiers = LEBAR) fun guru412() = guru("412", 1f)
  @Test @Config(qualifiers = LEBAR) fun guru412Besar() = guru("412-besar", 1.3f)
  @Test fun admin360() = admin("360", 1f)
  @Test fun admin360Besar() = admin("360-besar", 1.3f)
  @Test @Config(qualifiers = LEBAR) fun admin412() = admin("412", 1f)
  @Test @Config(qualifiers = LEBAR) fun admin412Besar() = admin("412-besar", 1.3f)
  @Test fun laporan360Besar() = laporan("360-besar", 1.3f)

  /** Lebar isi dialog Detail Guru (AdminTeacherManagementScreen) pada layar 360 dp. */
  @Test
  fun grafikDialogSempit() {
    tampil(1.3f) { Box(Modifier.width(232.dp)) { SimpleBarChart("Aktivitas 7 Hari Terakhir", hari) } }
    rule.onRoot().captureRoboImage(filePath = "build/foto/dialog-360-besar.png")
    grafikRapi()
  }
}
