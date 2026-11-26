# Fitur F · G · H — catatan implementasi & verifikasi

Tanggal: 23 Nov 2026. Semua diuji di emulator `emulator-5554` (Pixel 9 Pro, 1280×2856 @480dpi),
build debug di-install ulang tiap perubahan (`assembleDebug`), bukan dari screenshot statis.

---

## F — Health Education (selesai, terverifikasi)

Berkas:
- `data/education/Articles.kt` — 11 artikel, kategori All/Basics/Cycle/Symptoms/Care/Wellbeing.
- `data/education/EducationStore.kt` — bookmark per akun (`article_bookmarks:$email`), disimpan sebagai id.
- `feature/education/EducationScreens.kt` — daftar + pencarian + filter + detail artikel.
- Route: `Screen.Education`, `Screen.Article("article/{articleId}")` (id tak dikenal → popBackStack).

Verifikasi di layar:
- Insights → "Read about your cycle" → Learn; Settings → HelpCard → Learn.
- Ketik `iron` → muncul "Iron, energy and the days around your period" (3 min) → detail terbuka.
- "Save article" → snackbar "Saved to your account", chip menjadi `Saved (1)`.
- Force-stop + start ulang → bookmark masih ada (`article_bookmarks:k12@example.com` = `iron-energy`).
- Isi artikel: kategori umum, tanpa dosis/diagnosis; tiap artikel diakhiri kartu "Not medical advice".

## G — Reminders & Notifications (selesai, sebagian terverifikasi)

Berkas:
- `data/reminders/ReminderStore.kt` — `ReminderSettings` + `ReminderPrefs` (DataStore) + logika murni
  `ReminderSchedule.delayUntilNext`, `periodReminderDate`, `shouldNotifyPeriod`.
- `data/reminders/ReminderScheduler.kt` — `apply/cancelAll/canNotify`, channel `athaura_reminders`,
  `DailyLogReminderWorker` (dilewati kalau hari ini sudah mencatat), `PeriodReminderWorker`.
- `feature/profile/ReminderSettingsCard.kt` — toggle harian + jam (TimePicker), toggle periode
  (butuh tanggal haid terakhir), stepper 1–7 hari sebelumnya, mode discret, "Send a test notification".

Dependensi: `androidx.work:work-runtime-ktx:2.10.0`, permission `POST_NOTIFICATIONS` (runtime, minSdk 24).

Bukti di perangkat:
- `dumpsys jobscheduler`: job `#DailyLogReminderWorker#` terdaftar dengan `TIME=+10h28m` (jam 20:00).
- `dumpsys notification`: notifikasi `id=1003 channel=athaura_reminders pkg=com.athaura.app` benar-benar
  terbit setelah tombol "Send a test notification" ditekan (kartu ini juga jadi cara user memastikan
  izin & channel bekerja tanpa menunggu berhari-hari).
- Preferensi tersimpan: `reminder_daily_enabled`, `reminder_daily_hour` ada di `athaura.preferences_pb`.
- 6 unit test baru (`ReminderScheduleTest`) hijau; total 15 test di `testDebugUnitTest`.

Cacat yang ditemukan & diperbaiki saat verifikasi:
1. Switch tetap mati setelah izin diberikan → flag `pendingDaily`/`pendingPeriod`, callback izin
   menggabungkan flag tersebut, menyimpan, lalu menjadwalkan ulang.
2. `ReminderPrefs.save` suspend dipanggil di luar coroutine → dibungkus `scope.launch`.
3. Unit test menunjukkan pengingat haid **hilang untuk siklus itu** kalau ponsel mati di hari H
   (`fireOn != today`). Diganti `ReminderSchedule.shouldNotifyPeriod`: jendela buka dari
   `predicted - daysBefore` sampai sehari sebelum `predicted`, jadi pengingat tetap datang terlambat
   alih-alih dibuang.

Belum terverifikasi: pengiriman otomatis lintas hari (tidak menunggu 10+ jam), pembatalan work saat
logout (kode `ReminderScheduler.cancelAll` sudah dipanggil di `ProfileViewModel.logout()`), dan
mode discret pada pengingat haid.

## H — Profile extras (selesai, terverifikasi)

Berkas baru: `feature/profile/AccountExtras.kt` (`Avatar`, `ChangePasswordDialog`, `PrivacyCard`,
`AboutCard`, `FaqRow`, `AccountActionRow`), plus tambahan di `ProfileViewModel`.

1. **Foto profil** — `PickVisualMedia` → salinan ke `files/avatar.jpg` (data galeri bisa hilang, jadi
   disalin), tampil di header, bertahan setelah restart, dan "Remove photo" menghapus berkasnya.
   Bukti: `run-as ls files/avatar.jpg` → 104963 byte; setelah Remove photo → "No such file or directory".
2. **Ganti password** — verifikasi password lama lewat hash, aturan 8+ karakter dengan huruf & angka,
   pesan error spesifik. Bukti: password lama salah → "That current password is not right.";
   ganti ke `athaura2027` → dialog tertutup → logout → login dengan password **baru** berhasil.
   (Password akun uji dikembalikan ke `athaura2026` dan login ulang diverifikasi.)
3. **Privacy** — kartu jujur: semua data di penyimpanan privat aplikasi, tidak ada server, tiap akun
   hanya melihat datanya sendiri, dan backup Android bisa ikut menyertakan data aplikasi.
   Aksi hapus log tetap satu tempat saja (kartu Data) agar tidak ada dua jalan ke hal yang sama.
4. **About** — versi dari `PackageManager` (BuildConfig dimatikan di modul ini), 4 FAQ yang bisa
   dibuka/tutup: lokasi data, kenapa tidak ada email reset, seakurat apa prediksi (bukan kontrasepsi),
   dan saluran bantuan (tidak ada — hubungi klinisi).

## Tidak dikerjakan

- **Pemilih bahasa (EN/ID)**: seluruh string masih hardcoded Bahasa Inggris. Menambah switch bahasa
  tanpa menerjemahkan seluruh layar akan menghasilkan UI campur bahasa — itu lebih buruk daripada tidak
  ada. Perlu migrasi ke `strings.xml` dulu (pekerjaan tersendiri), jadi sengaja dilewati.

## Sisa pekerjaan yang masih terbuka

- Calendar/Insights masih memakai `DummyCycleRepository` sebagai fallback.
- Room untuk log (G4), enkripsi DataStore, PBKDF2 120k → 600k.
- `docs/audit/dump.xml` masih file scratch ter-track — kembalikan sebelum commit.

## Kebersihan data: `data/dummy` dihapus

Saat menutup F/G/H ternyata jalur produksi masih memakai `DummyCycleRepository` /
`DummyCycleCalculator` / `DummyTrackingRepository`:

- `DummyCycleRepository` membuat tanggal haid palsu `LocalDate.now().minusDays(10)` saat user belum
  mengisi apa pun, sehingga kalender bisa menggambar "hari haid" yang tidak pernah terjadi.
- `DummyTrackingRepository.getTodayTracking()` mengembalikan entri kosong sebagai "log hari ini".

Perbaikan:
- `domain/usecase/CycleStateCalculator.kt` — `calculate(cycleData, today): CycleState?`, mengembalikan
  `null` kalau belum ada tanggal haid. Tidak ada tanggal default di mana pun.
- `data/local/CycleDataProvider.kt` — baseline hanya dari profil user.
- `domain/content/DailyTips.kt` — tips harian deterministik per tanggal (bukan `random()` yang berubah
  tiap recomposition), diksi umum tanpa klaim medis.
- `CycleData.lastPeriodStartDate` jadi nullable; `CalendarCalculator.generateMonth` menerima `null` dan
  hanya menandai hari yang benar-benar dicatat user (log + hari haid yang dicatat), tanpa prediksi.
- `DummyRepositories.kt` dihapus; Home/Calendar/Insights memakai kalkulator baru.

## Bug hitungan "Next period" (ditemukan saat verifikasi di layar)

Kalender menampilkan **"Next period Sunday, Dec 13 / in 20 days"** padahal baseline 19 Nov + 28 hari
harusnya **17 Des** (24 hari lagi). Penyebabnya rumus lama
`baseline + (cycleLength - daysSinceLastPeriod)`: sisa hari ditambahkan ke baseline, jadi hari yang
sudah berjalan terhitung dua kali (meleset 4 hari).

Perbaikan di `CycleStateCalculator`: `nextPeriodDate = baseline + cycleLength`, lalu maju per siklus
kalau tanggalnya sudah lewat. Verifikasi di layar setelah build ulang:
`Estimated Dec 17` di Home dan `Thursday, Dec 17 · in 24 days · day 5 of cycle` di Calendar.

## Test

`./gradlew testDebugUnitTest` → **23 test hijau** (7 lama + 6 `ReminderScheduleTest` +
5 `CycleStateCalculatorTest` + 4 `CalendarCalculatorTest` + 1 lain), termasuk:
tanpa baseline tidak ada prediksi/ovulasi/fertile, hari yang dicatat tetap tampil, dan next period
tidak pernah di masa lalu.
