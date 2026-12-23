# BangxStream Android (Kotlin + Jetpack Compose)

Aplikasi Android native untuk backend REST API [`BangxStream`](../ravpnstore/BangxStream).
Saat ini memakai sumber **`/oploverz`** yang sudah teruji aktif end-to-end, dengan interface modular [`AnimeSource`](app/src/main/java/com/bangxstream/app/data/repository/AnimeSource.kt) agar mudah menambah sumber lain (seperti Otakudesu/Kuramanime) nanti.

## Fitur Utama
- **Beranda**: Populer Hari Ini (carousel) & Rilis Terbaru
- **Cari Anime**: Pencarian langsung ke `/oploverz/search`
- **Jadwal Rilis**: Filter per hari dari `/oploverz/schedule`
- **Detail Anime**: Poster, rating, status, studio, musim, sinopsis, genre, tombol bookmark, dan daftar episode (dengan tanda sudah ditonton & urutan terbaru/terlama)
- **Pemutar Video (`WebView`)**: Mendukung fullscreen landscape otomatis, blokir redirect popup keluar domain embed, tombol Sebelumnya/Berikutnya, tombol buka Detail & Semua Episode, serta daftar link unduhan
- **Koleksi**: Tab **Bookmark** & **Riwayat** tersimpan lokal via DataStore, plus **Pengaturan Server API** (ubah Base URL tanpa rebuild)

## Cara Menjalankan
1. Jalankan backend `BangxStream`:
   ```bash
   cd ../ravpnstore/BangxStream
   npm install && npm run build && npm start
   ```
2. Buka folder `BangxStreamAndroid` ini di **Android Studio**.
3. Pastikan URL server API sesuai:
   - **Emulator Android**: `http://10.0.2.2:3001/` *(default)*
   - **HP fisik (Wi-Fi sama)**: `http://<IP-LAPTOP>:3001/` (ubah di tab **Koleksi** → ikon **Settings**)
   - **Server online (production)**: `https://<domain-api-kamu>/`
4. Klik **Run** atau build lewat terminal:
   ```bash
   ./gradlew assembleDebug
   ```
