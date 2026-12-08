# Dilzx AM (Kotlin Android)

Aplikasi Android native Kotlin untuk `https://am.dilzx.web.id` dengan:
- **Real Loading Overlay (Unity-Style Gleam)**: Tanpa progress bar di atas WebView. Menampilkan logo HD WebP `logo_dilzx_code.webp` (1024x1024, ~15 KB) dengan kilauan spekular diagonal yang hanya menyapu piksel logo di atas kanvas hitam OLED (`#010101`), tersinkronisasi dengan progres muat asli WebView (`0%–100%`).
- **Anti-AI-Slop UI**: Palet gelap terukur yang diambil langsung dari warna merek (`#010101`, `#011D21`, `#14E0A2`), tanpa gradien ungu generik, tanpa kartu neon berlebihan, tanpa ikon emoji.
- **Izin & Stabilitas Musik Latar Belakang**: Meminta izin `POST_NOTIFICATIONS` (Android 13+) dan pengecualian penghemat baterai (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) saat masuk, didukung `BackgroundAudioService` (`foregroundServiceType="mediaPlayback"` + `MediaSessionCompat` + `AudioFocus` + `WakeLock`) dan `BackgroundWebView` agar audio tetap jalan saat layar mati atau pindah aplikasi.
- **Ikon APK HD Terkompresi**: Menggunakan logo Alight Motion (`foto.jpg`) dalam format Adaptive Icon + mipmap WebP HD (48px–432px).

## Cara Build APK

### Opsi 1: Android Studio (Lokal)
1. Ekstrak folder `DilzxAM` lalu buka di **Android Studio** (JDK 17).
2. Tunggu Gradle Sync selesai.
3. Pilih **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. File APK siap di `app/build/outputs/apk/debug/app-debug.apk`.

### Opsi 2: GitHub Actions (Tanpa Install Android Studio)
1. Upload isi folder `DilzxAM` ke repositori GitHub.
2. Buka tab **Actions → Build Dilzx AM APK → Run workflow**.
3. Unduh file `DilzxAM-debug-apk` dari bagian **Artifacts**.
