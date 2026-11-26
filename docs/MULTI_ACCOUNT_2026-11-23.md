# Audit logika + Multi-akun (opsi C)

Tanggal: 23 Nov 2026 · emulator `emulator-5554` (Pixel 9 Pro, 1280×2856 @480dpi).

## 1. Audit logika fungsi (sebelum multi-akun)

Diuji dengan data nyata: akun `k12@example.com`, baseline 19 Nov 2026, siklus 28 hari,
durasi haid 5 hari, hari ini 23 Nov 2026.

| Fungsi | Harapan | Hasil |
|---|---|---|
| Home: hari siklus | 19→23 Nov = hari ke-5 | ✅ `DAY 5 · of your typical 28-day cycle` |
| Home: prediksi | 19 Nov + 28 = 17 Des | ✅ `Estimated Dec 17` |
| Home: fase | hari 5 dari 5 = hari terakhir haid | ✅ `Menstruation · Day 5 of 5 · Last day` |
| Home: strip minggu | hanya hari yang dicatat | ✅ `1 of 7 days logged` |
| Log: entri baru | 0 detail, tombol "Save log" | ✅ `Pick one · Save log` |
| Log: entri tersimpan | prefill + "Update log" | ✅ `1 of 6 details added · Update log` |
| Log: simpan | tulis ke disk sesuai yang dipilih | ✅ mood `Calm`, lalu flow `Heavy` muncul di DataStore |
| Insights | angka dari data, bukan tebakan | ✅ `Based on 1 logged day`, `Days logged 1`, `Flow days 1`, rata-rata pain/energy `–` |
| Calendar | 17 Des, 24 hari lagi, hari ke-5 | ✅ `Thursday, Dec 17 · in 24 days · day 5 of cycle` |
| Export CSV | isi = data tersimpan | ✅ `date,mood,flow,pain,energy,symptoms,notes` + `2026-11-23,Calm,,,,,` |
| Hapus log | hanya akun aktif | ✅ `daily_logs_json:k12… = []`, akun lain utuh |
| Reminder | job terdaftar di OS | ✅ `#DailyLogReminderWorker#` 20:00, `#PeriodReminderWorker#` 09:00 |
| Ganti password | verifikasi hash lama | ✅ (dibuktikan dengan login ulang) |

### Bug yang ditemukan & diperbaiki

1. **Kartu pengingat tidak pernah memperbarui UI-nya.** `persist()` menyimpan ke DataStore dan
   menjadwalkan ulang, tetapi tidak menulis ke `ReminderStore` (StateFlow yang dibaca kartu).
   Akibatnya switch dan teks "Every day at 20:00" tetap menampilkan nilai lama sampai aplikasi
   di-restart, padahal disk sudah berubah. Perbaikan: `ReminderStore.replace(next)` lebih dulu.
   Diverifikasi: ubah jam ke 11:35 → teks langsung berubah; kembali ke 20:00 → berubah lagi.
2. **Logika "lewati kalau hari ini sudah mencatat" tidak bisa diuji langsung**, jadi diekstrak ke
   `ReminderSchedule.shouldRemindDaily(enabled, loggedToday)` dan diberi unit test.
3. Catatan metodologi: sempat muncul kesan "symptom terpilih sendiri" (Breast tenderness) saat
   membuka Log. Tidak bisa direproduksi pada entri baru maupun entri lama; penyebabnya kemungkinan
   event tap injeksi yang jatuh ke layar Log setelah navigasi. Data yang tersimpan sekarang
   konsisten dengan yang dipilih.

Total test: **24 hijau** (`testDebugUnitTest`).

## 2. Multi-akun (opsi C)

### Penyimpanan

Sebelumnya satu akun per perangkat: `account_email`, `account_name`, `account_password_hash`,
`account_created_epoch_day`. Sekarang:

```
accounts_json          = [{"email","name","hash","created"}, …]
active_account_email   = email yang sedang dipakai
account_signed_in      = bool
```

- Data per akun tetap memakai kunci bersuffix email: `profile_name:$email`, `cycle_length:$email`,
  `period_duration:$email`, `last_period_start_epoch_day:$email`, `daily_logs_json:$email`,
  `article_bookmarks:$email`, sekarang ditambah `onboarding_skipped:$email`.
- **Migrasi otomatis**: kalau `accounts_json` belum ada tetapi kunci lama ada, daftar dibentuk dari
  kunci lama sekali saja, lalu kunci lama dihapus.
- Password tetap PBKDF2-SHA256 per akun; tidak ada password plaintext.
- `hasAccount()` sekarang berarti "ada minimal satu akun", bukan "sudah pernah daftar".

### Perilaku

- **Layar Log in** menampilkan kartu "ACCOUNTS ON THIS PHONE" (nama, email, tombol *Open*) →
  pindah akun tanpa mengetik password lagi, karena perangkat memang batas kepercayaannya
  (sama seperti sebelumnya, hanya saja tidak perlu mengetik ulang email).
- **Create account** tidak lagi menolak: kalau sudah ada akun lain, muncul catatan
  "This phone already has N account(s). The new one starts empty and keeps its own entries."
  Penolakan hanya terjadi bila email yang sama didaftarkan dua kali.
- **Settings → "Accounts on this phone"**: daftar semua akun, akun aktif bertanda *Signed in*,
  akun lain punya *Switch* (dialog konfirmasi menyebut email tujuan), plus *Add another account*
  yang menandai "signs you out first" karena memang mengakhiri sesi lebih dulu.
- Setelah switch, activity di-`recreate()` supaya tidak ada ViewModel yang menyimpan data akun lama.
- **Onboarding per akun**: akun baru tetap mendapat langkah setup walau akun lama pernah menekan
  "Skip for now" (sebelumnya flag-nya perangkat, jadi akun baru ikut terlewat).
- Logout tidak menghapus akun; "delete account" hanya menghapus akun aktif (dan lognya bila
  checkbox dicentang), akun lain tetap ada.

### Verifikasi di perangkat

1. Migrasi: prefs lama (`account_email: k12@example.com`) → `accounts_json` berisi satu record
   k12 dengan hash PBKDF2 → session pulih sebagai Kazu12.
2. Login screen menampilkan `ACCOUNTS ON THIS PHONE · Kazu12 · k12@example.com · Open`.
3. *Open* → langsung masuk, data utuh (`1 of 7 days logged`, `DAY 5`, `Estimated Dec 17`).
4. *Add another account* → keluar → daftar akun baru `k13@example.com` → langsung masuk dengan
   **data kosong**: `Set your last period · Predictions stay off until you add it. Nothing here is guessed.`
5. Settings menampilkan dua akun: `Kazu12 · k12@example.com · Switch` dan
   `Kazu13 · k13@example.com · Signed in`.
6. *Switch* → dialog → setelah recreate, Kazu12 aktif lagi dengan DAY 5 dan datanya, Kazu13
   kembali ke "Set your last period".
7. Prefs berisi `onboarding_skipped:k12@example.com` dan `onboarding_skipped:k13@example.com`
   (bukti flag onboarding sekarang per akun), `active_account_email = k12@example.com`.

### Yang belum dieksekusi di perangkat

- Menghapus **satu** akun sambil menyisakan akun lain (kodenya: filter daftar + read-back).
- Onboarding muncul untuk akun yang benar-benar baru setelah perubahan flag per akun.
- Notifikasi otomatis pada menit yang dijadwalkan (job dan isi notifikasi sudah terbukti terpisah).

## 3. Sisa pekerjaan

- `docs/AUDIT_AUTH_ONBOARDING_2026-11-20.md` menyebut "11 artikel" — jumlah sebenarnya **10**
  (teks di aplikasi memakai `Articles.all.size`, jadi selalu benar).
- Calendar/Insights sudah tidak memakai data dummy (dihapus pada putaran sebelumnya).
- Room untuk log, enkripsi DataStore, PBKDF2 600k masih terbuka.

## Bug: kartu kosong setelah switch akun (26 Nov 2026)

Gejala: setelah menekan Switch, halaman Settings menampilkan judul seksi "Cycle baseline" dan
"Account" tetapi kartunya kosong, dan tab bawah menyorot "Today" padahal isinya Settings.

Penyebab: `ProfileViewModel.switchedTo` adalah sinyal sekali pakai yang tidak pernah dikonsumsi.
`ProfileScreen` memanggil `activity.recreate()`, tetapi ViewModel bertahan melewati recreation, jadi
flag-nya masih terisi pada komposisi baru dan `recreate()` dipanggil lagi — berulang. Setiap
recreation membatalkan `LaunchedEffect` milik `AnimatedAthauraCard` sebelum `delayMs` selesai,
sehingga kartu beranimasi tetap di alpha 0: ruangnya memakan tempat, isinya tidak pernah terlihat.

Perbaikan:
- `ProfileViewModel.onSwitchHandled()` mengosongkan flag.
- Di `ProfileScreen`, `LaunchedEffect` memanggil `onSwitchHandled()` **sebelum** `recreate()`, jadi
  komposisi baru melihat flag kosong dan berhenti.

Verifikasi: switch k12 → coffee lover dan sebaliknya dua kali; header profil, "Your data",
"Cycle baseline" semuanya terisi, tidak ada jeda kosong, tab bawah sesuai halaman.
