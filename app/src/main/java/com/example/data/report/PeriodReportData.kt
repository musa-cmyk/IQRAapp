package com.example.data.report

import com.example.model.SchoolProfile

data class PeriodReportData(
  val periodId: String,
  val periodName: String,
  val academicYear: String,
  val periodStatus: String,
  val generatedAt: String,
  val generatedBy: String,
  val reportVersion: String = "1.0",
  // Summary
  val totalTeachers: Int = 0,
  val totalStudents: Int = 0,
  val totalGroups: Int = 0,
  val totalSetoran: Int = 0,
  val attendanceHadir: Int = 0,
  val attendanceIzin: Int = 0,
  val attendanceSakit: Int = 0,
  val attendanceAlpha: Int = 0,
  val reportCardDraft: Int = 0,
  val reportCardFinal: Int = 0,
  // Teacher Activity (No ranking!)
  val teacherActivities: List<TeacherReportActivity> = emptyList(),
  // Student Progress
  val studentProgresses: List<StudentReportProgress> = emptyList(),
  // Stage distribution
  val stageCounts: Map<String, Int> = emptyMap(),
  // Kop surat & tanda tangan, diisi admin
  val school: SchoolProfile = SchoolProfile()
) {
  val totalAttendance: Int
    get() = attendanceHadir + attendanceIzin + attendanceSakit + attendanceAlpha

  val hadirPercentage: Int
    get() = if (totalAttendance > 0) (attendanceHadir * 100) / totalAttendance else 0
}

data class TeacherReportActivity(
  val teacherId: String,
  val teacherName: String,
  val groupNames: List<String>,
  val assignedStudentsCount: Int,
  val totalSetoran: Int,
  val activeTeachingDays: Int
)

data class StudentReportProgress(
  val studentId: String,
  val studentName: String,
  val className: String,
  val groupName: String,
  val latestStage: String,
  val latestResult: String?,
  val totalSetoran: Int,
  /** null bila siswa belum punya catatan sama sekali. */
  val attendancePercentage: Int?,
  val reportCardStatus: String?
) {
  val attendanceText: String get() = attendancePercentage?.let { "$it%" } ?: "-"
}
