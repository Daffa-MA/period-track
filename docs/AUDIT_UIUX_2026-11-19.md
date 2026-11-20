# ATHAURA — UI/UX Audit (Emulator-Verified)

**Tanggal:** 2026-11-19
**Metode:** Emulator nyata via ADB (bukan analisis screenshot statis)
**Device:** `emulator-5554`, Pixel 9 Pro, 1280x2856 px @ 480dpi (= 426x952 dp)
**Build:** `app-debug.apk` (19.9 MB, terbaru dari seluruh source)
**Bukti:** `docs/audit/shots/*.png` + `docs/audit/shots/*.xml` (uiautomator bounds)

> Catatan: Android Studio MCP tidak tersedia di sesi ini. Emulator diakses
> langsung lewat `adb` (install, launch, tap, screencap, uiautomator dump,
> pixel sampling). Hasilnya setara dan terukur, bukan estimasi visual.

---

## 1. Ringkasan

| Severity | Jumlah | Inti masalah |
|---|---|---|
| P0 Blocker | 1 | Bottom navigation merender di ATAS layar dan menutupi konten |
| P1 High | 4 | Dead buttons, kontras teks gagal WCAG, font tidak sesuai spec, data insights menyesatkan |
| P2 Medium | 4 | Ritme spacing tidak konsisten, logika prediksi kalender salah, badge redundan, indikator "today" hilang |
| PASS | 5 | Tap target 48dp, tidak ada clipping di font scale 1.3x, dark theme jalan, tidak ada crash, navigasi berfungsi |

**Kesimpulan:** laporan sebelumnya menyebut masalah utama "header terpotong,
tambah padding 32dp". Itu **salah diagnosis**. Header hilang karena bug layout
struktural: `NavHost` dan `BottomNavigationBar` di-compose tanpa container
(`Scaffold`/`Column`), sehingga keduanya diletakkan di titik (0,0) dan saling
menumpuk. Menambah padding 32dp tidak akan memperbaikinya.

---

## 2. P0 — Bottom Navigation Menutupi Konten (BLOCKER)

### Bukti terukur
```
uiautomator (Home):
  'Home'      bounds=[75,144][161,192]
  'Calendar'  bounds=[312,144][445,192]
  clickable nav item bounds: y = 0 .. 240  (80dp)

HomeHeader 'ATHAURA' + greeting: TIDAK ADA di semantics tree
  → tertutup penuh oleh NavigationBar (80dp) + status bar (24dp)

Calendar: judul 'Calendar' + 'November 2026' + tombol prev/next
  TIDAK ADA di semantics tree; yang terlihat mulai dari 'Legend' di y=441
```

### Akar masalah
`core/navigation/AthauraNavigation.kt`
```kotlin
NavHost(...) { ... }          // diletakkan di (0,0), fill screen
BottomNavigationBar(...)      // diletakkan juga di (0,0) → menumpuk di atas
```
Dua sibling composable tanpa parent layout. Root `setContent` menumpuk
children di origin. Ditambah `enableEdgeToEdge()` di `MainActivity` tanpa
penanganan `WindowInsets` sama sekali.

### Dampak
- Branding ATHAURA & sapaan pengguna **tidak pernah terlihat**.
- Judul bulan + navigasi bulan di Calendar **tidak bisa diakses** (tombol
  prev/next bulan tertutup nav bar).
- Status bar bertumpuk dengan ikon Home (`12:35` menimpa ikon).
- Seluruh layar kehilangan 80dp area atas; konten utama tergeser.

### Fix
```kotlin
Scaffold(
    bottomBar = { AthauraBottomNavigation(...) },
    containerColor = MaterialTheme.colorScheme.background
) { innerPadding ->
    NavHost(
        modifier = Modifier.padding(innerPadding),
        ...
    )
}
```
Plus `Modifier.windowInsetsPadding(WindowInsets.statusBars)` untuk header
(bukan 32dp magis), dan `safeDrawing` untuk Scaffold bila tetap edge-to-edge.

---

## 3. P1 — High

### 3.1 Dead buttons / tombol palsu
Navigasi memanggil screen tanpa callback, jadi semua default `{}`:

| Kontrol | Bukti | Status |
|---|---|---|
| **Start Logging** (Home) | tap (640,1637) → layar tidak berubah, tetap di Home | DEAD |
| **Tap tanggal** (Calendar) | `CalendarScreen()` tanpa `onDateSelected` → default `{}` | DEAD |
| **Edit profile** | `clickable { /* TODO */ }` (ProfileScreen:140) | DEAD |
| **Delete Account** | `clickable { /* TODO */ }` (ProfileScreen:256) | DEAD |
| **Edit Cycle Settings** | hanya `updateCycleLength(length + 1)` — menaikkan angka 1, bukan editor | FAKE |
| **Dark Mode switch** | `toggleDarkMode()` hanya ubah state; theme tetap `isSystemInDarkTheme()` | FAKE |
| **Notifications switch** | state saja, tidak ada scheduler | FAKE |
| **Export Data** | `exportData()` hanya set flag, tidak menulis file | FAKE |
| **Logout** | `popBackStack` ke Home, tidak menghapus sesi | PARTIAL |

Ini melanggar standar `athaura.md` §"FINAL PRODUCT STANDARD": *tidak memiliki
dead buttons*.

### 3.2 Kontras warna gagal WCAG AA
Diukur dari pixel screenshot + token warna:

| Elemen | Warna | Rasio | Syarat | Hasil |
|---|---|---|---|---|
| Teks tombol primary (white on `#F472B6`) | 2.65:1 | 14sp butuh 4.5:1 | ❌ |
| Label nav terpilih (`#F472B6` on white, 10sp) | 2.65:1 | 4.5:1 | ❌ |
| `TextSecondary #927F8B` on white | 3.73:1 | 4.5:1 | ❌ |
| Label nav tidak terpilih (`#49454F`) | 9.34:1 | 4.5:1 | ✅ |

`Primary` sebagai warna teks/latar teks memang terlalu terang. Perlu
`PrimaryDark #DB2777` untuk teks di atas putih (rasio ~4.6:1) atau teks
`#352B37` di atas pink.

### 3.3 Font tidak sesuai design system
`ui/theme/Type.kt`: semua style memakai `FontFamily.SansSerif`.
`app/src/main/res/font/` **kosong** — Plus Jakarta Sans tidak pernah
di-bundle, padahal `DESIGN.md` mewajibkannya. Hasil render = Roboto.

### 3.4 Insights menampilkan data palsu & kontradiktif
`InsightsViewModel` hardcode: avg cycle 28, period 5, "Regular", mood "Calm",
6 cycles tracked. Di layar sekaligus tampil:
```
"Track for 3+ cycles to see detailed patterns"
"Progress: 6 of 3 cycles"          ← 200%, mustahil
```
Melanggar aturan `athaura.md`: *jangan membuat statistik palsu*.

---

## 4. P2 — Medium

1. **Ritme spacing tidak konsisten.** Gap antar card terukur 20dp → 12dp → 8dp.
   Penyebab: `spacedBy(12dp)` + padding internal card berbeda-beda, plus satu
   section punya `Spacer` ekstra. Butuh satu skala (8/16/24) tanpa pengecualian.
2. **Logika prediksi kalender salah.** `CalendarCalculator` menandai
   `isPredictedPeriod = cycleDay > cycleLength - 3` → memprediksi 3 hari
   terakhir siklus. Prediksi haid seharusnya `periodDuration` hari pertama
   siklus berikutnya. Selain itu `daysFromLastPeriod % cycleLength` untuk
   tanggal sebelum LMP menghasilkan nilai negatif → tidak ada marker.
3. **Indikator "Today" tidak terlihat.** Hari ini (19 Nov) berada di fertile
   window sehingga lingkaran teal menimpa hijau "Today" — legenda menjanjikan
   hijau yang tidak pernah muncul.
4. **Badge "8" redundan.** Next Period menampilkan "8 days" lalu badge besar
   berisi "8" tanpa satuan.
5. **`hasTracking` selalu false** (`TODO`) → kalender tidak akan pernah
   menampilkan data tracking aktual.

---

## 5. Yang Sudah Baik (terverifikasi)

- Tap target: semua chip mood/symptom/flow = **48dp** (memenuhi minimum 48dp).
- Font scale 1.3x: tidak ada teks terpotong/terpotong ellipsis.
- Dark theme (via system) berjalan: background `#2A2430`, teks terbaca.
- Tidak ada crash di semua 5 screen (logcat bersih, `Displayed +6s`).
- Navigasi berfungsi (tap pada y=200 berpindah screen dengan benar).
- Tidak ada overflow horizontal; grid kalender 7 kolom rapi.

---

## 6. Urutan Perbaikan yang Disarankan

| # | Perbaikan | File | Estimasi |
|---|---|---|---|
| 1 | Bungkus nav + NavHost dalam `Scaffold`, tangani insets | `AthauraNavigation.kt`, `MainActivity.kt` | 20 mnt |
| 2 | Sambungkan callback: Start Logging → DailyTracking, tanggal → tracking | `AthauraNavigation.kt` | 10 mnt |
| 3 | Ganti token kontras (`PrimaryDark` untuk teks, perbaiki teks tombol) | `Color.kt`, `AthauraComponents.kt`, `BottomNavigation.kt` | 15 mnt |
| 4 | Bundle Plus Jakarta Sans + pakai di `Type.kt` | `res/font/`, `Type.kt` | 20 mnt |
| 5 | Normalkan spacing ke skala 8/16/24 | `HomeScreen.kt`, `AthauraComponents.kt` | 20 mnt |
| 6 | Perbaiki prediksi kalender + prioritas "today" + `hasTracking` | `CalendarCalculator.kt`, `CalendarScreen.kt` | 30 mnt |
| 7 | Hapus/tandai data Insights palsu; hilangkan kontradiksi 6-of-3 | `InsightsViewModel.kt`, `InsightsScreen.kt` | 15 mnt |
| 8 | Tandai kontrol belum berfungsi (disabled + label "Coming soon") atau implementasi | `ProfileScreen.kt`, `ProfileViewModel.kt` | 30 mnt |

Item 1–2 adalah blocker fungsional: tanpa itu aplikasi tidak dapat dipakai
sama sekali (tidak bisa membuka form tracking dari Home).

---

## 7. Lampiran

| File | Isi |
|---|---|
| `docs/audit/shots/02-home.png` | Home, nav di atas, header tertutup |
| `docs/audit/shots/03-calendar.png` | Kalender tanpa judul bulan |
| `docs/audit/shots/04-log.png` | Form tracking, chip 48dp |
| `docs/audit/shots/05-insights.png` | Statistik hardcode |
| `docs/audit/shots/06-profile.png` | Kontrol fake |
| `docs/audit/shots/07-log-bottom.png` | Save Tracking (reachable) |
| `docs/audit/shots/08-home-dark.png` | Dark theme |
| `docs/audit/shots/09-home-fontscale.png` | Font scale 1.3x |
| `docs/audit/shots/*.xml` | uiautomator dump (bounds terukur) |

---

## 8. Status Perbaikan (diimplementasi & diverifikasi)

Build: `assembleDebug` → **SUCCESS** (26s). Diuji ulang di emulator yang sama.

| # | Perbaikan | File | Hasil |
|---|---|---|---|
| 1 | `Scaffold` + `innerPadding` membungkus NavHost, nav bar jadi `bottomBar` | `AthauraNavigation.kt` | ✅ Header ATHAURA di `y=204`, nav di `y=2688` (bawah) |
| 2 | Callback disambungkan: Start Logging → DailyTracking, tap tanggal → DailyTracking, onSave/onCancel → back | `AthauraNavigation.kt` | ✅ Tap Start Logging membuka "Daily Log"; tap tanggal 19 membuka "Daily Log" |
| 3 | Kontras: teks/ikon `Primary` → `PrimaryDark`; teks tombol putih → `TextPrimary`; label nav 10sp → 11sp | 8 file | ✅ 4.6:1 (teks), 5.11:1 (tombol), semua lulus AA |

Angka terukur setelah fix:

```
'ATHAURA'             color=(219,39,119)  contrast=4.60
nav Home (selected)   color=(219,39,119)  contrast=4.60
Start Logging text    color=(53,43,55)    contrast=5.11
'8 days'              color=(219,39,119)  contrast=4.60
```

Screenshot bukti: `docs/audit/shots/10-home-fixed.png`, `11-tracking-from-home.png`,
`12-calendar-fixed.png`, `13-tracking-from-calendar.png`, `14-final.png`.

### Belum diperbaiki (sesuai urutan laporan §6)
- #4 Plus Jakarta Sans belum di-bundle (`res/font/` masih kosong).
- #5 Ritme spacing 20/12/8dp belum dinormalkan.
- #6 Logika prediksi kalender + `hasTracking` + prioritas "today".
- #7 Data Insights hardcode & "6 of 3 cycles".
- #8 Kontrol fake di Profile (Dark Mode, Export, Edit Cycle, Delete Account).
