# Rencana Aset ATHAURA (pencarian 2026-11-19)

Catatan MCP: server **figma MCP** terdaftar di `~/.free-pi/agent/mcp.json` dan kredensialnya ada, tetapi tool-nya **tidak ter-load** di sesi ini (`tools.mcp__figma__*` tidak tersedia). Untuk memakainya:
- di sesi: `/mcp login figma` lalu restart sesi (`npx free-pi-cli@latest`), atau
- di shell: `npx free-pi-cli mcp login figma`.
Selama itu belum beres, pencarian di bawah dilakukan lewat web.

## 1. UI Kit — Figma Community
| File | Isi | Catatan |
|---|---|---|
| [Material 3 Design Kit (resmi Google)](https://www.figma.com/community/file/1035203688168086460/material-3-design-kit) | 28 komponen UI, 1.984 varian, 429 style, variable light/dark, varian M3 Expressive | **Paling relevan** karena app kita sudah M3 + Compose-first |
| [Material 3 Design Kit (Variables + Properties)](https://www.figma.com/community/file/1349722805300238798/material-3-design-kit-variables-properties) | Versi komunitas, satu komponen untuk light+dark | Alternatif lebih ringan |
| [Flowly — Period Tracker App](https://www.figma.com/community/file/1576564964301568826/flowly-period-tracker-app) | 64+ layar: cycle, ovulasi, mood log, kalender | Referensi pola layar terlengkap |
| [Peria App — Period Tracker](https://www.figma.com/community/file/1573668026091230757/peria-app-period-tracker) | Konsep "AI companion", ritual & tips per fase | Lisensi **CC BY 4.0** (wajib atribusi) |
| [Menstrual App UI Kit (Dihardja)](https://www.figma.com/community/file/1565264312861027202/menstrual-app-ui-kit-by-dihardja-software) | Layar + component sheet, gratis | Paling dekat dengan gaya tenang/cream kita |
| [Period Tracking App UI Kit](https://www.figma.com/community/file/1494283773640829008/period-tracking-app-ui-kit) | Style guide + komponen | Untuk cek konsistensi token |
| [Lentik Mobile App (gratis)](https://www.figma.com/community/file/1432659540369439470/free-ui-kit-lentik-mobile-app-v-1-01) | Tracking fase + konten edukasi | Ide untuk layar edukasi |

## 2. Components — Material 3 (yang perlu dipakai/dirapikan)
| Komponen M3 | Dipakai di | Status sekarang |
|---|---|---|
| `NavigationBar` + FAB tengah | `core/navigation/BottomNavigation.kt` | Kustom manual (bukan `NavigationBar`) |
| `Card` / `OutlinedCard` | Home, Calendar, Insights | Kustom `AthauraCard` |
| `AssistChip` / `FilterChip` | mood, gejala, flow | Kustom `Pill`/`TrackChip` |
| `Slider` | pain level | `Slider` M3 ✓ |
| `SegmentedButton` | energy 1–5 | Kustom (bar bertingkat) |
| `Switch` | Dark Mode, Notifications | `Switch` M3 ✓ |
| `Snackbar` | konfirmasi "Tersimpan" | **belum ada sama sekali** |
| `DatePicker` / `DatePickerDialog` | pilih tanggal log, set LMP | **belum ada** |
| `AlertDialog` | konfirmasi Delete Account | **belum ada** |
| `TopAppBar` | header per layar | belum dipakai (header kustom) |

Prioritas: `Snackbar`, `AlertDialog`, `DatePicker` — tiga ini menutup temuan audit P0/P1 (Save tanpa konfirmasi, Delete tanpa dialog, tanggal manual).

## 3. Icons — Iconoir
- Sumber: <https://iconoir.com> · lisensi **MIT** (aman untuk komersial, tanpa atribusi).
- Butuh: `droplet`, `calendar`, `graph-up`, `settings`, `plus`, `heart`, `moon`, `bell`, `trash`, `download`.
- Integrasi Compose: unduh SVG → konversi ke `ImageVector` (pakai `svg2vector`/Compose `ImageVector.Builder`, atau plugin Android Studio "Vector Asset" untuk XML). Simpan di `core/components/icons/` supaya tidak menambah dependency ikon.
- Alternatif cepat: `material-icons-extended` (sudah tersedia lewat BOM) — tapi gaya Iconoir lebih ringan/konsisten dengan UI kita.

## 4. Illustrations — Storyset
- Sumber: <https://storyset.com> · gratis untuk personal & komersial **dengan atribusi** ("Illustration by Storyset").
- Pakai untuk: empty state kalender/insights, layar onboarding, state "belum ada data".
- Format: unduh **SVG**, ubah warna mengikuti palet (rose `#DD778A`, plum `#493742`, sage `#9BB8A0`), lalu konversi ke `VectorDrawable`.
- Rekomendasi gaya: "rafiki" atau "bro" (flat, tanpa bayangan) agar cocok dengan tipografi Manrope/DM Sans.

## 5. Animations — LottieFiles
- Katalog relevan: <https://lottiefiles.com/free-animations/salud> · lisensi **Lottie Simple License** (gratis, boleh komersial).
- Kandidat: animasi *loading/scan* (2–50 KB JSON), *success check*, ilustrasi kecil untuk onboarding.
- Integrasi: tambah `implementation("com.airbnb.android:lottie-compose:6.x")` + taruh `.json` di `res/raw/`. Hati-hati ukuran APK: pilih versi **Optimized JSON/dotLottie** (contoh 4.9 KB vs 50 KB).
- Aturan: gunakan hanya untuk (a) onboarding, (b) state sukses simpan, (c) loading. Jangan animasi dekoratif di Home — bertentangan dengan audit "no fake motion".

## 6. Typography — Google Fonts (SUDAH SELESAI)
- Manrope (heading) + DM Sans (body) sudah dibundel: `app/src/main/res/font/manrope_{semibold,bold,extrabold}.ttf`, `dm_sans_{regular,medium,semibold,bold}.ttf`, dipetakan di `ui/theme/Type.kt`.
- Tidak perlu aset baru; kalau nanti butuh angka tabular untuk statistik, pertimbangkan `DM Sans` varian / `tabular-nums` lewat `TextStyle(fontFeatureSettings = "tnum")`.

## 7. Urutan pemasangan yang disarankan
1. **Iconoir** (~1 jam): ganti ikon Material di bottom nav + tombol ikon → konsisten, MIT.
2. **M3 Snackbar + AlertDialog** (~1,5 jam): tutup temuan "Save tanpa konfirmasi" & "Delete tanpa dialog".
3. **M3 DatePicker** (~1 jam): input LMP/onboarding + pilih tanggal log.
4. **Storyset empty state** (~1 jam): kalender kosong, insights kosong — menggantikan angka hardcoded.
5. **Lottie** (opsional, ~1 jam): hanya kalau onboarding/success state sudah ada.

Catatan lisensi: M3 kit (Google, gratis), Iconoir (MIT), Storyset (attribution), LottieFiles (Lottie Simple License), file Figma komunitas: cek per file — Peria misalnya CC BY 4.0 sehingga wajib mencantumkan kredit bila dipakai sebagai basis desain.

---

## 8. Status eksekusi (2026-11-20)

### Langkah 1 — Iconoir: SELESAI
- 14 SVG (iconoir 7.7.0, MIT) diunduh ke `docs/audit/iconoir-src/`, dikonversi ke vector drawable oleh `docs/audit/svg2vector.py` → `res/drawable/ic_*.xml`.
- Dipakai di: `BottomNavigation.kt` (5 tab), `HomeScreen.kt` (feeling chips, tombol "Log period"), `CalendarScreen.kt` (chevron bulan), `ProfileScreen.kt` (menu), `FlowSelector.kt` (flow chips).
- Verifikasi emulator: `docs/audit/shots/101-icons-home.png`, `102-icons-calendar.png` — semua ikon outline bersih, plus tengah putih di lingkaran rose.

### Langkah 2 — Snackbar + AlertDialog: SELESAI (dengan prasyarat penyimpanan nyata)
Agar Snackbar tidak jadi klaim palsu, Save sekarang benar-benar menyimpan data:
- `data/local/LocalTrackingStore.kt` — `StateFlow<Map<LocalDate, DailyTracking>>`, satu-satunya sumber data log harian selama sesi.
- `DailyTrackingViewModel.saveTracking()` menulis ke store (TODO lama dihapus) dan memuat ulang entri yang sudah ada saat `setDate()` (form terisi lagi bila hari itu pernah dicatat).
- `HomeViewModel` + `CalendarViewModel` meng-observe store: chip "How are you feeling?" di Home ikut terpilih sesuai mood tersimpan; kalender menampilkan titik penanda (`hasTracking`) di tanggal yang punya catatan (`CalendarCalculator.hasTracking` sekarang dihitung, bukan `false`).
- Snackbar "Tersimpan" tampil lalu auto-pop ~1,1 s. Host dipindah ke `core/ui/AppSnackbar.kt` + root `Scaffold`, jadi pesan selalu di atas bottom nav (bukan menutupinya).
- "Delete Account" di Settings kini membuka `AlertDialog` konfirmasi; konfirmasi mengosongkan `LocalTrackingStore` (titik di kalender & chip Home langsung hilang) dan memunculkan snackbar "Catatan lokal dihapus".

### Batasan yang masih terbuka (jujur)
- Data **belum persisten ke disk**: restart aplikasi mengosongkan catatan (diverifikasi: setelah force-stop, chip Home kembali netral, titik kalender hilang). Langkah berikutnya DataStore/Room.
- Masih dummy: `lastPeriodStartDate`, `averageCycleLength`, `periodDuration`, seluruh angka Insights, profil pengguna.
- Belum ada: onboarding LMP (DatePicker), empty state ilustrasi, Lottie, validasi "Save kosong" (validator saat ini membolehkan form kosong).
