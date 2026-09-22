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
        val options = FirebaseOptions.Builder()
          .setApplicationId("1:470159547106:android:694f451f28b4938a39f604")
          .setProjectId("iqraapp-470159547106")
          .setApiKey("AIzaSyB3_test_key_iqraapp_firebase_auth")
          .setStorageBucket("iqraapp-470159547106.appspot.com")
          .build()
        FirebaseApp.initializeApp(this, options)
        Log.i("IqraApplication", "FirebaseApp initialized programmatically.")
      } else {
        Log.i("IqraApplication", "FirebaseApp initialized automatically from google-services.json.")
      }
    } catch (e: Exception) {
      Log.e("IqraApplication", "Failed to initialize FirebaseApp", e)
    }
  }
}
