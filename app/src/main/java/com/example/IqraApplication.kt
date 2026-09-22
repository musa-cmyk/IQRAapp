package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class IqraApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    initializeFirebase()
  }

  private fun initializeFirebase() {
    try {
      if (FirebaseApp.getApps(this).isEmpty()) {
        val options = FirebaseOptions.fromResource(this) ?: FirebaseOptions.Builder()
          .setApplicationId("1:913081678261:android:646ab3b0a1307b70e001fc")
          .setProjectId("iqraapp-v1")
          .setApiKey("AIzaSyBcefIbAHtrJANhkBM2YgkzKisMr4mqByo")
          .setStorageBucket("iqraapp-v1.firebasestorage.app")
          .build()
        FirebaseApp.initializeApp(this, options)
        Log.i("IqraApplication", "FirebaseApp initialized successfully.")
      } else {
        Log.i("IqraApplication", "FirebaseApp initialized automatically from google-services.json.")
      }
    } catch (e: Exception) {
      Log.e("IqraApplication", "Failed to initialize FirebaseApp", e)
    }
  }
}
