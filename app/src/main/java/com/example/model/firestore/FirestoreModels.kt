package com.example.model.firestore

import com.google.firebase.Timestamp

// ==========================================
// 1. PERIODS COLLECTION: periods/{periodId}
// ==========================================

enum class PeriodDocStatus {
  DRAFT, ACTIVE, CLOSED
}

data class PeriodDocument(
  val id: String = "",
  val name: String = "",
  val academicYear: String = "",
  val startAt: Timestamp? = null,
  val endAt: Timestamp? = null,
  val status: String = PeriodDocStatus.DRAFT.name,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
  val closedAt: Timestamp? = null,
  val reopenedAt: Timestamp? = null
)

// ==========================================
// 2. STUDENTS COLLECTION: students/{studentId}
// ==========================================

enum class StudentDocStatus {
  ACTIVE, INACTIVE
}

data class StudentDocument(
  val id: String = "",
  val name: String = "",
  val className: String = "",
  val status: String = StudentDocStatus.ACTIVE.name,
  val studentNumber: String? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
)

// ==========================================
// 3. GROUPS COLLECTION: groups/{groupId}
// ==========================================

enum class GroupDocStatus {
  ACTIVE, INACTIVE
}

data class GroupDocument(
  val id: String = "",
  val periodId: String = "",
  val name: String = "",
  val primaryTeacherId: String = "",
  val status: String = GroupDocStatus.ACTIVE.name,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
)

// =========================================================================
// 4. STUDENT ASSIGNMENTS: studentAssignments/{periodId_studentId}
// Primary lock document: deterministic ID is "${periodId}_${studentId}"
// =========================================================================

enum class AssignmentDocStatus {
  ACTIVE, INACTIVE
}

data class StudentAssignmentDocument(
  val id: String = "",
  val periodId: String = "",
  val studentId: String = "",
  val groupId: String = "",
  val primaryTeacherId: String = "",
  val status: String = AssignmentDocStatus.ACTIVE.name,
  val assignedAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  companion object {
    fun buildId(periodId: String, studentId: String): String = "${periodId}_${studentId}"
  }
}

// =========================================================================
// 5. STUDENT ASSIGNMENT HISTORY: studentAssignmentHistory/{historyId}
// Immutable/history-oriented record
// =========================================================================

enum class AssignmentDocAction {
  ASSIGNED, TRANSFERRED, UNASSIGNED
}

data class StudentAssignmentHistoryDocument(
  val id: String = "",
  val periodId: String = "",
  val studentId: String = "",
  val fromTeacherId: String? = null,
  val fromGroupId: String? = null,
  val toTeacherId: String? = null,
  val toGroupId: String? = null,
  val action: String = AssignmentDocAction.ASSIGNED.name,
  val actorId: String = "",
  val reason: String? = null,
  val createdAt: Timestamp? = null
)

// =========================================================================
// 6. SUBSTITUTE ACCESS: substituteAccess/{groupId_substituteTeacherId}
// Deterministic current access state used for authorization
// =========================================================================

enum class SubstituteAccessDocStatus {
  ACTIVE, EXPIRED, CANCELLED
}

data class SubstituteAccessDocument(
  val id: String = "",
  val periodId: String = "",
  val groupId: String = "",
  val primaryTeacherId: String = "",
  val substituteTeacherId: String = "",
  val startAt: Timestamp? = null,
  val endAt: Timestamp? = null,
  val status: String = SubstituteAccessDocStatus.ACTIVE.name,
  val updatedAt: Timestamp? = null
) {
  companion object {
    fun buildId(groupId: String, substituteTeacherId: String): String = "${groupId}_${substituteTeacherId}"
  }
}

// =========================================================================
// 7. SUBSTITUTE ASSIGNMENTS: substituteAssignments/{assignmentId}
// Historical substitute record
// =========================================================================

enum class SubstituteAssignmentDocStatus {
  ACTIVE, EXPIRED, CANCELLED
}

data class SubstituteAssignmentDocument(
  val id: String = "",
  val periodId: String = "",
  val groupId: String = "",
  val primaryTeacherId: String = "",
  val substituteTeacherId: String = "",
  val startAt: Timestamp? = null,
  val endAt: Timestamp? = null,
  val reason: String? = null,
  val status: String = SubstituteAssignmentDocStatus.ACTIVE.name,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
)

// =========================================================================
// 8. SETORAN RECORDS: setoranRecords/{setoranId}
// Modeled with separate primaryTeacherId vs actualTeacherId
// =========================================================================

enum class SetoranAttendanceStatus {
  HADIR, IZIN, SAKIT, ALPHA
}

enum class SetoranLearningType {
  IQRA, QURAN
}

enum class SetoranResult {
  LANJUT, ULANG
}

data class SetoranDocument(
  val id: String = "",
  val periodId: String = "",
  val studentId: String = "",
  val groupId: String = "",
  val primaryTeacherId: String = "",
  val actualTeacherId: String = "",
  val recordedAt: Timestamp? = null,
  val attendance: String = SetoranAttendanceStatus.HADIR.name,
  val learningType: String = SetoranLearningType.IQRA.name,
  // IQRA fields
  val iqraLevel: Int? = null,
  val iqraPage: Int? = null,
  // QURAN fields
  val quranJuz: Int? = null,
  val quranSurah: String? = null,
  val quranAyatStart: Int? = null,
  val quranAyatEnd: Int? = null,
  val quranPage: Int? = null,
  // Result & notes
  val result: String? = null,
  val notes: String? = null,
  val isEdited: Boolean = false,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
)

// =========================================================================
// 9. REPORT CARDS: reportCards/{periodId_studentId}
// One report card per student per period: deterministic ID "${periodId}_${studentId}"
// =========================================================================

enum class ReportCardDocStatus {
  DRAFT, FINAL
}

data class ReportCardDocument(
  val id: String = "",
  val periodId: String = "",
  val studentId: String = "",
  val groupId: String = "",
  val teacherId: String = "",
  // Snapshots for reporting
  val studentNameSnapshot: String = "",
  val classNameSnapshot: String = "",
  val groupNameSnapshot: String = "",
  val teacherNameSnapshot: String = "",
  // Attendance aggregates
  val attendanceHadir: Int = 0,
  val attendanceIzin: Int = 0,
  val attendanceSakit: Int = 0,
  val attendanceAlpha: Int = 0,
  // Grades (A, B, C, D)
  val makhraj: String = "A",
  val panjangPendek: String = "A",
  val kelancaranBaca: String = "A",
  val kefasihan: String = "A",
  val catatanGuru: String = "",
  val status: String = ReportCardDocStatus.DRAFT.name,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
  val finalizedAt: Timestamp? = null
) {
  companion object {
    fun buildId(periodId: String, studentId: String): String = "${periodId}_${studentId}"
  }
}

// =========================================================================
// 10. MATERIALS: materials/{materialId}
// =========================================================================

enum class MaterialDocType {
  PDF, VIDEO, LINK, IQRA_GUIDE
}

enum class MaterialDocStatus {
  PUBLISHED, DRAFT
}

data class MaterialDocument(
  val id: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = "",
  val type: String = MaterialDocType.PDF.name,
  val url: String = "",
  val status: String = MaterialDocStatus.PUBLISHED.name,
  val order: Int = 0,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
)

// =========================================================================
// 11. AUDIT LOGS: auditLogs/{auditId}
// Append-only immutable log
// =========================================================================

data class AuditLogDocument(
  val id: String = "",
  val actorId: String = "",
  val actorRole: String = "",
  val action: String = "",
  val entityType: String = "",
  val entityId: String = "",
  val before: Map<String, Any?>? = null,
  val after: Map<String, Any?>? = null,
  val details: String = "",
  val periodId: String? = null,
  val createdAt: Timestamp? = null
)
