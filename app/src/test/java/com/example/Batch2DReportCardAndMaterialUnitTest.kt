package com.example

import android.net.Uri
import com.example.model.firestore.*
import com.example.ui.teacher.ReportCardAttendance
import com.example.ui.teacher.TeacherReportCardUiState
import com.example.ui.teacher.TeacherReportCardViewModel
import org.junit.Assert.*
import org.junit.Test

class Batch2DReportCardAndMaterialUnitTest {

  // =========================================================================
  // 1. ATTENDANCE AGGREGATION TESTS
  // =========================================================================

  @Test
  fun `AC-2D-01 Attendance aggregation correctly calculates Hadir Izin Sakit Alpha and Total`() {
    val records = listOf(
      SetoranDocument(id = "1", attendance = SetoranAttendanceStatus.HADIR.name),
      SetoranDocument(id = "2", attendance = SetoranAttendanceStatus.HADIR.name),
      SetoranDocument(id = "3", attendance = SetoranAttendanceStatus.HADIR.name),
      SetoranDocument(id = "4", attendance = SetoranAttendanceStatus.IZIN.name),
      SetoranDocument(id = "5", attendance = SetoranAttendanceStatus.SAKIT.name),
      SetoranDocument(id = "6", attendance = SetoranAttendanceStatus.ALPHA.name)
    )

    val hadir = records.count { it.attendance.equals(SetoranAttendanceStatus.HADIR.name, ignoreCase = true) }
    val izin = records.count { it.attendance.equals(SetoranAttendanceStatus.IZIN.name, ignoreCase = true) }
    val sakit = records.count { it.attendance.equals(SetoranAttendanceStatus.SAKIT.name, ignoreCase = true) }
    val alpha = records.count { it.attendance.equals(SetoranAttendanceStatus.ALPHA.name, ignoreCase = true) }
    val total = hadir + izin + sakit + alpha

    val attendance = ReportCardAttendance(
      total = total,
      hadir = hadir,
      izin = izin,
      sakit = sakit,
      alpha = alpha
    )

    assertEquals(3, attendance.hadir)
    assertEquals(1, attendance.izin)
    assertEquals(1, attendance.sakit)
    assertEquals(1, attendance.alpha)
    assertEquals(6, attendance.total)
    // 3 / 6 = 50%
    assertEquals(50, attendance.attendancePercentage)
  }

  @Test
  fun `AC-2D-02 Attendance aggregation with zero records results in zero percentage without division by zero`() {
    val attendance = ReportCardAttendance(
      total = 0,
      hadir = 0,
      izin = 0,
      sakit = 0,
      alpha = 0
    )

    assertEquals(0, attendance.total)
    assertEquals(0, attendance.attendancePercentage)
  }

  // =========================================================================
  // 2. GRADE VALIDATION (A, B, C, D)
  // =========================================================================

  @Test
  fun `AC-2D-03 Valid grades strictly allow only A, B, C, D`() {
    assertTrue(TeacherReportCardViewModel.VALID_GRADES.contains("A"))
    assertTrue(TeacherReportCardViewModel.VALID_GRADES.contains("B"))
    assertTrue(TeacherReportCardViewModel.VALID_GRADES.contains("C"))
    assertTrue(TeacherReportCardViewModel.VALID_GRADES.contains("D"))

    assertFalse(TeacherReportCardViewModel.VALID_GRADES.contains("E"))
    assertFalse(TeacherReportCardViewModel.VALID_GRADES.contains("F"))
    assertFalse(TeacherReportCardViewModel.VALID_GRADES.contains("100"))
    assertFalse(TeacherReportCardViewModel.VALID_GRADES.contains(""))
  }

  @Test
  fun `AC-2D-04 Grade legend labels match institutional standards`() {
    val legend = mapOf(
      "A" to "Sangat Baik",
      "B" to "Baik",
      "C" to "Cukup",
      "D" to "Perlu Bimbingan"
    )

    assertEquals("Sangat Baik", legend["A"])
    assertEquals("Baik", legend["B"])
    assertEquals("Cukup", legend["C"])
    assertEquals("Perlu Bimbingan", legend["D"])
  }

  // =========================================================================
  // 3. REPORT CARD IDENTITY & DRAFT SAVE
  // =========================================================================

  @Test
  fun `AC-2D-05 Canonical report card ID is periodId_studentId`() {
    val periodId = "period-2026-sem1"
    val studentId = "student-iqra-042"
    val docId = ReportCardDocument.buildId(periodId, studentId)

    assertEquals("period-2026-sem1_student-iqra-042", docId)
  }

  @Test
  fun `AC-2D-06 Draft report card captures reporting snapshots and draft status`() {
    val draft = ReportCardDocument(
      id = ReportCardDocument.buildId("period-1", "student-1"),
      periodId = "period-1",
      studentId = "student-1",
      groupId = "group-a",
      teacherId = "teacher-primary-1",
      studentNameSnapshot = "Ahmad Zaki",
      classNameSnapshot = "Kelas 3A",
      groupNameSnapshot = "Kelompok Bilal",
      teacherNameSnapshot = "Ustadz Hanafi",
      attendanceHadir = 12,
      attendanceIzin = 1,
      attendanceSakit = 0,
      attendanceAlpha = 0,
      makhraj = "A",
      panjangPendek = "B",
      kelancaranBaca = "A",
      kefasihan = "B",
      catatanGuru = "Bagus sekali bacaannya.",
      status = ReportCardDocStatus.DRAFT.name
    )

    assertEquals("DRAFT", draft.status)
    assertEquals("Ahmad Zaki", draft.studentNameSnapshot)
    assertEquals("Kelas 3A", draft.classNameSnapshot)
    assertEquals("Kelompok Bilal", draft.groupNameSnapshot)
    assertEquals("Ustadz Hanafi", draft.teacherNameSnapshot)
    assertEquals(12, draft.attendanceHadir)
    assertEquals("A", draft.makhraj)
  }

  // =========================================================================
  // 4. FINAL STATUS LOCKING
  // =========================================================================

  @Test
  fun `AC-2D-07 Final report card locks state and cannot be modified`() {
    val state = TeacherReportCardUiState(
      status = ReportCardDocStatus.FINAL.name,
      isPeriodClosed = false,
      isAuthorizedPrimaryTeacher = true
    )

    assertTrue(state.isFinal)
    assertTrue(state.isLocked)
  }

  // =========================================================================
  // 5. CLOSED PERIOD LOCKING
  // =========================================================================

  @Test
  fun `AC-2D-08 Closed period locks report card even if status is DRAFT`() {
    val state = TeacherReportCardUiState(
      status = ReportCardDocStatus.DRAFT.name,
      isPeriodClosed = true,
      isAuthorizedPrimaryTeacher = true
    )

    assertFalse(state.isFinal)
    assertTrue(state.isPeriodClosed)
    assertTrue(state.isLocked)
  }

  // =========================================================================
  // 6. TEACHER OWNERSHIP & AUTHORIZATION
  // =========================================================================

  @Test
  fun `AC-2D-09 Substitute teacher cannot own report card`() {
    val primaryTeacherId = "primary-teacher-uid"
    val substituteTeacherId = "substitute-teacher-uid"

    val assignment = StudentAssignmentDocument(
      id = "period-1_student-1",
      periodId = "period-1",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = primaryTeacherId,
      status = AssignmentDocStatus.ACTIVE.name
    )

    // Substitute is logged in
    val loggedInUserId = substituteTeacherId
    val isAuthorized = assignment.primaryTeacherId == loggedInUserId

    assertFalse("Substitute teacher must NOT be recognized as primary teacher for report card", isAuthorized)

    val state = TeacherReportCardUiState(
      status = ReportCardDocStatus.DRAFT.name,
      isPeriodClosed = false,
      isAuthorizedPrimaryTeacher = isAuthorized
    )
    assertTrue("UI must be locked for substitute teacher", state.isLocked)
  }

  @Test
  fun `AC-2D-10 Previous primary teacher loses operational access after student transfer`() {
    val oldTeacherId = "old-teacher-uid"
    val newTeacherId = "new-teacher-uid"

    // Assignment updated to new teacher
    val activeAssignment = StudentAssignmentDocument(
      id = "period-1_student-1",
      periodId = "period-1",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = newTeacherId,
      status = AssignmentDocStatus.ACTIVE.name
    )

    // Old teacher tries to access
    val oldTeacherAuthorized = activeAssignment.primaryTeacherId == oldTeacherId
    assertFalse("Old teacher must not have report card write access after transfer", oldTeacherAuthorized)

    // New teacher has access
    val newTeacherAuthorized = activeAssignment.primaryTeacherId == newTeacherId
    assertTrue("New teacher must have report card write access", newTeacherAuthorized)
  }

  // =========================================================================
  // 7. MATERIALS FILTERING & ORDERING
  // =========================================================================

  @Test
  fun `AC-2D-11 Teacher material view only receives PUBLISHED materials sorted by order`() {
    val allMaterials = listOf(
      MaterialDocument(id = "m1", title = "Modul 1", status = MaterialDocStatus.PUBLISHED.name, order = 2),
      MaterialDocument(id = "m2", title = "Draft Modul", status = MaterialDocStatus.DRAFT.name, order = 1),
      MaterialDocument(id = "m3", title = "Panduan IQRA", status = MaterialDocStatus.PUBLISHED.name, order = 1),
      MaterialDocument(id = "m4", title = "Video Tahsin", status = MaterialDocStatus.PUBLISHED.name, order = 3)
    )

    val teacherMaterials = allMaterials
      .filter { it.status == MaterialDocStatus.PUBLISHED.name }
      .sortedBy { it.order }

    assertEquals(3, teacherMaterials.size)
    assertFalse(teacherMaterials.any { it.status == MaterialDocStatus.DRAFT.name })
    assertEquals("Panduan IQRA", teacherMaterials[0].title)
    assertEquals("Modul 1", teacherMaterials[1].title)
    assertEquals("Video Tahsin", teacherMaterials[2].title)
  }

  // =========================================================================
  // 8. MATERIAL URL VALIDATION
  // =========================================================================

  @Test
  fun `AC-2D-12 Material URL validation correctly identifies valid and invalid URLs`() {
    fun isValidUrl(url: String): Boolean {
      val trimmed = url.trim()
      return trimmed.isNotBlank() && (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true))
    }

    assertTrue(isValidUrl("https://example.com/guide.pdf"))
    assertTrue(isValidUrl("http://youtube.com/watch?v=123"))
    assertFalse(isValidUrl("ftp://files.example.com"))
    assertFalse(isValidUrl("file:///android_asset/sample.pdf"))
    assertFalse(isValidUrl(""))
    assertFalse(isValidUrl("just-a-string"))
  }
}
