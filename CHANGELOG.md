# Changelog

Semua perubahan penting pada proyek **PerpusPTAS** dicatat dalam file ini.

## [1.1] - 2026-12-06

### Fitur Baru (Added)
- **Materi Digital**: Dukungan untuk membaca dan mengakses materi digital secara langsung melalui Chrome Custom Tabs (`androidx.browser`).
- **Pembaruan Dalam Aplikasi (In-App Update)**: Pengecekan versi aplikasi otomatis melalui API (`AppVersionResponse`) serta halaman pembaruan (`UpdateActivity`) untuk mengunduh dan memasang pembaruan aplikasi.
- **Google Sign-In & Firebase Auth**: Dukungan masuk menggunakan akun Google selain login email.
- **Push Notification (FCM)**: Integrasi Firebase Cloud Messaging (`MyFirebaseMessagingService`) beserta pengelolaan token FCM dan notifikasi pembaruan.
- **Ulasan & Rating Buku**: Sistem ulasan buku pada `BookDetailActivity` lengkap dengan tampilan rating, dialog pengiriman ulasan, serta pengelolaan ulasan.
- **Section / Kategori Perpustakaan**: Fitur section buku dengan integrasi API, adapter, filter kategori, pencarian kata kunci, dan *infinite scrolling*.
- **Keamanan Sesi**: Penyimpanan token dan sesi pengguna secara terenkripsi menggunakan `EncryptedSharedPreferences` pada `SessionManager`.

### Peningkatan & Perubahan UI (Changed)
- **Navigasi Bawah**: Pembaruan ikon, gaya, dan animasi pada *bottom navigation*.
- **Halaman Detail Buku**: Desain ulang tampilan header dan penyesuaian tata letak `BookDetailActivity`.
- **Halaman Riwayat (`HistoryFragment`)**: Peningkatan UI dan tab kustom untuk status peminjaman buku.
- **Halaman Notifikasi & Edit Profil**: Pembaruan tata letak, drawable, dan fungsionalitas halaman notifikasi serta edit profil.
- **Halaman Perpustakaan (`LibraryFragment` & `BookFragment`)**: Peningkatan fitur pencarian, *shimmer loading*, dan *pagination*.
- **Halaman Akun (`AccountFragment`)**: Penambahan tombol logout beserta dialog konfirmasi.
- **Tata Letak & Orientasi**: Konversi beberapa layout aktivitas ke `ConstraintLayout`, peningkatan penanganan orientasi layar, serta pembaruan aset logo aplikasi.

### Konfigurasi & Build
- Pembaruan konfigurasi `release` build (`minifyEnabled`, `shrinkResources`, ProGuard, dan signing config via `keystore.properties`).
- Penambahan konfigurasi `google-services.json` untuk layanan Firebase.
- Pembaruan `versionCode` ke `2` dan `versionName` ke `"1.1"`.

## [1.0] - Rilis Awal
- Rilis awal aplikasi PerpusPTAS dengan fitur autentikasi dasar, daftar buku, filter buku, pengajuan sewa buku, riwayat peminjaman, notifikasi, dan profil pengguna.
