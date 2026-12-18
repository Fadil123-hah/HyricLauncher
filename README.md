# Hyrify Music Stream (`com.dilzx.hyrify`)

Proyek Android Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer dengan tema Claymorphism turquoise (`#20B8B0` / `#138F8A` / `#8DE3DA`, Light & Dark).

## Urutan Splash Screen
1. 2 detik logo **Hyrify** (`res/drawable/hyrify_logo.png`).
2. Video **Hyric Studio** otomatis mengikuti tema aktif:
   - Gelap: `res/raw/splash_hyric_dark.mp4`
   - Terang: `res/raw/splash_hyric_light.mp4`

## Cara Build APK
### Opsi 1: Android Studio
1. Ekstrak folder ini lalu buka dengan Android Studio (Ladybug / terbaru).
2. Pastikan `HYRIFY_BASE_URL` di `app/build.gradle.kts` mengarah ke server `hyrify-api` kamu.
3. Pilih **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Opsi 2: GitHub Actions (Otomatis di Cloud)
1. Push isi folder `hyrify-android/` ke repository GitHub.
2. Buka tab **Actions** → workflow **Build Hyrify APK** akan otomatis menghasilkan artifact `hyrify-debug-apk`.
