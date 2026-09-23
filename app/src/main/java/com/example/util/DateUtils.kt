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
