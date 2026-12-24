package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.auth.SavedAccount
import com.example.data.auth.SavedLoginManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * Memakai Android Keystore asli. Untuk menguji pembaruan aplikasi: jalankan a_simpan,
 * pasang APK versi lebih tinggi (adb install -r), lalu jalankan b_masihAda.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class SavedLoginUpdateTest {
  private val context = InstrumentationRegistry.getInstrumentation().targetContext
  private fun manager() = SavedLoginManager(context)

  @Test
  fun a_simpan() = runBlocking {
    assertTrue(manager().save("guru@contoh.id", "Ustadzah Contoh", "sandi-karangan"))
  }

  @Test
  fun b_masihAda() = runBlocking {
    println("versionCode=${BuildConfig.VERSION_CODE}")
    assertEquals(listOf(SavedAccount("guru@contoh.id", "Ustadzah Contoh")), manager().accounts())
    assertEquals("sandi-karangan", manager().password("guru@contoh.id"))
    assertEquals("guru@contoh.id", manager().lastEmail)
  }
}
