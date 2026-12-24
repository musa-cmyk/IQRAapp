package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.update.AppUpdateManager.CheckResult
import com.example.data.update.UpdateManifest
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.update.AppUpdateInfoButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Titik merah harus muncul tanpa pengguna menutup total aplikasinya. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TitikPembaruanTest {
  @get:Rule val rule = createComposeRule()

  private class Pemilik : LifecycleOwner {
    val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
  }

  private val pemilik = Pemilik()
  private val adaVersiBaru = CheckResult.Available(
    UpdateManifest(99, "9.9", "", emptyList(), "", "", 1)
  )
  private var jawaban: CheckResult = CheckResult.UpToDate
  private var jumlahPeriksa = 0

  private fun tampilkan(onlyWhenAvailable: Boolean = false) {
    pindah(Lifecycle.State.RESUMED)
    rule.setContent {
      CompositionLocalProvider(LocalLifecycleOwner provides pemilik) {
        MyApplicationTheme {
          AppUpdateInfoButton(onlyWhenAvailable = onlyWhenAvailable, check = { jumlahPeriksa++; jawaban })
        }
      }
    }
    rule.waitForIdle()
  }

  private fun pindah(state: Lifecycle.State) {
    rule.runOnUiThread { pemilik.registry.currentState = state }
    rule.waitForIdle()
  }

  private fun titikMerah(jumlah: Int) =
    rule.onAllNodesWithTag("badge_update_available").assertCountEquals(jumlah)

  @Test
  fun `titik merah muncul saat aplikasi dibuka lagi dari latar belakang`() {
    tampilkan()
    titikMerah(0)
    pindah(Lifecycle.State.CREATED)
    jawaban = adaVersiBaru
    pindah(Lifecycle.State.RESUMED)
    titikMerah(1)
  }

  @Test
  fun `titik merah muncul di header yang ikonnya tersembunyi`() {
    tampilkan(onlyWhenAvailable = true)
    rule.onAllNodesWithTag("btn_app_info").assertCountEquals(0)
    pindah(Lifecycle.State.CREATED)
    jawaban = adaVersiBaru
    pindah(Lifecycle.State.RESUMED)
    titikMerah(1)
  }

  @Test
  fun `gagal memeriksa dicoba lagi sendiri dan titik tidak hilang karena gangguan sesaat`() {
    jawaban = CheckResult.Failed
    tampilkan()
    titikMerah(0)
    jawaban = adaVersiBaru
    rule.mainClock.advanceTimeBy(61_000)
    rule.waitForIdle()
    titikMerah(1)
    pindah(Lifecycle.State.CREATED)
    jawaban = CheckResult.Failed
    pindah(Lifecycle.State.RESUMED)
    titikMerah(1)
  }

  @Test
  fun `tidak memeriksa selama aplikasi di latar belakang`() {
    tampilkan()
    assertEquals(1, jumlahPeriksa)
    pindah(Lifecycle.State.CREATED)
    rule.mainClock.advanceTimeBy(3 * 60 * 60_000L)
    rule.waitForIdle()
    assertEquals(1, jumlahPeriksa)
  }
}
