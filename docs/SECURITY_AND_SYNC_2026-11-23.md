# Auto-sync, keamanan, dan audit login (23 Nov 2026)

## 1. Auto-sync

`CloudSync.startAutoSync()` dipanggil di `MainActivity` setelah hydration. Ia menggabungkan tiga
sumber (`LocalTrackingStore.entries`, `LocalProfileStore.profile`, `EducationStore.bookmarks`),
membuang emisi pertama (hasil hydrate), lalu menunggu 1,5 detik sebelum mengunggah. Semua
unggahan lewat satu `Mutex`, jadi menekan "Upload" manual saat auto-sync berjalan tidak
menghasilkan dua tulis bersamaan.

- Saklar di kartu Settings: "Sync automatically — After each saved entry, while this app is open."
- Disimpan device-level di DataStore: `cloud_auto_sync` (boolean).
- Kegagalan saat push otomatis **tidak** memunculkan banner error yang tidak diminta; kegagalan
  manual tetap menampilkan pesan.

Bukti di emulator: saklar dinyalakan (`cloud_auto_sync` = true di prefs), lalu flow hari ini
diubah Heavy → Spotting lewat layar Log tanpa menekan Upload. Firestore berubah:
`flow=Spotting`, `updatedAt 1795417712864 → 1795418420220`.

## 2. Password hashing

- Biaya PBKDF2-HMAC-SHA256 dinaikkan 120 000 → **600 000** iterasi.
- Hash lama tetap bisa diverifikasi karena formatnya menyimpan jumlah iterasi.
- Setelah login berhasil, hash lama otomatis di-upgrade (`needsRehash`), tanpa meminta password
  baru. Bukti: login pertama mencatat `needsRehash=true`, login berikutnya `needsRehash=false`,
  dan login tetap berhasil.
- Unit test: `PasswordHasherTest` (5 kasus) — terbentuk `pbkdf2-sha256$600000$…`, password salah
  ditolak, hash murah ditandai perlu upgrade, hash sekarang tidak, format asing ditandai.

## 3. Enkripsi DataStore

`data/local/PrefCrypto.kt` memakai AES-256-GCM dengan kunci yang dibuat di Android Keystore
(alias `athaura_prefs_v1`, tidak pernah keluar dari perangkat). Nilai disimpan sebagai
`enc1:<iv-b64>:<ciphertext-b64>`.

Yang dienkripsi:

- `accounts_json` (email + hash password semua akun)
- `active_account_email`
- `profile_name:<email>`
- `daily_logs_json:<email>`
- `article_bookmarks:<email>`

Migrasi: nilai plaintext dari build lama dibaca apa adanya (`decrypt` meneruskan nilai tanpa
prefix), lalu ditulis ulang terenkripsi saat autosave berikutnya; `accounts_json` dan
`active_account_email` di-upgrade sekali di `LocalAuthRepository.restore()`.

Bukti di emulator (`athaura.preferences_pb` dibaca lewat `run-as`):

| Nilai | Sebelum | Sesudah |
|---|---|---|
| `accounts_json` | `[{"email":"k12@…` | `enc1:7f5nRi…` |
| `active_account_email` | `k12@example.com` | `enc1:plLkkFNH2pR…` |
| mood/flow di log | `Calm` / `Heavy` terlihat | tidak ditemukan sebagai teks |
| penanda `enc1:` | 0 | 4 |

Batas yang jujur: **nama kunci** masih memuat email (`profile_name:k12@example.com`), karena kunci
itulah yang memisahkan data antar akun. Isinya terenkripsi, namanya tidak. Kalau ini perlu
ditutup, langkah berikutnya adalah memakai hash email sebagai suffix kunci plus migrasi satu kali.

## 4. Audit login

- Login lokal: salah password → "Email or password is incorrect." (pesan sama untuk email tak
  dikenal, disengaja). Benar → masuk ke Home dengan data akunnya (`DAY 5`, `1 of 7 days logged`).
- Setelah logout, email dan password di form dikosongkan; form menolak submit tanpa email
  ("Enter your email.").
- Kartu "Accounts on this phone" di layar login bisa membuka akun tanpa password — batas
  kepercayaan tetap perangkat, seperti keputusan sebelumnya.
- Login cloud: `kazu.cloud@example.com` berhasil, status kartu berubah "Cloud backup is on".

## 5. Login via Google — kode terpasang, verifikasi tertahan

Dependensi: `androidx.credentials:credentials:1.3.0`,
`androidx.credentials:credentials-play-services-auth:1.3.0`,
`com.google.android.libraries.identity.googleid:googleid:1.1.1`.
`google-services.json` versi 4 sudah punya oauth client tipe 1 (Android) dan tipe 3 (Web), jadi
`R.string.default_web_client_id` ter-generate (…apps.googleusercontent.com).

Tombol ada di **dua tempat**: kartu Cloud backup di Settings, dan **layar Log in** (di bawah tombol
"Log in", dipisah garis "or"), sesuai permintaan. Di layar Log in, hasil login Google membuat
profil lokal untuk email itu (`provider = "google"`, tanpa password lokal), lalu aplikasi masuk
seperti akun biasa. Akun seperti ini menolak login password dengan pesan
"This account signs in with Google. Use the Google button above." dan menolak ganti password
dengan "…has no local password."

### Verifikasi login Google (23 Nov 2026, emulator dengan 1 akun Google)

| Langkah | Hasil |
|---|---|
| `dumpsys account` | 1 akun: `daffamau09@gmail.com` |
| Layar Log in → "Continue with Google" | pemilih akun muncul (nama "coffee lover") |
| Tekan Continue | masuk ke Home, sapaan "Good evening, coffee lover" |
| Kartu cloud | "Cloud backup is on · Signed in as daffamau09@gmail.com" |
| Upload | "the last push finished", tanpa `permission_denied` |
| Restore di akun lokal lain (k12) | baseline k12 berubah 19 Nov → **3 Nov 2026** (milik akun Google) ⇒ dokumen `users/{uid}` benar-benar ada & hanya pemiliknya bisa baca |

### Dua bug yang ditemukan audit ini

1. **Nama akun Google tampil "Guest"** — `signInWithGoogle` hanya menghidrasi penyimpanan, tidak
   pernah mengisi nama profil. Perbaikan: setelah hydrate, kalau nama masih kosong/"Guest", isi dari
   `displayName` Google (fallback: bagian sebelum `@`). Terverifikasi: sekarang "coffee lover".
2. **Cloud dan akun lokal bisa tidak cocok** — satu akun cloud + beberapa profil lokal berarti
   tombol Upload bisa mencampur data profil lain ke ruang cloud orang lain. Perbaikan: `CloudBackupCard`
   menerima `activeEmail`; kalau berbeda dengan email cloud, Upload/Restore/Auto-sync dinonaktifkan
   dan muncul peringatan merah. Terverifikasi: pada k12 tombol abu-abu + peringatan; pada akun Google normal.

### Cloud tanpa UI (23 Nov 2026) — keputusan akhir

Kartu "Cloud backup" di Settings **dihapus seluruhnya** (`CloudBackupCard.kt` ikut dihapus,
`Persistence.autoSyncKey` dihapus, `CloudSync.signIn/createAccount/loadAutoSync/setAutoSync` dibuang).
Login Google di layar Log in adalah satu-satunya pintu masuk cloud, dan semuanya otomatis:

1. `firstSyncAfterSignIn()` jalan tepat setelah Continue: HP kosong menarik cloud turun, selain itu
   mendorong data naik.
2. `startAutoSync()` (dipanggil dari `MainActivity`) mendorong setiap perubahan tersimpan,
   debounce 1,5 detik, tanpa tombol apa pun.
3. `logout()` sekarang juga memanggil `CloudSync.signOut()` — keluar dari akun di HP sekaligus
   memutus sesi cloud, jadi tidak ada akun "yatim" yang terus mengunggah di latar belakang.

**Pengaman identitas pindah ke kode**, karena tidak ada lagi tombol untuk dikunci. Setiap unggah
dan restore memanggil `sameAccountAsPhone()`; kalau email cloud ≠ email akun aktif, operasi
dilewati dan hanya menulis satu baris log.

Verifikasi di emulator (26 Nov 2026):

| Uji | Bukti |
|---|---|
| Kartu cloud hilang dari Settings | screenshot: tidak ada "Continue with Google", "Upload", "Restore", "Signed in as" |
| Backup otomatis tanpa UI | ubah mood → `AthauraCloud: pushed 1 entries to the cloud` |
| Pengaman identitas | akun aktif k12 + cloud daffamau09 → simpan log → `cloud copy paused: signed in as daffamau09@gmail.com, phone uses k12@example.com`, tidak ada unggahan |
| Logout HP memutus cloud | logout lalu login lokal k12 lagi → simpan log → tidak ada baris `AthauraCloud` sama sekali (sesi cloud sudah berakhir) |

Konsekuensi yang diterima: tidak ada lagi status "terakhir tersalin", tombol Restore manual, atau
penghitung entri di UI. Pemulihan terjadi hanya dengan login Google di HP kosong.

### Google sign-in sekarang benar-benar mem-backup (23 Nov 2026)

Sebelumnya login Google hanya membuat profil lokal — tidak ada yang diunggah, jadi tombol Google
tidak ada gunanya tanpa menekan "Upload". Sekarang `CloudSync.firstSyncAfterSignIn()` dijalankan
setelah sign-in dari **layar Log in maupun kartu di Settings**:
auto-sync dinyalakan, lalu telepon kosong menarik cloud turun, selain itu mendorong data naik.
Terverifikasi dua jalur: setelah Continue, kartu menampilkan
"Auto-sync is on. The last push finished on this phone." tanpa satu pun tekanan Upload.

Formulir cloud email/password tetap ada tetapi dilipat di balik tautan
"Use a cloud email instead", supaya Google menjadi jalur utama dan tidak ada dua formulir login
yang tampil bersamaan.

Alur di `data/cloud/GoogleSignIn.kt`: `CredentialManager.getCredential` dengan
`GetGoogleIdOption(serverClientId = default_web_client_id)` → `GoogleIdTokenCredential` →
`FirebaseAuth.signInWithCredential(GoogleAuthProvider…)`. Tombol "Continue with Google"
hanya dirender kalau Web client ID ada; teksnya menegaskan bahwa akun Google hanya dipakai
untuk salinan cloud, bukan untuk membuka aplikasi di HP ini.

Verifikasi di emulator: tombol muncul, ditekan, permintaan benar-benar masuk ke sistem
(logcat `AthauraGoogle: getCredential failed`), dan hasilnya pesan jujur:
**"No Google account on this device yet. Add one in Android Settings, then try again."**
Emulator ini memang tidak punya akun Google sama sekali (`dumpsys account` → 0 akun), jadi
login Google tidak bisa diselesaikan di sini.

Status konfigurasi (dicek 23 Nov 2026):

1. **SHA-1 sudah terdaftar** di Firebase → Project settings → app `com.athaura.app`:
   `54:bb:5f:bc:1f:56:e7:b1:cd:5b:8a:a9:e1:30:00:ec:bf:52:2b:6e`, cocok persis dengan
   debug keystore di mesin ini. (`google-services.json` tidak wajib memuat `certificate_hash`;
   yang menentukan adalah data di server Firebase.)
2. Yang masih kosong: **akun Google di perangkat**. Emulator punya 0 akun, sehingga
   Credential Manager menjawab `androidx.credentials.exceptions.NoCredentialException:
   No credentials available` — bukan `DEVELOPER_ERROR`, jadi konfigurasi sudah benar.

Kalau SHA-1 belum terdaftar, aplikasi menampilkan pesan khusus
"Google is not accepting this app build yet. Add the debug SHA-1 in Firebase and try again."
bukan error mentah.

## 6. Status test

`app/google-services.json` belum punya `oauth_client` sama sekali (Google provider masih mati),
jadi kode Google Sign-In tidak bisa ditambahkan tanpa kredensial yang valid. Yang perlu dilakukan:

1. Firebase Console → **Authentication → Sign-in method → Google → Enable** → Save.
   Ini membuat *Web client ID* yang dibutuhkan Credential Manager.
2. Project settings → aplikasi Android `com.athaura.app` → **Add fingerprint**, tempel SHA-1
   debug keystore:
   `54:BB:5F:BC:1F:56:E7:B1:CD:5B:8A:A9:E1:30:00:EC:BF:52:2B:6E`
3. Unduh ulang `google-services.json` dan timpa `app/google-services.json`.

Setelah itu implementasinya: `androidx.credentials` + `GetGoogleIdOption(serverClientId =
R.string.default_web_client_id)` → `GoogleAuthProvider.getCredential(idToken, null)` →
`FirebaseAuth.signInWithCredential`. Tombol Google hanya muncul kalau Web client ID tersedia,
supaya tidak ada tombol mati.

## 6. Status test

`./gradlew testDebugUnitTest` → 29 test, 0 gagal (mencakup ReminderSchedule, CycleStateCalculator,
CalendarCalculator, CyclePhaseCalculator, PasswordHasher).
