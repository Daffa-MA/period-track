# Audit Fungsional & Navigasi — ATHAURA
Tanggal: 2026-11-19 · Device: emulator-5554 (Pixel 9 Pro, 1280x2856 @480dpi) · Build: `assembleDebug` (BUILD SUCCESSFUL)
Metode: interaksi nyata via `adb shell input` + pembacaan hierarchy `uiautomator` (bukan analisa screenshot).
Bukti visual: `docs/audit/shots/80–85*.png`.

## Ringkasan
| Area | Status |
|---|---|
| Navigasi (5 tab, back stack, deep entry) | LULUS |
| Kontrol di Home | LULUS |
| Form Daily Log (input & state) | LULUS |
| Kalender (ganti bulan, pilih tanggal) | LULUS (setelah 2 bug diperbaiki) |
| Penyimpanan hasil Save | GAGAL (tidak ada persistensi) |
| Prediksi siklus | GAGAL (angka salah & sumber data ganda) |
| Kontrol Settings (Export, Delete, Edit Cycle, Edit Profile, Notifications, Logout) | GAGAL / palsu |
| Isi Insights & Profil | GAGAL (hardcoded) |

---

## 1. Yang sudah diverifikasi bekerja

**Navigasi**
- Tap 5 tab → layar benar: Today, Calendar, Daily Log, Insights, Settings.
- Tab ganda cepat tidak membuat entri back stack duplikat (Calendar 2×, back → Home).
- Back dari Settings → Home; back dari Home → keluar ke launcher (perilaku wajar).
- Back dari Daily Log (dibuka lewat tab) → Home.
- Save dari Daily Log yang dibuka lewat kalender → kembali ke **Calendar** (bukan Home). Benar.
- State antar tab kini bertahan (mis. bulan kalender tidak reset saat pindah tab) setelah perbaikan VM scoping.

**Home**
- `Log period`, `Add details`, 4 chip feeling (Calm/Energetic/Tender/Tired) → membuka Daily Log.
- Ring siklus, "Day 11", fase, tip, disclaimer tampil.

**Kalender**
- Chevron prev/next mengubah bulan dan label ikut berubah (Nov → Dec → Jan → Dec).
- Tap tanggal → Daily Log untuk tanggal itu.
- A11y: tombol ikon punya `contentDescription` ("Previous month", "Next month", "Add a log").

**Daily Log**
- Mood (7 pilihan), gejala (8 toggle), flow (4), slider nyeri, energi (segmented), catatan teks — semua mengubah state.
- Catatan yang diketik tetap ada setelah memilih mood (state tidak hilang saat recomposition).
- Save & Cancel berfungsi sebagai navigasi; Cancel membuang perubahan.

**Tema**
- Dark mode toggle benar-benar mengganti tema (sebelumnya tidak).

---

## 2. Bug yang ditemukan & diperbaiki dalam audit ini

| # | Bug | Bukti | Perbaikan |
|---|---|---|---|
| 1 | Label bulan kalender tidak ikut berubah walau grid sudah berubah | Tap `next`: logika `nextMonth()` jalan (`2026-11` → `2026-12`), grid Desember, label tetap "November 2026" | Label dihitung dari `uiState.currentMonth` di body composition, bukan getter VM di dalam lambda `LazyColumn` item (item di-skip Compose) |
| 2 | State hilang / VM dibuat ulang tiap recomposition (`viewModel: XViewModel = XViewModel()`) | Tap `next` 2× berakhir balik ke November; bulan reset saat pindah tab | Tambah `androidx.lifecycle:lifecycle-viewmodel-compose`, semua layar pakai `viewModel()` (scoped ke NavBackStackEntry) |

| 3 | **Tanggal tidak diteruskan ke Daily Log** — tap tanggal 5 / 24 / 30 di kalender membuka log bertanggal "Thursday, November 19" (hari ini) | `onDateSelected = { navController.navigate(DailyTracking.route) }` membuang parameter tanggal; `CalendarViewModel.selectDate()` jadi dead code | Rute jadi `daily_tracking?date={date}`, argumen opsional, `DailyTrackingViewModel.setDate()`; rimba kalender meneruskan `date` |
| 4 | Eyebrow form selalu "Today" walau mencatat tanggal lampau/depan | Tap 5 Nov → tetap "TODAY" | Eyebrow dihitung: Today / Yesterday / Tomorrow / Backdated entry / Upcoming entry |
| 5 | **Double-tap Save mem-pop dua kali** (dari kalender langsung mendarat di Home) | Tap Save 2× cepat pada log dari kalender → Home, bukan Calendar | `popOnceFrom(baseRoute)`: hanya pop selama layar ini masih di atas |

File tersentuh: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `CalendarScreen.kt`, `CalendarViewModel.kt` (instrumentasi dihapus), 5 layar feature (VM scoping), `NavigationRoutes.kt`, `AthauraNavigation.kt`, `BottomNavigation.kt`, `DailyTrackingScreen.kt`, `DailyTrackingViewModel.kt`.

---

## 3. Bug fungsional yang MASIH ADA (belum diperbaiki)

### P0 — inti produk belum berfungsi
1. **Save tidak menyimpan apa pun.** `DailyTrackingViewModel.saveTracking()` hanya `// TODO: Save to repository` lalu set `isSaved`. Setelah Save (mood Happy dipilih) Home tetap "Track your mood to spot patterns" dan tidak ada data tersimpan. Semua input user hilang.
2. **Home & Kalender saling bertentangan (dua sumber data).**
   - Home: "Next period · Estimated **Nov 27**".
   - Kalender Desember: hari periode **7–11 Des**.
   - Penyebab: `DummyCycleCalculator` menghitung `lastPeriodStart + (cycleLength - daysSince)` = hari ini + 8; seharusnya `lastPeriodStart + cycleLength` (= 7 Des).
3. **Prediksi hari periode salah blok.** `isPredictedPeriodDay = cycleDay > cycleLength - 3` menandai **3 hari terakhir siklus** (4–6 Des) sebagai "prediksi", bukan awal siklus berikutnya. Hasil di layar: 4,5,6 (pink pucat) menempel tepat sebelum 7–11 (penuh) → 6 hari berturut menandai periode.
4. **Tidak ada input LMP / panjang siklus yang nyata.** `DummyCycleRepository` memakai `now.minusDays(10)`, 28 hari, 5 hari — konstanta. Tidak ada onboarding, jadi prediksi tak bisa benar untuk user.

### P1 — kontrol palsu (melanggar aturan "no dead buttons" di `athaura.md`)
5. **Edit Cycle Settings** bukan editor: setiap tap baris menambah `cycleLength` +1 (28 → 31 setelah 3 tap) dan hanya mengubah angka di kartu, tidak memengaruhi prediksi mana pun. Juga: field angka rata kanan seolah-olah bisa diketik, padahal tidak ada kursor/IME.
6. **Export Data** → tidak ada file, tidak ada toast, tidak ada izin. No-op senyap (diverifikasi: tidak ada berkas baru di `/sdcard/Download`).
7. **Delete Account** → tidak ada dialog konfirmasi, tidak ada aksi. No-op senyap pada aksi destruktif (paling berbahaya secara UX).
8. **Edit Profile** (`ProfileScreen` `/* TODO */`) → tidak melakukan apa pun.
9. **Save form kosong** langsung pop kembali tanpa pesan validasi apa pun (user tidak tahu apa yang kurang).

### P2 — setengah jadi
10. **Logout** → pindah ke Home, sesi/profil tidak berubah (masih "Sarah Johnson").
11. **Notifications toggle** → hanya state visual, tidak ada notifikasi/penjadwalan.
12. **`hasTracking` selalu false** di `CalendarCalculator` → kalender tidak akan pernah bisa menandai hari yang sudah di-log.
13. **Isi hardcoded**: Insights (28 hari, "Calm", Cramps+Fatigue), Profil ("Sarah Johnson", sarah@example.com, Member since May 2026, 6 cycles).

---

## 4. Matriks uji (ringkas)
| Uji | Hasil |
|---|---|
| 5 tab navigasi | PASS |
| Back stack (Settings→Home, Home→exit, Log→Home) | PASS |
| Save dari kalender → balik ke Calendar | PASS |
| Tab state retention | PASS (setelah fix) |
| Kalender prev/next + label | PASS (setelah fix) |
| Tap tanggal → Daily Log | PASS |
| Semua input form Daily Log | PASS |
| Catatan bertahan saat ganti mood | PASS |
| Save mempersist data | FAIL |
| Form kosong + Save | FAIL (tanpa validasi) |
| Next period konsisten Home vs Kalender | FAIL |
| Blok prediksi hari periode | FAIL |
| Edit Cycle Settings | FAIL (increment, bukan editor) |
| Export Data | FAIL (no-op) |
| Delete Account | FAIL (no-op) |
| Edit Profile | FAIL (TODO) |
| Logout | PARTIAL |
| Notifications | PARTIAL |
| Insights/Profil dari data nyata | FAIL (hardcoded) |

---

## 4b. Putaran 2 — hasil audit flow (setelah 5 perbaikan di atas)
Diuji ulang pada build terbaru, semua di emulator.

| Alur | Hasil |
|---|---|
| Tanggal spesifik: kalender 5 Nov / 12 Nov / 7 Des / 30 Des → header sesuai ("Thursday, November 5", "Monday, December 7", "Wednesday, December 30") | PASS |
| Eyebrow: 5 Nov → "BACKDATED ENTRY", 30 Des → "UPCOMING ENTRY", hari ini → "TODAY" | PASS |
| Save dari log bertanggal → kembali ke Calendar (bukan Home) | PASS |
| Back dari log bertanggal → Calendar; back dari log lewat tab/FAB → Home | PASS |
| Double-tap FAB dan double-tap tanggal kalender → hanya satu entri back stack | PASS |
| Double-tap Save → hanya satu pop | PASS (setelah fix #5) |
| Cancel membuang isian; buka ulang form kosong | PASS |
| Catatan yang diketik bertahan saat memilih mood/gejala | PASS |
| Pindah tab saat form terbuka → tab benar; back → Home | PASS |
| Bulan kalender bertahan setelah pindah tab | PASS |
| Tab Log/FAB tanpa tanggal → log hari ini | PASS |
| 5 tab, ganti bulan, tanpa crash/ANR | PASS |

Masih GAGAL pada putaran ini (sama seperti daftar P0/P1 di atas): Save tidak mempersist data, prediksi siklus salah, kontrol Settings palsu, isi Insights/Profil hardcoded. Tambahan temuan kecil: saat keyboard terbuka tombol Save tetap terjangkau (diverifikasi lewat tap pada build ini), dan rotasi tidak dapat diuji karena emulator tetap portrait.

## 4c. Putaran 3 — bug navigasi tab (dilaporkan pengguna, berhasil direproduksi)

**Gejala:** dari Home tekan **Log period** → masuk Daily Log → tekan **Home** di bottom nav → **tidak terjadi apa-apa** (layar tetap Daily Log). Varian lain: Daily Log → tab **Calendar** → tab **Home** → tetap di Calendar, lalu Home sempat memunculkan lagi Daily Log.

**Penyebab:** `navigateToTab` memakai `popUpTo(Home) { saveState = true }` + `restoreState = true` pada graph datar. Stack yang di-pop (termasuk layar detail Daily Log) disimpan pada id start destination, lalu `restoreState` memulihkannya kembali saat menekan Home — sehingga Home "mengembalikan" Daily Log/Calendar yang barusan ditinggalkan.

**Perbaikan (`AthauraNavigation.kt`)**
- Layar detail (Daily Log) tidak lagi disimpan sebagai state tab (`saveState = false` saat keluar dari detail).
- Tab **Home** tidak pernah memakai `restoreState` (di graph datar, restore milik Home justru membuka tab/detail terakhir).

**Verifikasi setelah perbaikan** (dump distabilkan dulu; lihat catatan di bawah)

| Dari | Today | Calendar | Log | Insights | Settings |
|---|---|---|---|---|---|
| Home | OK | OK | OK | OK | OK |
| Daily Log (via Log period) | **OK (sebelumnya gagal)** | OK | OK | OK | OK |
| Daily Log (via tanggal kalender) | OK | OK | OK | OK | OK |

- Back dari Daily Log → Home; back dari Home → keluar app (wajar).
- State bulan Calendar tetap bertahan saat pindah tab (Dec → Insights → Calendar = Dec).
- 0 crash/ANR.

Catatan metodologi: beberapa hasil "gagal" pada percobaan awal ternyata **dump `uiautomator` yang basi** (layar masih transisi), bukan bug app. Verifikasi ulang dengan dump ganda + jeda menunjukkan semua tab benar.

## 5. Rekomendasi urutan perbaikan
1. **Satu sumber kebenaran** `CycleRepository` + `CycleProfile` (LMP, panjang siklus, durasi periode) — Home/Calendar/Insights membaca objek yang sama. (~1 jam, tanpa Room)
2. **Perbaiki matematika siklus**: `nextPeriodDate` = LMP + cycleLength; prediksi = `cycleDay in 1..periodDuration && date > lmpEnd`; tangani tanggal sebelum LMP (tanggal lampau). Tambah unit test. (~1,5 jam)
3. **Persistensi**: DataStore untuk profil, Room untuk log harian → `hasTracking`, riwayat, dan Save benar-benar bekerja. (~3 jam)
4. **Onboarding LMP** (prasyarat prediksi akurat). (~2 jam)
5. **Bersihkan kontrol palsu**: implementasi atau ubah label jadi "Belum tersedia" (Export, Delete, Edit Profile, Notifications, Logout sesi). (~2 jam)
6. Opsional: satukan Insights dari data log, lalu sinkronkan `DESIGN.md` ke palet LunaFlow.

## Audit logika Home vs data nyata (26 Nov 2026)

Data uji: akun "coffee lover", last period 3 Nov 2026, cycle 28 hari, period 5 hari,
tanggal perangkat 26 Nov 2026.

| Nilai di layar | Hitungan manual | Cocok |
|---|---|---|
| DAY 24 | 3 Nov = hari 1, 26 Nov = hari 24 | ya |
| Tahap "Luteal" | luteal = hari 16..28 | ya |
| "Day 9 of 13" | 24 − 16 + 1 = 9, panjang luteal 13 | ya |
| "ends 30 Nov" | 3 Nov + 27 hari | ya |
| Next period "Estimated Dec 1" | 3 Nov + 28 | ya |
| "1 of 7 days logged" | satu entri (26 Nov) dalam jendela 20–26 Nov | ya |

### Tiga bug yang ditemukan lewat tes baru

`CycleStateCalculator` lolos semua tes lama karena semuanya memakai data yang wajar. Tiga kasus
tepi membuatnya salah atau mati:

1. **Baseline di masa depan** → `daysSince` negatif → `DAY -9` tampil di cincin. Sekarang di-clamp
   ke 0 sehingga menjadi hari 1. (Tidak bisa dibuat lewat UI karena pemilih tanggal menonaktifkan
   tanggal mendatang, tapi bisa datang dari data cloud hasil sinkron perangkat lain.)
2. **`averageCycleLength = 0`** → modulo nol → `ArithmeticException`, layar Today mati. Sekarang
   panjang siklus di-clamp ke 10..120.
3. **Baseline sangat lama + siklus panjang** → loop "maksimal 24 siklus" berhenti sebelum tanggalnya
   lewat, sehingga "next period" bisa jatuh di masa lalu. Sekarang dihitung aritmetika
   (`(daysSince / length + 1) * length`), tanpa batas loop.

Tes: 32 total, 0 gagal (`CycleStateCalculatorTest` +3 kasus tepi).
