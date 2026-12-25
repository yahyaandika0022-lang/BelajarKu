# BelajarKu

**Aplikasi Android native** · Kotlin + Jetpack Compose

[Unduh APK 0.1.0 Alpha](https://github.com/yahyaandika0022-lang/BelajarKu/releases/download/v0.1.0-alpha/BelajarKu-debug.apk) · [Halaman rilis](https://github.com/yahyaandika0022-lang/BelajarKu/releases/tag/v0.1.0-alpha)

> APK alpha ditujukan untuk pengujian. Akses unduhan mengikuti visibilitas repositori.

BelajarKu adalah aplikasi Android native berbasis Kotlin dan Jetpack Compose. Folder `prototype/` menyimpan rancangan HTML terdahulu sebagai referensi visual. Aplikasi Android berada di `app/`.

## Fitur versi awal

- Home dengan tema hitam putih dan ikon buku.
- Learning Tracker dengan timer, jeda, durasi manual, target harian, grafik dan rangkuman mingguan, serta riwayat yang bisa diedit.
- Daily Journal dengan mood, favorit, pencarian, dan pilihan tampilan daftar atau tanggal.
- To-Do dengan tenggat, prioritas, status, dan pencarian.
- Bahasa Inggris dan Indonesia, pengaturan awal minggu, serta penyimpanan lokal di perangkat.

## Menjalankan di Android Studio

1. Instal Android Studio, JDK 17, Android SDK Platform 35, dan Build Tools 35.
2. Clone repo ini. Dari terminal di folder proyek, jalankan `gradlew.bat --version` pada Windows atau `sh gradlew --version` pada macOS/Linux. Skrip akan mengunduh Gradle Wrapper resmi saat pertama dijalankan.
3. Buka folder proyek di Android Studio dan lakukan Gradle Sync. Pilih JDK 17 untuk Gradle jika diminta.
4. Jalankan pada emulator atau HP Android dengan versi 8.0 atau lebih baru.

Untuk build APK debug, jalankan `gradlew.bat :app:assembleDebug` atau `sh gradlew :app:assembleDebug`. Hasil ada di `app/build/outputs/apk/debug/`.

GitHub Actions juga memiliki workflow Android build yang menghasilkan artefak APK debug jika build berhasil.

## Pekerjaan berikutnya

Sinkronisasi dan pemulihan Google, lampiran foto/PDF, notifikasi terjadwal, subtugas dan pengulangan, penguncian jurnal, ekspor PDF, draf otomatis, serta penyempurnaan tampilan masih perlu diimplementasikan.
