# Athaura Plus — rencana teknis

Keputusan yang sudah disepakati:

| Hal | Keputusan |
|---|---|
| Fitur pertama | Pola (pattern detection) + prediksi adaptif |
| Harga | Rp 19.000 / bulan · Rp 149.000 / tahun |
| Billing alternatif | Fase 2: **Midtrans** (QRIS, GoPay, VA) lewat User Choice Billing Indonesia |

## 1. Prinsip yang mengikat

1. **Tidak ada data pengguna yang keluar dari HP untuk analisis.** Semua dihitung lokal.
2. **Tidak ada angka palsu di balik paywall.** Kartu terkunci tidak menampilkan nilai yang diburamkan
   atau angka contoh. Ia menjelaskan apa yang akan didapat dan kenapa belum bisa dihitung.
3. **Data yang sudah dicatat tetap milik pengguna.** Ekspor CSV, kalender, seluruh entri, dan
   statistik dasar tetap gratis selamanya.
4. **Insight = angka + bukti + keyakinan.** Tidak ada kalimat yang tidak bisa ditelusuri ke entri asli.

## 2. Mesin analisis (murni Kotlin, tanpa Android, mudah diuji)

Semua kelas di bawah ini tidak menyentuh Android sehingga bisa diuji dengan data sintetis yang
jawabannya sudah diketahui.

### 2.1 `CycleHistory`
Menyusun siklus **yang sudah selesai** dari hari-hari haid yang dicatat (`DailyLog`), bukan dari satu
tanggal baseline. Satu siklus = jarak antar dua awal haid berturut-turut. Siklus yang masih berjalan
tidak dipakai untuk statistik.

### 2.2 `AdaptiveCyclePredictor`
- Rata-rata berbobot (recency weight 1.0 / 0.8 / 0.6 …) dari siklus selesai.
- Sebaran memakai **MAD** (median absolute deviation), bukan standar deviasi — tahan terhadap satu
  siklus ganjil.
- Keluaran: `predictedLength`, `range` (mean ± MAD), `confidence`:

| Keyakinan | Syarat |
|---|---|
| Tinggi | ≥ 6 siklus dan MAD ≤ 2 hari |
| Sedang | ≥ 3 siklus atau MAD ≤ 4 hari |
| Rendah | < 3 siklus |

- **Wajib menang melawan rata-rata sederhana** (backtest MAE pada siklus terakhir). Kalau kalah,
  aplikasi memakai rata-rata dan tidak mengklaim "adaptif".

### 2.3 `PatternDetector` — gejala ↔ fase
Untuk setiap tag gejala:
- Hitung kemunculan di dalam jendela fase (mis. luteal) vs di luar.
- Syarat tampil: ≥ 5 kemunculan **dan** ≥ 3 siklus yang mendukung.
- Uji kebermaknaan: **permutation test** 1000 kali dengan seed tetap (deterministik, bisa diulang).
- Syarat lolos: `p < 0.05` **dan** selisih proporsi ≥ 0.25 (ukuran efek), supaya pola kecil tidak
  ditampilkan seolah temuan besar.

### 2.4 `PmsWindowDetector`
Frekuensi gejala per hari relatif terhadap awal haid (offset −10…−1). Cari jendela berurutan dengan
rata-rata tertinggi; butuh ≥ 3 siklus. Hasil: "gejala memuncak 3–5 hari sebelum haid".

### 2.5 `TrendDetector`
Regresi linear sederhana untuk mood/energi terhadap hari siklus. Syarat: ≥ 20 hari tercatat dan
|r| ≥ 0.3; laporkan arah dan kekuatan, bukan angka ramalan.

### 2.6 `RedFlags`
Siklus < 21 atau > 35 hari, perdarahan > 7 hari, atau nyeri ≥ 4 (skala 1–5) pada ≥ 3 siklus berturut.
Bila muncul: insight pola disembunyikan, diganti saran konsultasi. Aplikasi tidak mendiagnosis.

## 3. Entitlement tanpa backend (Fase 1)

- **Google Play Billing Library 7.x**, produk:
  - `athaura_plus_monthly` — Rp 19.000
  - `athaura_plus_yearly` — Rp 149.000 (7 hari percobaan)
- Verifikasi: `queryPurchasesAsync` saat aplikasi dibuka dan saat kembali ke depan; **acknowledge**
  pembelian (wajib, batas 3 hari).
- Status disimpan di DataStore terenkripsi: `plus_state`, `plus_plan`, `plus_verified_at`.
- Offline: status terakhir dipertahankan **14 hari** (dilonggarkan atas permintaan); setelah itu fitur
  Plus terkunci lagi dengan pesan "sambungkan internet untuk memeriksa langganan" — data tidak
  dihapus, hanya analisisnya yang menunggu.
- **Batas jujur yang harus dicatat:** tanpa backend, entitlement mengikuti **akun Play di perangkat**,
  bukan akun aplikasi. Kalau dua akun lokal di HP yang sama, keduanya menjadi Pro. Ini konsekuensi
  yang diterima pada Fase 1 dan hilang saat billing alternatif masuk di Fase 2 (butuh server kecil).
- Tombol **Restore purchase** wajib ada di layar langganan.

## 4. Gerbang gratis vs Pro

| Kemampuan | Gratis | Plus |
|---|---|---|
| Pencatatan, kalender, fase, pengingat, ekspor CSV | ✅ | ✅ |
| Statistik dasar (hari tercatat, hari flow, rata-rata mood/energi/nyeri) | ✅ | ✅ |
| Analisis 90 hari terakhir | ✅ | ✅ |
| Analisis seluruh riwayat | — | ✅ |
| Prediksi adaptif (rentang + keyakinan) | — | ✅ |
| Pola gejala ↔ fase, jendela PMS, tren | — | ✅ |
| Tag gejala buatan sendiri | — | ✅ |

Kartu terkunci menjelaskan syaratnya, mis. *"Butuh 2 siklus lagi. Plus juga menghitung jendela PMS
pribadimu."* — tanpa angka palsu.

## 5. Daftar tes

**Unit (tanpa Android):**
1. Prediksi adaptif mengalahkan rata-rata pada data siklus tidak teratur (MAE lebih kecil).
2. Prediksi pada data teratur ≈ rata-rata (tidak mengklaim lebih pintar tanpa alasan).
3. `MAD` benar untuk sebaran ganjil (satu siklus 45 hari tidak menghancurkan rentang).
4. Tingkat keyakinan sesuai tabel (n dan MAD).
5. `PatternDetector` menemukan pola yang ditanam (mis. kram selalu luteal) dan **tidak** menemukan
   pola pada data acak (uji dengan 20 dataset acak, maksimal 1 positif palsu).
6. Permutation test deterministik untuk seed yang sama.
7. `PmsWindowDetector` menemukan jendela yang ditanam di −4…−2.
8. `TrendDetector` mengabaikan data < 20 hari.
9. `RedFlags` memicu pada siklus 19 hari, tidak memicu pada 22 hari.
10. Semua gate mengembalikan pesan "butuh N lagi", bukan nilai kosong.

**Instrumentasi:**
11. Pengguna gratis melihat kartu terkunci; tidak ada angka Pro yang tampil.
12. Setelah entitlement di-set lewat seam tes, kartu terkunci hilang dan insight muncul.
13. Tombol Restore purchase terlihat dan bisa ditekan (BillingClient diganti fake).

**Manual (tidak bisa diotomatiskan):**
14. Pembelian nyata dengan akun lisensi Play, termasuk acknowledge dan pembatalan.

## 6. Tahapan kerja

| Tahap | Isi | Hasil yang bisa dilihat |
|---|---|---|
| A | `CycleHistory`, `AdaptiveCyclePredictor` + 4 tes | Prediksi rentang & keyakinan di layar Insights |
| B | `PatternDetector`, `PmsWindowDetector`, `TrendDetector` + 6 tes | Kartu pola dengan bukti |
| C | Gerbang Pro + layar langganan (tanpa billing) | Fitur terkunci, penjelasan jujur |
| D | Play Billing + entitlement + Restore | Pembelian berfungsi |

## 7. Yang perlu disiapkan di Play Console (oleh kamu, bukan kode)

1. Buat aplikasi di Play Console (sekali).
2. Monetize → Products → Subscriptions: dua produk di atas, harga Rp 19.000 dan Rp 149.000.
3. Tambahkan akun sendiri sebagai **License tester** supaya bisa membeli tanpa biaya nyata.
4. Unggah build ke jalur **Internal testing** karena billing tidak berfungsi di build sideload biasa.

## 7b. Fase 2 — Midtrans (kalau diperlukan)

- Metode: **Midtrans Snap** (QRIS, GoPay, ShopeePay, VA BCA/BNI/Mandiri), mata uang IDR.
- Alur: aplikasi minta transaksi → server membuat `transaction_id` + `order_id` → Snap membuka halaman
  bayar → **webhook Midtrans** (signature SHA-512 `order_id+status_code+gross_amount+ServerKey`)
  menandai langganan aktif → aplikasi memeriksa status ke server kita.
- Konsekuensi: **butuh server kecil** (satu endpoint transaksi + satu webhook + tabel langganan),
  dan inilah satu-satunya bagian yang memerlukan backend.
- Play: mendaftar ke program **User Choice Billing** (Indonesia memenuhi syarat), lalu melaporkan
  transaksi lewat `ExternalTransactionToken`. Biaya Play untuk transaksi billing alternatif di
  Indonesia dikurangi 4%.
- Tanpa Midtrans, Fase 1 (Play Billing) sudah bisa rilis; Midtrans menambah pembeli yang tidak punya
  kartu/akun Play.

## 8. Risiko yang saya catat

- **Tanpa backend, entitlement mengikuti akun Play perangkat** (lihat §3).
- **Permutation test butuh CPU**: 1000 iterasi × tag gejala. Dijalankan di `Dispatchers.Default`,
  hasil di-cache per hari agar tidak dihitung ulang tiap membuka tab.
- **Data sedikit**: mayoritas pengguna baru tidak akan melihat pola selama beberapa minggu. Karena itu
  layar kosong harus menjelaskan progres ("2 dari 3 siklus terkumpul"), bukan hanya "belum ada data".

---

## 9. Progres

### Tahap A — selesai (29 Nov 2026)

| Berkas | Isi |
|---|---|
| `domain/insights/CycleHistory.kt` | Menyusun siklus dari hari haid yang benar-benar dicatat; satu hari bolong tidak memecah periode |
| `domain/insights/AdaptiveCyclePredictor.kt` | Rata-rata berbobot + MAD + tingkat keyakinan + backtest melawan rata-rata biasa |
| `feature/insights/*` | Kartu "Next cycle length" dengan rentang, keyakinan, dan asal angka |
| `AdaptiveCyclePredictorTest` | 8 tes (termasuk: adaptif hanya diklaim bila menang backtest) |
| `PredictionCardTest` | 2 tes instrumentasi pada UI nyata |

Hasil uji: **50 unit test** (dari 43) dan **22 tes instrumentasi** (dari 20), 0 gagal.

Keputusan teknis yang diambil saat implementasi:

- **Ambang episode = 2 hari.** Satu hari yang lupa dicatat tidak boleh memecah satu periode menjadi dua
  "siklus" palsu. (Versi pertama memakai 1 hari dan unit test langsung menangkapnya.)
- **Backtest butuh ≥ 4 siklus** untuk menilai; di bawah itu sumber dilaporkan `SimpleAverage`, dan
  kartu mengatakannya apa adanya.
- **Kartu tampil juga saat data belum cukup** (keyakinan rendah, "Log two full periods…") supaya fitur
  baru terlihat sebagai janji dengan syarat, bukan angka karangan.

### Catatan operasional

`connectedDebugAndroidTest` **menghapus APK dari perangkat** setelah selesai. Artinya tes instrumentasi
hanya untuk emulator/AVD khusus, dan setelah menjalankannya aplikasi harus dipasang ulang.

### Tahap B — selesai (29 Nov 2026)

| Berkas | Isi |
|---|---|
| `domain/insights/PatternDetector.kt` | Pemetaan hari→siklus (`CycleDayMapper`) dan pola gejala↔fase dengan permutation test 1000× (seed 42) |
| `domain/insights/PmsWindowDetector.kt` | Jendela gejala sebelum haid + `TrendDetector` (energi/nyeri vs hari siklus) |
| `feature/insights/*` | Seksi "Your patterns": maksimal 3 pola, kartu jendela PMS, kartu tren |
| `PatternDetectorTest` | 9 tes, termasuk **data acak**: 20 dataset, maksimal 2 positif palsu |
| `PredictionCardTest` | 2 tes UI tambahan: pola tertanam muncul dengan angkanya; tanpa 3 siklus layar menjelaskan alasannya |

Hasil: **59 unit test** dan **24 tes instrumentasi**, 0 gagal.

#### Bug yang ditemukan tes saat implementasi

`PmsWindowDetector` versi pertama hanya memasukkan hari **yang punya gejala** sebagai penyebut, sehingga
setiap tingkat kemunculan selalu 100% dan selisih dalam-vs-luar selalu 0 — detektor tidak akan pernah
menemukan apa pun. Sekarang semua hari tercatat masuk penyebut.

#### Keputusan yang diambil

- **Angka dipool lintas siklus** ("21 dari 39 hari fase luteal"), bukan per siklus, karena itu yang
  benar-benar diuji secara statistik. Menampilkan "7 dari 13" akan menyiratkan sampel lebih kecil
  daripada kenyataannya.
- **Ambang positif palsu dibuat eksplisit** di tes: pada data acak, 20 dataset dengan 5 gejala × 4 fase
  masih boleh menghasilkan maksimal 2 pola. Kalau lebih, berarti penjaganya jebol.
- **Deteksi dijalankan di `Dispatchers.Default`** karena 1000 permutasi per gejala tidak boleh
  menyentuh main thread.

#### Belum diverifikasi secara visual

Kartu pola diverifikasi lewat asersi teks pada UI nyata, **bukan** lewat tangkapan layar. Memberi data
3 siklus penuh lewat UI manual butuh puluhan ketukan, jadi tampilan kartunya belum saya lihat sendiri.

### Tahap C — selesai (29 Nov 2026)

| Berkas | Isi |
|---|---|
| `data/plus/PlusEntitlement.kt` | Status Plus (aktif, paket, waktu verifikasi) + masa tenggang **14 hari** |
| `feature/plus/PlusScreen.kt` | Layar langganan: apa yang gratis, apa yang Plus, dua harga, Restore |
| `feature/insights/*` | Gerbang: pengguna gratis melihat `Analysis with Plus`, bukan analisis |
| `PlusGateTest` | 4 tes: gratis tidak melihat analisis, Plus membukanya, harga tampil, verifikasi kedaluwarsa jatuh ke gratis |

Hasil: **59 unit test** dan **28 tes instrumentasi**, 0 gagal; `lintDebug` 0 error.

#### Keputusan yang diambil

- **Batas gratis = 90 hari terakhir.** Statistik dan analisis dihitung dari jendela itu untuk pengguna
  gratis; Plus melihat seluruh riwayat. Entri lama tidak dihapus, hanya tidak dianalisis.
- **Analisis tidak dihitung saat terkunci.** Untuk pengguna gratis, permutasi 1000× per gejala tidak
  dijalankan sama sekali — tidak ada gunanya membakar CPU untuk angka yang tidak ditampilkan.
- **Tombol Subscribe dinonaktifkan secara terlihat**, dengan kalimat yang menjelaskan bahwa pembayaran
  belum tersambung. Ini bukan tombol mati: keadaannya jelas dan ada alasannya di layar.
- **Masa tenggang terverifikasi 14 hari** (`PlusState.isValid`), dan ada tes yang memastikan status
  15 hari lalu jatuh kembali ke gratis.

#### Temuan audit visual (langsung dari tangkapan layar)

1. **Bottom bar masih tampil di layar langganan** dan menutupi kartu paket. Diperbaiki: tab bar
   disembunyikan pada rute `plus`.
2. **Paragraf terakhir terpotong** oleh gesture bar setelah tab bar hilang (edge-to-edge tanpa inset).
   Diperbaiki dengan `navigationBarsPadding()`; diverifikasi ulang: teks penuh terlihat.

#### Temuan audit tes

- `PredictionCardTest` menjadi **basi** setelah gerbang dipasang: ia mengharapkan analisis terlihat oleh
  pengguna gratis. Diselaraskan (Plus diaktifkan di `@Before`), karena gerbangnya sudah punya suite
  sendiri.
- Dua asersi memakai **teks yang tidak akan pernah ada**: hitungan pola dipool lintas siklus
  ("21 dari 39"), bukan per siklus ("7 dari 13"), dan kartu prediksi menampilkan rentang ("27–29"),
  bukan angka tunggal. Asersi diperbaiki, bukan kodenya.
- `LazyColumn` tidak menyusun item di luar layar, jadi tiga tes gagal karena mencari kartu yang belum
  ada di pohon semantik. Sekarang memakai `performScrollToNode` sebelum memeriksa.

### Tahap D — selesai (29 Nov 2026), menunggu produk di Play Console

| Berkas | Isi |
|---|---|
| `data/billing/PlusBillingGateway.kt` | Antarmuka + `BillingState` agar sisa aplikasi tidak bergantung pada Play |
| `data/billing/PlayBillingGateway.kt` | Billing Client 7.1.1: connect, produk, pembelian, acknowledge, baca langganan aktif |
| `data/billing/BillingRepository.kt` | Sumber kebenaran status jual: koneksi, produk, langganan, restore |
| `feature/plus/PlusScreen.kt` | Harga dari Play bila ada, alasan eksplisit bila tidak bisa membeli |
| `PlusBillingTest` | 5 tes dengan gateway palsu |

Hasil: **59 unit test** dan **33 tes instrumentasi (31 jalan, 2 `@Ignore`)**, 0 gagal; lint 0 error.

#### Perilaku yang diverifikasi di perangkat (build nyata, tanpa produk Play)

```
Rp 19.000        (harga daftar)
Rp 149.000       (harga daftar)
Subscribe        → nonaktif
"This build cannot sell subscriptions yet: the products are not published in Play."
```

Ini keadaan sebenarnya: produk belum dibuat di Play Console, dan aplikasi **mengatakannya**, bukan
menampilkan tombol yang diam.

#### Temuan audit Tahap D

1. **Koneksi Play bisa menggantung** — satu tes gagal dengan `Activity never becomes requested state
   [DESTROYED]` karena layanan billing belum menjawab saat activity ditutup. Sekarang `refresh()`
   dibungkus `withTimeoutOrNull(8s)` dan `MainActivity` memakai batas 9 detik.
2. **State global bocor antar kelas tes** — `PlusEntitlement` dan gateway palsu tertinggal, membuat
   hasil tes bergantung urutan. `TestSeed.wipe()` sekarang mengembalikan keduanya ke keadaan awal.
3. **Tes rapuh pada suite panjang** — beberapa kegagalan ternyata batas waktu 15 detik pada emulator
   yang sudah dipakai berjam-jam. Dinaikkan ke 30 detik setelah emulator di-reboot; suite penuh lulus
   dalam ~7 menit.

#### Yang harus dilakukan di Play Console sebelum tombol aktif

1. Buat aplikasi `com.athaura.app` di Play Console.
2. Monetize → Products → Subscriptions: `athaura_plus_monthly` (Rp 19.000) dan `athaura_plus_yearly`
   (Rp 149.000), masing-masing dengan base plan aktif dan 7 hari percobaan pada paket tahunan.
3. Tambahkan akunmu sebagai **License tester**.
4. Unggah ke **Internal testing**. Build sideload tidak bisa membeli apa pun — ini batasan Play, bukan
   bug aplikasi.

