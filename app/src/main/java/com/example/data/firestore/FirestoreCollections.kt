package com.example.data.firestore

/**
 * Centralized Firestore collection and path constants for IQRAapp.
 * Authoritative names mapped to production Firestore collections.
 */
object FirestoreCollections {
  const val USERS = "users"
  const val PERIODS = "periods"
  const val STUDENTS = "students"
  const val GROUPS = "groups"
  const val STUDENT_ASSIGNMENTS = "studentAssignments"
  const val STUDENT_ASSIGNMENT_HISTORY = "studentAssignmentHistory"
  const val SUBSTITUTE_ACCESS = "substituteAccess"
  const val SUBSTITUTE_ASSIGNMENTS = "substituteAssignments"
  const val SETORAN_RECORDS = "setoranRecords"
  const val REPORT_CARDS = "reportCards"
  const val MATERIALS = "materials"
  const val AUDIT_LOGS = "auditLogs"
  const val APP_CONFIG = "appConfig"
  const val SCHOOL_DOCUMENT = "school"
}
