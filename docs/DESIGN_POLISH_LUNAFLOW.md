# ATHAURA — LunaFlow Design Polish

**Tanggal:** 2026-11-19
**Referensi:** `C:\Users\kazuu\Downloads\LunaFlow Period Tracker App (2)` (Figma Make export, React + Tailwind)
**Status:** diterapkan & diverifikasi di emulator (`emulator-5554`, Pixel 9 Pro)

---

## 1. Bahasa desain yang diadopsi

| Aspek | Sebelum (ATHAURA) | Sesudah (LunaFlow) |
|---|---|---|
| Background | `#FFF8FC` pink pucat | `#FCF9F3` cream hangat |
| Teks | `#352B37` | `#493742` plum |
| Aksen utama | `#F472B6` pink terang | `#DD778A` rose (fill), `#B24F66` rose ink (teks) |
| Aksen kedua | Lavender `#C4B5FD`, Mint `#A5D8D0` | Lavender `#B7A1DD`/`#6B5396`, Sage `#9BB8A0` |
| Font | SansSerif (Roboto) | **Manrope** (heading) + **DM Sans** (body) |
| Radius | 8/12/16 dp | 12/18/24 dp + pill 999 |
| Elevation | Card 0–2 dp flat | Shadow lembut 7 dp (plum tint), border 1 dp `#EEE5E3` |
| Gutter | 16 dp | 18 dp, jarak antar blok 16 dp |

Font di-bundle lokal: `app/src/main/res/font/` → `manrope_semibold/bold/extrabold.ttf`,
`dm_sans_regular/medium/semibold/bold.ttf` (instanced dari variable font Google Fonts, OFL).
Tidak ada dependensi runtime / Google Fonts call.

## 2. Perubahan komponen

- `AthauraCard` — radius 24 dp, border hairline, shadow plum 7 dp, padding 18 dp.
- `PrimaryButton` — tinggi 52 dp, radius 17 dp, fill rose ink, teks putih, ikon bulat di kiri.
- `SecondaryButton` — outline hairline di atas surface cream.
- `SectionHeader` — mendukung **eyebrow** (label 10 sp, letter-spacing 1.0) + aksi kanan.
- Baru: `Eyebrow`, `Pill`, `CycleRing`, `Flower` (Canvas, dipakai di ring & header).
- `FlowSelector` — kartu opsi penuh dengan ikon droplet, state selected rose-faint.
- `EnergySelector` — bar 56 dp radius 12 dp, selected rose ink.
- `TrackChip` (tracking) — pill 38 dp, selected lavender surface + lavender ink.
- Bottom nav — bar 74 dp + `navigationBarsPadding`, indikator pill aktif,
  tombol **Log** melayang (FAB 44 dp) di tengah.

## 3. Layar

| Layar | Perubahan |
|---|---|
| Home | Header eyebrow tanggal + greeting + avatar; hero card "Current cycle" dengan progress ring; CTA "Log period"; kartu fase dengan ilustrasi; chips feeling; banner tip; disclaimer prediksi |
| Calendar | Header "YOUR CYCLE / Calendar" + tombol + bulat; kontrol bulan; grid 38 dp bulat (period rose, predicted rose-faint dashed, fertile sage, ovulation lavender, today ring plum); legend 5 status |
| Daily Log | Header eyebrow TODAY; chip mood/symptom pill; flow option cards; slider & field memakai rose ink |
| Insights | Header di luar card, eyebrow "PATTERNS"; bullet simptom diperbaiki jadi dot 6 dp; teks kontradiksi "6 of 3 cycles" diganti "6 cycles tracked" |
| Settings/Profile | Eyebrow "ACCOUNT"; switch diberi warna eksplisit; **Dark Mode sekarang benar-benar mengganti tema** (via `ThemeController`), bukan state palsu |

## 4. Verifikasi (emulator)

```
BUILD SUCCESSFUL — assembleDebug
Home      : header terlihat, ring 39%, CTA → Daily Log (terverifikasi tap)
Calendar  : 7 kolom rata, hari 29 & 30 kembali di kolom Minggu/Senin
Log       : chip pill, opsi flow, nav tidak menutupi
Insights  : stat rows rapi, bullet tampil
Settings  : toggle Dark Mode → background #272024 (terverifikasi)
```

Kontras terukur dari screenshot final:

| Elemen | Rasio | Status |
|---|---|---|
| Teks tombol (putih di rose ink) | 5.00:1 | lulus AA |
| Label nav aktif | 4.92:1 | lulus AA |
| Eyebrow tanggal | 4.62:1 | lulus AA |
| Body sekunder | 4.78:1 | lulus AA |

Bukti: `docs/audit/shots/70-home.png`, `71-calendar.png`, `72-log.png`,
`73-insights.png`, `74-settings.png`, `61-dark-mode.png`.

## 5. Belum dikerjakan

- Logika prediksi kalender (`CalendarCalculator` masih menandai 3 hari terakhir
  siklus sebagai "predicted"; `hasTracking` masih TODO).
- Data Insights masih hardcode di `InsightsViewModel`.
- Kontrol Profile yang belum berfungsi: Export CSV, Edit Cycle Settings,
  Delete Account, Edit profile.
- Room/DataStore belum ada — semua masih dummy repository.
