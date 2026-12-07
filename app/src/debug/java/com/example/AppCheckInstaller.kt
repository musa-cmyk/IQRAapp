package com.example

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Build DEBUG: App Check memakai provider debug.
 * Saat pertama dijalankan, Logcat menampilkan baris "Enter this debug secret into the allow list..."
 * Daftarkan token itu di Firebase Console > App Check > Manage debug tokens.
 * Provider ini TIDAK ikut ke build rilis (lihat debugImplementation di build.gradle.kts).
 */
object AppCheckInstaller {
  fun install() {
    FirebaseAppCheck.getInstance()
      .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
  }
}
