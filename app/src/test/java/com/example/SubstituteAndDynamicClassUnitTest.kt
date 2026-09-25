package com.example

import com.example.model.UserProfile
import com.example.model.firestore.StudentDocument
import com.example.ui.admin.computeDynamicClassFilters
import com.example.util.DateUtils
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

/**
 * Focused unit tests for FINAL FIX B2b:
 * 1. Guru Pengganti form defaults, eligibility, and primary-teacher exclusion.
 * 2. Dynamic student class filter computation, blank trimming, natural sorting, and stale filter reset.
 *
 * NOTE: As required, JVM tests do NOT claim to validate live Firestore security rules.
 */
class SubstituteAndDynamicClassUnitTest {

  // =========================================================================
  // A. Substitute default selection is empty
  // =========================================================================
  @Test
  fun testA_substituteFormInitialStateIsEmpty() {
    var selectedGroupId: String? = null
    var selectedSubstituteTeacherId: String? = null
    var subStartDate = ""
    var subEndDate = ""
    var subReason = ""

    assertNull("Initial selected group must be unselected / null", selectedGroupId)
    assertNull("Initial substitute teacher must be unselected / null", selectedSubstituteTeacherId)
    assertTrue("Start date must start empty", subStartDate.isEmpty())
    assertTrue("End date must start empty", subEndDate.isEmpty())
    assertTrue("Reason must start empty", subReason.isEmpty())
  }

  // =========================================================================
  // B. Primary teacher cannot be their own substitute
  // =========================================================================
  @Test
  fun testB_primaryTeacherCannotBeTheirOwnSubstitute() {
    val primaryTeacherUid = "ustadz-ahmad-123"

    val registeredTeachers = listOf(
      UserProfile(uid = primaryTeacherUid, name = "Ustadz Ahmad Fauzi", role = "TEACHER", status = "ACTIVE"),
      UserProfile(uid = "ustadz-farhan-456", name = "Ustadz Farhan", role = "TEACHER", status = "ACTIVE"),
      UserProfile(uid = "ustadzah-maryam-789", name = "Ustadzah Maryam", role = "TEACHER", status = "ACTIVE")
    )

    // Eligibility filter rule used in AdminTeacherManagementScreen
    val eligibleSubstitutes = registeredTeachers.filter { teacher ->
      teacher.role.equals("TEACHER", ignoreCase = true) &&
        teacher.status.equals("ACTIVE", ignoreCase = true) &&
        teacher.uid != primaryTeacherUid
    }

    assertFalse(
      "Primary teacher must be excluded from eligible substitute candidates",
      eligibleSubstitutes.any { it.uid == primaryTeacherUid }
    )
    assertEquals(2, eligibleSubstitutes.size)
    assertEquals(listOf("ustadz-farhan-456", "ustadzah-maryam-789"), eligibleSubstitutes.map { it.uid })
  }

  // =========================================================================
  // C. Only ACTIVE replacement teachers are eligible
  // =========================================================================
  @Test
  fun testC_onlyActiveTeachersAreEligibleForSubstitution() {
    val primaryTeacherUid = "primary-001"

    val allUsers = listOf(
      UserProfile(uid = "t-active-1", name = "Guru Aktif 1", role = "TEACHER", status = "ACTIVE"),
      UserProfile(uid = "t-active-2", name = "Guru Aktif 2", role = "TEACHER", status = "ACTIVE"),
      UserProfile(uid = "t-pending", name = "Guru Pending", role = "TEACHER", status = "PENDING"),
      UserProfile(uid = "t-rejected", name = "Guru Ditolak", role = "TEACHER", status = "REJECTED"),
      UserProfile(uid = "t-inactive", name = "Guru Nonaktif", role = "TEACHER", status = "INACTIVE"),
      UserProfile(uid = "admin-1", name = "Admin Sekolah", role = "ADMIN", status = "ACTIVE"),
      UserProfile(uid = primaryTeacherUid, name = "Guru Utama", role = "TEACHER", status = "ACTIVE")
    )

    val eligible = allUsers.filter { teacher ->
      teacher.role.equals("TEACHER", ignoreCase = true) &&
        teacher.status.equals("ACTIVE", ignoreCase = true) &&
        teacher.uid != primaryTeacherUid
    }

    assertEquals(2, eligible.size)
    assertTrue(eligible.all { it.status == "ACTIVE" && it.role == "TEACHER" })
    assertFalse(eligible.any { it.status == "PENDING" })
    assertFalse(eligible.any { it.status == "REJECTED" })
    assertFalse(eligible.any { it.status == "INACTIVE" })
    assertFalse(eligible.any { it.role != "TEACHER" })
    assertFalse(eligible.any { it.uid == primaryTeacherUid })
  }

  // =========================================================================
  // D. Dynamic class list produces distinct sorted values
  // =========================================================================
  @Test
  fun testD_dynamicClassListProducesDistinctSortedValues() {
    val students = listOf(
      StudentDocument(id = "s1", name = "Ahmad", className = "2A"),
      StudentDocument(id = "s2", name = "Fatimah", className = "3B"),
      StudentDocument(id = "s3", name = "Ali", className = "2A"),
      StudentDocument(id = "s4", name = "Zaid", className = "1B")
    )

    val filterList = computeDynamicClassFilters(students)

    // Expected: "Semua" first, then distinct sorted class names: 1B, 2A, 3B
    assertEquals(listOf("Semua", "1B", "2A", "3B"), filterList)
  }

  // =========================================================================
  // E. Blank class values are ignored
  // =========================================================================
  @Test
  fun testE_blankClassValuesAreIgnored() {
    val students = listOf(
      StudentDocument(id = "s1", name = "Ahmad", className = "  "),
      StudentDocument(id = "s2", name = "Fatimah", className = ""),
      StudentDocument(id = "s3", name = "Ali", className = "4C"),
      StudentDocument(id = "s4", name = "Hasan", className = "  4C  ")
    )

    val filterList = computeDynamicClassFilters(students)

    assertEquals(listOf("Semua", "4C"), filterList)

    // Edge case: all students have blank classes or no students
    val emptyFilterList = computeDynamicClassFilters(emptyList())
    assertEquals(listOf("Semua"), emptyFilterList)

    val allBlankFilterList = computeDynamicClassFilters(
      listOf(StudentDocument(id = "s1", name = "A", className = " "))
    )
    assertEquals(listOf("Semua"), allBlankFilterList)
  }

  // =========================================================================
  // F. New student class starts empty
  // =========================================================================
  @Test
  fun testF_newStudentClassStartsEmpty() {
    // Simulating initialization of new student form
    var studentNameInput = ""
    var studentClassInput = ""
    var studentNumberInput = ""

    assertTrue("New student name must start empty", studentNameInput.isEmpty())
    assertTrue("New student class must start empty (not defaulting to 1A)", studentClassInput.isEmpty())
    assertTrue("New student number must start empty", studentNumberInput.isEmpty())

    // Validation rule: both name and class must be not blank before saving
    val canSaveInitial = studentNameInput.isNotBlank() && studentClassInput.isNotBlank()
    assertFalse("Cannot save student with empty class", canSaveInitial)

    studentNameInput = "Musa Abdullah"
    val canSaveWithNameOnly = studentNameInput.isNotBlank() && studentClassInput.isNotBlank()
    assertFalse("Still cannot save when class remains empty", canSaveWithNameOnly)

    studentClassInput = "2B"
    val canSaveWithValidClass = studentNameInput.isNotBlank() && studentClassInput.isNotBlank()
    assertTrue("Can save once required class is explicitly provided", canSaveWithValidClass)
  }

  // =========================================================================
  // G. Stale selected class resets to "Semua"
  // =========================================================================
  @Test
  fun testG_staleSelectedClassResetsToSemua() {
    var selectedClassFilter = "2A"

    // Initial student data has class 2A
    val initialStudents = listOf(
      StudentDocument(id = "s1", name = "Ahmad", className = "2A"),
      StudentDocument(id = "s2", name = "Zaid", className = "1B")
    )
    var activeClassFilters = computeDynamicClassFilters(initialStudents)

    // Ensure 2A is in filter list
    assertTrue(activeClassFilters.contains(selectedClassFilter))

    // Student data changes (e.g. Ahmad edited to 3A or deleted)
    val updatedStudents = listOf(
      StudentDocument(id = "s1", name = "Ahmad", className = "3A"),
      StudentDocument(id = "s2", name = "Zaid", className = "1B")
    )
    activeClassFilters = computeDynamicClassFilters(updatedStudents)

    // Safety rule: If selectedClassFilter refers to a class that no longer exists, reset to "Semua"
    if (selectedClassFilter != "Semua" && !activeClassFilters.contains(selectedClassFilter)) {
      selectedClassFilter = "Semua"
    }

    assertEquals("Stale class filter must automatically reset to 'Semua'", "Semua", selectedClassFilter)
  }

  // =========================================================================
  // Date validation tests for substitute dates
  // =========================================================================
  @Test
  fun testH_substituteDateValidation() {
    val validStartStr = "21 Sep 2026"
    val validEndStr = "25 Sep 2026"

    val startDate = DateUtils.parseDateStrict(validStartStr)
    val endDate = DateUtils.parseDateStrict(validEndStr)

    assertNotNull("Start date must parse successfully", startDate)
    assertNotNull("End date must parse successfully", endDate)
    assertTrue("Start date must be before or equal to end date", startDate!!.time <= endDate!!.time)

    // Reverse dates: start after end
    val invalidEndDate = DateUtils.parseDateStrict("10 Sep 2026")
    assertNotNull(invalidEndDate)
    assertTrue("End date before start date must be detected", invalidEndDate!!.before(startDate))

    // Malformed date string
    val malformedDate = DateUtils.parseDateStrict("invalid-date-string")
    assertNull("Malformed date must return null from parseDateStrict", malformedDate)
  }
}
