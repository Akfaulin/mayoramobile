# DOKUMENTASI TEKNIS UAS PEMROGRAMAN MOBILE LANJUT
## Sistem Informasi Produk & Distribusi (SI-PRODIS) PT Mayora Indah Tbk — Integrasi Mobile Android & Web Portal

---

### a. Latar Belakang
Distribusi produk FMCG (Fast Moving Consumer Goods) seperti produk PT Mayora Indah Tbk melibatkan koordinasi intensif antara lima peran operasional: **Reseller (Toko Grosir)**, **Gudang (Warehouse)**, **Kurir Armada**, **Finance (Keuangan)**, dan **Administrator**. Permasalahan utama di lapangan meliputi pencatatan pemesanan manual yang lambat, ketidaksinkronan status pengemasan dan pengiriman, kesulitan melacak posisi kurir, risiko kerusakan kardus yang baru diketahui setelah serah terima, serta kerentanan keamanan data sensitif pelanggan pada penyimpanan perangkat mobile.

Oleh karena itu, dikembangkan sistem terintegrasi **SI-PRODIS Mayora** yang menggabungkan aplikasi **Mobile Android (Kotlin)** pada folder `mayoramobilelanjut` dengan **Portal Web (Laravel 12 + React/Vite Node.js + MySQL)** pada folder `mayoramobilelanjut-web`, dilengkapi penyimpanan gambar cloud **Supabase Storage**, notifikasi real-time **Firebase**, peta **OpenStreetMaps (OSRM + Polygon Geofence)**, **CameraX**, klasifikasi kondisi kemasan on-device **TensorFlow Lite**, **Enkripsi AES-256**, **Kotlin Coroutines CRUD**, **WebView**, dan asisten cerdas **Google Gemini AI**.

---

### b. Tujuan Pengembangan
1. Membangun ekosistem distribusi end-to-end 5 role yang tersinkronisasi antara Aplikasi Android (`mayoramobilelanjut`) dan Portal Web (`mayoramobilelanjut-web`) dalam satu basis data MySQL.
2. Menerapkan keamanan penyimpanan data sensitif menggunakan enkripsi simetris **AES-256-CBC** pada transaksi mobile dan backend.
3. Menjamin responsivitas antarmuka (bebas ANR/lag) dengan mengeksekusi seluruh transaksi database `SELECT`, `INSERT`, `UPDATE`, dan `DELETE` secara asinkron menggunakan **Kotlin Coroutines (`Dispatchers.IO`)**.
4. Mengoptimalkan proses *Proof of Delivery* (POD) lapangan melalui **CameraX** (auto-watermark GPS & timestamp), inspeksi kualitas kardus otomatis memakai **TensorFlow Lite (`.tflite`)**, dan penyimpanan foto bukti di **Supabase Storage**.
5. Memberikan transparansi pengiriman dan keputusan bisnis melalui **OpenStreetMaps** (routing OSRM + polygon geofence), **Firebase** (Auth, Realtime Database, FCM, In-App Messaging), **WebView**, serta **Gemini AI Assistant**.

---

### c. Gambaran Umum Aplikasi
Sistem terdiri dari dua komponen utama yang saling terintegrasi:
1. **Aplikasi Mobile Android (`mayoramobilelanjut`)** — Kotlin, Material Components, target SDK 35 (min SDK 25):
   - **Reseller:** Katalog produk & kalkulator diskon bertingkat (Grosir, Semi Grosir, Big Grosir), keranjang & checkout, pembayaran Midtrans (QRIS/VA/Simulasi Lunas + WebView), pelacakan 6 tahap + peta OSM, scan QR resi, dan Asisten AI Gemini.
   - **Kurir:** Daftar tugas terkelompok per toko (`StoreGroup`), aksi kurir 1x (Serah Terima POD langsung per toko / bulk), **CameraX POD** + inspeksi AI **TFLite** + tanda tangan digital + upload gambar **Supabase Storage**, lapor kendala, laporan DO 4 tab, dan peta rute multi-toko OSM.
   - **Gudang (Warehouse):** Dashboard gudang, penyesuaian stok SKU, bulk packing, bulk penugasan armada/kurir, dan penyelesaian kendala pengiriman.
   - **Admin:** Overview eksekutif, manajemen produk (CRUD), manajemen reseller & armada, monitoring laporan kurir & catatan tidak normal.
   - **Finance:** Rekap pemasukan & pengeluaran operasional, pencatatan & penghapusan kas via Coroutine, serta ekspor laporan keuangan PDF.
2. **Aplikasi Web (`mayoramobilelanjut-web`)** — Laravel 12 + React 18 + Vite (Node.js) + MySQL:
   - Menyediakan REST API Sanctum, dashboard web 5 role, halaman Laporan Kurir Admin yang menampilkan **badge hasil inspeksi AI TFLite** (`ai_quality_label` & `ai_quality_confidence`) serta tautan langsung foto POD di **Supabase Storage**, ditambah endpoint integrasi mobile `POST /api/mobile/fcm-token` dan `GET /api/mobile/aes-status`.

---

### d. Use Case & Skenario Penggunaan
| Aktor | Use Case Utama | Alur Singkat |
| :--- | :--- | :--- |
| **Reseller** | Checkout & Bayar Midtrans | Pilih SKU -> Kalkulator Tier otomatis -> Checkout (Coroutine INSERT + AES-256) -> Bayar via Midtrans / WebView -> Lacak 6 tahap & Peta OSM. |
| **Gudang** | Packing & Penugasan Kurir | Verifikasi order lunas -> Bulk Packing -> Bulk Assign ke Kurir & Armada -> Status berubah menjadi siap kirim. |
| **Kurir** | Serah Terima CameraX + TFLite | Buka tugas per toko -> Lihat rute OSRM + Geofence di OSM -> Ambil foto via **CameraX** -> AI **TFLite** menilai kondisi kardus -> Tanda tangan digital -> Foto diunggah ke **Supabase Storage** -> Data POD + label AI terkirim ke Laravel MySQL & Firebase Realtime DB. |
| **Finance** | Kelola Kas & Laporan PDF | Pantau omset lunas real-time -> Tambah/Hapus pengeluaran via Coroutines -> Cetak PDF laporan kas. |
| **Admin** | Monitoring, Audit AES & AI | Pantau KPI & kendala pengiriman di Mobile/WebView -> Audit ciphertext AES-256 -> Konsultasi strategi dengan **Gemini AI**. |

---

### e. Perancangan Basis Data & Keamanan Enkripsi AES-256
Pembagian penyimpanan data dalam arsitektur sistem:
1. **MySQL (`mayoramobilelanjut-web`)** — Data master & transaksi lengkap:
   - Tabel inti: `users` (+ kolom `fcm_token`), `resellers`, `products`, `discount_tiers`, `calculations` (orders), `calculation_items`, `shipments` (+ kolom `ai_quality_label`, `ai_quality_confidence`, `pod_photo`), `fleets`, `expenses`, `whatsapp_logs`.
   - Migrasi tambahan PML: `database/migrations/2026_12_09_000001_add_pml_mobile_integration_columns.php`.
2. **SQLite Lokal Offline Cache (`mayora_mobile.db`, v6)** — `MayoraSqliteHelper.kt`:
   - Tabel: `products`, `cart_items`, `orders`, `expenses`.
   - **Enkripsi AES-256-CBC (`util/AesCryptoHelper.kt` & `app/Support/AesCrypto.php`):**
     - Kunci 256-bit diturunkan menggunakan `SHA-256` dari `PML_AES_KEY`.
     - Setiap nilai menggunakan 16-byte random IV (`SecureRandom`) dan disimpan dalam format `ENC_AES::<Base64(IV || Ciphertext)>`.
     - Kolom terenkripsi otomatis: `orders.recipient_phone`, `orders.shipping_address`, `orders.pod_recipient`, `orders.pod_notes`, dan `expenses.notes`.
3. **Supabase Storage (`mayora-storage`)** — Penyimpanan khusus berkas gambar (foto POD CameraX, bukti transfer bank) yang menghasilkan URL publik untuk Android & Web.
4. **Firebase Realtime Database** — Node `/live_tracking/{orderCode}` (GPS armada) dan `/realtime_notifications/{role}` (notifikasi live lintas role).

---

### f. Arsitektur Sistem
```
+-------------------------------------------------------------------+
|             APLIKASI MOBILE ANDROID (Kotlin / SDK 35)             |
|  UI 5 Role + CameraX + TFLite (.tflite) + OSMDroid + WebView      |
|  Gemini AI (2.5 Flash) + AES-256 Helper + Coroutines Repository   |
+-----------+-----------------------+------------------+------------+
            | REST API (Retrofit)   | Upload Gambar    | Realtime & Push
            v                       v                  v
+-----------------------+  +------------------+  +------------------+
| PORTAL WEB LARAVEL    |  | SUPABASE STORAGE |  | FIREBASE         |
| mayoramobilelanjut-web|  | Bucket Gambar    |  | Auth, RTDB,      |
| React/Vite + MySQL    |  | (POD & Transfer) |  | FCM, In-App Msg  |
+-----------------------+  +------------------+  +------------------+
```

---

### g. Rincian Teknologi & Dependensi Utama
- **Android:** Kotlin 2.0.21, AGP 9.2.1, Material Components, Retrofit 2 + OkHttp 4, `kotlinx-coroutines-android:1.9.0`, `lifecycle-runtime-ktx:2.8.7`.
- **CameraX:** `camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view` versi `1.4.1`.
- **On-Device AI:** `org.tensorflow:tensorflow-lite:2.16.1` dengan model biner `assets/package_condition_model.tflite` (TFLite v3 FlatBuffer: FullyConnected `[1,6]->[1,2]` + Softmax `[1,2]`).
- **Generative AI (LLM):** Google Gemini REST API (`gemini-2.5-flash`) via OkHttp Coroutines.
- **Peta & Routing:** `org.osmdroid:osmdroid-android:6.1.18` + OSRM Driving Route API + Polygon Overlay.
- **Cloud & Realtime:** Firebase BoM `33.7.0` (`firebase-auth`, `firebase-database`, `firebase-messaging`, `firebase-inappmessaging-display`) + Supabase Storage REST API.
- **Web Backend & Frontend:** PHP 8.3, Laravel 12, MySQL, Node.js + Vite 8 + React.

---

### h. Alur Fitur Utama untuk Demo UAS
1. **Login & Pengaturan Cloud:** Tekan tahan (long-press) logo Mayora di halaman Login untuk mengatur Base URL Laravel (`mayoramobilelanjut-web`), Supabase URL/Key, dan **Gemini API Key**.
2. **Coroutines CRUD & AES-256:** Buat pesanan di Katalog (`INSERT`), ubah status (`UPDATE`), hapus pesanan di Riwayat (`DELETE`), lalu buka menu Toolbar **`🔐 Audit Enkripsi AES-256`** untuk melihat bukti ciphertext `ENC_AES::...` di SQLite.
3. **CameraX + TFLite + Supabase Storage:** Login sebagai **Kurir**, pilih toko -> **Serah Terima (POD)** -> klik **📸 CameraX POD** -> foto otomatis diberi watermark GPS/toko/jam -> kartu **🤖 AI TFLite** langsung menampilkan klasifikasi kondisi kemasan -> tanda tangan & kirim -> foto terunggah ke **Supabase Storage** dan tampil di Portal Web Admin (`AdminReportsPage`).
4. **OpenStreetMaps (OSRM + Polygon):** Klik **`🗺️ Peta Rute OSM`** di toolbar atau klik plat armada pada halaman Kurir -> peta menampilkan Polygon Zona Distribusi Kediri, Geofence 250 m, Multi-Marker, rute jalan raya OSRM, dan simulasi pergerakan armada yang mengirim GPS ke Firebase Realtime DB.
5. **WebView, Firebase In-App Messaging & Gemini AI:** Buka menu Toolbar -> pilih **`🌐 Portal Web (WebView)`**, **`🎉 Promo In-App Messaging`**, atau **`✨ Asisten AI (Gemini)`**.

---

### i. Panduan Setup Eksternal (Opsional untuk Mode Live Cloud Penuh)
1. **Menjalankan Web Backend (`mayoramobilelanjut-web`):**
   ```powershell
   cd "c:\Coding\semester 5\ptt\mayoramobilelanjut-web"
   php artisan migrate
   php artisan serve --host=0.0.0.0 --port=8000
   ```
2. **Mengaktifkan Firebase Native (Auth, RTDB, FCM, In-App Messaging):**
   - Buat proyek di [Firebase Console](https://console.firebase.google.com/), tambahkan aplikasi Android dengan package name `com.example.mayoramobilelanjut`.
   - Unduh file `google-services.json` dan letakkan di `c:\Coding\semester 5\ptt\mayoramobilelanjut\app\google-services.json`.
   - Gradle (`app/build.gradle.kts`) akan otomatis mengaktifkan plugin `com.google.gms.google-services` saat build ulang.
3. **Mengaktifkan Live Google Gemini AI:**
   - Ambil API Key gratis dari Google AI Studio (`aistudio.google.com/apikey`), lalu masukkan lewat tombol **Atur Gemini API Key** pada dialog `✨ Asisten AI (Gemini)` atau long-press logo di halaman Login.

---

### j. Hasil Implementasi dan Pengujian
| Pengujian | Metode | Hasil |
| :--- | :--- | :--- |
| Lint Backend PHP (`mayoramobilelanjut-web`) | `php -l` seluruh file baru & dimodifikasi | **Lulus (No syntax errors)** |
| Build Frontend Web React/Vite | `npm run build` di `mayoramobilelanjut-web` | **Lulus (`vite build` sukses 4.79s)** |
| Kompilasi APK Android (`mayoramobilelanjut`) | `.\gradlew.bat assembleDebug` | **Lulus (APK debug terbentuk)** |
| Unit Test Fitur PML (AES-256 & Model `.tflite`) | `.\gradlew.bat testDebugUnitTest` | **Lulus (`PmlFeaturesUnitTest` passed)** |
| Isolasi Folder Referensi | `git status` pada `mayoandroid` & `mayoraintegrasi` | **Aman (tidak tersentuh selama tugas UAS)** |
