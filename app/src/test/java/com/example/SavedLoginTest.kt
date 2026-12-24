package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.data.auth.SavedAccount
import com.example.data.auth.SavedLoginManager
import com.example.ui.auth.LoginScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Kunci perangkat asli (Android Keystore) diuji di androidTest/SavedLoginUpdateTest. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "in-w360dp-h800dp-xhdpi", sdk = [36])
class SavedLoginTest {
  @get:Rule val rule = createComposeRule()

  private val context = ApplicationProvider.getApplicationContext<Context>()
  private fun key(isi: Byte = 1) = SecretKeySpec(ByteArray(32) { isi }, "AES")
  private fun manager(isi: Byte = 1) = SavedLoginManager(context) { key(isi) }

  @Test
  fun `login tersimpan terbaca lagi oleh proses baru`() = runBlocking {
    assertTrue(manager().save(" Guru@Contoh.id ", "Ustadzah Contoh", "sandi-karangan"))
    val baru = manager()
    assertEquals(listOf(SavedAccount("guru@contoh.id", "Ustadzah Contoh")), baru.accounts())
    assertEquals("guru@contoh.id", baru.lastEmail)
    assertEquals("sandi-karangan", baru.password("guru@contoh.id"))
  }

  @Test
  fun `kata sandi tidak tertulis polos di penyimpanan`() = runBlocking {
    manager().save("a@contoh.id", "A", "sandi-karangan")
    val isi = context.getSharedPreferences("iqra_saved_login", Context.MODE_PRIVATE).all.values.joinToString()
    assertFalse(isi.contains("sandi-karangan"))
  }

  @Test
  fun `akun terakhir di atas, tidak ganda, dan jumlahnya dibatasi`() = runBlocking {
    val m = manager()
    (1..7).forEach { m.save("g$it@contoh.id", "G$it", "sandi$it") }
    m.save("g5@contoh.id", "G5", "sandi-baru")
    assertEquals(SavedLoginManager.MAX_ACCOUNTS, m.accounts().size)
    assertEquals("g5@contoh.id", m.accounts().first().email)
    assertEquals(1, m.accounts().count { it.email == "g5@contoh.id" })
    assertEquals("sandi-baru", m.password("g5@contoh.id"))
  }

  @Test
  fun `simpanan yang tidak bisa dibuka dibersihkan tanpa crash`() = runBlocking {
    manager().save("a@contoh.id", "A", "sandi")
    assertNull(manager(isi = 2).password("a@contoh.id"))
    assertTrue(manager().accounts().isEmpty())
  }

  @Test
  fun `gagal enkripsi dilaporkan`() = runBlocking {
    val rusak = SavedLoginManager(context) { error("keystore rusak") }
    assertFalse(rusak.save("a@contoh.id", "A", "sandi"))
  }

  @Test
  fun `layar login menampilkan dan bisa menghapus akun tersimpan`() {
    val m = manager()
    runBlocking {
      m.save("admin@contoh.id", "Admin Contoh", "s")
      m.save("guru.dengan.email.panjang.sekali@sekolah-contoh.sch.id", "Ustadzah Contoh", "s")
    }
    rule.setContent {
      CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
        MyApplicationTheme { LoginScreen({}, {}, savedLogin = m) }
      }
    }
    rule.onRoot().captureRoboImage(filePath = "build/foto/login-1.png")
    // Tertutup: tidak ada nama maupun email akun di layar
    rule.onAllNodesWithTag("saved_account_row").assertCountEquals(0)
    rule.onAllNodesWithText("contoh", substring = true, ignoreCase = true).assertCountEquals(0)

    rule.onNodeWithTag("btn_saved_accounts").performScrollTo().performClick()
    rule.onNode(isDialog()).captureRoboImage(filePath = "build/foto/login-2.png")
    rule.onAllNodesWithTag("saved_account_row").assertCountEquals(2)
    rule.onNodeWithText("Admin Contoh", useUnmergedTree = true).assertExists()

    rule.onNodeWithContentDescription("Hapus login tersimpan admin@contoh.id").performClick()
    rule.onAllNodesWithTag("saved_account_row").assertCountEquals(1)
    assertEquals(1, m.accounts().size)

    // Akun terakhir dihapus: jendela dan tombolnya ikut hilang
    rule.onNodeWithContentDescription("Hapus login tersimpan", substring = true).performClick()
    rule.onAllNodesWithTag("btn_saved_accounts").assertCountEquals(0)
  }
}
