package com.example.model

enum class AppRole(val label: String) {
  TEACHER("Guru / Ustadz"),
  ADMIN("Administrator")
}

enum class TeacherNavTab(val label: String) {
  HOME("Home"),
  SISWA("Siswa"),
  SETORAN("+ Setoran"),
  REPORT_CARD("Report"),
  LAINNYA("Lainnya")
}

enum class AdminNavTab(val label: String) {
  DASHBOARD("Dashboard"),
  PERIODE("Periode"),
  GURU("Guru"),
  SISWA("Siswa"),
  KELOMPOK("Kelompok"),
  SETORAN("Setoran"),
  REPORT_CARD("Report Card"),
  MATERI("Materi"),
  LAPORAN("Laporan"),
  AUDIT_LOG("Audit Log"),
  PENGATURAN("Pengaturan")
}

enum class TeacherStatus {
  PENDING, ACTIVE, REJECTED, INACTIVE
}

enum class PeriodStatus {
  DRAFT, ACTIVE, CLOSED
}

enum class AttendanceStatus(val label: String) {
  HADIR("Hadir"),
  IZIN("Izin"),
  SAKIT("Sakit"),
  ALPHA("Alpha")
}

enum class LearningType(val label: String) {
  IQRA("Buku IQRA"),
  QURAN("Al-Qur'an")
}

enum class ResultStatus(val label: String) {
  LANJUT("LANJUT"),
  ULANG("ULANG")
}

enum class ReportStatus {
  DRAFT, FINAL
}

enum class MaterialType(val label: String) {
  PDF("PDF"),
  VIDEO("Video"),
  LINK("Link"),
  IQRA_GUIDE("Panduan IQRA")
}

enum class MaterialStatus {
  PUBLISHED, DRAFT
}

data class Teacher(
  val id: String,
  val name: String,
  val email: String,
  val status: TeacherStatus,
  val registeredDate: String = "10 Jul 2026",
  val groupsCount: Int = 2,
  val studentsCount: Int = 24,
  val setoranCount: Int = 184,
  val activeDays: Int = 28,
  val lastActivity: String = "Hari ini, 09:42",
  val nip: String = "198509122010011005",
  val phone: String = "0812-3456-7890",
  val groupNames: List<String> = listOf("Tahsin 1A", "Tahsin 1B"),
  val hasSubstitute: Boolean = false,
  val substituteName: String = "Ustadz Farhan",
  val substituteInfo: String? = null
) {
  val totalStudents: Int get() = studentsCount
  val totalSetoran: Int get() = setoranCount
  val activeTeachingDays: Int get() = activeDays
  val lastActive: String get() = lastActivity
  val joinDate: String get() = registeredDate
}

data class Group(
  val id: String,
  val name: String,
  val studentCount: Int,
  val period: String,
  val status: String = "Aktif",
  val teacherId: String = "T1",
  val teacherName: String = "Ustadz Ahmad"
)

data class AttendanceStats(
  val hadir: Int,
  val izin: Int,
  val sakit: Int,
  val alpha: Int
) {
  val total: Int get() = hadir + izin + sakit + alpha
  val attendancePercentage: Int get() = if (total > 0) (hadir * 100) / total else 0
}

data class Student(
  val id: String,
  val name: String,
  val className: String,
  val groupId: String,
  val groupName: String,
  val tutorName: String,
  val currentStage: String, // e.g. "IQRA 3", "Al-Qur'an"
  val currentLevel: String, // e.g. "IQRA 3 • Halaman 17"
  val lastProgress: String,
  val lastDate: String,
  val lastStatus: ResultStatus,
  val attendance: AttendanceStats,
  val hasAssignedTutor: Boolean = true,
  val isRecordedToday: Boolean = false
)

data class SetoranRecord(
  val id: String,
  val studentId: String,
  val studentName: String,
  val className: String,
  val groupName: String,
  val timestamp: String,
  val teacherName: String,
  val attendance: AttendanceStatus,
  val learningType: LearningType,
  val iqraTahap: String = "IQRA 3",
  val iqraHalaman: Int = 17,
  val quranSurah: String = "Al-Baqarah",
  val quranJuz: String = "1",
  val quranAyatMulai: Int = 1,
  val quranAyatAkhir: Int = 15,
  val quranHalaman: Int = 2,
  val hasil: ResultStatus = ResultStatus.LANJUT,
  val notes: String = "",
  val isEdited: Boolean = false
)

data class Period(
  val id: String,
  val name: String,
  val academicYear: String,
  val startDate: String,
  val endDate: String,
  val status: PeriodStatus,
  val draftReportCardsCount: Int = 8
)

data class ReportCard(
  val id: String,
  val studentId: String,
  val studentName: String,
  val className: String,
  val groupName: String,
  val tutorName: String,
  val period: String,
  val hadir: Int,
  val izin: Int,
  val sakit: Int,
  val alpha: Int,
  val makhraj: String = "B",
  val panjangPendek: String = "B",
  val kelancaranBaca: String = "A",
  val kefasihan: String = "B",
  val catatanGuru: String = "Alhamdulillah bacaan makhraj huruf hijaiyyah sudah baik, teruskan latihan panjang-pendek mad thabi'i.",
  val status: ReportStatus = ReportStatus.DRAFT
) {
  val total: Int get() = hadir + izin + sakit + alpha
  val persentaseKehadiran: Int get() = if (total > 0) (hadir * 100) / total else 0
}

data class LearningMaterial(
  val id: String,
  val title: String,
  val category: String,
  val type: MaterialType,
  val description: String,
  val url: String,
  val status: MaterialStatus = MaterialStatus.PUBLISHED,
  val order: Int = 1
)

data class AuditLog(
  val id: String,
  val timestamp: String,
  val actor: String,
  val role: String,
  val action: String,
  val entity: String,
  val before: String,
  val after: String,
  val details: String
)

data class SubstituteAssignment(
  val id: String,
  val groupId: String,
  val groupName: String,
  val mainTeacher: String,
  val substituteTeacher: String,
  val startDate: String,
  val endDate: String,
  val reason: String,
  val isActive: Boolean = true
)
