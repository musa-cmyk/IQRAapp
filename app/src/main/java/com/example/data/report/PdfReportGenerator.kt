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

      // PAGE 1: Header, Metadata, Executive Summary, Teacher Activity
      val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
      val page1 = document.startPage(pageInfo1)
      drawPage1(page1.canvas, reportData, pageWidth, pageHeight)
      document.finishPage(page1)

      // PAGE 2: Student Summary, Report Card Status, Signatures
      val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
      val page2 = document.startPage(pageInfo2)
      drawPage2(page2.canvas, reportData, pageWidth, pageHeight)
      document.finishPage(page2)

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

  private fun drawPage1(canvas: Canvas, data: PeriodReportData, width: Int, height: Int) {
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

    y += 12f
    // Table Header
    paint.color = Color.rgb(241, 245, 249)
    canvas.drawRect(boxLeft, y, boxRight, y + 16f, paint)

    paint.color = darkText
    paint.textSize = 7.5f
    paint.isFakeBoldText = true
    canvas.drawText("NO", boxLeft + 4f, y + 11f, paint)
    canvas.drawText("NAMA GURU", boxLeft + 25f, y + 11f, paint)
    canvas.drawText("KELOMPOK", boxLeft + 160f, y + 11f, paint)
    canvas.drawText("SISWA", boxLeft + 290f, y + 11f, paint)
    canvas.drawText("SETORAN", boxLeft + 350f, y + 11f, paint)
    canvas.drawText("HARI AKTIF", boxLeft + 420f, y + 11f, paint)

    y += 18f
    paint.isFakeBoldText = false

    if (data.teacherActivities.isEmpty()) {
      paint.color = secondaryText
      canvas.drawText("Belum ada aktivitas guru pada periode ini.", boxLeft + 4f, y + 10f, paint)
      y += 18f
    } else {
      data.teacherActivities.take(12).forEachIndexed { idx, teacher ->
        paint.color = if (idx % 2 == 1) Color.rgb(248, 250, 252) else Color.WHITE
        canvas.drawRect(boxLeft, y - 2f, boxRight, y + 12f, paint)

        paint.color = darkText
        paint.textSize = 7.5f
        canvas.drawText("${idx + 1}", boxLeft + 4f, y + 8f, paint)
        canvas.drawText(teacher.teacherName.take(24), boxLeft + 25f, y + 8f, paint)
        canvas.drawText(teacher.groupNames.joinToString(", ").take(25).ifEmpty { "-" }, boxLeft + 160f, y + 8f, paint)
        canvas.drawText("${teacher.assignedStudentsCount}", boxLeft + 290f, y + 8f, paint)
        canvas.drawText("${teacher.totalSetoran}", boxLeft + 350f, y + 8f, paint)
        canvas.drawText("${teacher.activeTeachingDays} hari", boxLeft + 420f, y + 8f, paint)

        y += 14f
      }
    }

    // Page 1 Footer
    drawFooter(canvas, 1, 2, width, height)
  }

  private fun drawPage2(canvas: Canvas, data: PeriodReportData, width: Int, height: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val greenColor = Color.rgb(15, 118, 110)
    val darkText = Color.rgb(30, 41, 59)
    val secondaryText = Color.rgb(100, 116, 139)
    val boxLeft = 40f
    val boxRight = width - 40f

    var y = 45f

    // 1. Student Progress Header
    paint.textAlign = Paint.Align.LEFT
    paint.color = greenColor
    paint.textSize = 10f
    paint.isFakeBoldText = true
    canvas.drawText("RINGKASAN PROGRES BELAJAR SISWA", boxLeft, y, paint)

    y += 12f
    // Table Header
    paint.color = Color.rgb(241, 245, 249)
    canvas.drawRect(boxLeft, y, boxRight, y + 16f, paint)

    paint.color = darkText
    paint.textSize = 7.5f
    paint.isFakeBoldText = true
    canvas.drawText("NO", boxLeft + 4f, y + 11f, paint)
    canvas.drawText("NAMA SISWA", boxLeft + 24f, y + 11f, paint)
    canvas.drawText("KELAS / KELOMPOK", boxLeft + 155f, y + 11f, paint)
    canvas.drawText("PROGRES TERKINI", boxLeft + 270f, y + 11f, paint)
    canvas.drawText("SETORAN", boxLeft + 375f, y + 11f, paint)
    canvas.drawText("HADIR", boxLeft + 425f, y + 11f, paint)
    canvas.drawText("RAPOR", boxLeft + 470f, y + 11f, paint)

    y += 18f
    paint.isFakeBoldText = false

    if (data.studentProgresses.isEmpty()) {
      paint.color = secondaryText
      canvas.drawText("Belum ada siswa terdaftar pada periode ini.", boxLeft + 4f, y + 10f, paint)
      y += 24f
    } else {
      data.studentProgresses.take(20).forEachIndexed { idx, student ->
        paint.color = if (idx % 2 == 1) Color.rgb(248, 250, 252) else Color.WHITE
        canvas.drawRect(boxLeft, y - 2f, boxRight, y + 12f, paint)

        paint.color = darkText
        paint.textSize = 7f
        canvas.drawText("${idx + 1}", boxLeft + 4f, y + 8f, paint)
        canvas.drawText(student.studentName.take(22), boxLeft + 24f, y + 8f, paint)
        canvas.drawText("${student.className} • ${student.groupName}".take(20), boxLeft + 155f, y + 8f, paint)
        canvas.drawText(student.latestStage.take(18), boxLeft + 270f, y + 8f, paint)
        canvas.drawText("${student.totalSetoran}x", boxLeft + 375f, y + 8f, paint)
        canvas.drawText("${student.attendancePercentage}%", boxLeft + 425f, y + 8f, paint)
        canvas.drawText(student.reportCardStatus ?: "BELUM", boxLeft + 470f, y + 8f, paint)

        y += 14f
      }
    }

    y += 20f

    // 2. Signatures Block
    val sigY = height - 150f
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = 8.5f
    paint.color = secondaryText
    paint.isFakeBoldText = false

    val date = data.generatedAt.split("•").first().trim()
    drawSignature(canvas, 150f, sigY, "Mengetahui,", "Kepala Sekolah", data.school.principalName, data.school.principalId, paint)
    drawSignature(
      canvas, width - 150f, sigY, data.school.dateLine(date), "Koordinator Tahsin & Qur'an",
      data.school.coordinatorName, data.school.coordinatorId, paint
    )

    // Page 2 Footer
    drawFooter(canvas, 2, 2, width, height)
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
