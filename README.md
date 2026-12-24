<p align="center"><img src="docs/gambar/banner.webp" width="100%" alt="IQRAapp di HP Android: beranda guru dan ringkasan admin"></p>

<p align="center">
  <a href="https://github.com/musa-cmyk/IQRAapp/releases/latest"><img src="docs/gambar/tombol-android.webp" height="62" alt="Unduh untuk Android"></a>
</p>

# IQRAapp

Aplikasi Android untuk mencatat pembelajaran Iqra dan Al-Qur'an di sekolah. Guru mencatat setoran dan kehadiran siswa, lalu menyusun rapor. Admin memantau semua kelompok dari satu tempat.

Dibuat oleh **musa-cmyk · Ruang Digital** · [Dukung pengembangan](https://saweria.co/pixeldev) · [Lisensi](#lisensi)

## Cara pakai untuk guru

| 1. Buka beranda | 2. Catat setoran | 3. Lihat perkembangan | 4. Isi rapor |
|:---:|:---:|:---:|:---:|
| <img src="docs/gambar/guru-1-beranda.webp" width="200" alt="Beranda guru dengan jumlah siswa yang belum dicatat hari ini"> | <img src="docs/gambar/guru-2-setoran.webp" width="200" alt="Formulir setoran: kehadiran, tahap Iqra, halaman, dan hasil"> | <img src="docs/gambar/guru-3-perkembangan.webp" width="200" alt="Perkembangan satu siswa: progres, kehadiran, dan riwayat setoran"> | <img src="docs/gambar/guru-4-rapor.webp" width="200" alt="Rapor siswa dengan rekap kehadiran dan penilaian"> |
| Terlihat siapa yang belum dicatat hari ini | Halaman berikutnya terisi sendiri | Riwayat setoran tersusun per hari | Rekap kehadiran dihitung otomatis |

## Tampilan untuk admin

| Ringkasan sekolah | Grafik kegiatan | Laporan |
|:---:|:---:|:---:|
| <img src="docs/gambar/admin-1-ringkasan.webp" width="200" alt="Ringkasan admin: jumlah guru, siswa, kelompok, setoran, dan rapor"> | <img src="docs/gambar/admin-2-grafik.webp" width="200" alt="Grafik setoran tujuh hari terakhir dan sebaran tahap siswa"> | <img src="docs/gambar/admin-3-laporan.webp" width="200" alt="Laporan rekapitulasi satu periode dengan tombol Cetak PDF"> |
| Jumlah guru, siswa, dan rapor | Setoran tujuh hari terakhir | Rekap satu periode |

<sub>Layar diambil dari aplikasinya langsung. Semua nama, kelas, dan angka adalah data karangan.</sub>

## Fitur

| | Guru | Admin |
|---|---|---|
| Mencatat setoran Iqra dan Al-Qur'an | Ada | Melihat rekap |
| Mencatat hadir, izin, sakit, dan alpha | Ada | Melihat rekap |
| Riwayat dan perkembangan tiap siswa | Ada, untuk siswa bimbingannya | Rekap per siswa |
| Mengisi rapor (draf dan final) | Ada | Melihat jumlahnya |
| Membuat kelompok dan menambah siswa ke kelompok | Ada | Tidak |
| Menyetujui akun guru dan menetapkan guru pengganti | Tidak | Ada |
| Mengelola data siswa, periode, dan materi | Tidak | Ada |
| Membuka materi belajar | Ada | Ada |
| Laporan satu periode dan cetak PDF | Tidak | Ada |
| Catatan perubahan data (audit log) | Tidak | Ada |
| Simpan login dan lupa kata sandi | Ada | Ada |
| Pembaruan dari dalam aplikasi | Ada | Ada |

## Memasang di HP

1. Ketuk tombol **Unduh untuk Android** di atas.
2. Di halaman rilis, unduh berkas yang berakhiran **.apk**.
3. Buka berkasnya, lalu izinkan **Instal dari sumber ini**.
4. Buka IQRAapp. Guru baru mengetuk **Daftar di sini**, lalu menunggu persetujuan admin sekolahnya.

Butuh Android 7.0 atau lebih baru dan koneksi internet.

Untuk pembaruan, ketuk ikon **i** yang bertitik merah, lalu pilih **Perbarui sekarang**. Data tetap aman karena tersimpan di server, bukan di HP.

## Dukungan

Kalau IQRAapp membantu, dukung perbaikan dan pemeliharaannya lewat **[Saweria](https://saweria.co/pixeldev)**. Untuk melaporkan masalah, buka [Issues](https://github.com/musa-cmyk/IQRAapp/issues). Jangan menyertakan nama atau data siswa di sana.

## Untuk pengembang

<details>
<summary><b>Teknologi dan susunan kode</b></summary>

- Aplikasi Android asli: Kotlin dan Jetpack Compose, dengan Firebase Authentication dan Cloud Firestore.
- Hak akses guru dan admin dijaga di server oleh [`firestore.rules`](firestore.rules), dan diuji otomatis lewat [`firestore-tests`](firestore-tests).
- Login tersimpan dienkripsi dengan kunci perangkat (Android Keystore) dan tidak ikut dicadangkan.
- Pembaruan dibaca dari Releases, dicocokkan dengan SHA-256, dan hanya bisa dipasang kalau tanda tangannya sama.

Untuk membangun sendiri, siapkan `app/google-services.json` dari proyek Firebase Anda, salin `.env.example` menjadi `.env`, lalu jalankan `./gradlew assembleDebug`.

</details>

<details>
<summary><b>Merilis versi baru</b></summary>

Rilis hanya dibuat secara manual lewat workflow **2. Rilis APK** di tab Actions. Mengubah README atau isi folder `docs` tidak menerbitkan versi baru. Panduan lengkap: [docs/RILIS.md](docs/RILIS.md).

</details>

<details>
<summary><b>Memperbarui gambar di README</b></summary>

Lakukan setiap kali tampilan aplikasi berubah.

1. Jalankan workflow **Potret layar untuk README** di tab Actions. Aplikasi dijalankan di emulator dan disambungkan ke server Firebase tiruan berisi data karangan dari [`uji/potret`](uji/potret), jadi data asli tidak tersentuh.
2. Unduh hasilnya (`potret`), lalu rangkai dengan `python3 docs/gambar/susun.py <folder-gambar>`.

</details>

## Lisensi

Hak cipta milik musa-cmyk · Ruang Digital. Repo ini belum memuat lisensi terbuka: kodenya boleh dilihat, tetapi untuk memakai, mengubah, atau membagikannya, minta izin pembuatnya lebih dulu.

<details>
<summary><b>Komponen pihak ketiga</b></summary>

| Komponen | Lisensi |
|---|---|
| Kotlin, Kotlin Coroutines | Apache-2.0 |
| Jetpack Compose, Material 3, AndroidX | Apache-2.0 |
| Firebase Android SDK (Authentication, Firestore, App Check) | Apache-2.0, dengan ketentuan layanan Firebase |

</details>
