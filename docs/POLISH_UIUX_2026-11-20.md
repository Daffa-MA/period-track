# UI/UX Polish — 2026-11-20

## Referensi inspirasi
Mobbin **tidak tersedia sebagai MCP** di sesi ini: `~/.free-pi/agent/mcp.json` hanya berisi server `figma`, dan tools-nya pun belum ter-load. Inspirasi diambil lewat pencarian web ke halaman Mobbin (Flo cycle day view, Fitbit cycle summary, Oura cycle insights setup, Ultrahuman period logging flow) — pola yang dipakai: ring + angka siklus sebagai hero, ringkasan statistik berbentuk tile, dan empty state yang menjelaskan apa yang kurang.

## Perubahan

### 1. Insights: dari angka palsu → data nyata
- `InsightsViewModel` sekarang menghitung dari `LocalTrackingStore`: hari tercatat, hari dengan flow, mood terbanyak (+hitungan), gejala terbanyak (+frekuensi), rata-rata energi dan nyeri.
- Empty state jujur ("Nothing to analyse yet" + CTA "Log your day") saat belum ada catatan; tidak ada lagi "6 cycles tracked" yang bertentangan dengan "Track for 3+ cycles".
- Baseline ("Cycle length 28 days") diberi label eksplisit berasal dari setelan, bukan hasil pengukuran.
- Layout: 4 stat tile 2×2, kartu pola mood/gejala, kartu baseline, bottom padding cukup sehingga tidak terpotong bottom nav.

### 2. Home: mengisi ruang mati + hierarki
- Kartu **THIS WEEK** (baru): 7 titik hari, hari yang tercatat diisi rose, hari ini bergaris plum, teks "x of 7 days logged". Mengisi ruang kosong dengan data nyata, bukan dekorasi.
- Ikon daun kanan atas kini benar-benar tombol → membuka Settings (`contentDescription = "Profile and settings"`), tidak lagi dekorasi mati.
- "DAY 11" dikelompokkan ulang (label kecil + angka besar sejajar), ring diperkecil 132dp → 108dp agar tidak mendominasi.
- Ritme vertikal diseragamkan (12–14dp antar item), padding bawah dikurangi sehingga celah sebelum bottom nav hilang.

### 3. Settings: kontrol palsu diganti nyata
- Profil palsu ("Sarah Johnson / sarah@example.com / Member since May 2026") dihapus. Sekarang: inisial + nama (default "Guest"), "N days logged on this device", "Tracking since <tanggal nyata>", "Storage: On this device only".
- Ikon pensil → dialog ganti nama (benar-benar mengubah nama di app).
- "Edit Cycle Settings" yang dulu hanya menambah 1 hari → dialog stepper (cycle 21–40, period 1–10). Nilai disimpan di `LocalProfileStore` dan **semua layar langsung ikut**: Home menampilkan "typical 31-day cycle", Calendar & Insights memakai baseline baru.
- "Export Data" kini benar-benar menulis CSV ke `Android/data/com.athaura.app/files/exports/athaura-log-<tanggal>.csv` lalu menampilkan path di snackbar. Dicek isinya: `date,mood,flow,pain,energy,symptoms,notes`.
- "Delete Account" → "Delete all logs" dengan `AlertDialog` + snackbar "Local logs deleted"; menghapus data & mengembalikan profil ke Guest.
- Switch Notifications dihapus (tidak ada implementasi notifikasi = kontrol bohong). Tombol Logout dihapus (belum ada akun).

### 4. Design token dua tema
- `ui/theme/Pastels.kt`: `AthauraPastels` (light + dark) untuk permukaan pastel, border, dan tinta teks; disediakan lewat `CompositionLocal` di `AthauraTheme`.
- Semua layar & komponen memakai `Palette.*` (roseFaint, surfaceLavender, ink, inkMuted, …) sehingga dark mode tidak lagi menampilkan blok krem terang dengan teks gelap.
- Status bar & navigation bar icon mengikuti tema (`WindowCompat` `isAppearanceLightStatusBars`), tidak lagi hitam di atas latar gelap.

## Verifikasi (emulator, bukan analisis statis)
| Cek | Hasil |
|---|---|
| Home light & dark | teks terbaca, hanya CTA rose yang tetap vivid (disengaja) — `shots/150,151,152` |
| THIS WEEK | "1 of 7 days logged", hari ini bergaris plum — `shots/132` |
| Insights kosong | empty state + baseline berlabel — `shots/131` |
| Insights berisi data | "Based on 1 logged day", tile 1 / 0 / 3 / 5 / 0 / 10 — `shots/141` |
| Set cycle 31 | Home langsung "typical 31-day cycle" |
| Export CSV | file 72 byte terbentuk, isi benar |
| Ganti nama | "Ayu" tampil di header + inisial "A" |
| Delete all logs | dialog → snackbar → profil balik "Guest" |
| Nav 5 tab bolak-balik | OK, 0 crash |

## Masih terbuka
- Data masih **in-memory**: restart app mengosongkan log (persistence DataStore/Room belum dikerjakan).
- Baseline siklus belum persisten; `lastPeriodStartDate` masih `now - 10 days` (onboarding LMP belum ada).
- Kalender: belum ada legenda warna (haid/subur/ovulasi/prediksi).
- Mode gelap: CTA rose tetap terang (pilihan brand), belum ada varian rose yang lebih dalam untuk dark.

## 5. Daily Log — desain ulang (revisi kedua hari ini)
Masalah awal: header 3 baris berjarak renggang, chip mood 3+4 dengan ruang kosong di kanan, tidak ada info "pilih satu/pilih semua", label nyeri "Current: 0" dobel dengan "None/Severe", dan tidak ada jarak bawah cukup.

Perubahan:
- Header jadi satu baris: judul "Daily Log" + tanggal, dengan pill relatif (TODAY/YESTERDAY/BACKDATED…) di kanan.
- Setiap seksi memakai `LogSection`: judul di kiri, helper kecil di kanan ("Pick one", "Select any", "0 – 10", "1 – 5", "Optional").
- Chip mood 4 per baris, gejala 2 per baris, memakai `weight` + spacer → tiap baris mengisi lebar penuh, tidak ada baris "gantung" satu chip.
- Nyeri: kata sifat (No pain/Mild/Moderate/Strong/Severe) di kiri, angka besar di kanan, slider dengan track hairline; label endpoint dobel dihapus.
- Notes: tanpa garis indikator, sudut membulat, placeholder lebih manusiawi.
- Tombol "Save log" + "Cancel", padding bawah `xxl + md` supaya tidak menempel bottom nav.
- Selected state jelas: mood/gejala `#F3EFFA` + border lavender + teks semibold; flow `#FBE7EA` (diverifikasi lewat probe piksel).

Verifikasi: `shots/170–175`, Save → snackbar "Tersimpan" → Home "1 of 7 days logged" → Insights "Based on 1 logged day", 0 crash.

## 6. Calendar + legenda (revisi ketiga)
**Bug logika yang ditemukan & diperbaiki**
- `CalendarCalculator` menandai `isPeriodDay` untuk semua siklus (termasuk masa depan) → tanggal 10–14 tampil solid rose padahal pengguna belum pernah mencatat flow. Sekarang: solid rose **hanya** untuk tanggal yang benar-benar punya flow tercatat (`LocalTrackingStore.periodDates()`), sisanya `isPredictedPeriodDay`.
- `CalendarViewModel` menyimpan `cycleData` sekali saat konstruksi → perubahan baseline di Settings tidak pernah sampai ke kalender. Sekarang dibaca ulang di `loadMonth()`, dan `loadMonth` ikut jalan saat profil berubah.

**Desain**
- Kartu ringkasan "Next period" (tanggal + "in 8 days · day 11 of cycle" + tombol Log).
- Month switcher + grid + legenda dalam **satu kartu**; pill "Back to this month" muncul bila bukan bulan berjalan.
- Legenda 5 item dalam 2 baris (`Logged flow`, `Predicted`, `Fertile`, `Ovulation`, `Today ring`) + satu baris catatan: "Solid rose = logged flow · dot = any saved entry".
- Swatch "Today ring" kini memperlihatkan outline di atas isian (sesuai tampilan di grid). Kartu penjelas terpisah dihapus karena menduplikasi legenda.
- Kartu ringkasan bulan: Days logged / Period days / Fertile window / Ovulation + catatan bahwa prediksi bergeser.
- Token baru `roseSolid` + `onRoseSolid` (light = `#B24F66`, dark = `#B24F66`) → teks putih di tanggal haid tetap 5.0:1 di kedua tema.

**Verifikasi** (`shots/183–196`)
- Sebelum log flow: 10–14 pale pink (predicted), tidak ada solid rose, ringkasan "None logged".
- Setelah log flow 20 Nov: tanggal 20 solid `#B24F66` + teks putih 5.0:1, ringkasan "1 day", dot putih muncul.
- Dark mode: bg `#1D171B`, sel `#3B2A2F` (prediksi) / `#25301F` (subur) / `#B24F66` (flow) / `#302939` (ovulasi); label legenda 7.5–8.2:1.
- Tap tanggal 25 → Daily Log "Wednesday, November 25" dengan pill **UPCOMING**.
- Bulan sebelumnya → "October 2026" + pill "Back to this month" berfungsi.
- 0 crash.

## 7. Motion (animasi)
Sebelumnya aplikasi hampir tanpa gerak: pindah tab instan, ring melompat, chip langsung berubah, bulan berganti tanpa transisi.

**Token baru (`core/animation/AnimationSpecs.kt` → objek `Motion`)**: `TabMs 220`, `DetailMs 300`, `ChipMs 180`, `RingMs 900`, `NumberMs 550`, easing `FastOutSlowInEasing`.

| Area | Gerak yang dipasang |
|---|---|
| Navigasi tab | `NavHost` enter/exit = fade 220ms; tidak ada slide horizontal pada tab (menghindari "carousel" palsu di graph datar) |
| Daily Log (detail) | masuk naik dari bawah (`slideInVertically` 1/14 layar + fade 300ms), keluar turun — terasa seperti sheet |
| CycleRing | sweep arc dianimasikan (`animateFloatAsState` 900ms) + scale masuk 0.92 → 1 |
| Chip mood/gejala | background, border, dan teks dianimasikan 180ms + scale spring (0.97 → 1) saat dipilih |
| Chip flow | warna baris beranimasi 180ms |
| Kalender | pergantian bulan pakai `AnimatedContent` + slide/fade 220ms, arah mengikuti maju/mundur |
| Stat tile Insights | angka menghitung naik 550ms (mis. 0 → 3) |
| Titik "This week" di Home | warna isian & teks beranimasi 180ms saat hari tercatat |
| Snackbar | animasi bawaan Material 3 |

**Aksesibilitas**: Compose memakai `MotionDurationScale` sistem, jadi *Settings → Remove animations* (animator duration scale 0) otomatis membuat semua transisi instan. Diuji: scale 0 → 5 tab bolak-balik tanpa crash, alur simpan tetap benar.

**Verifikasi gerak** (bukan asumsi): animator scale dinaikkan ke 10× lalu Screenshot diambil di tengah transisi tab. Luminansi rata-rata area kartu: Home `187.7` → mid-frame `246.1` → settled `250.1`, artinya frame tengah benar-benar setengah-opacity (fade berjalan), bukan lompatan instan. Scale dikembalikan ke 1 setelah uji. Bukti: `docs/audit/shots/ani-*.png`, `200-home-motion.png`, `201-cal-anim-settled.png`.

## 8. Animasi tombol Log (bottom nav)
**Referensi yang dipakai** (dicek lewat web search, bukan asumsi):
- M3 Expressive *motion physics* (m3.material.io/styles/motion) — gerak berbasis spring, bukan durasi/easing tetap; "expressive" memberi sedikit overshoot pada momen penting.
- "M3 expanding FAB menu" (designlounge.live/p/m3-fab-menu) — plus berputar **45°** saat ditekan, masuk dengan kurva *emphasized* `cubic-bezier(.2,0,0,1)`, keluar lebih cepat (220ms).
- PR animasi bottom nav Shopsynk — tombol plus: scale menurun saat tekan (peak 1.2 saat muncul), feedback taktil, menghormati *reduced motion*.
- Pola "raised center action button" pada bottom navigation (webdevsnippets.com).

**Yang dipakai di ATHAURA** (`core/navigation/BottomNavigation.kt`):
| Detail | Nilai |
|---|---|
| Tekan | `scale 0.90` spring tanpa bounce (stiffness Medium), lepas → overshoot ringan (`MediumBouncy`/`MediumLow`) |
| Ikon plus | berputar ke **45°** selama ditekan, lalu kembali saat dilepas (spring) |
| Halo/denyut | satu lingkaran rose yang membesar 1.0 → 2.15× dan memudar, 460ms, dimulai ulang dari 0 setiap tap |
| Getar | `HapticFeedbackType.TextHandleMove` setiap tap |
| Warna | isian tombol beranimasi 180ms (`rose` → `roseInk` saat selected); tint & pill item nav lain ikut beranimasi |

**Yang TIDAK dipakai**: fan-out quick-action menu (seperti referensi FAB menu) — karena tombol Log di sini membuka **satu layar** Daily Log, bukan menu. Plus yang berubah permanen jadi "×" juga sengaja dihindari: tap-nya bernavigasi, bukan menutup, jadi ikon harus kembali ke "+" setelah dilepas.

**Bonus perbaikan**: tap Log saat sudah di layar Daily Log kini tidak menumpuk layar baru (`openLog()` dengan guard + `launchSingleTop`).

**Verifikasi terukur** (emulator, animator scale 10× untuk memperlambat frame):
- Press menyusut: bbox rose tombol **108×108 px → 96×96 px** (= rasio 0.89, sesuai target 0.90).
- Rotasi ikon terbukti dari orientasi arm putih: saat diam arm **vertikal** (8 sampel putih, 0 diagonal); saat ditekan arm vertikal **hilang** dan muncul arm **diagonal** (0 vertikal, 3 & 4 diagonal) → plus benar-benar jadi "×".
- Halo terkonfirmasi visual pada frame slow-mo (`210-log-pulse-slow2.png`).
- Regresi: 5 tab bolak-balik, simpan log, tap Log dua kali + Back → kembali ke Home (tidak ada layar ganda), 0 crash.

## 9. Staggered entrance (Home) + bubble pada tombol Log
### 9.1 Kartu Home masuk berurutan
`core/components/StaggeredEntrance.kt` → `StaggerIn(index)`: `MutableTransitionState` + `LaunchedEffect` dengan `delay(index × Motion.StaggerMs)` (55ms), lalu fade 280ms + naik `1/8` tinggi item. Dipasang pada 8 blok Home: header → hero ring → tombol Log period → kartu fase → strip minggu → Today's feelings → tip → disclaimer. Karena tiap blok `remember` sendiri, saat balik ke tab Home dari tab lain urutan itu terulang (Home memang tidak menyimpan state).

### 9.2 Bubble pada tombol Log
Empat gelembung kecil (6–11dp) naik dari tombol sambil memudar, stagger 0/80/150/230ms, durasi 700–820ms, geser samping ±18dp, alpha puncak 0.95 → 0. Dipasang **di belakang** FAB dan halo supaya terlihat keluar dari balik tombol, bukan melayang di atas ikon.

### 9.3 Bug yang ketemu saat verifikasi (penting)
Versi pertama bubble hampir tak terlihat. Penyebabnya bukan selera: `graphicsLayer { translationY = ... }` memakai **piksel**, sedangkan nilai spec ditulis dalam **dp** — jadi gelembung hanya naik ~52px (±17dp) dan seluruhnya masih tertutup tombol 44dp. Diperbaiki dengan konversi `LocalDensity` + tipe `Dp` pada spec. Bandingkan: sebelum perbaikan, piksel rose mentok di `y 2544–2559` (masih di dalam tombol); sesudahnya `y 2383–2559` (naik ~226px di atas pusat tombol).

### 9.4 Verifikasi
- **Stagger**: `StaggerMs` dinaikkan sementara ke 700ms lalu frame ditangkap berurutan; alpha blok (dinormalisasi ke frame akhir) = header `0.46` pada frame 1, sedangkan blok fase/minggu masih `≈0` sampai frame 3 → urutan atas-ke-bawah terbukti, bukan animasi serentak. Konstanta dikembalikan ke 55ms.
- **Bubble**: 4 gelembung terpisah terlihat dan mengapung naik (dikonfirmasi visual pada `shots/226-bubbles-b.png`).
- Regresi: 5 tab, simpan log, cancel, double-tap Log, animator scale 0 (reduce motion) → 0 crash.

## 10. Kartu "Your phase" di Home
Sebelumnya: satu ikon daun untuk semua fase, tanpa info posisi hari, dan fase dihitung dari angka mati (`1..5 menstruasi, 6..11 folikular, 12..16 ovulasi`) yang mengabaikan panjang siklus & durasi haid di Settings.

**Domain baru** (`domain/usecase/CyclePhaseCalculator.kt`):
- `ovulationDay(cycleLength) = cycleLength − 14` (model buku teks: ovulasi 14 hari sebelum haid berikutnya). Sebelumnya `cycleLength/2` di-clamp 12–16, jadi siklus 35 hari salah (16, seharusnya 21).
- Empat rentang fase berurutan tanpa tumpang tindih, dihitung dari `periodDuration` pengguna: menstruasi `1..p`, folikular `p+1..ov−2`, ovulasi `ov−1..ov+1`, luteal `ov+2..panjang`.
- `PhaseInfo(phase, dayInPhase, totalDays, endsOn)` + `progress`/`daysLeft`.
- `DummyCycleCalculator` dan `CalendarCalculator` kini memakai rumus ovulasi yang sama, jadi kartu fase dan kalender tidak bisa lagi berbeda pendapat.

**Kartu** (`HomeScreen.kt`):
| Fase | Ikon (Iconoir) | Warna tile/teks |
|---|---|---|
| Menstruation | droplet | `surfacePink` / `roseInk` |
| Follicular | leaf | `sageSoft` / `sageInk` |
| Ovulation | sun-light (baru, diunduh & dikonversi) | `amberSoft` / `amberInk` (token baru, light + dark) |
| Luteal | half-moon | `surfaceLavender` / `lavenderInk` |

Tambahan: eyebrow jadi "Your phase · estimated" (jujur bahwa `lastPeriodStartDate` masih dummy), baris "Day 6 of 7" di kiri dan "ends 21 Nov" di kanan, plus progress bar 4dp selebar kartu. Tile ikon 86 → 76dp agar tidak mendominasi.

**Verifikasi 4 fase** (dummy `lastPeriodStartDate` digeser sementara, lalu build + screenshot, sumber dikembalikan):
| Geseran | Fase tampil | Baris hari |
|---|---|---|
| −2 hari | Menstruation | Day 3 of 5 |
| −10 hari (default) | Follicular | Day 6 of 7 |
| −13 hari | Ovulation | Day 2 of 3 |
| −20 hari | Luteal | Day 6 of 13 |

Ikon diperiksa visual: ovulasi = matahari di tile kuning (`230-phase-ovulation.png`), luteal = bulan sabit di tile lavender (`230-phase-luteal.png`), folikular = daun di tile sage. Dark mode juga diperiksa (`233-home-dark.png`, `235-home-phase-final.png` untuk light).

**Tes unit** (`app/src/test/java/com/athaura/app/CyclePhaseCalculatorTest.kt`, 7 tes, `./gradlew testDebugUnitTest` hijau): rumus ovulasi, fase menutup 1..panjang tanpa tumpang tindih untuk siklus 21/24/28/33/40 × haid 3/5/7, hari pertama & terakhir, hari ovulasi = hari ke-2 fase ovulasi, `progress` selalu 0..1. Satu tes gagal dulu karena clamp lama memberi ovulasi hari 8 pada siklus 21 hari → clamp diperbaiki jadi `coerceIn(6, length−6)`.

## 11. Daily Log — detail kecil supaya terasa hidup
Audit layar ini menemukan tiga masalah nyata di luar soal selera: **tidak ada jalan keluar di atas** (Cancel hanya di dasar form panjang), **save kosong tetap tersimpan** (pain 0 / energy 3 default dianggap data), dan **membuka Log lagi menampilkan form kosong** sehingga entri hari itu bisa tertimpa tanpa sadar.

**Perbaikan UX**
| Detail | Sebelum | Sesudah |
|---|---|---|
| Keluar | hanya tombol Cancel di bawah | tombol bulat **back** di kiri header (Cancel tetap ada) |
| Orientasi | tidak ada | strip **"2 of 6 details added"** + 6 segmen yang menyala/berdenyut saat terisi |
| Penanda bagian | tidak ada | **dot 7dp** per judul bagian: abu (kosong) → sage (terisi) |
| Helper dinamis | teks statis | menampilkan nilai: "Calm", "2 selected", "Moderate", "6 / 5", "18 / 280" |
| Chip terpilih | hanya warna | **ikon centang** muncul dengan fade+scale, plus haptic tiap tap |
| Pain | kata + angka | **pill keparahan berwarna** (sage → butter → rose) yang beranimasi, angka beranimasi, label ujung "Barely there / Worst", tick slider ikut warna palet |
| Energy | selalu tampak "Moderate" walau belum disentuh | skala kosong + "Not set" sampai disentuh |
| Notes | tanpa batas | counter **n / 280**, field berubah warna lavender saat fokus |
| CTA | "Save log" | **"Save log"** untuk entri baru, **"Update log"** kalau hari itu sudah punya entri; nonaktif + "Add at least one detail to save" bila kosong |
| Header | "TODAY" pill | pill + label kecil **"Saved entry"** saat membuka entri tersimpan |
| Keyboard | menutupi field | `imePadding()` di NavHost; field catatan naik dari y≈1741 → 1324 saat keyboard terbuka |
| Copy jujur | "Autosaves to this device" (padahal tidak) | "Private to this device" |

Ditambah `StaggerIn` per bagian (0–8) supaya form tersusun dari atas ke bawah, konsisten dengan Home.

**Verifikasi terukur**: "2 of 6 details added" muncul setelah 2 pilihan; helper gejala berubah jadi "2 selected"; gambar 246/251/252/257/259 untuk empty, terisi, dan state "Saved entry/Update log"; dark mode diperiksa (258). Regresi: simpan → balik ke Home → buka lagi menampilkan entri tersimpan → "Update log"; tombol Save nonaktif saat form kosong; 0 crash. Catatan: data masih in-memory, jadi setelah app di-restart entri hilang — itu bagian persistensi, bukan bug layar ini.

## 12. Persistensi (DataStore) + tanggal HPHT yang benar
Sampai sini semua data hidup hanya di memori: restart aplikasi = profil, log, dan setelan hilang. Sekarang tersimpan di disk.

**DataStore** (`data/local/Persistence.kt`, sudah ada dependensi `datastore-preferences`):
- Key tersimpan: nama profil, panjang siklus, durasi haid, **tanggal hari pertama haid terakhir** (epoch day), seluruh log harian (JSON), dan preferensi dark mode.
- `hydrate()` dijalankan **sebelum frame pertama** (`runBlocking` di `MainActivity`) supaya tidak ada kedipan data kosong; `startAutoSave()` menulis balik dengan debounce 250ms setiap profil/log berubah.
- `LocalTrackingStore.replaceAll()` dan `LocalProfileStore.replace()` untuk memuat kondisi awal; `ThemeController.changes` menangkap preferensi tema (termasuk "ikuti sistem" sebagai `null`).

**Tanggal HPHT jadi nyata** — dummy `now − 10` hanya dipakai bila pengguna **belum** mengisi:
- Settings → Cycle baseline → baris **"Last period started"** (nilai atau "Not set" + penjelasan) → dialog **M3 DatePicker**, tanggal masa depan tidak bisa dipilih (akan membuat matematika siklus bohong).
- `DummyCycleRepository` memakai `profile.lastPeriodStart` bila ada.
- Home menampilkan kartu **"Set your last period"** selama tanggal belum diisi, dan kartu itu hilang setelah diisi — daripada menyajikan fase sebagai fakta dari tanggal karangan.

**Verifikasi**
| Uji | Hasil |
|---|---|
| Isi log → force-stop → start ulang | "1 of 7 days logged", buka Log: "Saved entry", "2 of 6 details added", mood Calm |
| Set HPHT 20 Nov → restart | tetap "20 Nov 2026", fase "Menstruation · Day 1 of 5" |
| Dark mode → restart | latar tetap gelap (`(30,24,27)`) |
| `pm clear` (data kosong) | kartu "Set your last period" muncul; setelah diisi hilang dan fase berubah jadi Menstruation Day 1 of 5 |
| Regresi | 5 tab, kalender, insights, profil → 0 crash; `testDebugUnitTest` hijau |

Catatan: `runBlocking` untuk hydrate hanya membaca satu file preferensi kecil; kalau nanti tumbuh (Room), pindahkan ke splash/loading state.

## 13. Login / Register (akun lokal, gate aplikasi)

**Catatan aturan:** `athaura.md` baris 870 menulis "hindari membuat ui login/register (bisa dilakukan setelah semua fungsi fitur disetujui)". Permintaan eksplisit pemilik proyek (giliran ini) dianggap sebagai persetujuan itu. Yang **tidak** dikerjakan: backend, Firebase, API server — sesuai baris 64 dan G6.

**Arsitektur**
- `data/auth/LocalAuthRepository.kt` — interface `AuthRepository` + implementasi lokal satu-akun-per-device. Saat backend disetujui, cukup ganti implementasi; layar tidak perlu diubah.
- `domain/usecase/PasswordHasher.kt` — PBKDF2-HMAC-SHA256, **120.000 iterasi**, salt acak 16 byte per akun, format `pbkdf2-sha256$iter$salt$hash` (self-describing agar cost bisa dinaikkan nanti), perbandingan constant-time (`MessageDigest.isEqual`).
- Penyimpanan: DataStore yang sama dengan profil. Key: `account_email`, `account_name`, `account_password_hash`, `account_created_epoch_day`, `account_signed_in`.
- `AthauraApp.kt` — satu gate: `session == null` → `AuthFlow`, selain itu → `AthauraNavigation`. Tidak ada bottom navigation di alur auth.
- Sesi dipulihkan sebelum frame pertama (`LocalAuthRepository.restore()` di `MainActivity`) sehingga tidak ada kedipan welcome screen.

**Layar**: Welcome (hero + CTA + catatan privasi), Register (nama, email, password, konfirmasi), Login (email, password, show/hide, "Forgot password?"), Forgot Password (jujur: tidak ada email reset), plus kartu **Account** di Settings (email + Log out).

**Validasi**: nama ≥ 2 karakter, email pola `x@y.zz`, password ≥ 8 dengan huruf + angka, konfirmasi harus sama. Error tampil per-field, berubah saat mengetik, dan CTA tetap aktif supaya pengguna kosong mendapat pesan, bukan tombol mati.

**Copy yang jujur**
- "This account lives on this phone. No server, no sync — yet."
- Forgot password: "There is no reset email" + "Only a hash is stored. Not even the app can read the original password." + aksi "Delete account on this phone" (bukan klaim pemulihan).
- Daftar kedua di device yang sama ditolak: "This device already has an account. Log in instead."

**Bug yang ditemukan & diperbaiki selama verifikasi**
| Bug | Bukti | Perbaikan |
|---|---|---|
| Greeting selalu "Good Evening" | `LocalDate.now().atStartOfDay().hour` selalu 0 | pakai `LocalTime.now().hour` |
| Nama hasil registrasi tidak pernah muncul di Home | `getGreeting()` tak membaca profil | "Good morning, Kazu" |
| Latar auth putih `#FAFAFA`, bukan krem | probe piksel (250,250,250) | `background(MaterialTheme.colorScheme.background)` |
| Jarak teks→tombol 248dp | bbox body 1352 vs CTA 2095, ada `weight(1f)` di kolom non-scroll | hero + konten di `BoxWithConstraints`, scroll, brand dipin di atas |
| Tombol CTA mati saat form kosong, tanpa pesan | tap tidak menghasilkan apa pun | `canSubmit` hanya menahan saat loading; validasi saat tap |
| Border field kontras 1.18:1 | sampling piksel (238,229,227) | token `fieldBorder` solid, terukur **3.41:1** |
| Password terbawa antar layar Login↔Register | form register terisi password login | `goTo()` mengosongkan password + confirm |
| Placeholder = teks error ("At least 8 characters") | ambigu saat error muncul | placeholder "8+ characters, letters and numbers" |
| Tombol "Create a new account" disabled tanpa alasan | dead control | diganti "Forgot your password? Get help" |

**Verifikasi di emulator (semua dijalankan nyata)**
| Uji | Hasil |
|---|---|
| Submit form kosong | "Use at least 2 characters." + "That email does not look right." |
| Daftar Kazu / kazu@example.com | masuk ke Home, greeting "Good morning, Kazu" |
| Restart aplikasi | tetap di Home (sesi tersimpan) |
| Log out dari Settings | kembali ke Welcome, CTA jadi "Log in" |
| Login password salah | "Email or password is incorrect." |
| Login password benar | masuk Home |
| Daftar akun kedua | "This device already has an account. Log in instead." |
| Isi file DataStore | password plaintext **tidak ada**; tersimpan `pbkdf2-sha256$120000$…` |
| Dark mode | form terbaca, border tetap jelas (`281-register-dark.png`) |
| Regresi | 5 tab + simpan log ("1 of 7 days logged"), 0 crash, `testDebugUnitTest` hijau |

**Belum dikerjakan (disengaja)**: onboarding LMP otomatis setelah register (kartu "Set your last period" di Home + Settings DatePicker sudah jadi jalurnya), rate limiting percobaan login, biometrik, dan enkripsi DataStore. Semua butuh keputusan produk dulu.

## 14. Onboarding dua langkah setelah daftar

Sebelumnya pengguna baru mendarat di Home dengan tanggal karangan (`now − 10`). Sekarang gate aplikasi punya tiga keadaan:

```
session == null                                        -> AuthFlow
session != null && lastPeriodStart == null && !skipped -> OnboardingFlow
selain itu                                             -> AthauraNavigation
```

**Langkah 1 — tanggal.** "When did your last period start?" dengan kartu tanggal + M3 `DatePickerDialog` (tanggal masa depan tidak bisa dipilih). Setelah memilih, muncul konfirmasi manusiawi: "4 days ago." / "That was today — cycle day 1." Tombol Continue mati sampai tanggal dipilih (dengan catatan di bawah menjelaskan alasannya, bukan tombol bisu).

**Langkah 2 — ritme.** Stepper cycle length 21–40 dan period length 1–10, plus preview yang dihitung `CyclePhaseCalculator`: "Estimated next period: 15 Dec. Ovulation around 1 Dec." Angka berubah langsung saat stepper ditekan (terverifikasi: 28 → 29 hari menggeser estimasi 14 Dec → 15 Dec).

**Boleh dilewati.** "Skip for now" menyimpan `onboarding_skipped=true` di DataStore, jadi tidak muncul lagi tiap buka aplikasi; kartu "Set your last period" di Home tetap jadi pengingat permanen.

**Dua bug berat yang ditemukan saat verifikasi (dan diperbaiki)**
1. **Aplikasi crash total setelah `pm clear`** — `java.lang.ClassNotFoundException: com.athaura.app.AthauraApp`. Penyebabnya saya sendiri: file `AthauraApp.kt` berisi class `Application` (dirujuk `AndroidManifest`), dan saya menimpanya dengan composable bernama sama. Perbaikan: `AthauraApp.kt` kembali berisi `class AthauraApp : Application()`, gate dipindah ke `AthauraRoot.kt`, dan `MainActivity` memanggil `AthauraRoot()`. Bukti crash tersimpan di `logcat -b crash`; setelah perbaikan 0 crash.
2. **`Persistence.startAutoSave()` hilang dari `MainActivity`** — akibat patch sebelumnya. Semua data (profil + log) berhenti ditulis tanpa error apa pun, sehingga onboarding muncul lagi setiap restart. Ketahuan dari isi file DataStore yang hanya berisi key akun. Setelah dikembalikan, key `profile_name`, `last_period_start_epoch_day`, `cycle_length` ada dan greeting "Good morning, Kazu" bertahan setelah restart.

**Verifikasi**
| Uji | Hasil |
|---|---|
| Daftar → onboarding step 1 muncul | ya |
| Continue sebelum pilih tanggal | tidak berpindah (dan alasannya tertulis) |
| Pilih 16 Nov → Save | "Monday, 16 November 2026" + "4 days ago." |
| Continue → step 2 | "Estimated next period: 14 Dec. Ovulation around 30 Nov." |
| Tekan + (28→29) | "29 days", estimasi 15 Dec / 1 Dec |
| Start tracking | Home: Menstruation, "Day 5 of 5", kartu setup hilang |
| Restart | langsung Home, onboarding tidak muncul lagi |
| Alur skip (data dikosongkan) | Skip → Home + kartu pengingat; restart tidak menampilkan onboarding |
| Simpan log | "1 of 7 days logged" |
| Regresi | `testDebugUnitTest` hijau, 0 crash |
