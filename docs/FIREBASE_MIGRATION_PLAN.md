# Rencana pindah ke Firebase

Status: **mode B (lokal dulu, cloud opsional) dipilih**. `google-services.json` sudah terpasang
(package `com.athaura.app`, project `period-track-e8950`), kode cloud aktif, build hijau.
Sisa satu langkah di console: aktifkan **Authentication → Email/Password** dan buat **Firestore**
(lihat bagian 8).
`INTERNET` permission sudah ditambahkan ke `AndroidManifest.xml` (build tetap hijau).

## 1. Yang berubah secara arsitektur

Sekarang: semua data di DataStore (lokal), account boundary = perangkat.
Sesudah: identitas pakai **Firebase Auth**, data pakai **Cloud Firestore**, DataStore tetap dipakai
sebagai cache/offline agar aplikasi tidak kosong saat sinyal buruk.

Poin desain yang tidak boleh dilanggar:

- `AuthRepository` sudah berupa interface → implementasi Firebase bisa masuk tanpa mengubah layar.
- Sumber kebenaran UI tetap `StateFlow` lokal (`LocalProfileStore`, `LocalTrackingStore`), diisi dari
  Firestore lalu ditulis balik ke Firestore (write-through dengan antrean saat offline).
- Tidak boleh ada klaim "tidak ada server / tidak diunggah" lagi di aplikasi. Kartu Privacy,
  subtitle layar auth, FAQ About, dan `docs/*` harus diperbarui bersamaan.

## 2. Skema Firestore

```
users/{uid}
  email, displayName, createdAt, consentCloud: true

users/{uid}/profile/main
  cycleLength, periodDuration, lastPeriodStart (Timestamp | null)

users/{uid}/logs/{yyyy-MM-dd}
  date, mood, flow, pain, energy, symptoms[], notes, updatedAt

users/{uid}/bookmarks/{articleId}
  savedAt

users/{uid}/settings/reminders
  dailyEnabled, dailyHour, dailyMinute, periodEnabled, periodDaysBefore, discreet
```

Alasan: log per dokumen (bukan satu array JSON) supaya dua perangkat tidak saling menimpa seluruh
riwayat; `updatedAt` untuk penyelesaian konflik last-write-wins per hari.

## 3. Aturan keamanan (draft)

```
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {
    match /users/{uid} {
      allow read, write: if request.auth != null && request.auth.uid == uid;

      match /{collection}/{docId} {
        allow read, write: if request.auth != null && request.auth.uid == uid;
      }
    }
    match /{document=**} { allow read, write: if false; }
  }
}
```

Catatan: data menstruasi termasuk data kesehatan. Jangan pernah membuka koleksi `users` untuk
publik, jangan menaruh data di `Analytics`/`Crashlytics`, dan aktifkan App Check sebelum rilis.

## 4. Urutan pekerjaan (tiap langkah build + uji di emulator)

1. Gradle: `firebase-bom`, `firebase-auth`, `firebase-firestore`; plugin `google-services` hanya
   aktif kalau `app/google-services.json` ada, supaya build tidak rusak di mesin tanpa config.
2. `FirebaseAuthRepository : AuthRepository` — register/login/logout/changePassword/switchTo
   memakai Firebase Auth; error map ke pesan yang sama seperti sekarang (tidak membocorkan email
   terdaftar atau tidak).
3. `FirestoreUserRepository` — profile, logs, bookmarks, reminder settings; `enableIndexedDbPersistence`
   untuk offline.
4. Sinkronisasi dua arah: pull saat login → isi store lokal; perubahan lokal → antrean tulis.
   Status sinkronisasi ditampilkan jujur ("Tersimpan di perangkat, menunggu sinkronisasi").
5. Migrasi data lokal yang sudah ada: setelah login Firebase pertama kali, tawarkan
   "Unggah entri di perangkat ini?" (per akun lokal, bukan otomatis).
6. Ubah teks yang tidak lagi benar: Privacy card, FAQ About, subtitle Register ("No server, no sync"),
   dan `docs/AUDIT_*`.
7. Uji: dua perangkat/akun, mode pesawat, hapus aplikasi lalu login ulang, aturan Firestore menolak
   uid lain.

## 5. Keputusan yang dibutuhkan sebelum mulai

- **Mode A — pindah penuh**: akun hanya di Firebase Auth, data wajib di cloud.
  Sederhana, tapi aplikasi tidak bisa dipakai tanpa akun dan data kesehatan selalu diunggah.
- **Mode B — lokal sebagai basis + cloud opsional** (rekomendasi): akun Firebase untuk sinkronisasi,
  data tetap bisa dipakai offline penuh, dan pengguna memilih "Sinkronkan ke cloud" (default mati
  sampai disetujui). Lebih banyak kerja, tapi jujur untuk aplikasi kesehatan.

## 6. Batasan yang harus disepakati

- **Akun lokal sekarang tidak bisa dimigrasikan dengan passwordnya** — password hanya tersimpan
  sebagai hash PBKDF2, jadi Firebase Auth tidak bisa membuat kredensial dari situ. Pilihannya:
  (a) pengguna mendaftar ulang di Firebase lalu data lokal diunggah, atau (b) minta password baru
  saat migrasi. Data (profil, log, bookmark) tetap bisa dibawa.
- Firebase butuh `google-services.json` dari project Firebase milikmu (package `com.athaura.app`),
  dan Email/Password harus diaktifkan di console. Tanpa itu aplikasi akan crash saat start,
  jadi kode Firebase baru akan diaktifkan setelah file itu ada.
- Biaya: kuota gratis Firestore (50k read/20k write per hari) cukup untuk aplikasi pribadi;
  di luar itu perlu Blaze.

## 7. Status implementasi (mode B)

Sudah ada di repo:

- `AndroidManifest.xml`: permission `INTERNET`.
- Gradle: Firebase BOM **33.7.0** (BOM 35 gagal: metadata Kotlin 2.4 vs compiler 2.2),
  `firebase-auth`, `firebase-firestore`, plugin `com.google.gms.google-services` 4.5.0 yang
  **hanya aktif kalau `app/google-services.json` ada**.
- `data/cloud/CloudSync.kt`: status, sign in / create cloud account, `upload()`, `restore()`,
  sign out. Upload menulis `users/{uid}/profile/main`, `logs/{yyyy-MM-dd}`, `bookmarks/{id}`,
  `meta/sync`; restore menggabungkan per tanggal (cloud menang untuk hari yang sama, entri lokal
  yang tidak ada di cloud tetap).
- `feature/profile/CloudBackupCard.kt`: kartu di Settings, **hanya tampil kalau Firebase
  terkonfigurasi**, default mati, teks menyatakan apa yang diunggah dan apa yang tidak
  (reminder tetap di perangkat).
- Kartu Privacy diperbarui: klaim "nothing is uploaded / no server" diganti dengan
  "cloud backup mati secara default…".

Belum bisa diuji: tanpa `google-services.json` yang benar, `FirebaseApp` tidak ada sehingga
kartu cloud tidak dirender. Yang sudah diverifikasi di emulator: aplikasi tetap jalan normal,
kartu cloud tidak muncul (tidak ada tombol mati), teks privasi baru tampil.

Blocker: file dari user berisi package `athaura.com`, sementara `applicationId` aplikasi
`com.athaura.app`. Plugin menolak dengan
`No matching client found for package name 'com.athaura.app'`.
Perbaikan: Firebase Console → project `period-track-e8950` → Add app → Android →
package `com.athaura.app` → unduh `google-services.json` → taruh di `app/google-services.json`.
Aktifkan juga Authentication (Email/Password) dan Cloud Firestore, lalu pasang aturan di bagian 3.

## 8. Hasil verifikasi di emulator (23 Nov 2026) — LULUS

Setelah Email/Password diaktifkan dan rules dipasang:

1. **Create cloud account** `kazu.cloud@example.com` → kartu berubah "Cloud backup is on · Signed in as …".
2. **Upload** → `Last cloud action finished on this phone.`, tanpa error di logcat.
3. **Isi Firestore dibaca ulang lewat REST API** (bukan UI):
   - `users/{uid}/profile/main`: `displayName=Kazu12`, `cycleLength=28`, `periodDuration=5`,
     `lastPeriodStartEpochDay=20776` (2026-11-19)
   - `users/{uid}/logs/2026-11-23`: `mood=Calm`, `flow=Heavy`, `date=20780`
   - `users/{uid}/bookmarks`: ada
4. **Rules diuji**: pemilik → 200; tanpa token → 403; akun Firebase lain → 403.
5. **Skenario HP baru**: aplikasi di-uninstall (data lokal hilang), install ulang, daftar lokal
   `k12@example.com`, Home kosong ("Set your last period"), lalu sign in cloud + **Restore** →
   Home kembali "DAY 5", "Next period Estimated Dec 17", "1 of 7 days logged".
6. Teks Register diubah: "This account lives on this phone. Cloud backup is optional and off until
   you turn it on." (sebelumnya "No server, no sync — yet" yang sudah tidak benar).

Catatan: uninstall menghapus setelan reminder (level perangkat), jadi pengingat perlu dinyalakan
ulang setelah install baru. Ini perilaku yang memang diharapkan.

## 8b. Hasil verifikasi lama (sebelum Auth diaktifkan)

- `google-services.json` versi 3 berisi client `com.athaura.app`, plugin ter-apply, build hijau.
- Kartu **Cloud backup** muncul di Settings setelah konfigurasi ada; sebelumnya tersembunyi.
- Menekan **Create cloud account** benar-benar memanggil Firebase dan gagal dengan
  `CONFIGURATION_NOT_FOUND` karena Email/Password belum diaktifkan di console. Pesan yang tampil
  di layar: "Cloud sign-in is not switched on for this project yet."
- Teks About diubah dari "local only" menjadi "on-device storage" agar tidak menyesatkan.

Langkah yang belum bisa diuji sampai console diaktifkan: sign in/create cloud account berhasil,
`upload()` menulis dokumen, `restore()` di akun kedua, dan aturan Firestore menolak uid lain.

## 9. Bug lain yang ketemu saat pengujian (sudah diperbaiki)

`ProfileViewModel.refreshAccounts()` membangun state baru dari `_uiState.value` **sebelum**
`LocalAuthRepository.accounts()` selesai (receiver dievaluasi lebih dulu), lalu menulis balik
snapshot lama. Efeknya: Settings menampilkan "Guest · No entries yet · Days logged 0" padahal
Home benar ("Kazu12 · DAY 5"). Diperbaiki dengan membaca daftar akun lebih dulu, baru `.copy()`.
Terverifikasi: Settings kembali menampilkan "Kazu12 · 1 day logged on this device".
