# HARIAN — Your Life, Organized.

Aplikasi Android native all-in-one untuk mengelola kegiatan harian, alarm, jadwal sholat, musik, keuangan, dan catatan — offline-first, dengan UI premium Material 3 dan tema terang/gelap.

![Build](https://github.com/Riffft47/Amanahku/actions/workflows/build.yml/badge.svg)

## Unduh APK

1. Buka tab **Actions** → workflow **Build HARIAN APK** → run terbaru (atau jalankan lewat **Run workflow**).
2. Unduh artifact **`HARIAN-Android-APK`**.
3. Pasang `app-debug.apk` di perangkat Android 8.0 (API 26) ke atas.

Build lokal:

```bash
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Stack

| Area | Teknologi |
|---|---|
| Bahasa | Kotlin 2.0.20 |
| UI | Jetpack Compose + Material 3 + Material Icons Extended |
| Arsitektur | MVVM + Repository + Hilt (DI) |
| Persistensi | Room 2.6.1 (SQLite, offline-first) + DataStore Preferences |
| Async | Coroutines + Flow/StateFlow |
| Navigasi | Navigation Compose (5 tab + halaman detail) |
| Penjadwalan | AlarmManager (exact alarm) + BroadcastReceiver + WorkManager |
| Media | Media3 ExoPlayer + MediaSessionService (background playback, media notification) |
| Jaringan | Kotlin Serialization + HTTP ke API Aladhan (jadwal sholat) |
| Build | Gradle Kotlin DSL, AGP 8.7.3, Gradle 8.9, JDK 17 |

`minSdk 26` · `compileSdk/targetSdk 35` · package `com.harian.app`

## Fitur yang benar-benar berfungsi

- **Splash & onboarding** — animasi logo, penjelasan fitur, permintaan izin notifikasi & lokasi bertahap (bukan sekaligus).
- **Dashboard** — sapaan sesuai waktu, nama pengguna, jam besar 12/24 jam, tanggal, widget kegiatan berikutnya, widget sholat (5 waktu + countdown), widget keuangan dengan grafik mini 7 hari, widget tabungan dengan progress, dan 5 aksi cepat.
- **Kegiatan (planner)** — calendar strip, tambah/edit/hapus, kategori, prioritas, pengulangan otomatis (harian/mingguan/bulanan), checklist selesai, dan **alarm + notifikasi** yang benar-benar berbunyi: pengingat presisi via `AlarmManager` (tepat waktu / 5 / 10 / 15 / 30 / 60 menit sebelum), channel bersuara alarm, aksi **Tandai selesai** dan **Tunda 10 menit** langsung dari notifikasi.
- **Alarm** — jam/menit, label, pengulangan hari (ISO), pemilihan nada alarm, snooze yang bisa diatur, matikan, alarm berikutnya, toggle aktif, edit/hapus. Berbunyi lewat `AlarmManager` exact + `BroadcastReceiver` + full-screen `AlarmRingActivity` (memutar nada alarm dengan volume alarm maksimum) + notifikasi full-screen intent. Dijadwalkan ulang setelah boot, ganti zona waktu, dan update aplikasi.
- **Jadwal sholat + azan otomatis** — data dari **API Aladhan** (tidak pernah dikarang), metode perhitungan (default Kemenag Indonesia), lokasi GPS dengan izin atau kota manual, countdown waktu berikutnya, cache Room untuk offline, kalender cache 30 hari. Tiap waktu sholat dijadwalkan presisi (hari ini + besok) dan **suara azan benar-benar diputar** lewat foreground service `PrayerAdzanService` (audio focus, volume alarm), lengkap dengan pemilih nada azan, slider volume, durasi azan, tombol "Dengarkan", dan mode tanpa suara.
- **Musik** — dua sumber: **perangkat** (MediaStore, pencarian, favorit, playlist, shuffle/repeat/seek/volume) dan **online legal via Audius** (`api.audius.co`, tanpa API key, lagu diunggah artisnya sendiri) di tab Online: trending, pencarian, artwork, streaming langsung dengan ExoPlayer. Background playback + media notification + lock-screen controls. Tidak ada scraping atau DRM bypass.
- **Keuangan** — saldo akurat (pemasukan − pengeluaran), ringkasan bulan ini, grafik 6 bulan, transaksi CRUD dengan validasi nominal (> 0, tidak kosong), kategori default, filter tipe/kategori/rentang tanggal, pencarian, **export CSV**, serta target tabungan dengan setor/tarik, progress bar, persentase, deadline, dan riwayat setoran.
- **Catatan** — CRUD, **autosave** ke Room, kategori, pin, pencarian, tampilan grid/list, dan timestamp dibuat/diperbarui.
- **Pengaturan** — nama profil, tema (System/Light/Dark, tersimpan di DataStore), format 24 jam, notifikasi, snooze default, bahasa & mata uang (IDR), **backup/restore JSON** lewat document picker, hapus semua data dengan konfirmasi, dan info versi.
- **Notifikasi** — channel terpisah: alarm, kegiatan, jadwal sholat, adzan, pengingat umum. Semua notifikasi dapat diketuk dan membuka halaman terkait (`target_route`).

## Struktur proyek

```
app/src/main/java/com/harian/app/
├── HarianApp.kt / MainActivity.kt
├── core/            # theme (warna & tipografi sesuai spec), util, DI, notifikasi
├── data/
│   ├── local/       # Room: AppDatabase, DAO, entity, converters
│   ├── prefs/       # DataStore SettingsRepository
│   ├── repository/  # repository per fitur
│   ├── prayer/      # klien API Aladhan + cache
│   ├── music/       # MediaStore scanner
│   └── backup/      # backup/restore JSON
├── services/        # AlarmScheduler/Receiver/RingActivity, PrayerAlarm*, BootReceiver, PlaybackService
├── workers/         # PrayerWorker (WorkManager)
├── navigation/      # NavHost + bottom navigation
├── presentation/    # splash, onboarding, home, activity, alarm, prayer, music, finance, notes, settings, more
└── ui/components/   # komponen Compose bersama
```

## Tampilan

UI dirombak ke gaya tenang-modern (bukan neon): kartu radius 24dp dengan border tipis 1dp, gradien aksen lembut 12–16% pada hero, bottom navigation mengambang dengan indikator pil, tipografi lebih rapi, dan transisi fade+slide antar tab.

## Design system

| Token | Dark | Light |
|---|---|---|
| Background | `#101116` | `#F7F7FB` |
| Surface | `#191B24` | `#FFFFFF` |
| Secondary surface | `#222532` | `#F0EFF7` |
| Primary | `#A78BFA` | `#7955D9` |
| Secondary | `#8B5CF6` | `#9B83E8` |
| Text primary | `#FFFFFF` | `#20202A` |
| Text secondary | `#A1A1AA` | `#777787` |

Kartu rounded 16–24dp, spasi lega, touch target ≥ 48dp, transisi halus antar tab dengan state yang dipertahankan.

## Izin & privasi (least privilege)

| Izin | Alasan |
|---|---|
| `POST_NOTIFICATIONS` | pengingat kegiatan, alarm, jadwal sholat |
| `SCHEDULE_EXACT_ALARM` | alarm & waktu sholat tepat waktu |
| `RECEIVE_BOOT_COMPLETED` | menjadwalkan ulang setelah restart |
| `ACCESS_COARSE/FINE_LOCATION` | opsional, hanya untuk jadwal sholat (bisa memakai kota manual) |
| `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (≤ API 32) | memindai musik lokal |
| `FOREGROUND_SERVICE(_MEDIA_PLAYBACK)` | pemutaran musik latar belakang |
| `INTERNET`, `ACCESS_NETWORK_STATE` | mengambil jadwal sholat dari API Aladhan |

Tidak ada data yang dikirim ke server selain permintaan jadwal sholat (tanpa identitas pengguna). Semua data lain tersimpan lokal; backup hanya dibuat bila pengguna memilihnya.

## Catatan teknis

- `AppDatabase.getInstance(context)` dipakai oleh receiver/worker (tanpa Hilt), sementara komponen UI memakai Hilt — keduanya menunjuk instance Room yang sama.
- Satu instance `ExoPlayer` dibagikan lewat Hilt antara `MusicViewModel` dan `PlaybackService`, sehingga kontrol UI dan notifikasi/lock-screen selalu sinkron.
- Prayer times memakai cache per tanggal agar tetap tampil offline; tanpa jaringan dan tanpa cache, UI menampilkan pesan (bukan jadwal palsu).
