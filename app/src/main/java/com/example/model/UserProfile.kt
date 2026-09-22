package com.example.model

import com.google.firebase.Timestamp

data class UserProfile(
  val uid: String = "",
  val name: String = "",
  val email: String = "",
  val nip: String = "",
  val phone: String = "",
  val role: String = "TEACHER", // "ADMIN" or "TEACHER"
  val status: String = "PENDING", // "PENDING", "ACTIVE", "REJECTED", "INACTIVE"
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  val isAdmin: Boolean
    get() = role.equals("ADMIN", ignoreCase = true)

  val isTeacher: Boolean
    get() = role.equals("TEACHER", ignoreCase = true)

  val isActive: Boolean
    get() = status.equals("ACTIVE", ignoreCase = true)

  val isPending: Boolean
    get() = status.equals("PENDING", ignoreCase = true)

  val isRejected: Boolean
    get() = status.equals("REJECTED", ignoreCase = true)

  val isInactive: Boolean
    get() = status.equals("INACTIVE", ignoreCase = true)

  fun toTeacher(fallbackId: String = uid): Teacher {
    val teacherStatus = when (status.uppercase()) {
      "ACTIVE" -> TeacherStatus.ACTIVE
      "PENDING" -> TeacherStatus.PENDING
      "REJECTED" -> TeacherStatus.REJECTED
      "INACTIVE" -> TeacherStatus.INACTIVE
      else -> TeacherStatus.PENDING
    }
    return Teacher(
      id = fallbackId,
      name = name,
      email = email,
      status = teacherStatus,
      registeredDate = "Terdaftar",
      groupsCount = 0,
      studentsCount = 0,
      setoranCount = 0,
      activeDays = 0,
      lastActivity = "Baru Masuk"
    )
  }
}
