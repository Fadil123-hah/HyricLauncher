# PhotoWidget (Kotlin)

Aplikasi Android ringan khusus satu fitur: **Photo Widget** dari galeri dengan dukungan banyak ukuran widget dan kompresi otomatis ke format **WebP** tanpa menurunkan resolusi asli foto.

## Fitur Utama
- **Multi-Ukuran Widget**: Tersedia preset `1x1`, `1x2`, `1x3`, `1x4`, `2x2`, `2x3`, `2x4`, `3x3`, `4x2`, dan `4x4` (semuanya dapat di-resize bebas di Home Screen dan bisa langsung dipasang lewat tombol Pin di dalam aplikasi).
- **1 Foto atau Banyak Foto**: Pilih 1 foto statis atau banyak foto sekaligus dari galeri untuk mode slideshow otomatis (`15 menit` – `24 jam`) maupun ganti foto dengan sekali tap pada widget.
- **Konversi WebP Resolusi Asli**: Semua format foto (`.jpg`, `.jpeg`, `.png`, `.heic`, `.heif`, `.bmp`) otomatis dikonversi dan dikompresi menjadi `.webp` dengan dimensi piksel asli tetap utuh (`100% Original Resolution`), tersedia pilihan kualitas *High (92%)*, *Ultra (96%)*, dan *Lossless (100%)*.
- **UI Material 3**: Tampilan modern, bersih, otomatis mengikuti mode Terang/Gelap sistem, lengkap dengan live preview sudut melengkung (*corner radius*), mode *Fill/Fit*, dan statistik penghematan penyimpanan.

## Cara Build APK

### 1. Otomatis via GitHub Actions (Tanpa PC / via Termux)
1. Ekstrak file ZIP ini dan push seluruh isinya ke repository GitHub baru (branch `main`).
2. Buka tab **Actions** di repository GitHub Anda — workflow `Build PhotoWidget APK` akan otomatis berjalan menggunakan JDK 17 dan Gradle 8.10.2.
3. Setelah selesai, unduh file APK pada bagian **Artifacts -> PhotoWidget-Debug-APK**.

### 2. Lokal via Android Studio
1. Ekstrak ZIP dan buka folder `PhotoWidget` di Android Studio (Ladybug atau lebih baru, JDK 17).
2. Tunggu Gradle Sync selesai, lalu jalankan **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
