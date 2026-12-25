package com.example.data.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.SchoolProfile
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PdfReportGenerator {
  private val INDONESIAN = Locale("id", "ID")

  fun generatePdf(context: Context, reportData: PeriodReportData): File {
    val document = PdfDocument()
    try {
      val pageWidth = 595
      val pageHeight = 842

      val pages = ReportPages.of(reportData)
      var pageNumber = 0
      fun addPage(draw: (Canvas) -> Unit) {
        pageNumber++
        val page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        draw(page.canvas)
        drawFooter(page.canvas, pageNumber, pages.total, pageWidth, pageHeight)
        document.finishPage(page)
      }

      // Halaman pertama: kop, ringkasan, dan aktivitas guru; sisanya berlanjut ke halaman berikutnya.
      var firstRow = 0
      pages.teachers.forEachIndexed { index, rows ->
        addPage { canvas ->
          if (index == 0) {
            drawPage1(canvas, reportData, rows, pageWidth)
          } else {
            val y = drawTableTitle(canvas, "LAPORAN AKTIVITAS PENGAJAR (LANJUTAN)")
            drawTeacherTable(canvas, rows, firstRow, y, pageWidth)
          }
        }
        firstRow += rows.size
      }

      // Semua siswa, lalu tanda tangan di halaman terakhir.
      firstRow = 0
      pages.students.forEachIndexed { index, rows ->
        addPage { canvas ->
          val y = drawTableTitle(canvas, "RINGKASAN PROGRES BELAJAR SISWA" + if (index == 0) "" else " (LANJUTAN)")
          drawStudentTable(canvas, rows, firstRow, y, pageWidth)
          if (index == pages.students.lastIndex) drawSignatures(canvas, reportData, pageWidth, pageHeight)
        }
        firstRow += rows.size
      }

      val reportsDir = File(context.cacheDir, "reports")
      if (!reportsDir.exists()) {
        reportsDir.mkdirs()
      }
      val safePeriod = reportData.periodName.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
      val outputFile = File(reportsDir, "Laporan_IQRA_${safePeriod}.pdf")
      val fos = FileOutputStream(outputFile)
      document.writeTo(fos)
      fos.flush()
      fos.close()
      return outputFile
    } finally {
      document.close()
    }
  }

  fun sharePdf(context: Context, pdfFile: File) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      pdfFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Laporan PDF"))
  }

  fun openPdf(context: Context, pdfFile: File) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      pdfFile
    )
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/pdf")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(viewIntent, "Buka Laporan PDF"))
  }

  private fun drawPage1(canvas: Canvas, data: PeriodReportData, teachers: List<TeacherReportActivity>, width: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val greenColor = Color.rgb(15, 118, 110)
    val darkText = Color.rgb(30, 41, 59)
    val secondaryText = Color.rgb(100, 116, 139)
    val lineSubtle = Color.rgb(226, 232, 240)
    val bgBox = Color.rgb(248, 250, 252)

    var y = 40f

    // 1. Kop Surat (diisi admin; bagian yang kosong tidak dicetak)
    val school = data.school
    val contentWidth = width - 80f
    paint.textAlign = Paint.Align.CENTER
    if (school.isFilled) {
      paint.color = greenColor
      paint.isFakeBoldText = true
      drawFitted(canvas, school.name.uppercase(INDONESIAN), width / 2f, y, contentWidth, 14f, paint)

      if (school.unit.isNotBlank()) {
        y += 15f
        paint.color = darkText
        drawFitted(canvas, school.unit, width / 2f, y, contentWidth, 9f, paint)
      }

      if (school.contactLine.isNotBlank()) {
        y += 12f
        paint.color = secondaryText
        paint.isFakeBoldText = false
        drawFitted(canvas, school.contactLine, width / 2f, y, contentWidth, 8f, paint)
      }
      y += 10f
    }

    paint.color = greenColor
    paint.strokeWidth = 2f
    canvas.drawLine(40f, y, width - 40f, y, paint)
    paint.strokeWidth = 0.5f
    canvas.drawLine(40f, y + 2f, width - 40f, y + 2f, paint)

    y += 24f
    // 2. Title & Metadata
    paint.textAlign = Paint.Align.CENTER
    paint.color = darkText
    paint.textSize = 12f
    paint.isFakeBoldText = true
    canvas.drawText("LAPORAN REKAPITULASI HASIL PEMBELAJARAN TILAWAH", width / 2f, y, paint)

    y += 14f
    paint.textSize = 9f
    paint.isFakeBoldText = false
    paint.color = secondaryText
    canvas.drawText("Periode: ${data.periodName} (${data.periodStatus}) • Tahun Ajaran: ${data.academicYear}", width / 2f, y, paint)

    y += 12f
    paint.textSize = 8f
    canvas.drawText("Dibuat pada: ${data.generatedAt} • Oleh: ${data.generatedBy} • Versi: ${data.reportVersion}", width / 2f, y, paint)

    y += 20f
    // 3. Executive Summary Box
    val boxLeft = 40f
    val boxRight = width - 40f
    val boxHeight = 85f
    paint.color = bgBox
    paint.style = Paint.Style.FILL
    canvas.drawRect(boxLeft, y, boxRight, y + boxHeight, paint)

    paint.color = lineSubtle
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    canvas.drawRect(boxLeft, y, boxRight, y + boxHeight, paint)
    paint.style = Paint.Style.FILL

    paint.textAlign = Paint.Align.LEFT
    paint.color = greenColor
    paint.textSize = 9f
    paint.isFakeBoldText = true
    canvas.drawText("RINGKASAN EKSEKUTIF KBM", boxLeft + 12f, y + 16f, paint)

    paint.color = darkText
    paint.textSize = 8.5f
    paint.isFakeBoldText = false

    val col1X = boxLeft + 12f
    val col2X = width / 2f + 10f

    canvas.drawText("Total Guru: ${data.totalTeachers} Ustadz/ah", col1X, y + 32f, paint)
    canvas.drawText("Total Kelompok: ${data.totalGroups} Kelompok", col1X, y + 46f, paint)
    canvas.drawText("Total Siswa: ${data.totalStudents} Siswa", col1X, y + 60f, paint)
    canvas.drawText("Total Sesi Setoran: ${data.totalSetoran} Sesi", col1X, y + 74f, paint)

    canvas.drawText("Kehadiran: ${data.hadirPercentage}% (H:${data.attendanceHadir}, I:${data.attendanceIzin}, S:${data.attendanceSakit}, A:${data.attendanceAlpha})", col2X, y + 32f, paint)
    canvas.drawText("Rapor Selesai (FINAL): ${data.reportCardFinal}", col2X, y + 46f, paint)
    canvas.drawText("Rapor Draf (DRAFT): ${data.reportCardDraft}", col2X, y + 60f, paint)
    canvas.drawText("Snapshot ID: ${data.periodId}", col2X, y + 74f, paint)

    y += boxHeight + 20f

    // 4. Tahap Iqra Stage Breakdown
    paint.color = darkText
    paint.textSize = 9.5f
    paint.isFakeBoldText = true
    canvas.drawText("DISTRIBUSI JENJANG TILAWAH SISWA", boxLeft, y, paint)

    y += 12f
    paint.textSize = 8f
    paint.isFakeBoldText = false
    val stagesText = if (data.stageCounts.isEmpty()) "Belum ada data progres jenjang siswa" else {
      data.stageCounts.entries.joinToString("   |   ") { "${it.key}: ${it.value} siswa" }
    }
    canvas.drawText(stagesText, boxLeft, y, paint)

    y += 22f

    // 5. Teacher Activity Table (Descriptive only, no ranking!)
    paint.textSize = 9.5f
    paint.isFakeBoldText = true
    canvas.drawText("LAPORAN AKTIVITAS PENGAJAR (DESKRIPTIF TANPA PERINGKAT)", boxLeft, y, paint)

    drawTeacherTable(canvas, teachers, 0, y + 12f, width)
  }

  /** Judul tabel di awal halaman. Mengembalikan posisi mulai tabel. */
  private fun drawTableTitle(canvas: Canvas, title: String): Float {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.rgb(15, 118, 110)
    paint.textSize = 10f
    paint.isFakeBoldText = true
    canvas.drawText(title, 40f, 45f, paint)
    return 57f
  }

  private fun drawTeacherTable(canvas: Canvas, rows: List<TeacherReportActivity>, firstRow: Int, top: Float, width: Int) {
    drawTable(
      canvas, top, width, firstRow,
      columns = listOf(0f to "NO", 21f to "NAMA GURU", 156f to "KELOMPOK", 286f to "SISWA", 346f to "SETORAN", 416f to "HARI AKTIF"),
      emptyText = "Belum ada aktivitas guru pada periode ini.",
      rows = rows.map {
        listOf(
          it.teacherName, it.groupNames.joinToString(", ").ifEmpty { "-" }, "${it.assignedStudentsCount}",
          "${it.totalSetoran}", "${it.activeTeachingDays} hari"
        )
      }
    )
  }

  private fun drawStudentTable(canvas: Canvas, rows: List<StudentReportProgress>, firstRow: Int, top: Float, width: Int) {
    drawTable(
      canvas, top, width, firstRow,
      columns = listOf(
        0f to "NO", 20f to "NAMA SISWA", 141f to "KELAS / KELOMPOK", 256f to "PROGRES TERKINI",
        371f to "SETORAN", 421f to "HADIR", 466f to "RAPOR"
      ),
      emptyText = "Belum ada siswa terdaftar pada periode ini.",
      rows = rows.map {
        listOf(
          it.studentName, "${it.className} • ${it.groupName}", it.latestStage, "${it.totalSetoran}x",
          "${it.attendancePercentage}%", it.reportCardStatus ?: "BELUM"
        )
      }
    )
  }

  /** @param columns jarak kolom dari tepi kiri dan judulnya; kolom pertama selalu nomor urut. */
  private fun drawTable(
    canvas: Canvas, top: Float, width: Int, firstRow: Int, columns: List<Pair<Float, String>>, emptyText: String,
    rows: List<List<String>>
  ) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val darkText = Color.rgb(30, 41, 59)
    val left = 40f
    val right = width - 40f
    val textLeft = left + 4f

    paint.color = Color.rgb(241, 245, 249)
    canvas.drawRect(left, top, right, top + 16f, paint)
    paint.color = darkText
    paint.textSize = 7.5f
    paint.isFakeBoldText = true
    columns.forEach { (x, title) -> canvas.drawText(title, textLeft + x, top + 11f, paint) }
    paint.isFakeBoldText = false

    var y = top + 18f
    if (rows.isEmpty()) {
      paint.color = Color.rgb(100, 116, 139)
      canvas.drawText(emptyText, textLeft, y + 10f, paint)
      return
    }
    rows.forEachIndexed { index, cells ->
      paint.color = if (index % 2 == 1) Color.rgb(248, 250, 252) else Color.WHITE
      canvas.drawRect(left, y - 2f, right, y + 12f, paint)
      paint.color = darkText
      (listOf("${firstRow + index + 1}") + cells).forEachIndexed { column, text ->
        val end = columns.getOrNull(column + 1)?.first ?: (right - textLeft)
        drawCell(canvas, text, textLeft + columns[column].first, y + 8f, end - columns[column].first - 5f, paint)
      }
      y += 14f
    }
  }

  /** Teks panjang dikecilkan sedikit dulu; bila masih tidak muat baru dipotong dengan tanda "…". */
  private fun drawCell(canvas: Canvas, text: String, x: Float, y: Float, maxWidth: Float, paint: Paint) {
    paint.textSize = 7.5f
    val measured = paint.measureText(text)
    if (measured > maxWidth) paint.textSize = maxOf(5.5f, 7.5f * maxWidth / measured)
    var shown = text
    while (shown.length > 1 && paint.measureText(shown) > maxWidth + 0.5f) shown = shown.dropLast(if (shown.endsWith("…")) 2 else 1).trimEnd() + "…"
    canvas.drawText(shown, x, y, paint)
  }

  private fun drawSignatures(canvas: Canvas, data: PeriodReportData, width: Int, height: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val top = height - 150f
    val date = data.generatedAt.split("•").first().trim()
    drawSignature(canvas, 150f, top, "Mengetahui,", "Kepala Sekolah", data.school.principalName, data.school.principalId, paint)
    drawSignature(
      canvas, width - 150f, top, data.school.dateLine(date), "Koordinator Tahsin & Qur'an",
      data.school.coordinatorName, data.school.coordinatorId, paint
    )
  }

  private fun drawSignature(
    canvas: Canvas, x: Float, top: Float, opening: String, position: String, name: String, id: String, paint: Paint
  ) {
    val maxWidth = 210f
    paint.textAlign = Paint.Align.CENTER
    paint.color = Color.rgb(100, 116, 139)
    paint.isFakeBoldText = false
    drawFitted(canvas, opening, x, top, maxWidth, 8.5f, paint)
    paint.color = Color.rgb(30, 41, 59)
    paint.isFakeBoldText = true
    drawFitted(canvas, position, x, top + 12f, maxWidth, 8.5f, paint)
    drawFitted(canvas, name.ifBlank { SchoolProfile.BLANK_SIGNATURE }, x, top + 65f, maxWidth, 8.5f, paint)
    if (name.isNotBlank() && id.isNotBlank()) {
      paint.color = Color.rgb(100, 116, 139)
      paint.isFakeBoldText = false
      drawFitted(canvas, SchoolProfile.idLine(id), x, top + 75f, maxWidth, 7.5f, paint)
    }
  }

  /** Mengecilkan huruf seperlunya supaya nama atau alamat yang panjang tidak keluar dari halaman. */
  private fun drawFitted(canvas: Canvas, text: String, x: Float, y: Float, maxWidth: Float, size: Float, paint: Paint) {
    paint.textSize = size
    val measured = paint.measureText(text)
    if (measured > maxWidth) paint.textSize = size * maxWidth / measured
    canvas.drawText(text, x, y, paint)
  }

  private fun drawFooter(canvas: Canvas, page: Int, totalPages: Int, width: Int, height: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.rgb(148, 163, 184)
    paint.strokeWidth = 0.5f
    canvas.drawLine(40f, height - 35f, width - 40f, height - 35f, paint)

    paint.textSize = 7.5f
    paint.textAlign = Paint.Align.LEFT
    canvas.drawText("Generated by IQRAapp • Versi Dokumen 1.0", 40f, height - 22f, paint)

    paint.textAlign = Paint.Align.RIGHT
    canvas.drawText("Halaman $page dari $totalPages", width - 40f, height - 22f, paint)
  }
}
