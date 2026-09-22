package com.example.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.model.*

/**
 * TRANSITIONAL PROTOTYPE DATA ONLY (BATCH 1 / EARLY UI PROTOTYPE)
 *
 * MIGRATION STATUS (BATCH 2B):
 * - Period, Student, Group, and StudentAssignment have been migrated to Firestore repositories:
 *   - PeriodRepository
 *   - StudentRepository
 *   - GroupRepository
 *   - StudentAssignmentRepository
 * - DO NOT USE DataProvider for periods, students, groups, or student assignments.
 * - Remaining mock domains (Setoran, Report Cards, Materials) will be migrated in Batch 2C.
 * - DO NOT delete DataProvider yet as remaining transitional features rely on it.
 */
object DataProvider {
  // TODO: Transitional - Migrated in Batch 2B. Retained for unmigrated Setoran/ReportCard screens.
  var currentPeriod by mutableStateOf(
    Period(
      id = "P1",
      name = "Semester 1 — 2026/2027",
      academicYear = "2026/2027",
      startDate = "15 Jul 2026",
      endDate = "20 Des 2026",
      status = PeriodStatus.ACTIVE,
      draftReportCardsCount = 6
    )
  )

  val allPeriods = mutableStateListOf(
    Period("P1", "Semester 1 — 2026/2027", "2026/2027", "15 Jul 2026", "20 Des 2026", PeriodStatus.ACTIVE, draftReportCardsCount = 6),
    Period("P0", "Semester 2 — 2025/2026", "2025/2026", "05 Jan 2026", "18 Jun 2026", PeriodStatus.CLOSED, draftReportCardsCount = 0),
    Period("P2", "Semester 2 — 2026/2027", "2026/2027", "08 Jan 2027", "19 Jun 2027", PeriodStatus.DRAFT, draftReportCardsCount = 0)
  )

  val periods: List<Period> get() = allPeriods

  // Current logged in Teacher
  var loggedInTeacher = Teacher(
    id = "T1",
    name = "Ustadz Ahmad Fauzi",
    email = "ahmad.fauzi@sekolah.sch.id",
    status = TeacherStatus.ACTIVE,
    registeredDate = "10 Jul 2026",
    groupsCount = 2,
    studentsCount = 24,
    setoranCount = 184,
    activeDays = 28,
    lastActivity = "Hari ini, 09:42"
  )

  // Teachers List for Admin
  val teachers = mutableStateListOf(
    Teacher("T1", "Ustadz Ahmad Fauzi", "ahmad.fauzi@sekolah.sch.id", TeacherStatus.ACTIVE, "10 Jul 2026", 2, 24, 184, 28, "Hari ini, 09:42"),
    Teacher("T2", "Ustadzah Nurul Hidayah", "nurul.hidayah@sekolah.sch.id", TeacherStatus.ACTIVE, "12 Jul 2026", 2, 22, 168, 26, "Hari ini, 08:30"),
    Teacher("T3", "Ustadz Salman Al-Farisi", "salman.farisi@sekolah.sch.id", TeacherStatus.ACTIVE, "15 Jul 2026", 1, 14, 112, 22, "Kemarin, 14:15"),
    Teacher("T4", "Ustadzah Siti Aminah", "siti.aminah@sekolah.sch.id", TeacherStatus.PENDING, "18 Sep 2026", 0, 0, 0, 0, "Menunggu Verifikasi"),
    Teacher("T5", "Ustadz Ridwan Hakim", "ridwan.hakim@sekolah.sch.id", TeacherStatus.PENDING, "19 Sep 2026", 0, 0, 0, 0, "Menunggu Verifikasi"),
    Teacher("T6", "Ustadz Fatih Pratama", "fatih.pratama@sekolah.sch.id", TeacherStatus.REJECTED, "01 Agu 2026", 0, 0, 0, 0, "Dokumen Tidak Lengkap"),
    Teacher("T7", "Ustadzah Dewi Sartika", "dewi.sartika@sekolah.sch.id", TeacherStatus.INACTIVE, "01 Jan 2026", 0, 0, 94, 18, "Cuti Semester")
  )

  // Groups
  val groups = mutableStateListOf(
    Group("G1", "Tahsin 1A", 12, "Semester 1 — 2026/2027", "Aktif", "T1", "Ustadz Ahmad Fauzi"),
    Group("G2", "Tahsin 1B", 12, "Semester 1 — 2026/2027", "Aktif", "T1", "Ustadz Ahmad Fauzi"),
    Group("G3", "Tahsin 2A", 11, "Semester 1 — 2026/2027", "Aktif", "T2", "Ustadzah Nurul Hidayah"),
    Group("G4", "Tahsin 2B", 11, "Semester 1 — 2026/2027", "Aktif", "T2", "Ustadzah Nurul Hidayah")
  )

  // Students
  val students = mutableStateListOf(
    Student(
      id = "S1",
      name = "Fatimah Zahra",
      className = "2A",
      groupId = "G1",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "IQRA 3",
      currentLevel = "IQRA 3 • Halaman 17",
      lastProgress = "Halaman 17",
      lastDate = "18 Sep 2026",
      lastStatus = ResultStatus.ULANG,
      attendance = AttendanceStats(hadir = 16, izin = 1, sakit = 1, alpha = 0),
      isRecordedToday = false
    ),
    Student(
      id = "S2",
      name = "Muhammad Rayyan",
      className = "2A",
      groupId = "G1",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "IQRA 4",
      currentLevel = "IQRA 4 • Halaman 5",
      lastProgress = "Halaman 5",
      lastDate = "20 Sep 2026",
      lastStatus = ResultStatus.LANJUT,
      attendance = AttendanceStats(hadir = 18, izin = 0, sakit = 0, alpha = 0),
      isRecordedToday = true
    ),
    Student(
      id = "S3",
      name = "Aisha Humaira",
      className = "2A",
      groupId = "G1",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "Al-Qur'an",
      currentLevel = "Al-Qur'an • Surah Al-Baqarah: 1-15",
      lastProgress = "Surah Al-Baqarah: 1-15",
      lastDate = "20 Sep 2026",
      lastStatus = ResultStatus.LANJUT,
      attendance = AttendanceStats(hadir = 17, izin = 1, sakit = 0, alpha = 0),
      isRecordedToday = true
    ),
    Student(
      id = "S4",
      name = "Bilal Habasyi",
      className = "2A",
      groupId = "G1",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "IQRA 2",
      currentLevel = "IQRA 2 • Halaman 22",
      lastProgress = "Halaman 22",
      lastDate = "19 Sep 2026",
      lastStatus = ResultStatus.LANJUT,
      attendance = AttendanceStats(hadir = 15, izin = 2, sakit = 1, alpha = 0),
      isRecordedToday = false
    ),
    Student(
      id = "S5",
      name = "Zaid bin Tsabit",
      className = "2A",
      groupId = "G1",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "IQRA 5",
      currentLevel = "IQRA 5 • Halaman 12",
      lastProgress = "Halaman 12",
      lastDate = "20 Sep 2026",
      lastStatus = ResultStatus.LANJUT,
      attendance = AttendanceStats(hadir = 18, izin = 0, sakit = 0, alpha = 0),
      isRecordedToday = true
    ),
    Student(
      id = "S6",
      name = "Maryam Salsabila",
      className = "2A",
      groupId = "G1",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "IQRA 3",
      currentLevel = "IQRA 3 • Halaman 9",
      lastProgress = "Halaman 9",
      lastDate = "17 Sep 2026",
      lastStatus = ResultStatus.ULANG,
      attendance = AttendanceStats(hadir = 14, izin = 1, sakit = 2, alpha = 1),
      isRecordedToday = false
    ),
    Student(
      id = "S7",
      name = "Umar Al-Faruq",
      className = "2B",
      groupId = "G2",
      groupName = "Tahsin 1B",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "IQRA 4",
      currentLevel = "IQRA 4 • Halaman 19",
      lastProgress = "Halaman 19",
      lastDate = "20 Sep 2026",
      lastStatus = ResultStatus.LANJUT,
      attendance = AttendanceStats(hadir = 17, izin = 1, sakit = 0, alpha = 0),
      isRecordedToday = true
    ),
    Student(
      id = "S8",
      name = "Khadijah Az-Zahra",
      className = "2B",
      groupId = "G2",
      groupName = "Tahsin 1B",
      tutorName = "Ustadz Ahmad Fauzi",
      currentStage = "Al-Qur'an",
      currentLevel = "Al-Qur'an • Surah Ali 'Imran: 21-30",
      lastProgress = "Surah Ali 'Imran: 21-30",
      lastDate = "20 Sep 2026",
      lastStatus = ResultStatus.LANJUT,
      attendance = AttendanceStats(hadir = 18, izin = 0, sakit = 0, alpha = 0),
      isRecordedToday = true
    )
  )

  // Candidate students for "Tambah Siswa"
  val availableStudents = mutableStateListOf(
    Student("S101", "Ali Zainal Abidin", "2A", "", "", "", "IQRA 1", "IQRA 1 • Halaman 1", "-", "-", ResultStatus.LANJUT, AttendanceStats(0,0,0,0), hasAssignedTutor = false),
    Student("S102", "Hasan Basri", "2A", "", "", "", "IQRA 2", "IQRA 2 • Halaman 4", "-", "-", ResultStatus.LANJUT, AttendanceStats(0,0,0,0), hasAssignedTutor = false),
    Student("S103", "Husain Asy-Syahid", "2B", "", "", "", "IQRA 2", "IQRA 2 • Halaman 10", "-", "-", ResultStatus.LANJUT, AttendanceStats(0,0,0,0), hasAssignedTutor = false),
    Student("S104", "Ruqayyah binti Ali", "2B", "", "", "", "IQRA 3", "IQRA 3 • Halaman 3", "-", "-", ResultStatus.LANJUT, AttendanceStats(0,0,0,0), hasAssignedTutor = false),
    Student("S105", "Zainab Al-Kubra", "2A", "G3", "Tahsin 2A", "Ustadzah Nurul", "IQRA 3", "IQRA 3 • Halaman 14", "18 Sep 2026", "18 Sep 2026", ResultStatus.LANJUT, AttendanceStats(15,1,0,0), hasAssignedTutor = true),
    Student("S106", "Ibrahim Khalil", "2B", "G4", "Tahsin 2B", "Ustadzah Nurul", "IQRA 4", "IQRA 4 • Halaman 8", "19 Sep 2026", "19 Sep 2026", ResultStatus.LANJUT, AttendanceStats(16,0,1,0), hasAssignedTutor = true)
  )

  // Setoran Records
  val setoranHistory = mutableStateListOf(
    SetoranRecord(
      id = "REC-202",
      studentId = "S1",
      studentName = "Fatimah Zahra",
      className = "2A",
      groupName = "Tahsin 1A",
      timestamp = "20 Sep 2026 • 09:42",
      teacherName = "Ustadz Ahmad Fauzi",
      attendance = AttendanceStatus.HADIR,
      learningType = LearningType.IQRA,
      iqraTahap = "IQRA 3",
      iqraHalaman = 18,
      hasil = ResultStatus.LANJUT,
      notes = "Alhamdulillah bacaan mad jaiz sudah lancar."
    ),
    SetoranRecord(
      id = "REC-201",
      studentId = "S1",
      studentName = "Fatimah Zahra",
      className = "2A",
      groupName = "Tahsin 1A",
      timestamp = "18 Sep 2026 • 10:13",
      teacherName = "Ustadz Ahmad Fauzi",
      attendance = AttendanceStatus.HADIR,
      learningType = LearningType.IQRA,
      iqraTahap = "IQRA 3",
      iqraHalaman = 17,
      hasil = ResultStatus.ULANG,
      notes = "Perhatikan makhraj huruf Ha' dan Kho'."
    ),
    SetoranRecord(
      id = "REC-200",
      studentId = "S2",
      studentName = "Muhammad Rayyan",
      className = "2A",
      groupName = "Tahsin 1A",
      timestamp = "20 Sep 2026 • 09:15",
      teacherName = "Ustadz Ahmad Fauzi",
      attendance = AttendanceStatus.HADIR,
      learningType = LearningType.IQRA,
      iqraTahap = "IQRA 4",
      iqraHalaman = 5,
      hasil = ResultStatus.LANJUT,
      notes = "Sangat fasih huruf qolqolah."
    ),
    SetoranRecord(
      id = "REC-199",
      studentId = "S3",
      studentName = "Aisha Humaira",
      className = "2A",
      groupName = "Tahsin 1A",
      timestamp = "20 Sep 2026 • 08:50",
      teacherName = "Ustadz Ahmad Fauzi",
      attendance = AttendanceStatus.HADIR,
      learningType = LearningType.QURAN,
      quranSurah = "Al-Baqarah",
      quranJuz = "1",
      quranAyatMulai = 1,
      quranAyatAkhir = 15,
      quranHalaman = 2,
      hasil = ResultStatus.LANJUT,
      notes = "Tajwid ghunnah dan mad muttashil mantap."
    )
  )

  // Report Cards
  val reportCards = mutableStateListOf(
    ReportCard(
      id = "RC-1",
      studentId = "S1",
      studentName = "Fatimah Zahra",
      className = "2A",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      period = "Semester 1 — 2026/2027",
      hadir = 16,
      izin = 1,
      sakit = 1,
      alpha = 0,
      makhraj = "B",
      panjangPendek = "B",
      kelancaranBaca = "A",
      kefasihan = "B",
      catatanGuru = "Alhamdulillah bacaan makhraj huruf hijaiyyah sudah baik, teruskan latihan panjang-pendek mad thabi'i.",
      status = ReportStatus.DRAFT
    ),
    ReportCard(
      id = "RC-2",
      studentId = "S2",
      studentName = "Muhammad Rayyan",
      className = "2A",
      groupName = "Tahsin 1A",
      tutorName = "Ustadz Ahmad Fauzi",
      period = "Semester 1 — 2026/2027",
      hadir = 18,
      izin = 0,
      sakit = 0,
      alpha = 0,
      makhraj = "A",
      panjangPendek = "A",
      kelancaranBaca = "A",
      kefasihan = "A",
      catatanGuru = "Prestasi sangat baik! Bacaan tartil dan penguasaan tajwid qolqolah sangat matang.",
      status = ReportStatus.FINAL
    )
  )

  // Learning Materials
  val materials = mutableStateListOf(
    LearningMaterial(
      id = "M1",
      title = "Panduan Standar Penilaian Makharijul Huruf",
      category = "Pedoman Guru",
      type = MaterialType.PDF,
      description = "Panduan resmi artikulasi dan makhraj 28 huruf hijaiyyah untuk acuan penyeragaman standar nilai KBM.",
      url = "https://iqraapp.sch.id/materials/panduan_makhraj.pdf",
      status = MaterialStatus.PUBLISHED,
      order = 1
    ),
    LearningMaterial(
      id = "M2",
      title = "Video Tutorial Pengajaran IQRA Jilid 1-3",
      category = "Video Tahsin",
      type = MaterialType.VIDEO,
      description = "Teknik praktis membimbing anak mengenal makhraj dan harakat kasrah, fathah, dhommah tanpa mengeja.",
      url = "https://iqraapp.sch.id/videos/tahsin_iqra_dasar",
      status = MaterialStatus.PUBLISHED,
      order = 2
    ),
    LearningMaterial(
      id = "M3",
      title = "Buku Panduan Guru: Metodologi IQRA",
      category = "Buku Panduan",
      type = MaterialType.IQRA_GUIDE,
      description = "Prinsip CBSA (Cara Belajar Santri Aktif), privat, dan modul penentuan status LANJUT atau ULANG.",
      url = "https://iqraapp.sch.id/materials/buku_metodologi.pdf",
      status = MaterialStatus.PUBLISHED,
      order = 3
    ),
    LearningMaterial(
      id = "M4",
      title = "Materi Kaidah Tajwid Al-Qur'an Rasm Utsmani",
      category = "Materi Qur'an",
      type = MaterialType.PDF,
      description = "Daftar hukum nun sukun, tanwin, mim sukun, dan tanda waqaf rasm utsmani untuk santri tingkat lanjut.",
      url = "https://iqraapp.sch.id/materials/tajwid_rasm_utsmani.pdf",
      status = MaterialStatus.PUBLISHED,
      order = 4
    )
  )

  // Audit Logs
  val auditLogs = mutableStateListOf(
    AuditLog(
      id = "LOG-01",
      timestamp = "20 Sep 2026 • 09:42:15",
      actor = "Ustadz Ahmad Fauzi",
      role = "GURU",
      action = "CREATE_SETORAN",
      entity = "Setoran",
      before = "-",
      after = "Fatimah Zahra: IQRA 3 Halaman 18 (LANJUT)",
      details = "Pencatatan setoran rutin KBM Tahsin 1A"
    ),
    AuditLog(
      id = "LOG-02",
      timestamp = "20 Sep 2026 • 09:15:30",
      actor = "Ustadz Ahmad Fauzi",
      role = "GURU",
      action = "UPDATE_SETORAN",
      entity = "Setoran",
      before = "Halaman: 4, Catatan: -",
      after = "Halaman: 5, Catatan: Sangat fasih huruf qolqolah",
      details = "Koreksi halaman setoran Muhammad Rayyan"
    ),
    AuditLog(
      id = "LOG-03",
      timestamp = "19 Sep 2026 • 11:20:00",
      actor = "Admin Utama",
      role = "ADMIN",
      action = "APPROVE_TEACHER",
      entity = "Guru",
      before = "Status: PENDING",
      after = "Status: ACTIVE",
      details = "Verifikasi berkas sertifikat Ustadz Salman Al-Farisi"
    ),
    AuditLog(
      id = "LOG-04",
      timestamp = "18 Sep 2026 • 14:05:22",
      actor = "Admin Utama",
      role = "ADMIN",
      action = "ASSIGN_SUBSTITUTE",
      entity = "Kelompok",
      before = "Guru: Ustadzah Nurul Hidayah",
      after = "Pengganti: Ustadz Ahmad Fauzi (18-22 Sep)",
      details = "Penugasan guru pengganti karena izin seminar"
    )
  )

  // Substitute Assignments
  val substituteAssignments = mutableStateListOf(
    SubstituteAssignment(
      id = "SUB-1",
      groupId = "G3",
      groupName = "Tahsin 2A",
      mainTeacher = "Ustadzah Nurul Hidayah",
      substituteTeacher = "Ustadz Ahmad Fauzi",
      startDate = "18 Sep 2026",
      endDate = "22 Sep 2026",
      reason = "Mengikuti pelatihan sanad tahsin regional",
      isActive = true
    )
  )

  // Actions
  fun addSetoran(record: SetoranRecord) {
    setoranHistory.add(0, record)
    val studentIndex = students.indexOfFirst { it.id == record.studentId }
    if (studentIndex != -1) {
      val st = students[studentIndex]
      val newStage = if (record.learningType == LearningType.IQRA) record.iqraTahap else "Al-Qur'an"
      val newLevel = if (record.learningType == LearningType.IQRA) {
        "${record.iqraTahap} • Halaman ${record.iqraHalaman}"
      } else {
        "Al-Qur'an • Surah ${record.quranSurah}: ${record.quranAyatMulai}-${record.quranAyatAkhir}"
      }
      val updatedAtt = when (record.attendance) {
        AttendanceStatus.HADIR -> st.attendance.copy(hadir = st.attendance.hadir + 1)
        AttendanceStatus.IZIN -> st.attendance.copy(izin = st.attendance.izin + 1)
        AttendanceStatus.SAKIT -> st.attendance.copy(sakit = st.attendance.sakit + 1)
        AttendanceStatus.ALPHA -> st.attendance.copy(alpha = st.attendance.alpha + 1)
      }
      students[studentIndex] = st.copy(
        currentStage = newStage,
        currentLevel = newLevel,
        lastProgress = if (record.learningType == LearningType.IQRA) "Halaman ${record.iqraHalaman}" else "Surah ${record.quranSurah}",
        lastDate = "20 Sep 2026",
        lastStatus = record.hasil,
        attendance = updatedAtt,
        isRecordedToday = true
      )
    }

    auditLogs.add(0, AuditLog(
      id = "LOG-${System.currentTimeMillis() % 10000}",
      timestamp = "20 Sep 2026 • ${record.timestamp.takeLast(5)}",
      actor = record.teacherName,
      role = "GURU",
      action = "CREATE_SETORAN",
      entity = "Setoran",
      before = "-",
      after = "${record.studentName}: ${record.learningType.label} (${record.hasil.label})",
      details = "Pencatatan setoran belajar harian"
    ))
  }

  fun updateSetoran(recordId: String, newTahap: String, newHalaman: Int, newHasil: ResultStatus, notes: String) {
    val idx = setoranHistory.indexOfFirst { it.id == recordId }
    if (idx != -1) {
      val old = setoranHistory[idx]
      setoranHistory[idx] = old.copy(
        iqraTahap = newTahap,
        iqraHalaman = newHalaman,
        hasil = newHasil,
        notes = notes,
        isEdited = true
      )
      auditLogs.add(0, AuditLog(
        id = "LOG-${System.currentTimeMillis() % 10000}",
        timestamp = "20 Sep 2026 • 12:00",
        actor = loggedInTeacher.name,
        role = "GURU",
        action = "UPDATE_SETORAN",
        entity = "Setoran",
        before = "${old.iqraTahap} Hal ${old.iqraHalaman} (${old.hasil})",
        after = "$newTahap Hal $newHalaman ($newHasil)",
        details = "Koreksi setoran oleh guru pembimbing"
      ))
    }
  }

  fun addGroup(name: String) {
    val newG = Group(
      id = "G${groups.size + 1}",
      name = name,
      studentCount = 0,
      period = currentPeriod.name,
      status = "Aktif",
      teacherId = loggedInTeacher.id,
      teacherName = loggedInTeacher.name
    )
    groups.add(newG)
    auditLogs.add(0, AuditLog(
      id = "LOG-${System.currentTimeMillis() % 10000}",
      timestamp = "20 Sep 2026 • 11:30",
      actor = loggedInTeacher.name,
      role = "GURU",
      action = "CREATE_GROUP",
      entity = "Kelompok",
      before = "-",
      after = name,
      details = "Pembuatan kelompok tahsin baru"
    ))
  }

  fun addStudentsToGroup(groupId: String, studentIds: List<String>) {
    val grp = groups.find { it.id == groupId } ?: return
    studentIds.forEach { sId ->
      val avIndex = availableStudents.indexOfFirst { it.id == sId }
      if (avIndex != -1) {
        val s = availableStudents[avIndex]
        availableStudents.removeAt(avIndex)
        students.add(s.copy(
          groupId = grp.id,
          groupName = grp.name,
          tutorName = loggedInTeacher.name,
          hasAssignedTutor = true
        ))
      }
    }
    val grpIndex = groups.indexOfFirst { it.id == groupId }
    if (grpIndex != -1) {
      groups[grpIndex] = grp.copy(studentCount = grp.studentCount + studentIds.size)
    }
  }

  fun saveReportCard(rc: ReportCard, isFinal: Boolean) {
    val status = if (isFinal) ReportStatus.FINAL else ReportStatus.DRAFT
    val idx = reportCards.indexOfFirst { it.studentId == rc.studentId }
    val updated = rc.copy(status = status)
    if (idx != -1) {
      reportCards[idx] = updated
    } else {
      reportCards.add(updated)
    }
  }

  fun approveTeacher(teacherId: String) {
    val idx = teachers.indexOfFirst { it.id == teacherId }
    if (idx != -1) {
      teachers[idx] = teachers[idx].copy(status = TeacherStatus.ACTIVE, lastActivity = "Aktif")
      auditLogs.add(0, AuditLog(
        id = "LOG-${System.currentTimeMillis() % 10000}",
        timestamp = "20 Sep 2026 • 10:15",
        actor = "Admin Utama",
        role = "ADMIN",
        action = "APPROVE_TEACHER",
        entity = "Guru",
        before = "PENDING",
        after = "ACTIVE",
        details = "Menyetujui pendaftaran guru: ${teachers[idx].name}"
      ))
    }
  }

  fun rejectTeacher(teacherId: String, reason: String = "Berkas belum memenuhi syarat kualifikasi") {
    val idx = teachers.indexOfFirst { it.id == teacherId }
    if (idx != -1) {
      val teacherName = teachers[idx].name
      teachers[idx] = teachers[idx].copy(status = TeacherStatus.REJECTED, lastActivity = "Ditolak")
      auditLogs.add(0, AuditLog(
        id = "LOG-${System.currentTimeMillis() % 10000}",
        timestamp = "20 Sep 2026 • 10:20",
        actor = "Admin Utama",
        role = "ADMIN",
        action = "REJECT_TEACHER",
        entity = "Guru",
        before = "PENDING",
        after = "REJECTED",
        details = "Menolak pendaftaran $teacherName. Alasan: $reason"
      ))
    }
  }

  fun assignSubstitute(groupId: String, substituteTeacherName: String, startDate: String, endDate: String, notes: String) {
    val grp = groups.find { it.id == groupId }
    val newSub = SubstituteAssignment(
      id = "SUB-${substituteAssignments.size + 1}",
      groupId = groupId,
      groupName = grp?.name ?: "Tahsin",
      mainTeacher = grp?.teacherName ?: "Ustadz",
      substituteTeacher = substituteTeacherName,
      startDate = startDate,
      endDate = endDate,
      reason = notes,
      isActive = true
    )
    substituteAssignments.add(0, newSub)
    auditLogs.add(0, AuditLog(
      id = "LOG-${System.currentTimeMillis() % 10000}",
      timestamp = "20 Sep 2026 • 10:45",
      actor = "Admin Utama",
      role = "ADMIN",
      action = "ASSIGN_SUBSTITUTE",
      entity = "Guru Pengganti",
      before = "-",
      after = "$substituteTeacherName untuk ${grp?.name}",
      details = notes
    ))
  }

  fun closeCurrentPeriod() {
    currentPeriod = currentPeriod.copy(status = PeriodStatus.CLOSED)
    val idx = allPeriods.indexOfFirst { it.id == currentPeriod.id }
    if (idx != -1) {
      allPeriods[idx] = currentPeriod
    }
    auditLogs.add(0, AuditLog(
      id = "LOG-${System.currentTimeMillis() % 10000}",
      timestamp = "20 Sep 2026 • 11:00",
      actor = "Admin Utama",
      role = "ADMIN",
      action = "CLOSE_PERIOD",
      entity = "Periode",
      before = "ACTIVE",
      after = "CLOSED",
      details = "Penutupan periode KBM: ${currentPeriod.name}"
    ))
  }

  fun reopenCurrentPeriod() {
    currentPeriod = currentPeriod.copy(status = PeriodStatus.ACTIVE)
    val idx = allPeriods.indexOfFirst { it.id == currentPeriod.id }
    if (idx != -1) {
      allPeriods[idx] = currentPeriod
    }
  }

  fun activatePeriod(id: String) {
    allPeriods.indices.forEach { i ->
      if (allPeriods[i].id == id) {
        allPeriods[i] = allPeriods[i].copy(status = PeriodStatus.ACTIVE)
        currentPeriod = allPeriods[i]
      } else if (allPeriods[i].status == PeriodStatus.ACTIVE) {
        allPeriods[i] = allPeriods[i].copy(status = PeriodStatus.CLOSED)
      }
    }
  }

  fun closePeriod(id: String) {
    val idx = allPeriods.indexOfFirst { it.id == id }
    if (idx != -1) {
      allPeriods[idx] = allPeriods[idx].copy(status = PeriodStatus.CLOSED)
      if (currentPeriod.id == id) {
        currentPeriod = allPeriods[idx]
      }
    }
  }

  fun reopenPeriod(id: String, reason: String = "Koreksi administratif resmi oleh Admin") {
    val idx = allPeriods.indexOfFirst { it.id == id }
    if (idx != -1) {
      allPeriods[idx] = allPeriods[idx].copy(status = PeriodStatus.ACTIVE)
      currentPeriod = allPeriods[idx]
      auditLogs.add(0, AuditLog(
        id = "LOG-${System.currentTimeMillis() % 10000}",
        timestamp = "20 Sep 2026 • 11:15",
        actor = "Admin Utama",
        role = "ADMIN",
        action = "REOPEN_PERIOD",
        entity = "Periode",
        before = "CLOSED",
        after = "ACTIVE",
        details = "Membuka kembali ${allPeriods[idx].name}. Alasan: $reason"
      ))
    }
  }

  fun addPeriod(name: String, academicYear: String, startDate: String, endDate: String) {
    val newP = Period(
      id = "P${allPeriods.size + 1}",
      name = name,
      academicYear = academicYear,
      startDate = startDate,
      endDate = endDate,
      status = PeriodStatus.DRAFT,
      draftReportCardsCount = 0
    )
    allPeriods.add(newP)
  }

  fun deactivateTeacher(id: String) {
    val idx = teachers.indexOfFirst { it.id == id }
    if (idx != -1) {
      teachers[idx] = teachers[idx].copy(status = TeacherStatus.INACTIVE)
    }
  }

  fun registerTeacher(name: String, nip: String, email: String, phone: String) {
    val newT = Teacher(
      id = "T${teachers.size + 1}",
      name = name,
      email = email,
      status = TeacherStatus.PENDING,
      registeredDate = "Hari ini",
      nip = nip,
      phone = phone,
      lastActivity = "Baru Mendaftar"
    )
    teachers.add(0, newT)
  }
}
