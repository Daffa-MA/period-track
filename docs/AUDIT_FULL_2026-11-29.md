# Audit penuh — ATHAURA (29 Nov 2026)

Audit menyeluruh sebelum masuk ke web admin. Semua yang di bawah dijalankan pada emulator
Pixel 9 Pro (API 36) dengan build debug terbaru.

## 1. Hasil otomatis

| Pemeriksaan | Hasil |
|---|---|
| `assembleDebug` | BUILD SUCCESSFUL |
| `testDebugUnitTest` | **43 tes, 0 gagal** |
| `connectedDebugAndroidTest` | **20 tes (18 jalan, 2 `@Ignore`), 0 gagal** |
| `lintDebug` | **0 error**, 34 warning (gaya/template) |

## 2. Temuan yang diperbaiki dalam audit ini

### 2.1 Crash di Android 7.x (serius, sudah diperbaiki)

`minSdk = 24`, tetapi seluruh logika tanggal memakai `java.time` yang baru ada di **API 26**.
Tanpa core library desugaring, aplikasi akan melempar `NoClassDefFoundError` di Android 7.0/7.1.
Lint menandainya sebagai 74 error `NewApi`.

Perbaikan: `isCoreLibraryDesugaringEnabled = true` + `desugar_jdk_libs 2.1.5`.

### 2.2 Empat temuan lint level error

| Lokasi | Masalah | Perbaikan |
|---|---|---|
| `ReminderScheduler.kt` | `notify()` tanpa pemeriksaan izin yang terlihat lint | guard sudah ada; pemanggilan diberi `@SuppressLint` + komentar |
| `ProfileScreen.kt` | `LocalContext as Activity` (bisa null/kasta salah) | diganti `LocalActivity.current` |
| `AuthScreens.kt` | `Modifier.then(clickable(...))` | dipanggil langsung |
| `CalendarScreen.kt` | parameter lambda `AnimatedContent` tidak dipakai | grid di-`remember` per bulan animasi |

Ditambah: pemeriksaan `SDK_INT >= LOLLIPOP` yang selalu benar dihapus (minSdk 24).

### 2.3 Sisa template Android Studio

`colors.xml` masih berisi `purple_200/500/700`, `teal_200/700`, `black`, `white` — tidak dipakai
sama sekali (warna aplikasi ada di `ui/theme/Color.kt`). Diganti satu warna merek.

## 3. Yang diverifikasi langsung di perangkat

| Area | Hasil |
|---|---|
| Kelima tab | Today, Calendar, Log, Insights, Settings semuanya terisi, tanpa layar kosong |
| Baseline 19 Nov, hari ini 29 Nov | Today: `DAY 11 · of your typical 28-day cycle`, `Estimated Dec 17`, fase `Follicular` |
| Calendar | `NEXT PERIOD Thursday, Dec 17 · in 18 days · day 11 of cycle` |
| Empty state Insights | "Numbers appear once you start logging. Nothing to analyse yet" — **tanpa angka palsu** |
| Simpan log (mood, gejala, flow, catatan) | Tersimpan; tombol berubah menjadi `Update log`; header Settings menjadi `1 day logged · since Nov 29` |
| Insights setelah 1 entri | `Based on 1 logged day on this device` — Days logged 1, Flow days 1 |
| Kalender → ketuk tanggal 29 | Membuka entri tersimpan |
| Restart aplikasi | Entri dan baseline tetap ada (persistensi) |
| Ekspor CSV | Snackbar: `CSV saved: …/exports/athaura-log-2026-11-29.csv` |
| Dialog "Edit cycle baseline" | Terbuka dengan stepper Cycle/Period length |
| Privasi penyimpanan | Tidak ada email atau catatan pengguna dalam plaintext di DataStore; 4 nilai `enc1:` |
| Logcat selama penelusuran | Tidak ada `FATAL EXCEPTION` dari `com.athaura.app` |

## 4. Catatan desain (bukan bug)

- `Cycle length` dan `Period length` di kartu Cycle baseline adalah **teks informasi**, bukan tombol.
  Pengguna mengubahnya lewat *Edit cycle baseline*. Tidak ada kontrol yang tampak bisa ditekan
  tetapi diam.
- 28 ikon dengan `contentDescription = null` semuanya **dekoratif** di dalam baris yang punya label
  teks sendiri (diperiksa satu per satu). Tidak ada tombol ikon tanpa nama aksesibel.
- Tombol "back" dari tab mana pun keluar dari aplikasi (Today adalah start destination). Konsisten,
  meski sebagian aplikasi memilih kembali ke Today lebih dulu.

## 5. Keterbatasan yang tetap ada (jujur)

1. **Ekspor CSV belum bisa dibagikan.** Berkas mendarat di `Android/data/…/files/exports` yang tidak
   dapat dibuka pengguna di Android 11+. Perlu FileProvider + share sheet.
2. **Haid terlambat tidak diberi tahu** (keputusan pengguna: dibiarkan).
3. **Mode cloud tanpa UI**: masuk dengan Google = backup. Tidak ada tombol Upload/Restore; pengaman
   ada di kode (`sameAccountAsPhone`).
4. **Belum ada Room**: entri harian disimpan sebagai satu blob JSON terenkripsi. Cukup untuk ratusan
   entri, bukan ribuan.
5. **Teks UI masih hardcoded Inggris** (`strings.xml` belum ada), padahal pengguna berbahasa Indonesia.
6. **34 warning lint tersisa** — semuanya gaya: ikon peluncur identik (memang sama), `InlinedApi`
   untuk `POST_NOTIFICATIONS`, parameter `Modifier` bukan pertama, dan beberapa unused resource.
7. **Belum ada tes untuk alur izin lewat UI** (dialog sistem "Allow"), dan `cloud/Google Sign-In`
   masih `@Ignore` karena butuh akun nyata.

## 6. Putusan

**LOLOS** untuk dilanjutkan ke web admin, dengan catatan butir 5.1–5.2 sebaiknya diselesaikan sebelum
rilis publik.
