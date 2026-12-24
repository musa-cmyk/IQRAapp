package com.example

import com.example.data.update.UpdateConfig
import com.example.data.update.UpdateManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateManifestTest {

  private fun json(
    apkUrl: String = UpdateConfig.APK_URL_PREFIX + "v1.4-build6/IQRAapp-v1.4-build6.apk",
    sha256: String = "a".repeat(64),
    size: Long = 3_000_000
  ) = """{"versionCode":6,"versionName":"1.4","date":"24-12-2026","notes":["Layar pembuka baru"," "],
    "apkUrl":"$apkUrl","sha256":"$sha256","sizeBytes":$size}"""

  @Test
  fun `membaca update json yang sah`() {
    val m = UpdateManifest.parse(json())
    assertEquals("1.4", m.versionName)
    assertEquals(listOf("Layar pembuka baru"), m.notes)
  }

  @Test
  fun `hanya versi yang lebih tinggi dianggap baru`() {
    val m = UpdateManifest.parse(json())
    assertTrue(m.isNewerThan(5))
    assertFalse(m.isNewerThan(6))
    assertFalse(m.isNewerThan(7))
  }

  @Test
  fun `alamat apk di luar repo rilis ditolak`() {
    assertThrows(IllegalArgumentException::class.java) {
      UpdateManifest.parse(json(apkUrl = "https://contoh.com/palsu.apk"))
    }
  }

  @Test
  fun `sidik jari atau ukuran tidak wajar ditolak`() {
    assertThrows(IllegalArgumentException::class.java) { UpdateManifest.parse(json(sha256 = "abc")) }
    assertThrows(IllegalArgumentException::class.java) { UpdateManifest.parse(json(size = 0)) }
  }
}
