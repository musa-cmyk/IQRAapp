package com.example

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Build RILIS: App Check memakai Play Integrity.
 * Firebase hanya menerima permintaan dari APK asli yang ditandatangani kunci Anda,
 * setelah enforcement App Check dinyalakan di Firebase Console.
 */
object AppCheckInstaller {
  fun install() {
    FirebaseAppCheck.getInstance()
      .installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
  }
}
