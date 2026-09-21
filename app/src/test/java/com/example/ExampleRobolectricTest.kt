package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("IQRAapp", appName)
  }

  @Test
  fun `verify setoran recording adds to history`() {
    val initialCount = com.example.data.DataProvider.setoranHistory.size
    val record = com.example.model.SetoranRecord(
      id = "TEST-REC",
      studentId = "S1",
      studentName = "Fatimah Zahra",
      className = "2A",
      groupName = "Tahsin 1A",
      timestamp = "20 Sep 2026",
      teacherName = "Ustadz Ahmad",
      attendance = com.example.model.AttendanceStatus.HADIR,
      learningType = com.example.model.LearningType.IQRA,
      iqraTahap = "IQRA 3",
      iqraHalaman = 18,
      hasil = com.example.model.ResultStatus.LANJUT,
      notes = "Bagus"
    )
    com.example.data.DataProvider.addSetoran(record)
    assertEquals(initialCount + 1, com.example.data.DataProvider.setoranHistory.size)
  }
}
