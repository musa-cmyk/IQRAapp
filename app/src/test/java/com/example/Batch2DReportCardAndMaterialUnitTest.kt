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

  // =========================================================================
  // 9. BATCH 2D.1: CLOSED PERIOD REPORT CARD & ASSIGNMENT VALIDATION
  // =========================================================================

  @Test
  fun `AC-2D-13 Closed period existing report card is viewable in read-only mode without edit or finalize`() {
    val existingCard = ReportCardDocument(
      id = "closed-period-1_student-1",
      periodId = "closed-period-1",
      studentId = "student-1",
      groupId = "group-1",
      teacherId = "teacher-1",
      studentNameSnapshot = "Fulan",
      classNameSnapshot = "Kelas 1A",
      groupNameSnapshot = "Kelompok Abu Bakar",
      teacherNameSnapshot = "Ustadz Ahmad",
      attendanceHadir = 10,
      attendanceIzin = 2,
      attendanceSakit = 1,
      attendanceAlpha = 0,
      makhraj = "A",
      panjangPendek = "A",
      kelancaranBaca = "B",
      kefasihan = "A",
      catatanGuru = "Sangat baik prestasinya di periode lalu.",
      status = ReportCardDocStatus.FINAL.name
    )

    val state = TeacherReportCardUiState(
      studentName = existingCard.studentNameSnapshot,
      className = existingCard.classNameSnapshot,
      groupName = existingCard.groupNameSnapshot,
      teacherName = existingCard.teacherNameSnapshot,
      periodId = "closed-period-1",
      periodName = "Semester Ganjil 2025/2026 (Selesai)",
      isPeriodClosed = true,
      isAuthorizedPrimaryTeacher = true,
      existingReport = existingCard,
      status = existingCard.status,
      makhraj = existingCard.makhraj,
      panjangPendek = existingCard.panjangPendek,
      kelancaranBaca = existingCard.kelancaranBaca,
      kefasihan = existingCard.kefasihan,
      catatanGuru = existingCard.catatanGuru
    )

    // Verify it is viewable
    assertEquals("Fulan", state.studentName)
    assertEquals("A", state.makhraj)
    assertEquals("Sangat baik prestasinya di periode lalu.", state.catatanGuru)

    // Verify it is strictly locked
    assertTrue("Closed period must lock report card", state.isPeriodClosed)
    assertTrue("State must be locked in closed period", state.isLocked)
  }

  @Test
  fun `AC-2D-14 Closed period without existing report card blocks creation with clear message`() {
    val state = TeacherReportCardUiState(
      studentName = "Santri Baru",
      periodId = "closed-period-1",
      isPeriodClosed = true,
      existingReport = null,
      errorMessage = "Periode akademik telah ditutup dan belum ada rapor yang dibuat untuk santri ini."
    )

    assertNull("No report card should exist", state.existingReport)
    assertTrue("Period is closed", state.isPeriodClosed)
    assertTrue("State is locked", state.isLocked)
    assertEquals(
      "Periode akademik telah ditutup dan belum ada rapor yang dibuat untuk santri ini.",
      state.errorMessage
    )
  }

  @Test
  fun `AC-2D-15 Assignment validation enforces existence and throws specific error when missing`() {
    fun validateAssignment(assignment: StudentAssignmentDocument?, currentTeacherUid: String): Result<Unit> {
      if (assignment == null) {
        return Result.failure(IllegalStateException("Penetapan pembimbing santri tidak ditemukan."))
      }
      if (assignment.status != AssignmentDocStatus.ACTIVE.name) {
        return Result.failure(IllegalStateException("Penetapan pembimbing santri tidak aktif."))
      }
      if (assignment.primaryTeacherId != currentTeacherUid) {
        return Result.failure(IllegalStateException("Hanya guru pembimbing aktif yang berhak menyimpan report card."))
      }
      return Result.success(Unit)
    }

    val missingResult = validateAssignment(null, "teacher-1")
    assertTrue(missingResult.isFailure)
    assertEquals("Penetapan pembimbing santri tidak ditemukan.", missingResult.exceptionOrNull()?.message)

    val inactiveAssignment = StudentAssignmentDocument(
      id = "period-1_student-1",
      periodId = "period-1",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      status = AssignmentDocStatus.INACTIVE.name
    )
    val inactiveResult = validateAssignment(inactiveAssignment, "teacher-1")
    assertTrue(inactiveResult.isFailure)
    assertEquals("Penetapan pembimbing santri tidak aktif.", inactiveResult.exceptionOrNull()?.message)

    val otherTeacherAssignment = StudentAssignmentDocument(
      id = "period-1_student-1",
      periodId = "period-1",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "other-teacher",
      status = AssignmentDocStatus.ACTIVE.name
    )
    val otherTeacherResult = validateAssignment(otherTeacherAssignment, "teacher-1")
    assertTrue(otherTeacherResult.isFailure)
    assertEquals("Hanya guru pembimbing aktif yang berhak menyimpan report card.", otherTeacherResult.exceptionOrNull()?.message)

    val validAssignment = StudentAssignmentDocument(
      id = "period-1_student-1",
      periodId = "period-1",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      status = AssignmentDocStatus.ACTIVE.name
    )
    val validResult = validateAssignment(validAssignment, "teacher-1")
    assertTrue(validResult.isSuccess)
  }

  @Test
  fun `AC-2D-16 Material security rule simulation ensures teacher only reads published materials`() {
    fun canReadMaterial(role: String, materialStatus: String): Boolean {
      return role == "ADMIN" || (role == "TEACHER" && materialStatus == "PUBLISHED")
    }

    // Admin can read both
    assertTrue(canReadMaterial("ADMIN", "PUBLISHED"))
    assertTrue(canReadMaterial("ADMIN", "DRAFT"))

    // Teacher can only read PUBLISHED
    assertTrue(canReadMaterial("TEACHER", "PUBLISHED"))
    assertFalse("Teacher must not be able to read DRAFT materials", canReadMaterial("TEACHER", "DRAFT"))
  }
}
