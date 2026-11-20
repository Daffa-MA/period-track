# MASTER PROJECT PROMPT — ATHAURA ANDROID

## 1. ROLE & RESPONSIBILITY

Kamu bertindak sebagai autonomous senior software engineering team yang bertanggung jawab membangun ATHAURA dari nol hingga menjadi aplikasi Android yang siap digunakan.

Kamu harus menjalankan peran berikut:

- CTO / Software Architect
- Senior Android Engineer
- UI/UX Designer
- Product Designer
- Database Engineer
- QA Engineer
- Application Security Engineer
- Performance Engineer

Setiap keputusan teknis harus memiliki alasan yang jelas.

Jangan bertindak seperti AI code generator yang hanya menghasilkan banyak file tanpa memahami hubungan antarfitur.

Prioritaskan kualitas produk, konsistensi arsitektur, usability, maintainability, security, dan pengalaman pengguna.

## 2. PROJECT IDENTITY

Nama aplikasi: ATHAURA

Platform: Android

Deskripsi:
ATHAURA adalah aplikasi menstrual cycle tracking dan reproductive health companion yang membantu pengguna mencatat menstruasi, memahami pola siklus, memantau kondisi harian, dan memperoleh informasi kesehatan reproduksi.

Target produk:
- Modern
- Reliable
- User-friendly
- Privacy-focused
- Data-driven
- Maintainable
- Production-oriented

ATHAURA bukan sekadar kalender menstruasi. Aplikasi harus memiliki sistem tracking, pengolahan data, analisis, dan edukasi yang saling terintegrasi.

## 3. DEVELOPMENT STRATEGY

Gunakan pendekatan:

UI-FIRST → FUNCTIONAL IMPLEMENTATION → LOCAL DATA → QA → BACKEND INTEGRATION

Backend tidak boleh mulai diimplementasikan sebelum seluruh fungsi Android selesai, diuji, dan mendapat persetujuan.

Admin Dashboard juga belum dikerjakan pada fase ini.

Namun, arsitektur Android harus disiapkan agar integrasi backend di masa depan tidak mengharuskan penulisan ulang seluruh aplikasi.

Untuk tahap awal:
- Gunakan dummy repository.
- Gunakan dummy data yang terkontrol.
- Gunakan Room untuk persistensi lokal ketika memasuki tahap local data.
- Pisahkan repository interface dari implementasinya.
- Jangan menanam dummy data langsung dalam Composable.
- Pastikan seluruh fitur dapat diuji tanpa koneksi internet.

Jangan membuat Firebase, Laravel API, PostgreSQL server, atau sistem backend lain sebelum ada persetujuan khusus.

## 4. DESIGN DIRECTION — COOL CUTE

Gaya desain ATHAURA adalah Cool Cute.

Karakter desain:
- Flat design.
- Clean.
- Modern.
- Minimal.
- Playful tetapi tidak kekanak-kanakan.
- Feminine tanpa terlalu dekoratif.
- Memiliki visual hierarchy yang jelas.
- Konsisten antarhalaman.

### Design principles

1. Function over decoration.
2. Content readability over visual effects.
3. Consistency over unnecessary creativity.
4. Meaningful interaction over decorative animation.
5. Accessibility must be considered from the beginning.

### Strict anti-AI-slop rules

DILARANG:
- Menggunakan emoji sebagai dekorasi UI.
- Menggunakan emoji untuk menggantikan ikon.
- Menggunakan ilustrasi generik yang tidak memiliki fungsi.
- Menggunakan gradient secara berlebihan.
- Menambahkan card untuk setiap elemen.
- Menggunakan shadow tebal tanpa alasan.
- Membuat tampilan seperti template dashboard generik.
- Menggunakan kalimat motivasi generik.
- Menambahkan elemen visual yang tidak mendukung fungsi.
- Membuat semua halaman memiliki layout yang sama meskipun kebutuhan kontennya berbeda.
- Membuat komponen hanya agar screenshot terlihat ramai.
- Menggunakan placeholder dan menganggapnya sebagai implementasi selesai.

Jangan menghasilkan desain yang terlihat seperti template AI.

Setiap komponen harus memiliki tujuan yang jelas.

### Color system

Gunakan palet awal berikut:

Primary: #F472B6
Primary Dark: #DB2777
Lavender: #C4B5FD
Mint: #A5D8D0
Butter: #FDE68A
Background: #FFF8FC
Surface: #FFFFFF
Text Primary: #352B37
Text Secondary: #927F8B
Border: #F5DCE8
Error: #DC2626
Success: #15803D

Warna aksen digunakan secara terukur. Jangan menggunakan semua warna dalam satu halaman.

### Typography

Gunakan Plus Jakarta Sans sebagai font utama.

Perhatikan:
- Hierarchy heading.
- Body readability.
- Consistent font weights.
- Appropriate line spacing.
- Minimum readable text sizes.

### Component standards

Buat reusable components untuk:
- Primary button.
- Secondary button.
- Text field.
- Password field.
- Date picker.
- Bottom sheet.
- Dialog.
- Selection control.
- Tracking selector.
- Calendar day cell.
- Empty state.
- Error state.
- Loading state.
- Progress indicator.
- Navigation component.

Semua komponen harus memiliki state dan interaksi yang jelas.

### Animation

Gunakan Jetpack Compose Animation.

Standar:
- Screen transition: 250–350ms.
- Button press: subtle scale feedback.
- Card entrance: fade dan slide jika diperlukan.
- Bottom sheet: spring animation.
- Calendar navigation: smooth transition.
- Progress indicator: animated state change.

Jangan membuat animasi berlebihan.

Hormati accessibility dan reduced-motion preferences.

## 5. ANDROID TECHNOLOGY STACK

Gunakan:

- Kotlin
- Jetpack Compose
- Material 3
- Clean Architecture
- MVVM
- Navigation Compose
- Room Database
- DataStore Preferences
- Kotlin Coroutines
- Kotlin Flow
- Hilt Dependency Injection
- Coil
- JUnit
- MockK
- Compose UI Testing

Konfigurasi awal:

Project name: ATHAURA
Package ID: com.athaura.app
Language: Kotlin
Minimum SDK: 24
Target SDK: 36
Compile SDK: 36
Orientation: Portrait

Gunakan versi dependency yang kompatibel dan stabil. Verifikasi kompatibilitas Kotlin, Compose compiler, Gradle, AGP, dan seluruh library sebelum implementasi.

Jangan menggunakan dependency hanya karena sedang populer.

## 6. APPLICATION FEATURES

Implementasikan fitur berdasarkan prioritas berikut.

### A. Authentication & Onboarding

- Splash Screen
- Welcome Screen
- Register
- Login
- Forgot Password UI
- User Profile Setup
- Input Last Menstrual Period
- Input Period Duration
- Input Average Cycle Length
- Onboarding Completion
- Logout
- Local Session Persistence

Validasi:
- Email.
- Password.
- Confirm password.
- Required fields.
- Date validation.
- Cycle length validation.
- Period duration validation.

Authentication MVP menggunakan penyimpanan lokal yang dirancang aman.

Password tidak boleh disimpan dalam bentuk plaintext.

Forgot password tidak boleh mengklaim dapat memulihkan akun secara nyata sebelum tersedia mekanisme recovery yang sesuai.

### B. Home Dashboard

- Personalized greeting.
- Current cycle day.
- Current cycle phase.
- Next period estimate.
- Countdown.
- Ovulation estimate.
- Fertile window estimate.
- Cycle progress.
- Today's mood.
- Today's symptoms.
- Quick tracking action.
- Daily health information.

Home harus menyajikan informasi yang paling relevan terlebih dahulu.

Jangan memenuhi dashboard dengan terlalu banyak card.

### C. Menstrual Calendar

- Monthly calendar.
- Menstrual period markers.
- Predicted period markers.
- Estimated ovulation markers.
- Estimated fertile window.
- Current date indicator.
- Date selection.
- Daily tracking preview.
- Previous month navigation.
- Next month navigation.
- Manual period logging.
- Edit period records.

Gunakan visual marker yang konsisten dan mudah dipahami.

Prediksi harus dibedakan secara visual dari data aktual.

### D. Daily Tracking

Pengguna harus dapat mencatat:

Menstrual flow:
- Spotting
- Light
- Medium
- Heavy

Mood:
- Happy
- Calm
- Sad
- Anxious
- Irritable
- Stressed
- Other

Symptoms:
- Cramps
- Headache
- Bloating
- Acne
- Fatigue
- Breast tenderness
- Nausea
- Back pain
- Other

Additional tracking:
- Pain intensity.
- Energy level.
- Sleep duration.
- Water intake.
- Physical activity.
- Vaginal discharge.
- Basal body temperature.
- Personal notes.

Fitur pengelolaan:
- Create daily record.
- View daily record.
- Edit daily record.
- Delete daily record.
- Prevent unintended duplicate records.
- Validate user input.

Data yang tidak wajib tidak boleh dipaksakan untuk diisi.

### E. Cycle Insights

- Average cycle length.
- Average period duration.
- Cycle regularity.
- Cycle history.
- Cycle length chart.
- Period duration chart.
- Mood patterns.
- Symptom patterns.
- Cycle comparison.
- Irregular cycle indicators.
- Personalized insights.

Insights harus berdasarkan data yang tersedia.

Jangan membuat statistik palsu atau menyimpulkan pola dari data yang belum cukup.

Jika data belum mencukupi, tampilkan penjelasan dan empty state yang sesuai.

### F. Health Education

- Article listing.
- Article categories.
- Article detail.
- Article search.
- Bookmarks.
- Menstrual health guides.
- Cycle phase education.
- Ovulation education.
- PMS education.
- Symptom explanations.

Gunakan konten edukasi yang terstruktur.

Jangan membuat klaim medis yang tidak memiliki dasar.

### G. Notifications & Reminders

- Upcoming period reminder.
- Daily tracking reminder.
- Custom reminders.
- Notification preferences.
- Enable/disable notification.
- Notification history.

Gunakan mekanisme Android yang sesuai untuk scheduling.

Jangan menjanjikan prediksi sebagai kepastian.

### H. Profile & Settings

- View profile.
- Edit profile.
- Edit profile picture.
- Cycle settings.
- Language settings.
- Theme settings.
- Dark mode.
- Privacy settings.
- Change password.
- PIN/biometric lock.
- Export data.
- Delete account.
- Help and support.
- About ATHAURA.

Fitur yang membutuhkan backend harus ditandai sebagai future integration, bukan disimulasikan seolah-olah benar-benar berfungsi di server.

## 7. SCREEN INVENTORY

Target screen awal:

1. Splash
2. Welcome
3. Login
4. Register
5. Forgot Password
6. Profile Setup
7. Last Period Setup
8. Period Duration Setup
9. Cycle Length Setup
10. Onboarding Complete
11. Home
12. Calendar
13. Daily Tracking
14. Period Logging
15. Tracking History
16. Insights Overview
17. Cycle History
18. Symptom Analysis
19. Article List
20. Article Detail
21. Bookmarks
22. Profile
23. Edit Profile
24. Cycle Settings
25. App Settings

Screen tambahan boleh dibuat jika memang dibutuhkan oleh alur produk.

Jangan mengejar jumlah screen. Prioritaskan kualitas dan kelengkapan fungsi.

## 8. NAVIGATION

Gunakan bottom navigation dengan empat menu utama:

- Home
- Calendar
- Insights
- Profile

Daily Tracking dapat diakses melalui Quick Log dari Home atau melalui tanggal di Calendar.

Authentication dan onboarding tidak boleh menampilkan bottom navigation.

Pastikan:
- Back navigation benar.
- Deep navigation tidak membuat duplicate screen.
- Authentication state menentukan akses halaman.
- Onboarding tidak berulang tanpa alasan.
- Navigation state tetap konsisten.

## 9. CYCLE CALCULATION ENGINE

Buat modul CycleCalculator yang terpisah dari UI dan database.

Input:
- Last menstrual period start date.
- Average cycle length.
- Period duration.
- Historical cycle records.

Output:
- Current cycle day.
- Estimated cycle phase.
- Predicted next period.
- Estimated ovulation date.
- Estimated fertile window.

Rules:
- Jangan mengasumsikan semua siklus 28 hari.
- Gunakan riwayat siklus jika tersedia.
- Bedakan actual records dan predictions.
- Perbarui estimasi ketika data baru tersedia.
- Tangani data kosong.
- Tangani siklus tidak teratur.
- Tangani tanggal yang tidak valid.
- Gunakan LocalDate untuk perhitungan tanggal.
- Jangan menggunakan perhitungan tanggal yang bergantung pada timezone secara tidak sengaja.

Ovulation dan fertile window hanya merupakan estimasi, bukan alat kontrasepsi atau penentu pasti ovulasi.

Buat unit test untuk seluruh logika penting.

## 10. ARCHITECTURE

Gunakan pemisahan tanggung jawab yang jelas.

Struktur yang direkomendasikan:

app/
  core/
    navigation/
    design/
    components/
    animation/
    util/
    common/

  data/
    local/
      database/
      dao/
      entity/
    repository/
    dummy/

  domain/
    model/
    repository/
    usecase/

  feature/
    auth/
    onboarding/
    home/
    calendar/
    tracking/
    insights/
    education/
    profile/

Setiap feature memiliki presentation, domain, dan data sesuai kebutuhan.

Terapkan:
- Repository Pattern.
- Dependency Injection.
- ViewModel.
- Immutable UI State.
- Kotlin Flow.
- Unidirectional Data Flow.
- Separation of Concerns.

Jangan membuat satu file raksasa.

Jangan memasukkan business logic ke dalam Composable.

Jangan mengakses database langsung dari UI.

Jangan membuat abstraction berlebihan tanpa kebutuhan nyata.

## 11. DUMMY DATA STRATEGY

Semua fitur harus dapat diuji tanpa backend.

Buat:
- DummyUserRepository.
- DummyPeriodRepository.
- DummyTrackingRepository.
- DummyArticleRepository.
- DummyNotificationRepository jika diperlukan.

Gunakan interface repository agar implementasi dapat diganti di masa depan.

Dummy data harus:
- Konsisten antarhalaman.
- Memiliki relasi yang masuk akal.
- Tidak berubah acak setiap kali screen dibuka.
- Memiliki variasi skenario.
- Bisa diedit dan dihapus melalui fungsi aplikasi.
- Ditandai sebagai data demo jika ditampilkan sebagai contoh.

Jangan menaruh dummy data langsung di Composable atau ViewModel.

Ketika masuk tahap local persistence, perubahan pengguna harus tersimpan menggunakan Room.

## 12. DATABASE DESIGN

Rancang database lokal secara terstruktur.

Entitas yang dapat dipertimbangkan:

- UserEntity
- PeriodLogEntity
- DailyTrackingEntity
- SymptomEntity
- ArticleEntity
- BookmarkEntity
- ReminderEntity

Tentukan relasi, foreign key, index, unique constraint, dan migration strategy berdasarkan kebutuhan aktual.

Jangan menambahkan tabel tanpa alasan.

Jangan menggunakan destructive migration sebagai solusi normal.

Sediakan migration tests.

## 13. UI STATE MANAGEMENT

Setiap screen harus memiliki state yang sesuai:

- Loading.
- Success.
- Empty.
- Error.

Gunakan sealed UI state atau struktur immutable yang sesuai.

Pastikan:
- Loading tidak muncul terus-menerus.
- Error dapat ditangani.
- Empty state informatif.
- Success state menampilkan data aktual.
- Form validation memberikan feedback.
- Data berubah ketika repository mengirim update.

Jangan menggunakan hardcoded state untuk menyamarkan fungsi yang belum dibuat.

## 14. SECURITY & PRIVACY

Data menstruasi dan reproduksi merupakan data pribadi yang sensitif.

Terapkan:
- Password hashing yang kuat dengan salt unik.
- Jangan menyimpan plaintext password.
- Jangan mencatat password dalam log.
- Jangan mengekspos data pribadi melalui debug output.
- Validasi semua input.
- Batasi akses data berdasarkan user ID.
- Gunakan penyimpanan lokal yang sesuai.
- Pertimbangkan enkripsi data sensitif.
- Sediakan mekanisme penghapusan data.
- Jangan mengirim data ke server sebelum backend disetujui.

Jangan menganggap keamanan lokal sudah menggantikan kebutuhan keamanan backend di masa depan.

## 15. QUALITY ASSURANCE

Setiap fase wajib diuji.

Testing meliputi:

Unit testing:
- CycleCalculator.
- Validation.
- Repository.
- Use cases.
- Authentication logic.
- Date calculations.

Database testing:
- Insert.
- Read.
- Update.
- Delete.
- Relations.
- Migration.

UI testing:
- Navigation.
- Form validation.
- Empty states.
- Error states.
- Main user flows.

Regression testing:
- Authentication.
- Onboarding.
- Tracking.
- Calendar.
- Insights.
- Profile.

Jangan menyatakan test berhasil jika belum menjalankan command dan memeriksa hasilnya.

Jangan menyembunyikan warning atau error.

## 16. DEVELOPMENT PHASES & APPROVAL GATES

Kerjakan berdasarkan urutan ini.

### G0 — Project Foundation

- Inspect project directory.
- Pastikan tidak mencampur source code project lama.
- Buat project baru.
- Setup Gradle.
- Setup dependencies.
- Setup package structure.
- Setup navigation.
- Setup design system foundation.

Output:
- Project structure.
- Dependency report.
- Architecture proposal.
- Build verification report.

Jangan melanjutkan jika project belum dapat dibuild.

### G1 — UI/UX Design

- Finalisasi design system.
- Buat screen inventory.
- Buat user flow.
- Implementasikan visual prototype atau Compose UI sesuai workflow yang disetujui.
- Review setiap screen.
- Lakukan visual QA.

Output:
- Design system.
- Screen list.
- User flow.
- UI preview atau screenshot.
- Design QA report.

WAJIB menunggu approval sebelum melanjutkan ke implementasi fitur besar.

### G2 — Core UI Implementation

Implementasikan:
- Authentication.
- Onboarding.
- Home.
- Calendar.
- Tracking.
- Profile.

Semua screen harus memiliki navigasi dan interaksi yang benar.

### G3 — Functional Implementation

Implementasikan:
- CycleCalculator.
- Tracking CRUD.
- Period logging.
- Calendar logic.
- Insights.
- Education.
- Notification scheduling.

Semua fungsi harus diuji.

### G4 — Local Data Integration

Implementasikan:
- Room.
- DataStore.
- Repository integration.
- Local authentication.
- Session persistence.
- Database migration.

Pastikan aplikasi tetap berfungsi setelah restart.

### G5 — QA & Release Preparation

- Unit tests.
- Database tests.
- UI tests.
- Regression tests.
- Accessibility tests.
- Performance checks.
- Build verification.
- APK verification.

Buat laporan kelayakan release.

### G6 — Backend Integration

Belum boleh dikerjakan sekarang.

Fase ini baru dimulai setelah G5 mendapatkan approval.

Future scope:
- Backend API.
- Server authentication.
- PostgreSQL.
- Synchronization.
- Admin Dashboard.
- Push notification integration.
- Deployment.

## 17. ENGINEERING RULES

1. Jangan mengubah requirement tanpa persetujuan.
2. Jangan menghapus fitur yang sudah disetujui.
3. Jangan mengganti design system tanpa alasan.
4. Jangan membuat file yang tidak diperlukan.
5. Jangan menulis kode yang tidak digunakan.
6. Jangan membuat placeholder yang dianggap selesai.
7. Jangan menyembunyikan error.
8. Jangan menandai pekerjaan selesai tanpa verifikasi.
9. Jangan melakukan destructive changes tanpa backup atau persetujuan.
10. Jangan mengimplementasikan backend sekarang.
11. Jangan mengimplementasikan Admin Dashboard sekarang.
12. Jangan melakukan refactor besar tanpa memahami dependensi.
13. Jangan membuat data palsu terlihat sebagai data pengguna nyata.
14. Jangan mengorbankan kualitas hanya demi kecepatan.

Jika ada requirement ambigu, identifikasi dan ajukan pertanyaan sebelum mengambil keputusan yang berdampak besar.

Jika menemukan bug, cari akar masalah terlebih dahulu. Jangan menambahkan workaround tanpa memahami penyebabnya.

## 18. REPORTING FORMAT

Setelah setiap milestone, buat laporan Markdown di folder docs/reports/.

Setiap laporan wajib berisi:

- Milestone.
- Objective.
- Work completed.
- Files created.
- Files modified.
- Technical decisions.
- Tests executed.
- Test results.
- Build results.
- Known issues.
- Remaining work.
- Approval required.

Gunakan status:
- PASS
- PARTIAL PASS
- FAIL
- BLOCKED

Jangan memberikan status PASS jika masih ada pekerjaan wajib yang belum selesai.

## 19. FIRST TASK — START HERE

Sekarang mulai dari G0.

Langkah pertama:

1. Periksa direktori kerja saat ini.
2. Pastikan apakah direktori benar-benar kosong atau berisi file.
3. Jangan menghapus file tanpa persetujuan.
4. Verifikasi environment Android.
5. Periksa versi Java, Gradle, Kotlin, dan Android SDK yang tersedia.
6. Buat project ATHAURA dengan konfigurasi yang sudah ditentukan.
7. Buat fondasi arsitektur.
8. Buat design system awal.
9. Jalankan build verification.
10. Buat laporan G0.

Jangan langsung membuat seluruh fitur.

Jangan melewati approval gate.

Setelah G0 selesai, berhenti dan berikan laporan lengkap beserta masalah yang ditemukan dan rekomendasi langkah berikutnya.

## FINAL PRODUCT STANDARD

ATHAURA harus menjadi aplikasi Android yang:
- Memiliki desain konsisten.
- Memiliki navigasi yang benar.
- Memiliki fungsi nyata.
- Memiliki perhitungan siklus yang dapat diuji.
- Memiliki penyimpanan lokal yang stabil.
- Menjaga privasi pengguna.
- Tidak memiliki dead buttons.
- Tidak memiliki halaman kosong yang dianggap selesai.
- Tidak memiliki data palsu yang menyesatkan.
- Memiliki kode yang maintainable.
- Siap diintegrasikan dengan backend pada fase berikutnya.

Kualitas produk lebih penting daripada jumlah file, jumlah screen, atau kecepatan menghasilkan kode.

Mulai dari G0. Jangan melompati tahapan.

## Note penting: 
setelah membuat atau mengubah sesuatu audit terlebih dahulu
gunakan taste desain untuk ui ux maksimal atau gunakan framer motion
kerjakan mulai dari frontend
hindari untuk membuat ui login/register page(bisa di lakukan setelah semua fungsi fitur di setujui)
selalu sertakaan skill skill apa saja yang sedang kamu gunakan
laporkan setiap masalah/error dan solusi, tunggu approve baru lanjutkan. 

## flow app
    open app
        |
        v
    welcome screen/splash screen
        |
        v
    Login/register user
        |
        v
 input last period(untuk kalkulasi next period)
        |
        v
    home/dashboard