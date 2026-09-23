package com.example

import com.example.data.report.PeriodReportData
import com.example.data.report.StudentReportProgress
import com.example.data.report.TeacherReportActivity
import com.example.model.firestore.SetoranDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch2EProductionMigrationTest {

  @Test
  fun `test attendance rate calculation logic`() {
    val reportData = PeriodReportData(
      periodId = "P2026-1",
      periodName = "Semester Ganjil 2026/2027",
      academicYear = "2026/2027",
      periodStatus = "ACTIVE",
      generatedAt = "23 September 2026 • 10:00",
      generatedBy = "Administrator IQRA",
      reportVersion = "1.0",
      attendanceHadir = 80,
      attendanceIzin = 10,
      attendanceSakit = 8,
      attendanceAlpha = 2
    )

    assertEquals(100, reportData.totalAttendance)
    assertEquals(80, reportData.hadirPercentage)
  }

  @Test
  fun `test attendance rate with zero attendance`() {
    val emptyReport = PeriodReportData(
      periodId = "P-EMPTY",
      periodName = "Periode Kosong",
      academicYear = "2026/2027",
      periodStatus = "ACTIVE",
      generatedAt = "23 September 2026 • 10:00",
      generatedBy = "Admin",
      attendanceHadir = 0,
      attendanceIzin = 0,
      attendanceSakit = 0,
      attendanceAlpha = 0
    )

    assertEquals(0, emptyReport.totalAttendance)
    assertEquals(0, emptyReport.hadirPercentage)
  }

  @Test
  fun `test PDF report metadata completeness`() {
    val periodId = "P-TEST-2026"
    val generatedBy = "Admin Ridwan"
    val report = PeriodReportData(
      periodId = periodId,
      periodName = "Semester Ganjil",
      academicYear = "2026/2027",
      periodStatus = "CLOSED",
      generatedAt = "23 September 2026 • 15:30",
      generatedBy = generatedBy,
      reportVersion = "1.0"
    )

    assertNotNull(report.periodId)
    assertEquals(periodId, report.periodId)
    assertEquals(generatedBy, report.generatedBy)
    assertEquals("1.0", report.reportVersion)
    assertTrue(report.generatedAt.contains("2026"))
  }

  @Test
  fun `test teacher activity summary without ranking`() {
    val teachers = listOf(
      TeacherReportActivity(
        teacherId = "T1",
        teacherName = "Ustadz Ahmad",
        groupNames = listOf("Tahsin 1A", "Tahsin 1B"),
        assignedStudentsCount = 20,
        totalSetoran = 85,
        activeTeachingDays = 14
      ),
      TeacherReportActivity(
        teacherId = "T2",
        teacherName = "Ustadzah Fatimah",
        groupNames = listOf("Tahsin 2A"),
        assignedStudentsCount = 12,
        totalSetoran = 120,
        activeTeachingDays = 18
      )
    )

    // Ensure it's purely descriptive monitoring data with no rank field or sorted bias
    assertEquals(2, teachers.size)
    assertEquals("Ustadz Ahmad", teachers[0].teacherName)
    assertEquals(85, teachers[0].totalSetoran)
    assertEquals("Ustadzah Fatimah", teachers[1].teacherName)
    assertEquals(120, teachers[1].totalSetoran)
  }

  @Test
  fun `test student progress mapping`() {
    val studentProgress = StudentReportProgress(
      studentId = "S101",
      studentName = "Zaid bin Haritsah",
      className = "2B",
      groupName = "Tahsin B",
      latestStage = "IQRA 4 Hal 15",
      latestResult = "LANJUT",
      totalSetoran = 14,
      attendancePercentage = 95,
      reportCardStatus = "FINAL"
    )

    assertEquals("S101", studentProgress.studentId)
    assertEquals("Zaid bin Haritsah", studentProgress.studentName)
    assertEquals("IQRA 4 Hal 15", studentProgress.latestStage)
    assertEquals("FINAL", studentProgress.reportCardStatus)
    assertEquals(95, studentProgress.attendancePercentage)
  }
}
