# Panduan Membuat APK Rilis IQRAapp

APK yang dikirim ke guru **harus** APK rilis yang ditandatangani kunci Anda sendiri,
bukan APK debug dari GitHub Actions. APK debug masih berisi menu prototipe dan tidak dioptimasi.

---

## A. Sekali saja: membuat kunci tanda tangan (keystore)

Keystore adalah "stempel" digital aplikasi Anda. Android hanya mau meng-update aplikasi
kalau APK baru ditandatangani dengan **keystore yang sama** dengan APK lama.

1. Buka project di **Android Studio**.
2. Menu **Build → Generate Signed App Bundle or APK…** → pilih **APK** → **Next**.
3. Di bagian *Key store path* klik **Create new…** lalu isi:
   - **Key store path**: simpan di folder project, misalnya `iqraapp-release.jks`
     (file `.jks` otomatis diabaikan git, tidak akan ter-upload).
   - **Password**: buat kata sandi yang kuat.
   - **Alias**: `upload`
   - **Key password**: boleh sama dengan password keystore.
   - **Validity**: 25 tahun (default).
   - **Certificate**: cukup isi nama dan organisasi.
4. Klik **OK**, lalu **Cancel** (kita tidak membuat APK dari jendela ini; lanjut ke langkah B).

### ⚠️ WAJIB: cadangkan keystore
Simpan salinan file `.jks` **dan** kata sandinya di tempat aman (misalnya Google Drive pribadi
+ flashdisk). **Jika keystore hilang, APK baru tidak bisa dipasang sebagai update**;
semua guru harus uninstall lalu pasang ulang. Data tidak hilang (tersimpan di Firebase),
tapi merepotkan.

---

## B. Sekali saja: file `keystore.properties`

Buat file bernama `keystore.properties` di folder utama project (sejajar `settings.gradle.kts`):

```properties
storeFile=iqraapp-release.jks
storePassword=KATA_SANDI_KEYSTORE
keyAlias=upload
keyPassword=KATA_SANDI_KEY
```

File ini otomatis diabaikan git (sudah ada di `.gitignore`). **Jangan pernah meng-commit-nya.**

Pastikan juga `app/google-services.json` (unduh dari Firebase Console → Project settings →
Your apps → IQRAapp Android) ada di laptop Anda. File ini juga diabaikan git.

---

## C. Setiap kali merilis versi baru

1. Buka `app/build.gradle.kts`, naikkan nomor versi:
   ```kotlin
   versionCode = 2        // selalu +1 dari rilis sebelumnya
   versionName = "1.1"    // nomor yang dilihat pengguna
   ```
2. Di Android Studio buka tab **Terminal**, jalankan:
   - Windows: `gradlew.bat assembleRelease`
   - Linux/Mac: `./gradlew assembleRelease`
3. APK ada di `app/build/outputs/apk/release/app-release.apk`.
   Jika namanya `app-release-unsigned.apk`, berarti `keystore.properties` belum terbaca
   — periksa langkah B.
4. **Uji dulu di HP Anda sendiri**: login sebagai admin dan guru, simpan setoran,
   buat rapor, buat PDF. Build rilis memakai pengoptimalan kode (R8), jadi wajib dites
   sebelum dibagikan.
5. Kirim `app-release.apk` ke guru (WhatsApp/Drive). Di HP guru perlu mengizinkan
   *Install unknown apps* untuk aplikasi yang dipakai membuka file APK.

---

## D. Lisensi pelanggan

Status lisensi diatur dari **Firebase Console → Firestore Database → Data**:

- Koleksi `appConfig`, dokumen `license`, field `status` (string).
- `SUSPENDED` → aplikasi menampilkan banner kuning; pengguna masih bisa login dan melihat
  data, tetapi menyimpan/mengubah data ditolak server dan pembuatan PDF dinonaktifkan.
- `ACTIVE` (atau dokumen dihapus) → normal kembali.

Kontrol ini hanya efektif jika project Firebase dimiliki developer
(pelanggan tidak memiliki akses Owner/Editor ke project Firebase).

## E. Firestore rules

Rules ada di `firestore.rules` dan diuji otomatis (`firestore-tests/`, workflow
*Firestore Rules Tests*). Setelah rules berubah, **publish manual** di
Firebase Console → Firestore Database → Rules, atau `firebase deploy --only firestore:rules`.
