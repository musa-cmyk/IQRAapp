package com.example;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/** Mengarahkan aplikasi ke server Firebase tiruan di komputer pemotret, supaya data asli tidak pernah tersentuh. */
public class SambunganContoh extends ContentProvider {
  @Override public boolean onCreate() {
    FirebaseAuth.getInstance().useEmulator("10.0.2.2", 9099);
    FirebaseFirestore.getInstance().useEmulator("10.0.2.2", 8080);
    return true;
  }
  @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
  @Override public String getType(Uri u) { return null; }
  @Override public Uri insert(Uri u, ContentValues v) { return null; }
  @Override public int delete(Uri u, String s, String[] a) { return 0; }
  @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
