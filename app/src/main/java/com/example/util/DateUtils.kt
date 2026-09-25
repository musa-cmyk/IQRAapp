package com.example.util

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

object DateUtils {
  private val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
  private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID"))

  fun formatDisplay(timestamp: Timestamp?): String {
    if (timestamp == null) return "-"
    return displayFormat.format(timestamp.toDate())
  }

  fun formatDateTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "-"
    return dateTimeFormat.format(timestamp.toDate())
  }

  fun isToday(timestamp: Timestamp?): Boolean {
    if (timestamp == null) return false
    val cal1 = java.util.Calendar.getInstance()
    cal1.time = timestamp.toDate()
    val cal2 = java.util.Calendar.getInstance()
    return cal1.get(java.util.Calendar.YEAR) == cal2.get(java.util.Calendar.YEAR) &&
      cal1.get(java.util.Calendar.DAY_OF_YEAR) == cal2.get(java.util.Calendar.DAY_OF_YEAR)
  }

  fun formatShortDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "-"
    return SimpleDateFormat("dd MMM", Locale("id", "ID")).format(timestamp.toDate())
  }

  fun parseDateStrict(dateStr: String?): java.util.Date? {
    if (dateStr.isNullOrBlank()) return null
    val formats = listOf(
      SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")),
      SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")),
      SimpleDateFormat("d MMM yyyy", Locale("id", "ID")),
      SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")),
      SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
      SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    )
    for (fmt in formats) {
      try {
        fmt.isLenient = false
        val parsed = fmt.parse(dateStr.trim())
        if (parsed != null) return parsed
      } catch (_: Exception) {}
    }
    return null
  }

  fun parseToTimestampStrict(dateStr: String?): Timestamp? {
    val date = parseDateStrict(dateStr) ?: return null
    return Timestamp(date)
  }

  fun parseToTimestamp(dateStr: String): Timestamp {
    val formats = listOf(
      SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")),
      SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")),
      SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
      SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    )
    for (fmt in formats) {
      try {
        val parsed = fmt.parse(dateStr.trim())
        if (parsed != null) return Timestamp(parsed)
      } catch (_: Exception) {}
    }
    return Timestamp.now()
  }
}
