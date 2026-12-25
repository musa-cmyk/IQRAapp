package com.example.data.report

/**
 * Pembagian baris tabel laporan ke halaman PDF, supaya semua guru dan siswa tercetak berapa pun jumlahnya.
 * Halaman pertama memuat kop dan ringkasan, halaman terakhir menyisakan ruang untuk tanda tangan.
 */
data class ReportPages(val teachers: List<List<TeacherReportActivity>>, val students: List<List<StudentReportProgress>>) {
  val total: Int get() = teachers.size + students.size

  companion object {
    const val ROWS_FIRST_PAGE = 32
    const val ROWS_FULL_PAGE = 50
    const val ROWS_WITH_SIGNATURES = 42
    private const val MIN_ROWS_LAST_PAGE = 5

    fun of(data: PeriodReportData): ReportPages {
      val first = data.teacherActivities.take(ROWS_FIRST_PAGE)
      return ReportPages(
        teachers = listOf(first) + data.teacherActivities.drop(ROWS_FIRST_PAGE).chunked(ROWS_FULL_PAGE),
        students = splitStudents(data.studentProgresses)
      )
    }

    private fun splitStudents(all: List<StudentReportProgress>): List<List<StudentReportProgress>> {
      val pages = mutableListOf<List<StudentReportProgress>>()
      var rest = all
      while (rest.size > ROWS_WITH_SIGNATURES) {
        val count = minOf(ROWS_FULL_PAGE, rest.size - MIN_ROWS_LAST_PAGE)
        pages += rest.take(count)
        rest = rest.drop(count)
      }
      pages += rest
      return pages
    }
  }
}
