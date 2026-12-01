# IzinMu — Aplikasi Android

Aplikasi untuk tiga peran: Mahasiswa, Instruktur, dan Admin TU Prodi. Implementasi ini mengikuti SRS rev.02 dan backend baru di `../BackendTugasAkhir`.

## Perilaku aplikasi

- Mahasiswa registrasi menggunakan NIM tepat 11 digit yang telah diimpor dari KRS, email `@mail.umy.ac.id`, dan kata sandi minimal delapan karakter. Nama mengikuti KRS. Akun langsung aktif setelah registrasi berhasil.
- Mahasiswa memilih kelas paralel yang dipetakan kepadanya. Pengajuan hanya pada hari H sesuai hari kelas, dengan bukti JPG/JPEG/PNG maksimal 5 MB. Pengajuan berstatus Diajukan dapat diubah atau dihapus oleh pemiliknya.
- Instruktur melihat kelas yang ditugaskan dan memberi keputusan final dengan catatan opsional.
- Admin mengimpor CSV Jadwal dan CSV KRS dari menu Impor CSV. Penugasan Instruktur dilakukan secara manual per kelas pada menu Penugasan. Pemetaan mahasiswa ditampilkan sebagai data baca dari KRS.
- Admin menambahkan/mengubah akun Instruktur dan menonaktifkan akun. Tidak ada aktivasi manual mahasiswa atau penghapusan permanen akun.
- Riwayat memiliki pencarian, filter status/kategori/tanggal, dan halaman berisi sepuluh pengajuan. Admin dapat membaca seluruh pengajuan dan bukti untuk audit.
- Konfirmasi logout memanggil pencabutan sesi backend sebelum kembali ke login. Riwayat tetap tersimpan.

## Backend yang digunakan

Gunakan [BackendTugasAkhir](../BackendTugasAkhir/README.md), bukan direktori `TugasAkhir/backend` yang merupakan implementasi lama. Backend terbaru memakai PostgreSQL, kelas paralel, dua impor CSV, foto privat pada server, dan sesi yang dapat dicabut.

```sh
cd ../BackendTugasAkhir
npm install
cp .env.example .env
# Isi DATABASE_URL dan JWT_ACCESS_SECRET dalam .env.
npm run migrate
# Buat Admin awal sesuai README backend.
npm start
```

Impor Jadwal lebih dahulu, kemudian KRS. Contoh file tersedia di `../BackendTugasAkhir/examples/`. Instruktur tidak perlu dicantumkan dalam CSV.

## Menjalankan Android

Buka direktori ini melalui Android Studio. Base URL bawaan emulator Android:

```text
http://10.0.2.2:3000/api/v1/
```

Untuk perangkat fisik atau alamat lain, gunakan properti Gradle `IZINMU_API_BASE_URL`, misalnya:

```sh
./gradlew :app:assembleDebug -PIZINMU_API_BASE_URL=http://192.168.1.10:3000/api/v1/
```

Alamat tersebut harus menunjuk ke backend terbaru. Database lama tidak kompatibel dengan skema kelas paralel; gunakan migrasi dan database backend baru.

## Struktur

- `model`: model peran, kelas paralel, pengajuan, dan pemetaan.
- `repositori`: Retrofit, DTO, konversi model, unggah CSV/foto, sesi terenkripsi Android Keystore, dan refresh token.
- `viewmodel`: StateFlow dan alur operasi.
- `view`: Compose Material 3 untuk ketiga peran.
- `uicontroller`: navigasi dan pembatasan menu per peran.

## Pemeriksaan

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Hasil verifikasi 28 November 2026: `assembleDebug` dan `lintDebug` berhasil, 10 unit test lulus, dan 11 instrumentation test lulus pada emulator Pixel 10 Pro API 36.

Aturan NIM tepat 11 digit diterapkan setelah verifikasi tersebut; jalankan kembali pemeriksaan sebelum rilis.

- 10 unit test terdiri atas 7 pengujian kontrak Retrofit/OkHttp, 2 pengujian tanggal, dan 1 contoh bawaan Android.
- 11 instrumentation test terdiri atas 9 pengujian layar Compose, 1 contoh bawaan, dan 1 uji integrasi terhadap backend PostgreSQL nyata.
- Pengujian kontrak memeriksa format kelas paralel, multipart pengajuan, dua jenis CSV, penugasan Instruktur, registrasi KRS, pemetaan, dan logout. Pengujian ini memakai server HTTP lokal (mock), sehingga tidak membuktikan integrasi backend nyata.
- Pengujian layar Compose memeriksa tampilan dan callback utama setiap peran pada perangkat/emulator.
- `RealBackendIntegrationTest` menjalankan repositori Android sebenarnya pada emulator terhadap backend yang berjalan. Uji ini mencakup login Admin, impor jadwal/KRS, impor gagal atomik, Instruktur dan penugasan kelas, registrasi, cakupan Mahasiswa, pengajuan hari H dengan bukti, ubah/hapus, refresh token, keputusan final Instruktur, audit Admin, penonaktifan, dan logout.

Menjalankan uji integrasi nyata:

```sh
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.izinmu.RealBackendIntegrationTest
```

Backend harus aktif di `http://10.0.2.2:3000` dengan Admin `admin.e2e@umy.ac.id` / `AdminE2E123!`. Kredensial dapat diganti melalui argumen `izinmuAdminEmail` dan `izinmuAdminPassword`. Bila `/health` tidak tersedia, uji dilewati dengan `Assume`, bukan dinyatakan lulus. Batas autentikasi backend adalah 30 permintaan per 15 menit per alamat IP; untuk pengujian berulang, jalankan ulang backend atau tunggu jendela berikutnya. Backend memiliki 14 pengujian integrasi PostgreSQL tersendiri.

Dokumen pada `docs/01-audit.md` adalah catatan audit awal. Dokumen arsitektur, database, kontrak API, dan keputusan lainnya sudah diarahkan ke implementasi terbaru.

## Progress Mingguan (Weekly Progress)

Berikut progres pengembangan IzinMu yang dimulai pada 13 November 2026, sesuai awal Pertemuan 9. Progres disusun bertahap berdasarkan pekerjaan proyek.

### Minggu 1 (13–19 November 2026)

- **Inisialisasi proyek Android** (`7e93ad3`): membuat fondasi aplikasi Android dengan Jetpack Compose.

### Minggu 2 (20–26 November 2026)

- **Fondasi arsitektur dan database** (`41505a9`, `30ac80d`, `f3ecef9`): mendokumentasikan arsitektur Android dan backend, rancangan database PostgreSQL, serta skema awal dan rollback.
- **Kontrak API dan keputusan teknis** (`d1bf720`, `88c3d93`, `c7bbc0c`): mencatat kontrak API, keputusan arsitektur, dan hasil audit kebutuhan terhadap implementasi awal.
- **Integrasi REST dan sesi** (`6bf1746`, `18c143f`): menambahkan dependensi jaringan, lapisan data REST, dan pengelolaan sesi aplikasi.
- **Navigasi dan layar berdasarkan peran** (`93c532a`, `bdac459`): membangun navigasi dan layar awal untuk Mahasiswa, Instruktur, serta Admin TU Prodi.

### Minggu 3 (27 November–3 Desember 2026, berjalan)

- **Fondasi backend**: menyiapkan server Express, konfigurasi PostgreSQL, migrasi skema, validasi request, dan pemeriksaan kesehatan koneksi.
- **Akses akun**: mengimplementasikan registrasi Mahasiswa berdasarkan NIM KRS tepat 11 digit dan email `@mail.umy.ac.id`, login, refresh token, logout, serta penonaktifan sesi.
- **Data akademik Admin**: memisahkan impor CSV Jadwal dari impor CSV KRS, memvalidasi isi file secara atomik, menetapkan Instruktur secara manual per kelas, dan menampilkan pemetaan Mahasiswa yang berasal dari KRS.
- **Pengajuan Mahasiswa**: menghubungkan pilihan kelas paralel, validasi hari H, unggah bukti foto, serta perubahan atau penghapusan selama status masih Diajukan.
- **Peninjauan dan audit**: membatasi daftar pengajuan Instruktur pada kelas yang ditugaskan, menyimpan keputusan final dengan catatan opsional, dan menyediakan akses baca seluruh pengajuan beserta bukti untuk Admin.
- **Integrasi Android**: menyelaraskan DTO dan repository dengan API terbaru, lalu menghubungkan layar login/registrasi, pengajuan, riwayat, peninjauan, impor CSV, pemetaan, pengelolaan akun, dan audit untuk ketiga peran.
- **Pembaruan Android (1 Desember)** (`a449a52`, `eb05b56`, `ad20490`, `53a9ce0`, `72c54f3`, `f05b7a3`, `c4e06b2`, `d27ebdd`): memperbarui string UI, titik masuk aplikasi, model data, kontrak API dan DTO, sinkronisasi refresh token, operasi repository, serta penyimpanan sesi terenkripsi. Setiap commit berisi satu file.
- **Status verifikasi saat ini**: catatan pengujian 28 November menyebut 14 tes integrasi backend, 10 unit test Android, dan 11 instrumentation test. Perubahan validasi NIM tepat 11 digit diterapkan setelah verifikasi itu, sehingga pengujian terkait perlu dijalankan ulang.

