# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------
# IQRAapp
# ---------------------------------------------------------------------------
# Model Firestore dibaca lewat refleksi (toObject). Nama field & constructor
# kosongnya harus tetap ada, kalau tidak data akan kosong di build rilis.
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { <init>(); }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Simpan nomor baris agar laporan crash di build rilis tetap bisa dibaca.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Credential Manager (Google Password Manager) — dimuat lewat refleksi.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
