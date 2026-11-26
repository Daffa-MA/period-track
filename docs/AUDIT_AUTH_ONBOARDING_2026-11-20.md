# Audit perubahan: Auth + Onboarding + Persistence
Tanggal: 20 Nov 2026 · Basis commit: `230705d` + `6a8095c` · Emulator Pixel 9 Pro (1280×2856 @480dpi)

## Metode
1. **Code review** pada diff auth/onboarding/persistence.
2. **Uji di device** lewat `adb` (bukan screenshot statis): `uiautomator` untuk bounds & pohon teks, probe piksel untuk kontras, `logcat -b crash` untuk crash, `run-as` untuk membaca isi DataStore.
3. **Reproduksi** setiap temuan minimal sekali, dan setelah perbaikan diuji ulang.

## Temuan & perbaikan

| # | Tingkat | Temuan | Bukti | Status |
|---|---|---|---|---|
| 1 | P0 | App crash total: `ClassNotFoundException: com.athaura.app.AthauraApp` | `logcat -b crash` | **Fixed** — `AthauraApp.kt` kembali `Application`, gate pindah ke `AthauraRoot.kt` |
| 2 | P0 | `Persistence.startAutoSave()` hilang → profil & log tidak pernah ditulis, tanpa error | isi DataStore hanya berisi key akun | **Fixed** — dipulihkan di `MainActivity`, diverifikasi dari isi file |
| 3 | P1 | Rotasi layar saat onboarding mengembalikan ke step 1 dan **membuang tanggal yang sudah dipilih** | rotasi `user_rotation=1` saat di step 2 → teks berubah ke "Let's set your baseline" | **Fixed** — `remember` → `rememberSaveable` (step, tanggal, cycle, duration) |
| 4 | P1 | Tombol back sistem di Login/Register **keluar dari aplikasi** ke launcher, bukan kembali ke Welcome | `keyevent 4` → layar berisi ikon launcher | **Fixed** — `BackHandler` di `AuthFlow` (Forgot → Login, lainnya → Welcome) |
| 5 | P1 | Setelah logout, form register masih berisi **nama & email pengguna sebelumnya** | form menampilkan "Kazu" / `kazu@example.com` setelah logout | **Fixed** — `clearForm()` dipanggil saat `AuthFlow` masuk komposisi |
| 6 | P1 | "Delete account on this phone" bisa mengaku berhasil sementara akun masih ada; pendaftaran berikutnya ditolak "already has an account" | sekali kejadian nyata: setelah konfirmasi, submit daftar ditolak | **Fixed** — `resetLocalAccount()` mengembalikan `Boolean` hasil **baca-ulang** dari DataStore; jika akun masih ada, UI menampilkan error jujur, bukan pindah layar |
| 7 | P1 | Teks kecil memakai `inkSoft` (#A899A1) = **2.58:1** pada krem → gagal 4.5:1 | hitung kontras token | **Fixed** — catatan privasi, footer onboarding, dan helper stepper pindah ke `inkMuted` (**4.62:1**) |
| 8 | P2 | Log harian bersifat **per-device**, bukan per-akun: akun baru di HP yang sama langsung melihat log akun sebelumnya | daftar akun baru → Home "1 of 7 days logged" (data akun lama) | **Open** — perlu keputusan produk (scope per email vs hapus log saat akun dihapus) |
| 9 | P2 | Tidak ada rate limit percobaan login | review kode | **Open** — usul: 5 gagal → jeda 60 dtk, disimpan di DataStore |
| 10 | P2 | DataStore tidak terenkripsi; sesi tidak pernah kedaluwarsa | review kode | **Open** — perlu keputusan (SQLCipher/Keystore, timeout sesi) |
| 11 | P2 | PBKDF2 120.000 iterasi (di bawah rekomendasi OWASP 600.000 untuk SHA-256) | konstanta `PasswordHasher` | **Open** — trade-off waktu buka aplikasi ~150ms; bisa dinaikkan dengan format hash yang sudah versioned |
| 12 | P3 | `LocalAuthRepository.attach()` memakai `lateinit`; aman hari ini karena dipanggil sebelum `setContent`, tapi rapuh | review kode | **Open** — pindahkan ke `Application.onCreate` |

## Yang diuji dan **lolos**
| Uji | Hasil |
|---|---|
| Touch target stepper onboarding | 48×48 dp (terukur 144×144 px) walau lingkaran visual 34 dp |
| Password di disk | hanya `pbkdf2-sha256$120000$…`; plaintext tidak ada |
| Tanggal masa depan pada picker | ditolak (`SelectableDates`) |
| Daftar akun kedua di device sama | ditolak dengan pesan jelas |
| Sesi setelah restart | tetap masuk |
| Onboarding selesai → restart | tidak muncul lagi; fase "Menstruation, Day 5 of 5" |
| Onboarding skip → restart | tidak muncul lagi; kartu pengingat tetap ada |
| Hapus akun → daftar ulang | berhasil; form kosong (tidak ada sisa data pengguna lama) |
| Log bertahan setelah akun dihapus | "1 of 7 days logged" (lihat temuan #8: ini juga sumber kebocoran antar-akun) |
| Simpan log + restart | "1 of 7 days logged" |
| Crash setelah semua alur | 0 |

## Rekomendasi urutan kerja berikutnya
1. **#8 (privasi antar-akun)** — paling penting karena menyangkut data kesehatan. Usulan: key log diberi awalan email akun (`logs:<email>`), plus opsi "hapus log saat akun dihapus" di dialog konfirmasi.
2. **#9 rate limit login** — murah, langsung menutup celah brute force lokal.
3. **#12** pindahkan attach ke `Application.onCreate` supaya tidak bergantung pada urutan `MainActivity`.
4. **#10/#11** dievaluasi bersama keputusan backend (G6), karena kunci dan skema bisa berubah saat server masuk.

---

# Lanjutan: data per akun (scope), dan bug yang muncul saat mengujinya

Permintaan: pisahkan log harian per akun, dan tambahkan opsi "hapus log juga" saat menghapus akun.

## Perubahan

- **Kunci penyimpanan diberi akhiran email** (`daily_logs_json:<email>`, `profile_name:<email>`, `cycle_length:<email>`, `period_duration:<email>`, `last_period_start_epoch_day:<email>`). Key lama yang berlaku untuk seluruh perangkat **dimigrasikan sekali** ke akun pertama yang masuk, lalu dihapus.
- `Persistence.hydrate(context, email)` dimuat **setelah** sesi dipulihkan, karena datanya bergantung pada akun. `email == null` → memori dikosongkan, bukan menampilkan data terakhir.
- Login/register memuat ulang data akun; logout melepas akun (`detach()`) sebelum memori dibersihkan.
- `Persistence.purgeAccount(email)` menghapus profil + log satu akun.
- Dialog hapus akun berisi checkbox **"Also delete my cycle logs"**; label tombol berubah menjadi "Delete account and logs" saat dicentang.
- `AuthRepository.resetLocalAccount(deleteLogs: Boolean): Boolean` — menghapus dua kali bila perlu, lalu **membaca ulang**; bila akun masih ada, UI menampilkan error jujur alih-alih mengaku berhasil.
- Copy `ForgotPasswordScreen` diperbaiki: log sekarang jelas milik akun ("nobody who signs up later can see them").

## Bug yang ditemukan saat menguji fitur ini

| # | Tingkat | Temuan | Bukti | Status |
|---|---|---|---|---|
| 13 | P1 | **`hasAccount` tidak pernah disegarkan.** Setelah logout, Welcome menawarkan "Create account" padahal akun ada; pendaftaran lalu ditolak "already has an account" — jalan buntu | Welcome menampilkan tombol Create account, lalu `existing=k11@example.com` saat register | **Fixed** — `AuthViewModel` sekarang mengoleksi `session` dan menghitung ulang `hasAccount` |
| 14 | P1 | **Logout menimpa nama profil dengan "Guest".** `clearInMemory()` dipanggil saat akun masih aktif, lalu autosave ber-debounce 250 ms menulis profil kosong ke akun tersebut | `profile_name:k12@example.com` = "Guest"; sapaan kehilangan nama setelah login ulang | **Fixed** — `Persistence.detach()` melepas akun **sebelum** membersihkan memori |
| 15 | P1 | **Data palsu saat baseline belum diisi:** `lastPeriodStart ?: now.minusDays(10)` membuat Home menampilkan "DAY 11", "Next period Estimated Dec 1", dan fase padahal tanggal haid belum pernah diisi | Home tanpa baseline: "DAY 11 · of your typical 28-day cycle"; copy aplikasi sendiri mengaku "using a placeholder date" | **Fixed** — tanpa baseline: hari "–", "Set your last period to see your cycle day", "Not set yet", kartu fase disembunyikan; Calendar "Set your last period / Predictions need a start date" |
| 16 | P2 | Label profil "Local profile · no account" muncul walau sedang login dengan akun | layar Settings | **Fixed** — menjadi "No entries yet" |
| 17 | P2 | **Tombol "Save log" terkubur** ~2 layar di bawah form (perlu 3 kali scroll dari 1 pilihan) sehingga menyimpan satu mood saja terasa berat | harus 3 swipe sampai tombol muncul | **Open** — usul: bar simpan menempel di bawah (sticky) atau aksi simpan di app bar |
| 18 | P3 | Tombol registrasi tetap bisa ditekan saat form kosong (validasi muncul setelah tap) — konsisten dengan keputusan "CTA tidak pernah mati", jadi bukan bug | uji tap kosong | Bukan bug (by design) |

## Verifikasi yang dijalankan (semua di emulator)

| Skenario | Hasil |
|---|---|
| Migrasi key lama ke akun | `daily_logs_json` lama hilang, muncul `…:k6@example.com`; log lama tetap terbaca |
| Akun A punya 1 log, akun dihapus (log disimpan), akun B daftar | B melihat **0 of 7 days logged** — tidak ada kebocoran |
| Hapus akun + centang "also delete my cycle logs" | key `…:k11@…` hilang dari disk; akun baru 0 log |
| Logout → login ulang akun yang sama | nama ("Good morning, Kazu12"), baseline (DAY 5 / Next period Dec 13) dan 1 log kembali |
| Isi baseline lewat Settings (19 Nov) | Home: DAY 5, Next period Estimated Dec 13, kartu fase muncul, kartu setup hilang |
| Restart aplikasi | nama, baseline, dan "1 of 7 days logged" bertahan |
| Crash | 0 |
| Unit test | `BUILD SUCCESSFUL` (7 tes) |

## Catatan metode
Temuan `�` pada teks ("no sync � yet", "in 8 days � day 11") ternyata **artefak dump uiautomator**, bukan bug aplikasi: sumbernya berisi `—` dan `·` yang benar. Beberapa kegagalan "hapus akun tidak jalan" sebelumnya juga artefak skrip: setelah logout, skrip menekan tombol yang ternyata tidak ada di layar (akar masalahnya #13).

---

# Lanjutan 2: tiga perbaikan UX & keamanan

| # | Item | Perubahan | Verifikasi |
|---|---|---|---|
| 17 | **Save terkubur** (butuh 3× scroll) | `DailyTrackingScreen` dipecah: `LazyColumn` (`weight(1f)`) + **`SaveBar` sticky** dengan `navigationBarsPadding` + `HorizontalDivider`. Tombol Cancel di bar dihapus (back arrow + system back sudah ada). List `contentPadding` bawah dikurangi karena tak perlu lagi ruang untuk tombol di dalam daftar | Tanpa scroll, tombol "Update log" terukur di y≈2307–2362 (nav mulai ~2580) → tidak tertutup; tap → entri tersimpan, Home "1 of 7 days logged" |
| — | Copy Indonesia tertinggal | snackbar `"Tersimpan"` → `"Saved entry"` | terlihat saat menyimpan |
| 19 | **Tidak ada rate limit login** | `login()` membaca `login_fail_count` + `login_locked_until_millis`. Salah 5× → kunci **60 detik**, pesan menyebut sisa detik. Password benar **juga ditolak** selama kunci. Hitungan & kunci dibersihkan saat login/register sukses dan saat akun dihapus | Salah 5× → "Too many attempts. Try again in 60s."; percobaan ke-6 → "…43s"; password benar saat terkunci → "…26s"; setelah habis login berhasil, key kunci hilang dari disk |
| 20 | `attach()` bergantung pada urutan `MainActivity` | `LocalAuthRepository.attach(this)` dipindah ke `AthauraApp.onCreate()`; `MainActivity` tidak lagi menyentuh repository untuk hal ini | cold start: sesi, nama, baseline, dan "1 of 7 days logged" semuanya pulih |
