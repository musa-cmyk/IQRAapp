package com.example

import com.example.data.report.PeriodReportData
import com.example.data.report.ReportPages
import com.example.data.report.StudentReportProgress
import com.example.data.report.TeacherReportActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Semua guru dan siswa harus tercetak, berapa pun jumlahnya. */
class HalamanLaporanTest {
  private fun data(guru: Int, siswa: Int) = PeriodReportData(
    periodId = "p", periodName = "Contoh", academicYear = "2026/2027", periodStatus = "ACTIVE", generatedAt = "", generatedBy = "",
    teacherActivities = List(guru) { TeacherReportActivity("g$it", "Guru $it", emptyList(), 0, 0, 0) },
    studentProgresses = List(siswa) { StudentReportProgress("s$it", "Siswa $it", "1A", "K", "-", null, 0, 0, null) }
  )

  @Test
  fun `tidak ada baris yang hilang atau berlebih di setiap halaman`() {
    for (jumlah in 0..400) {
      val asal = data(jumlah, jumlah)
      val hasil = ReportPages.of(asal)
      assertEquals(asal.teacherActivities, hasil.teachers.flatten())
      assertEquals(asal.studentProgresses, hasil.students.flatten())
      assertTrue(hasil.teachers.first().size <= ReportPages.ROWS_FIRST_PAGE)
      assertTrue(hasil.teachers.drop(1).all { it.size in 1..ReportPages.ROWS_FULL_PAGE })
      assertTrue(hasil.students.dropLast(1).all { it.size in 1..ReportPages.ROWS_FULL_PAGE })
      assertTrue("ruang tanda tangan, $jumlah siswa", hasil.students.last().size <= ReportPages.ROWS_WITH_SIGNATURES)
    }
  }

  @Test
  fun `laporan kecil tetap dua halaman`() {
    assertEquals(2, ReportPages.of(data(0, 0)).total)
    assertEquals(2, ReportPages.of(data(3, 28)).total)
    assertEquals(3, ReportPages.of(data(3, 43)).total)
  }

  @Test
  fun `kehadiran siswa tanpa catatan ditulis strip, bukan persen`() {
    fun siswa(persen: Int?) = StudentReportProgress("s", "Siswa", "1A", "K", "-", null, 0, persen, null)
    assertEquals("-", siswa(null).attendanceText)
    assertEquals("0%", siswa(0).attendanceText)
    assertEquals("92%", siswa(92).attendanceText)
  }
}
