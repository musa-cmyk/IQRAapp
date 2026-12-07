package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class IqraApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    initializeFirebase()
    installAppCheck()
  }

  /**
   * Memasang Firebase App Check sebelum Auth/Firestore dipakai.
   * Implementasinya dipilih per build type: src/debug (provider debug) atau src/release (Play Integrity).
   */
  private fun installAppCheck() {
    try {
      AppCheckInstaller.install()
    } catch (e: Exception) {
      // Jangan crash: jika enforcement aktif, permintaan tanpa token akan ditolak oleh server.
      Log.e("IqraApplication", "Gagal memasang App Check: ${e.message}", e)
    }
  }

  private fun initializeFirebase() {
    try {
      // Normal Firebase Android initialization occurs automatically through
      // the Google Services Gradle plugin and FirebaseInitProvider.
      if (FirebaseApp.getApps(this).isEmpty()) {
        // If not already initialized, load configuration from generated resources (google-services.json)
        val options = FirebaseOptions.fromResource(this)
        if (options != null) {
          FirebaseApp.initializeApp(this, options)
          Log.i("IqraApplication", "FirebaseApp initialized from generated resources.")
        } else {
          // Fail fast: Firebase is strictly required; do not silently allow missing configuration
          throw IllegalStateException(
            "Firebase configuration is missing. Ensure google-services.json for package 'com.musa.iqraapp' is present in the app module."
          )
        }
      } else {
        Log.i("IqraApplication", "FirebaseApp initialized automatically via Google Services Provider.")
      }
    } catch (e: Exception) {
      Log.e("IqraApplication", "Firebase initialization error: ${e.message}", e)
      throw e
    }
  }
}
