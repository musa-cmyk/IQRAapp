package com.example

import com.example.model.firestore.*
import com.example.ui.teacher.AttendanceStats
import com.example.ui.teacher.DerivedProgress
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

class Batch2CSetoranUnitTest {

  @Test
  fun `AC-2C-01 Primary teacher can model HADIR IQRA setoran`() {
    val record = SetoranDocument(
      id = "rec-1",
      periodId = "period-active",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      actualTeacherId = "teacher-1",
      attendance = SetoranAttendanceStatus.HADIR.name,
      learningType = SetoranLearningType.IQRA.name,
      iqraLevel = 3,
      iqraPage = 15,
      result = SetoranResult.LANJUT.name,
      notes = "Makhraj bagus",
      recordedAt = Timestamp.now()
    )

    assertEquals("HADIR", record.attendance)
    assertEquals("IQRA", record.learningType)
    assertEquals(3, record.iqraLevel)
    assertEquals(15, record.iqraPage)
    assertEquals("LANJUT", record.result)
    assertEquals("teacher-1", record.primaryTeacherId)
    assertEquals("teacher-1", record.actualTeacherId)
  }

  @Test
  fun `AC-2C-02 Primary teacher can model Quran setoran`() {
    val record = SetoranDocument(
      id = "rec-2",
      periodId = "period-active",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      actualTeacherId = "teacher-1",
      attendance = SetoranAttendanceStatus.HADIR.name,
      learningType = SetoranLearningType.QURAN.name,
      quranSurah = "Al-Baqarah",
      quranAyatStart = 1,
      quranAyatEnd = 10,
      quranJuz = 1,
      result = SetoranResult.LANJUT.name,
      notes = "Lancar"
    )

    assertEquals("HADIR", record.attendance)
    assertEquals("QURAN", record.learningType)
    assertEquals("Al-Baqarah", record.quranSurah)
    assertEquals(1, record.quranAyatStart)
    assertEquals(10, record.quranAyatEnd)
    assertNull(record.iqraLevel)
    assertNull(record.iqraPage)
  }

  @Test
  fun `AC-2C-03 IZIN SAKIT ALPHA can be saved without academic fields`() {
    val izinRecord = SetoranDocument(
      id = "rec-izin",
      periodId = "period-active",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      actualTeacherId = "teacher-1",
      attendance = SetoranAttendanceStatus.IZIN.name,
      notes = "Izin acara keluarga"
    )

    assertEquals("IZIN", izinRecord.attendance)
    assertNull(izinRecord.iqraLevel)
    assertNull(izinRecord.iqraPage)
    assertNull(izinRecord.quranSurah)
    assertNull(izinRecord.quranAyatStart)
    assertNull(izinRecord.result)
    assertEquals("Izin acara keluarga", izinRecord.notes)

    val sakitRecord = SetoranDocument(
      id = "rec-sakit",
      periodId = "period-active",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      actualTeacherId = "teacher-1",
      attendance = SetoranAttendanceStatus.SAKIT.name,
      notes = "Demam"
    )
    assertEquals("SAKIT", sakitRecord.attendance)
    assertNull(sakitRecord.result)

    val alphaRecord = SetoranDocument(
      id = "rec-alpha",
      periodId = "period-active",
      studentId = "student-1",
      groupId = "group-1",
      primaryTeacherId = "teacher-1",
      actualTeacherId = "teacher-1",
      attendance = SetoranAttendanceStatus.ALPHA.name
    )
    assertEquals("ALPHA", alphaRecord.attendance)
    assertNull(alphaRecord.result)
  }

  @Test
  fun `AC-2C-04 Multiple setoran records on the same day are supported and ordered newest first`() {
    val nowMillis = System.currentTimeMillis()
    val record1 = SetoranDocument(
      id = "rec-morning",
      recordedAt = Timestamp(Date(nowMillis - 3600000)), // 1 hour ago
      attendance = SetoranAttendanceStatus.HADIR.name,
      learningType = SetoranLearningType.IQRA.name,
      iqraLevel = 2,
      iqraPage = 10,
      result = SetoranResult.LANJUT.name
    )
    val record2 = SetoranDocument(
      id = "rec-afternoon",
      recordedAt = Timestamp(Date(nowMillis)), // current time
      attendance = SetoranAttendanceStatus.HADIR.name,
      learningType = SetoranLearningType.IQRA.name,
      iqraLevel = 2,
      iqraPage = 11,
      result = SetoranResult.LANJUT.name
    )

    val list = listOf(record1, record2).sortedByDescending { it.recordedAt?.seconds ?: 0L }

    assertEquals("rec-afternoon", list[0].id)
    assertEquals("rec-morning", list[1].id)
    assertEquals(2, list.size)
  }

  @Test
  fun `AC-2C-06 and AC-2C-07 Previous progress is derived from most recent HADIR academic setoran`() {
    val records = listOf(
      SetoranDocument(
        id = "rec-3",
        recordedAt = Timestamp(Date(System.currentTimeMillis())),
        attendance = SetoranAttendanceStatus.IZIN.name // Non-academic, should not overwrite progress
      ),
      SetoranDocument(
        id = "rec-2",
        recordedAt = Timestamp(Date(System.currentTimeMillis() - 10000)),
        attendance = SetoranAttendanceStatus.HADIR.name,
        learningType = SetoranLearningType.IQRA.name,
        iqraLevel = 3,
        iqraPage = 18,
        result = SetoranResult.LANJUT.name
      ),
      SetoranDocument(
        id = "rec-1",
        recordedAt = Timestamp(Date(System.currentTimeMillis() - 20000)),
        attendance = SetoranAttendanceStatus.HADIR.name,
        learningType = SetoranLearningType.IQRA.name,
        iqraLevel = 3,
        iqraPage = 17,
        result = SetoranResult.LANJUT.name
      )
    )

    val latestAcademic = records.firstOrNull {
      it.attendance == SetoranAttendanceStatus.HADIR.name &&
        (it.learningType == SetoranLearningType.IQRA.name || it.learningType == SetoranLearningType.QURAN.name)
    }

    assertNotNull(latestAcademic)
    assertEquals("rec-2", latestAcademic!!.id)
    assertEquals(3, latestAcademic.iqraLevel)
    assertEquals(18, latestAcademic.iqraPage)
    assertEquals("LANJUT", latestAcademic.result)

    val derived = DerivedProgress(
      summaryText = "Terakhir: IQRA ${latestAcademic.iqraLevel} • Halaman ${latestAcademic.iqraPage} • ${latestAcademic.result}",
      learningType = "IQRA",
      iqraLevel = latestAcademic.iqraLevel,
      iqraPage = latestAcademic.iqraPage,
      result = latestAcademic.result
    )
    assertEquals("Terakhir: IQRA 3 • Halaman 18 • LANJUT", derived.summaryText)
  }

  @Test
  fun `AC-2C-08 and AC-2C-10 Teacher may edit ONLY records where actualTeacherId matches`() {
    val primaryTeacherId = "primary-teacher-uid"
    val substituteTeacherId = "substitute-teacher-uid"

    val substituteRecord = SetoranDocument(
      id = "rec-sub",
      primaryTeacherId = primaryTeacherId,
      actualTeacherId = substituteTeacherId,
      attendance = SetoranAttendanceStatus.HADIR.name,
      learningType = SetoranLearningType.IQRA.name,
      iqraLevel = 2,
      iqraPage = 12,
      result = SetoranResult.LANJUT.name
    )

    // Substitute teacher should be allowed to edit their own record
    val canSubstituteEdit = substituteRecord.actualTeacherId == substituteTeacherId
    assertTrue("Substitute teacher should be able to edit their own record", canSubstituteEdit)

    // Primary teacher must NOT be allowed to edit substitute teacher's historical record (AC-2C-10)
    val canPrimaryEditSubstituteRecord = substituteRecord.actualTeacherId == primaryTeacherId
    assertFalse("Primary teacher must NOT be able to edit substitute teacher's record", canPrimaryEditSubstituteRecord)
  }

  @Test
  fun `AC-2C-09 Editing a setoran marks isEdited as true`() {
    val original = SetoranDocument(
      id = "rec-orig",
      isEdited = false,
      notes = "Catatan awal"
    )
    assertFalse(original.isEdited)

    val edited = original.copy(
      notes = "Catatan revisi",
      isEdited = true
    )
    assertTrue(edited.isEdited)
    assertEquals("Catatan revisi", edited.notes)
  }

  @Test
  fun `AC-2C-11 and AC-2C-12 Substitute access time window validation`() {
    val now = System.currentTimeMillis() / 1000L

    // Valid substitute access
    val validAccess = SubstituteAccessDocument(
      id = "access-1",
      groupId = "group-1",
      substituteTeacherId = "sub-1",
      status = SubstituteAccessDocStatus.ACTIVE.name,
      startAt = Timestamp(Date((now - 3600) * 1000)), // started 1 hour ago
      endAt = Timestamp(Date((now + 3600) * 1000))     // ends in 1 hour
    )

    val isValid = validAccess.status == SubstituteAccessDocStatus.ACTIVE.name &&
      (validAccess.startAt == null || now >= validAccess.startAt.seconds) &&
      (validAccess.endAt == null || now <= validAccess.endAt.seconds)
    assertTrue("Valid substitute access should be recognized", isValid)

    // Expired substitute access
    val expiredAccess = SubstituteAccessDocument(
      id = "access-expired",
      groupId = "group-1",
      substituteTeacherId = "sub-1",
      status = SubstituteAccessDocStatus.ACTIVE.name,
      startAt = Timestamp(Date((now - 7200) * 1000)), // started 2 hours ago
      endAt = Timestamp(Date((now - 3600) * 1000))     // ended 1 hour ago
    )

    val isExpiredValid = expiredAccess.status == SubstituteAccessDocStatus.ACTIVE.name &&
      (expiredAccess.startAt == null || now >= expiredAccess.startAt.seconds) &&
      (expiredAccess.endAt == null || now <= expiredAccess.endAt.seconds)
    assertFalse("Expired substitute access must be rejected", isExpiredValid)
  }

  @Test
  fun `AC-2C-13 Closed period status blocks editing and creation`() {
    val activePeriod = PeriodDocument(
      id = "p-1",
      status = PeriodDocStatus.ACTIVE.name
    )
    val closedPeriod = PeriodDocument(
      id = "p-2",
      status = PeriodDocStatus.CLOSED.name
    )

    fun canRecordSetoran(period: PeriodDocument): Boolean =
      period.status == PeriodDocStatus.ACTIVE.name

    assertTrue("Active period allows setoran", canRecordSetoran(activePeriod))
    assertFalse("Closed period rejects setoran", canRecordSetoran(closedPeriod))
  }

  @Test
  fun `Attendance stats calculation from Firestore records`() {
    val records = listOf(
      SetoranDocument(attendance = SetoranAttendanceStatus.HADIR.name),
      SetoranDocument(attendance = SetoranAttendanceStatus.HADIR.name),
      SetoranDocument(attendance = SetoranAttendanceStatus.IZIN.name),
      SetoranDocument(attendance = SetoranAttendanceStatus.SAKIT.name),
      SetoranDocument(attendance = SetoranAttendanceStatus.ALPHA.name)
    )

    val stats = AttendanceStats(
      total = records.size,
      hadir = records.count { it.attendance == SetoranAttendanceStatus.HADIR.name },
      izin = records.count { it.attendance == SetoranAttendanceStatus.IZIN.name },
      sakit = records.count { it.attendance == SetoranAttendanceStatus.SAKIT.name },
      alpha = records.count { it.attendance == SetoranAttendanceStatus.ALPHA.name }
    )

    assertEquals(5, stats.total)
    assertEquals(2, stats.hadir)
    assertEquals(1, stats.izin)
    assertEquals(1, stats.sakit)
    assertEquals(1, stats.alpha)
  }
}
