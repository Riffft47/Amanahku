# HARIAN — Your Life, Organized.

Aplikasi Android native all-in-one (Kotlin, Jetpack Compose, Material 3, MVVM, Room,
DataStore, Hilt, Media3, WorkManager) untuk mengelola aktivitas harian, alarm,
jadwal sholat, musik offline, keuangan, tabungan, dan catatan dalam satu aplikasi.

- Package: `com.harian.app`
- Min SDK: 26 (Android 8.0) · Target/Compile SDK: 34
- Build: `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- CI: GitHub Actions (`.github/workflows/build.yml`) menghasilkan artifact `HARIAN-Android-APK`.

Jadwal sholat menggunakan API publik Aladhan (https://aladhan.com/prayer-times-api)
dengan cache lokal Room sehingga tetap dapat dilihat offline. Musik online hanya
ditampilkan sebagai status koneksi — tidak ada scraping atau bypass DRM.
