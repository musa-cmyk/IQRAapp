# Panduan Membuat APK Rilis IQRAapp (lewat GitHub, tanpa Android Studio)

APK yang dikirim ke guru **harus** APK rilis yang ditandatangani "stempel" (keystore) Anda.
Semua langkah di bawah dilakukan lewat browser di GitHub.

> **Hasil kedua tombol selalu dikunci kata sandi.** Keystore dan APK dibungkus arsip `.7z`
> (AES-256) dengan kata sandi `KEYSTORE_PASSWORD`, sehingga tetap aman walaupun repo publik.
> Untuk membukanya di Windows pasang **7-Zip** (gratis, 7-zip.org) atau WinRAR:
> klik kanan file `.7z` → **7-Zip → Extract Here** → masukkan kata sandi.

---

## A. Persiapan — SEKALI SAJA

### A1. Simpan kata sandi keystore sebagai Secret
1. Buka repo di GitHub → **Settings** → menu kiri **Secrets and variables** → **Actions**.
2. Klik **New repository secret**.
   - **Name**: `KEYSTORE_PASSWORD`
   - **Secret**: buat kata sandi minimal 8 karakter, **catat juga di tempat aman**.
3. Klik **Add secret**.

Pastikan di halaman yang sama sudah ada secret `GOOGLE_SERVICES_JSON` (dipakai CI sejak awal).

### A2. Jalankan tombol "1. Buat Keystore (sekali saja)"
1. Buka tab **Actions** di repo.
2. Di menu kiri pilih **1. Buat Keystore (sekali saja)**.
3. Klik **Run workflow** → **Run workflow** (tombol hijau).
4. Tunggu ±1 menit sampai tanda centang hijau ✅. Klik baris hasilnya.
5. Di bagian bawah (**Artifacts**) unduh **keystore-SIMPAN-BAIK-BAIK** (file .zip).
   Ekstrak .zip-nya (biasa), lalu ekstrak `keystore-IQRAapp.7z` dengan 7-Zip memakai
   kata sandi `KEYSTORE_PASSWORD`. Isinya:
   - `iqraapp-release.jks` → **stempel aplikasi**.
   - `KEYSTORE_BASE64-tempel-ke-secret.txt` → teks panjang untuk langkah A3.

### A3. Simpan keystore sebagai Secret
1. Buka `KEYSTORE_BASE64-tempel-ke-secret.txt` dengan Notepad → **Ctrl+A** → **Ctrl+C**.
2. Kembali ke **Settings → Secrets and variables → Actions → New repository secret**.
   - **Name**: `KEYSTORE_BASE64`
   - **Secret**: tempel (Ctrl+V) seluruh isi teks tadi.
3. Klik **Add secret**.

### A4. ⚠️ WAJIB: cadangkan
Simpan `iqraapp-release.jks` **dan** kata sandinya di dua tempat aman
(misalnya Google Drive pribadi dan flashdisk). Setelah itu hapus file .zip dan .txt dari folder Download.

Jika stempel ini hilang, APK baru **tidak bisa** dipasang sebagai update di HP guru
(guru harus uninstall lalu pasang ulang; data tidak hilang karena tersimpan di Firebase).
Tombol "Buat Keystore" sengaja **menolak** membuat stempel baru jika `KEYSTORE_BASE64` sudah ada.

### A5. Siapkan pembaruan lewat aplikasi (ikon info "i" di layar login)
APK untuk pembaruan disimpan di repo publik terpisah yang **hanya berisi APK**, sehingga repo kode
ini tetap bisa private.

1. Buat repo baru: github.com/new → **Repository name** `iqraapp-rilis` → **Public** →
   centang **Add a README file** → **Create repository**.
2. Buat token: foto profil → **Settings → Developer settings → Personal access tokens →
   Fine-grained tokens → Generate new token**.
   - **Expiration**: maksimal 1 tahun (setelah itu buat ulang dan ganti secret-nya).
   - **Repository access**: *Only select repositories* → `iqraapp-rilis` saja.
   - **Permissions → Repository permissions → Contents**: *Read and write*.
3. Di repo **IQRAapp** → Settings → Secrets and variables → Actions → **New repository secret**:
   Name `RILIS_TOKEN`, Secret: tempel token tadi.

---

## B. Setiap kali merilis versi baru

1. Tab **Actions** → menu kiri **2. Rilis APK** → **Run workflow**. Isi:
   - **Nomor versi**, contoh `1.4`.
   - **Apa yang baru**, pisahkan dengan titik koma, contoh `Layar pembuka baru; Perbaikan login`.
   - **Langsung umumkan**: biarkan kosong supaya bisa diuji dulu.
2. Tunggu ±5–8 menit sampai ✅.
3. **Uji di HP Anda**: buka github.com/musa-cmyk/iqraapp-rilis/releases, unduh `.apk` versi itu, pasang,
   lalu coba login admin dan guru, simpan setoran, buat rapor, buat PDF.
4. **Umumkan ke guru**: di halaman rilis itu klik ikon pensil (Edit) → hilangkan centang
   **Set as a pre-release** → centang **Set as the latest release** → **Update release**.
   Sejak itu ikon "i" di layar login guru menampilkan titik merah dan tombol **Perbarui sekarang**.

Jika ada masalah setelah diumumkan, rilis perbaikan dengan versi baru. Android tidak bisa
menurunkan versi.

**Pemasangan pertama** (HP yang belum punya ikon "i") tetap dikirim manual lewat WhatsApp/Drive.
Arsip `.7z` berkata sandi di bagian **Artifacts** masih tersedia sebagai cadangan selama 14 hari.

---

## C. Lisensi pelanggan

Status lisensi diatur dari **Firebase Console → Firestore Database → Data**:

- Koleksi `appConfig`, dokumen `license`, field `status` (string).
- `SUSPENDED` → aplikasi menampilkan banner kuning; pengguna masih bisa login dan melihat
  data, tetapi menyimpan/mengubah data ditolak server dan pembuatan PDF dinonaktifkan.
- `ACTIVE` (atau dokumen dihapus) → normal kembali.

Kontrol ini hanya efektif jika project Firebase dimiliki developer
(pelanggan tidak memiliki akses Owner/Editor ke project Firebase).

## D. Firestore rules

Rules ada di `firestore.rules` dan diuji otomatis (`firestore-tests/`, workflow
*Firestore Rules Tests*). Setelah rules berubah, **publish manual** di
Firebase Console → Firestore Database → Rules (salin isi `firestore.rules` → **Publish**).

## E. Bekerja bersama Google AI Studio

Kode juga diedit di Google AI Studio yang tersinkron ke repo ini.
- **Sebelum** mengubah apa pun di AI Studio: panel **GitHub** → **Pull changes**.
- **Sesudah** selesai mengubah: **Push** ke GitHub.

---

## Lampiran: alternatif lewat Android Studio
Jika suatu saat memakai Android Studio: **Build → Generate Signed App Bundle or APK → APK**,
pilih `iqraapp-release.jks` yang sudah dicadangkan (alias `upload`, kata sandi sama),
pilih **release** → **Create**. Taruh `google-services.json` di folder `app/` lebih dulu.
