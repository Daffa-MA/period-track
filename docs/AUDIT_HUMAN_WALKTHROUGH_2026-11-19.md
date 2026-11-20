# Audit "Dipakai Seperti Manusia" — ATHAURA
Tanggal: 2026-11-19 · Emulator Pixel 9 Pro (1280x2856 @480dpi) · Build debug terbaru
Metode: data app dihapus (`pm clear`) → app dijalankan dari nol → setiap fitur diklik satu per satu, dicek dengan hierarchy `uiautomator` + warna piksel (`docs/audit/probe.py`).
Bukti: `docs/audit/shots/90–100*.png`.

## Narasi 10 menit pertama sebagai pengguna baru

1. **Buka app.** Langsung masuk Home tanpa onboarding: "Good Evening", cincin siklus, **Day 11 of your typical 28-day cycle**, **Next period · Estimated Nov 27**, fase **Follicular**. Padahal saya belum pernah memasukkan apa pun.
2. **Tekan "Log period".** Muncul form "Daily Log" generik: mood, gejala, flow, nyeri, energi, catatan. Tidak ada konfirmasi "periode dimulai hari ini", tidak ada tanggal yang bisa diubah dari sini.
3. **Isi form.** Semua kontrol memberi umpan balik jelas (chip berubah warna, slider menampilkan `Current: 7`, energi terisi bertingkat). Ini bagian yang paling terasa "jadi".
4. **Tekan "Save Tracking".** Kembali ke Home. **Tidak ada yang berubah**: tidak ada konfirmasi, mood tidak muncul, chip tetap "Calm/Energetic/Tender/Tired", tip tetap sama. Buka Log lagi → form kosong.
5. **Tekan chip "Tender" di Home.** Form terbuka, tapi **tidak ada pilihan yang tersorot** — dan "Tender" memang bukan salah satu dari 7 mood di form. Pilihan saya hilang.
6. **Buka Calendar.** Legenda bagus (Period / Predicted / Fertile / Ovulation / Today). Tapi untuk pengguna yang belum pernah mencatat, tanggal **9–13 Nov sudah dicap "Period" penuh** (bukan predicted). Saya tap tanggal 3 Nov, isi flow, Save → kembali ke Calendar, **tanggal 3 tetap tanpa penanda apa pun**.
7. **Buka Insights.** "Based on your tracking data" — padahal saya belum punya data. Angka: Average Cycle 28 days, Period Duration 5 days, Regularity Regular, **Cycles Tracked 6**, Most Common Mood Calm, Symptoms Cramps+Fatigue. Di kartu bawah: "Track for 3+ cycles to see detailed patterns" dan "6 cycles tracked" — dua pernyataan yang saling bertentangan.
8. **Buka Settings.** Nama "Sarah Johnson", email sarah@example.com, "Member since May 2026" — bukan saya.
   - Tap ikon pensil (Edit Profile) → **tidak ada reaksi**.
   - Tap "Edit Cycle Settings" → bukan membuka editor, tapi **Cycle Length naik 28 → 29 → 30** setiap tap.
   - Dark Mode → **berfungsi** (latar jadi gelap).
   - Notifications → toggle berubah, tidak ada notifikasi apa pun.
   - Export Data (CSV) → **tidak ada file**, tidak ada pesan (cek `/sdcard/Download` tetap kosong).
   - Delete Account → **tidak ada dialog konfirmasi, tidak ada efek**.
   - Logout → kembali ke Home, profil "Sarah Johnson" masih ada.
9. **Tutup dan buka lagi app.** Cycle Length kembali 28; semua yang saya isi tadi hilang.

## Temuan per fitur

| # | Fitur | Yang terjadi | Dampak ke pengguna | Tingkat |
|---|---|---|---|---|
| 1 | Hari pertama (first run) | Langsung menampilkan Day 11 / Next period / fase siklus | Data palsu; pengguna mengira app "sudah tahu" | **P0** |
| 2 | Save harian | Navigasi kembali, tidak ada yang tersimpan, tanpa konfirmasi | Kerja mengisi form sia-sia | **P0** |
| 3 | Kalender | Tanggal "Period" palsu (9–13 Nov) untuk akun kosong; hari yang sudah di-log tanpa penanda | Riwayat tidak bisa dipercaya | **P0** |
| 4 | Prediksi | Blok "Predicted" muncul 3 hari *sebelum* periode; Home "Nov 27" vs kalender "7 Des" | Prediksi menyesatkan | **P0** |
| 5 | Chip feeling Home | Pilihan chip dibuang; "Tender" bukan opsi mood | Janji UI tidak ditepati | **P1** |
| 6 | Laporan Save | Tidak ada snackbar/toast/animasi sukses | Pengguna tidak tahu berhasil atau tidak | **P1** |
| 7 | "Log period" | Hanya membuka form generik, tanpa konteks periode | Arti tombol tidak jelas | **P1** |
| 8 | Edit Profile (pensil) | Tidak bereaksi | Dead button | **P1** |
| 9 | Edit Cycle Settings | +1 per tap, bukan editor; tidak mengubah prediksi; hilang setelah restart | Kontrol menyesatkan | **P1** |
| 10 | Export Data | Tidak ada file/pesan | Dead button | **P1** |
| 11 | Delete Account | Tanpa dialog & tanpa efek | Berbahaya: pengguna mengira akun terhapus | **P1** |
| 12 | Logout | Kembali Home, profil tetap | Dead button | **P2** |
| 13 | Notifications | Toggle visual saja | Ekspektasi tidak terpenuhi | **P2** |
| 14 | Insights | Semua angka hardcoded; kontradiksi "6 cycles tracked" vs "Track 3+ cycles" | Tidak dapat dipercaya | **P1** |
| 15 | Profil | Nama/email/tanggal gabung hardcoded | Bukan data pengguna | **P1** |
| 16 | Dark Mode | Berfungsi, kontras terbaca | — | PASS |
| 17 | Form harian (mood/gejala/flow/nyeri/energi/catatan) | Semua kontrol memberi umpan balik; catatan bertahan saat ganti mood; Cancel membuang isian | — | PASS |
| 18 | Navigasi (5 tab, FAB, back stack, tanggal kalender, state antar tab) | Konsisten; tanggal yang di-tap benar-benar diteruskan ke log | — | PASS |

Temuan yang **bukan** bug produk: beberapa tap skrip sempat mendarat di tanggal salah karena dump diambil saat layar masih bertransisi. Diulang 6× pada layar yang sudah tenang (5, 12, 9, 1, 3 Nov) semuanya membuka tanggal yang benar — jadi tidak dilaporkan sebagai cacat app.

## Rekomendasi urutan (paling terasa bagi pengguna lebih dulu)
1. **Onboarding singkat** (nama + tanggal mulai periode terakhir) → hapus semua data hardcoded, hentikan klaim "Day 11/28 hari" untuk akun kosong.
2. **Simpan log sungguhan** (Room/DataStore) + penanda di kalender + snackbar "Tersimpan".
3. **Perbaiki prediksi** (next period & blok periode) — satu sumber data untuk Home/Kalender/Insights.
4. **Beri fungsi atau hapus** kontrol palsu: Edit Profile, Edit Cycle Settings, Export, Delete Account (pakai dialog konfirmasi), Notifications, Logout.
5. Teruskan chip Home ke pilihan mood di form, atau ganti jadi pintasan netral.
