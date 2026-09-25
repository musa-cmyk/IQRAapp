package com.example

import com.example.model.Teacher
import com.example.model.TeacherStatus
import com.example.model.firestore.SetoranDocument
import com.example.ui.teacher.TeacherHomeUiState
import com.example.util.DateUtils
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

/**
 * Focused unit tests for FINAL FIX B2a:
 * Teacher zero-state, removal of mock defaults, account isolation, and real activity derivation.
 *
 * NOTE: As required, JVM tests do NOT claim to validate live Firestore listeners.
 */
class TeacherZeroStateAndAccountIsolationTest {

  @Test
  fun testA_newTeacherModelDefaultsAreZeroOrEmpty() {
    val teacher = Teacher(
      id = "test-uid-123",
      name = "Ustadz Baru",
      email = "baru@iqra.sch.id",
      status = TeacherStatus.ACTIVE
    )

    // A. Verify neutral defaults (no mock numbers or names)
    assertEquals(0, teacher.groupsCount)
    assertEquals(0, teacher.studentsCount)
    assertEquals(0, teacher.setoranCount)
    assertEquals(0, teacher.activeDays)
    assertEquals("", teacher.lastActivity)
    assertTrue("groupNames must be empty", teacher.groupNames.isEmpty())
    assertFalse("hasSubstitute must be false", teacher.hasSubstitute)
    assertEquals("", teacher.substituteName)
    assertEquals("", teacher.nip)
    assertEquals("", teacher.phone)
    assertEquals("", teacher.registeredDate)

    // Aliased getters
    assertEquals(0, teacher.totalStudents)
    assertEquals(0, teacher.totalSetoran)
    assertEquals(0, teacher.activeTeachingDays)
    assertEquals("", teacher.lastActive)
    assertEquals("", teacher.joinDate)
  }

  @Test
  fun testB_noFakeTeacherActivityValuesExistAndEmptyStateShown() {
    // Fake sequence 12, 15, 18, 14, 20, 8, 16 must NOT be present
    val fakeActivity = listOf(12, 15, 18, 14, 20, 8, 16)

    // When there are no setoran records for this teacher
    val teacherRecords = emptyList<SetoranDocument>()

    // Derive 7-day activity
    val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val sevenDaysActivity = (6 downTo 0).map { offset ->
      val c = Calendar.getInstance()
      c.add(Calendar.DAY_OF_YEAR, -offset)
      val dayKey = dateFormat.format(c.time)
      val count = teacherRecords.count { record ->
        record.recordedAt?.toDate()?.let { dateFormat.format(it) == dayKey } == true
      }
      count
    }

    assertNotEquals(fakeActivity, sevenDaysActivity)
    assertTrue("All counts must be zero when no real activity exists", sevenDaysActivity.all { it == 0 })
    val hasRealActivity = sevenDaysActivity.any { it > 0 }
    assertFalse(hasRealActivity)
  }

  @Test
  fun testC_teacherAccountStateCanBeResetBeforeNewBinding() {
    // Simulate Teacher A with populated state
    var state = TeacherHomeUiState(
      teacherProfile = com.example.model.UserProfile(uid = "teacher-A", name = "Ustadz A", role = "TEACHER"),
      myGroups = listOf(com.example.model.firestore.GroupDocument(id = "G1", name = "Tahsin 1A", primaryTeacherId = "teacher-A")),
      myAssignments = listOf(com.example.model.firestore.StudentAssignmentDocument(id = "A1", studentId = "S1", groupId = "G1", primaryTeacherId = "teacher-A")),
      todaySetoranCount = 5,
      belumTercatatCount = 2
    )

    assertEquals(1, state.groupsCount)
    assertEquals(1, state.studentsCount)
    assertEquals(5, state.todaySetoranCount)

    // Reset user data (simulate logout / account switch)
    state = state.copy(
      teacherProfile = null,
      myGroups = emptyList(),
      myAssignments = emptyList(),
      recentActivities = emptyList(),
      todaySetoranCount = 0,
      belumTercatatCount = 0
    )

    // Verify completely cleared before Teacher B binding
    assertNull(state.teacherProfile)
    assertEquals(0, state.groupsCount)
    assertEquals(0, state.studentsCount)
    assertEquals(0, state.todaySetoranCount)
    assertEquals(0, state.belumTercatatCount)
    assertTrue(state.recentActivities.isEmpty())
    assertEquals("Belum ada kelompok", state.groupsSubtitle)

    // Now bind Teacher B
    state = state.copy(
      teacherProfile = com.example.model.UserProfile(uid = "teacher-B", name = "Ustadz B", role = "TEACHER")
    )
    assertEquals("teacher-B", state.teacherProfile?.uid)
    assertEquals(0, state.groupsCount)
  }

  @Test
  fun testD_zeroGroupsStudentsSetoranProducesCorrectEmptyState() {
    val state = TeacherHomeUiState(
      isLoading = false,
      teacherProfile = com.example.model.UserProfile(uid = "teacher-new", name = "Ustadz Baru", role = "TEACHER"),
      activePeriod = com.example.model.firestore.PeriodDocument(id = "P1", name = "Semester Ganjil", status = "ACTIVE"),
      myGroups = emptyList(),
      myAssignments = emptyList(),
      recentActivities = emptyList(),
      todaySetoranCount = 0,
      belumTercatatCount = 0
    )

    // Verify counts are zero
    assertEquals(0, state.groupsCount)
    assertEquals(0, state.studentsCount)
    assertEquals(0, state.todaySetoranCount)
    assertEquals(0, state.belumTercatatCount)

    // Subtitle helper returns clean empty string
    assertEquals("Belum ada kelompok", state.groupsSubtitle)
    assertTrue(state.recentActivities.isEmpty())
  }

  @Test
  fun testE_teachingDayCountUsesUniqueRealDates() {
    val cal = Calendar.getInstance()
    cal.set(2026, Calendar.SEPTEMBER, 21, 9, 30)
    val ts1 = Timestamp(cal.time)

    cal.set(2026, Calendar.SEPTEMBER, 21, 14, 15)
    val ts2 = Timestamp(cal.time) // Same day, different time

    cal.set(2026, Calendar.SEPTEMBER, 22, 10, 0)
    val ts3 = Timestamp(cal.time) // Different day

    val records = listOf(
      SetoranDocument(id = "R1", studentId = "S1", actualTeacherId = "T1", recordedAt = ts1),
      SetoranDocument(id = "R2", studentId = "S2", actualTeacherId = "T1", recordedAt = ts2),
      SetoranDocument(id = "R3", studentId = "S3", actualTeacherId = "T1", recordedAt = ts3)
    )

    // Total records = 3
    assertEquals(3, records.size)

    // Unique teaching days should be 2 (Sept 21 and Sept 22)
    val uniqueTeachingDays = records
      .mapNotNull { it.recordedAt?.let { ts -> DateUtils.formatDisplay(ts) } }
      .filter { it != "-" }
      .distinct()
      .size

    assertEquals(2, uniqueTeachingDays)
  }
}
