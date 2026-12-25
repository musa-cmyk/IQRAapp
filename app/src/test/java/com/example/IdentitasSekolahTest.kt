package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.model.SchoolProfile
import com.example.model.firestore.StudentAssignmentDocument
import com.example.model.firestore.StudentDocument
import com.example.ui.admin.SchoolLetterhead
import com.example.ui.admin.SchoolProfileDialog
import com.example.ui.admin.SchoolProfileUiState
import com.example.ui.admin.SchoolSignatures
import com.example.ui.teacher.DerivedProgress
import com.example.ui.teacher.GroupStudentItem
import com.example.ui.teacher.SetoranScreen
import com.example.ui.teacher.SetoranViewModel
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Kop laporan hanya berisi yang diisi admin, dan lencana hasil di halaman Setoran tetap utuh. Semua data karangan. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "in-w360dp-h1500dp-xhdpi", sdk = [36])
class IdentitasSekolahTest {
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

  @Test
  fun `isian dirapikan dan dibaca kembali dengan sama`() {
    val bersih = SchoolProfile(name = "  Sekolah \n Contoh ", address = "x".repeat(300), principalId = " 123 ").cleaned()
    assertEquals("Sekolah Contoh", bersih.name)
    assertEquals(200, bersih.address.length)
    assertEquals(bersih, SchoolProfile.fromMap(bersih.toMap()))
    assertFalse(SchoolProfile.fromMap(null).isFilled)
  }

  @Test
  fun `baris kop dan tanda tangan melewati bagian yang kosong`() {
    assertEquals("", SchoolProfile().contactLine)
    assertEquals("Telp: 0800", SchoolProfile(phone = "0800").contactLine)
    assertEquals("Jalan Contoh • Telp: 0800", SchoolProfile(address = "Jalan Contoh", phone = "0800").contactLine)
    assertEquals("25 Desember 2026", SchoolProfile().dateLine("25 Desember 2026"))
    assertEquals("Kota Contoh, 25 Desember 2026", SchoolProfile(city = "Kota Contoh").dateLine("25 Desember 2026"))
    assertEquals("NIP. 123", SchoolProfile.idLine("123"))
    assertEquals("NIY. 123", SchoolProfile.idLine("NIY. 123"))
  }

  @Test
  fun `tanpa isian tidak ada nama atau NIP yang tampil`() {
    rule.setContent { MyApplicationTheme { Column { SchoolLetterhead(SchoolProfile()); SchoolSignatures(SchoolProfile(), "25 Desember 2026") } } }
    rule.onAllNodesWithText("NIP", substring = true).fetchSemanticsNodes().let { assertEquals(0, it.size) }
    assertEquals(2, rule.onAllNodesWithText("(....", substring = true).fetchSemanticsNodes().size)
  }

  @Test
  fun `formulir mengirim isian admin`() {
    var tersimpan: SchoolProfile? = null
    rule.setContent { MyApplicationTheme { SchoolProfileDialog(SchoolProfileUiState(isLoaded = true), {}, { tersimpan = it }) } }
    rule.onNodeWithTag("school_name").performTextInput("Sekolah Contoh")
    rule.onNodeWithTag("btn_save_school").assertIsDisplayed().performClick()
    assertEquals("Sekolah Contoh", tersimpan?.name)
  }

  @Test
  fun `lencana LANJUT di kartu Progres Terakhir tetap satu baris`() {
    val vm = SetoranViewModel()
    rule.setContent {
      CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
        MyApplicationTheme { SetoranScreen({}, {}, viewModel = vm) }
      }
    }
    rule.waitForIdle()
    isi(vm, "_selectedStudent", GroupStudentItem(StudentDocument(id = "s", name = "Siswa Contoh Bernama Agak Panjang"), StudentAssignmentDocument(id = "a")))
    isi(vm, "_previousProgress", DerivedProgress(summaryText = "Al-Qur'an Surah An-Nazi'at Ayat 26 - 30", learningType = "QURAN", result = "LANJUT"))
    rule.waitForIdle()
    rule.onNodeWithText("Progres Terakhir").assertIsDisplayed()
    // Kartu Progres Terakhir berada di atas pilihan hasil, jadi lencananya adalah tulisan LANJUT pertama.
    val lencana = rule.onAllNodesWithText("LANJUT", useUnmergedTree = true)[0]
    val tataLetak = mutableListOf<TextLayoutResult>()
    lencana.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(tataLetak)
    assertEquals(1, tataLetak.first().lineCount)
  }

  private fun isi(vm: SetoranViewModel, nama: String, nilai: Any) {
    @Suppress("UNCHECKED_CAST")
    (vm.javaClass.getDeclaredField(nama).apply { isAccessible = true }.get(vm) as MutableStateFlow<Any?>).value = nilai
  }
}
