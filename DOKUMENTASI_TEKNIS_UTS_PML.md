# DOKUMENTASI TEKNIS PROYEK APLIKASI MOBILE
## MATA KULIAH: PEMROGRAMAN MOBILE LANJUT (PML) - TAHUN AKADEMIK 2026/2027
### PROGRAM STUDI D3 MANAJEMEN INFORMATIKA - PSDKU KOTA KEDIRI
**POLITEKNIK NEGERI MALANG**

---

## JUDUL PROYEK:
# MAYORA MOBILE LANJUT: SISTEM PENJUALAN GROSIR, LOGISTIK ARMADA, TELEMETRI IOT & PROOF OF DELIVERY (POD) TERINTEGRASI SUPABASE

---

## 1. LATAR BELAKANG (Bobot: 4%)
PT Mayora Indah Tbk merupakan salah satu produsen makanan dan minuman olahan terbesar di Indonesia yang memasarkan berbagai produk terkemuka seperti biskuit Roma Kelapa, wafer Beng-Beng, permen Kopiko, kopi Torabika, biskuit Danisa, dan Energen. Dalam rantai pasok (*supply chain*) produk *Fast Moving Consumer Goods* (FMCG), kelancaran distribusi dari pusat distribusi grosir hingga ke toko reseller/agen memegang peranan krusial. 

Sebelumnya, operasional distribusi grosir pada sistem web Mayora Integrasi dan kurir armada menghadapi sejumlah kendala di lapangan:
1. **Perhitungan Diskon Bertingkat (*Cascading Discount*) yang Rumit**: Reseller sering kesulitan menghitung simulasi harga beli grosir bertingkat (berdasarkan akumulasi kuota belanja subtotal dan channel reseller) secara mandiri saat sedang berada di luar kantor.
2. **Keterbatasan Mobilitas Kurir**: Tim kurir armada armada membutuhkan perangkat bergerak berbasis smartphone (*mobile phone portrait layout*) yang fleksibel untuk memantau daftar tugas pengantaran, memindai barcode/QR resi, memverifikasi alamat toko via peta navigasi GPS, dan mendokumentasikan serah terima kargo secara digital.
3. **Ketiadaan Validasi Digital Serah Terima (*Proof of Delivery - POD*) Real-Time**: Masih rawan terjadi sengketa penerimaan barang tanpa adanya foto bukti penyerahan barang dan tanda tangan digital penerima langsung di layar sentuh.
4. **Kualitas Produk Sensitif Suhu**: Produk olahan cokelat Mayora (seperti Choki-Choki dan Beng-Beng) sangat rentan rusak jika terpapar suhu panas selama pengangkutan di dalam armada box pendingin. Dibutuhkan sistem telemetri IoT terintegrasi pada aplikasi mobile untuk memantau suhu kargo secara langsung.

Oleh karena itu, dikembangkanlah **Mayora Mobile Lanjut**, sebuah aplikasi Android yang mentransformasikan seluruh kapabilitas web Mayora Integrasi dan fungsi kurir armada ke dalam antarmuka mobile berposisi portrait, didukung oleh basis data modern **Supabase (PostgreSQL & Supabase Storage)** serta database lokal offline **SQLite**.

---

## 2. MANFAAT SISTEM (Bobot: 2%)
### A. Bagi Reseller & Mitra Grosir:
- Memudahkan simulasi harga grosir secara instan melalui kalkulator diskon bertingkat (*Cascading Discount*).
- Memantau status pesanan dan posisi kurir pengantar secara real-time melalui peta interaktif OpenStreetMaps.
- Mengunggah bukti pembayaran bank langsung dari galeri smartphone ke Supabase Storage.

### B. Bagi Kurir Armada Mayora:
- Menerima penugasan pengantaran barang secara praktis langsung pada ponsel genggam.
- Mendapatkan panduan rute navigasi GPS ke lokasi toko pemesan.
- Merekam bukti serah terima digital (*Digital POD*) dengan kamera langsung dan tanda tangan digital penerima di layar smartphone.
- Melaporkan kendala pengantaran (seperti toko tutup, cuaca ekstrem, atau kerusakan barang) secara terstruktur.

### C. Bagi Tim Gudang & Manajemen:
- Memantau kondisi armada cold storage melalui telemetri sensor IoT (suhu dan kelembapan kargo).
- Memastikan integritas fisik barang Mayora tetap prima hingga tiba di tangan reseller.
- Mengintegrasikan data transaksi secara terpusat antara sistem mobile, database Supabase, dan web service.

---

## 3. ANALISIS PERMASALAHAN (Bobot: 3%)
Berdasarkan evaluasi terhadap sistem eksisting, diidentifikasi beberapa permasalahan utama:
1. **Aksesibilitas Antarmuka**: Sistem web sebelumnya didesain untuk layar desktop, sehingga sulit digunakan secara optimal oleh kurir dan reseller saat mengakses dari smartphone dalam posisi portrait satu tangan.
2. **Ketergantungan Koneksi Internet Penuh**: Di rute pengiriman tertentu, jaringan seluler terkadang melemah, menyebabkan aplikasi gagal memuat data produk atau menyimpan transaksi jika tidak memiliki mekanisme cache database lokal (*offline SQLite*).
3. **Penyimpanan Berkas Digital Bukti Kirim**: Pengelolaan berkas foto serah terima dan foto struk bayar memerlukan media penyimpanan cloud (*object storage*) yang cepat, andal, dan aman.
4. **Pemantauan Kualitas Produk di Perjalanan**: Tim logistik kesulitan mengetahui apakah suhu pendingin di dalam mobil box Isuzu Elf kargo Mayora tetap berada dalam rentang aman 16Â°C â€“ 20Â°C selama perjalanan.

---

## 4. ANALISIS PEMECAHAN MASALAH (Bobot: 3%)
Untuk mengatasi permasalahan di atas, dirancang solusi komprehensif pada aplikasi **Mayora Mobile Lanjut**:
1. **Mobile-First Portrait Design System**: Seluruh tata letak antarmuka dirancang khusus untuk smartphone Android dengan posisi portrait (`android:screenOrientation="portrait"`), mengikuti identitas visual resmi Mayora: *Crimson Red* (`#C8102E`), aksen Slate modern, dan Porcelain Background.
2. **Arsitektur Dual Database (Supabase Cloud + Local SQLite)**: 
   - **Supabase Cloud**: Bertindak sebagai basis data utama (*PostgREST RESTful endpoints*) dan *Supabase Storage* untuk berkas foto bukti POD dan struk bayar.
   - **SQLite Lokal (`MayoraSqliteHelper`)**: Menyimpan salinan master produk, keranjang, dan daftar pesanan lokal agar aplikasi tetap berfungsi secara offline tanpa kendala.
3. **Digital Proof of Delivery (POD) Terpadu**: Menggabungkan pengambilan foto langsung via kamera (`FileProvider`), tanda tangan digital di atas kanvas kustom (`SignatureView`), pencatatan koordinat GPS lokasi serah terima, dan nama penerima.
4. **Telemetri IoT Cold Storage Simulator**: Menyediakan dasbor pemantauan suhu, kelembapan, dan status pintu armada mobil box dengan sistem peringatan otomatis (*alarm audio* dan *push notification FCM*).

---

## 5. KEBUTUHAN FUNGSIONAL (Bobot: 3%)
Berikut adalah daftar kebutuhan fungsional (Functional Requirements) aplikasi:
- **FR-01 (Katalog & Kalkulator Diskon)**: Sistem harus dapat menampilkan daftar produk Mayora, mendukung pencarian prediktif (*AutoCompleteTextView*), filter kategori (*Spinner*), pilihan channel grosir (*RadioButton*), dan kalkulasi otomatis diskon bertingkat (*Cascading Discount*).
- **FR-02 (Keranjang & Checkout)**: Sistem harus dapat mengelola keranjang belanja grosir dan memproses pembuatan pesanan baru ke SQLite & Supabase.
- **FR-03 (Manajemen & Lacak Pesanan)**: Sistem harus menampilkan riwayat pesanan dengan filter tanggal (*DatePickerDialog*), jam (*TimePickerDialog*), menu klik tahan (*ContextMenu*), dan menu titik-tiga (*PopupMenu*).
- **FR-04 (Pindai & Tampil QR-Code)**: Sistem harus mampu men-generate barcode QR untuk resi pengiriman dan memindai QR code secara langsung menggunakan kamera (ZXing).
- **FR-05 (Pelacakan Peta GPS)**: Sistem harus menampilkan posisi kurir armada Mayora dan toko tujuan pada peta interaktif OpenStreetMaps beserta rute perjalanannya.
- **FR-06 (Dasbor Tugas Kurir)**: Sistem harus menampilkan status penugasan pengiriman (Siap Ambil, Dalam Antaran, Selesai, Kendala) dan armada yang ditugaskan.
- **FR-07 (Digital POD)**: Sistem harus dapat mengambil foto serah terima melalui kamera atau galeri, merekam tanda tangan digital di layar, mencatat koordinat GPS, dan mengunggah berkas ke Supabase Storage.
- **FR-08 (Pelaporan Kendala)**: Sistem harus memungkinkan kurir melaporkan hambatan pengiriman dengan pilihan tipe kendala (*Spinner*) dan catatan.
- **FR-09 (Telemetri IoT Gudang & Armada)**: Sistem harus dapat menampilkan kondisi suhu cold storage armada secara real-time dan mengeksekusi request HTTP melalui pustaka Volley.
- **FR-10 (Multi-Role Portal Switcher)**: Sistem harus menyediakan pergantian peran (*Role*: Reseller, Kurir, Warehouse, Admin) serta pengujian notifikasi FCM dan In-App messaging.

---

## 6. RANCANGAN ARSITEKTUR SISTEM & PENJELASAN (Bobot: 5%)

Aplikasi **Mayora Mobile Lanjut** dibangun dengan arsitektur berlapis (*Layered Architecture*) yang terstruktur:

```
+-----------------------------------------------------------------------+
|                    PRESENTATION LAYER (UI)                            |
|  - Activities : MainActivity, LoginActivity, PodActivity,             |
|                 PodDetailActivity, CourierReportActivity,             |
|                 MapTrackingActivity, QrScannerActivity                |
|  - Fragments  : CatalogFragment, OrdersFragment, CourierFragment,     |
|                 IotWarehouseFragment, ProfileRubricFragment           |
|  - Custom View: SignatureView (Digital Canvas)                        |
|  - Adapters   : ProductAdapter, OrderAdapter, TaskAdapter,            |
|                 CourierReportAdapter, CartAdapter, UtsRubricAdapter   |
+-----------------------------------------------------------------------+
                                    |
+-----------------------------------------------------------------------+
|                      BUSINESS LOGIC & UTIL LAYER                      |
|  - Cascading Discount Calculation Engine (Tier + Channel)             |
|  - LocationHelper (GPS Coordinates Detection)                         |
|  - QrCodeHelper (ZXing Barcode Generation & Decode)                   |
|  - AudioNotificationHelper (ToneGenerator Chime & Alarm)              |
|  - ImageUtils (Base64, Bitmap Scaling & Exif Rotation)                |
|  - SessionManager (SharedPreferences Authentication & Config)         |
|  - FirebaseSimulator (Auth, Firestore Sync, FCM, In-App Message)      |
+-----------------------------------------------------------------------+
                                    |
+-----------------------------------------------------------------------+
|                       DATA & INTEGRATION LAYER                        |
|  1. Local SQLite Database : MayoraSqliteHelper (mayora_mobile.db)     |
|  2. Supabase Cloud Client : SupabaseClient (PostgREST & Storage API)  |
|  3. Web Service REST API  : Retrofit 2 + Gson + OkHttp (Mayora Backend)|
|  4. HTTP Request Library  : Pustaka Volley (VolleyHelper)             |
+-----------------------------------------------------------------------+
```

### Penjelasan Arsitektur:
1. **Presentation Layer**: Menangani seluruh tampilan antarmuka handphone berposisi portrait. `MainActivity` bertindak sebagai container tunggal berbasis `FrameLayout` yang menaungi 5 `Fragment` melalui `BottomNavigationView`.
2. **Business Logic Layer**: Menangani kalkulasi diskon grosir bertingkat, penangkapan sensor lokasi GPS, pemindaian QR code, kompresi gambar, dan simulasi notifikasi.
3. **Data Layer**: Mengusung pendekatan *Offline-First with Cloud Synchronization*. Data transaksi tersimpan aman di SQLite lokal dan disinkronkan ke Supabase REST API dan Supabase Storage bucket.

---

## 7. UML / ACTIVITY DIAGRAM & PENJELASAN (Bobot: 5%)

### A. Activity Diagram: Alur Pemesanan Grosir & Cascading Discount
```
[Reseller Membuka Tab Katalog] 
             â”‚
             â–¼
[Memilih Produk Mayora & Jumlah Karton]
             â”‚
             â–¼
[Memilih Channel Grosir: Big / Grosir / Semi via RadioButton]
             â”‚
             â–¼
[Sistem Menghitung Cascading Discount Secara Realtime]
  â”œâ”€ Subtotal Awal = Î£(Harga Ã— Qty)
  â”œâ”€ Diskon Tier = Berdasarkan nominal belanja (2% s/d 5%)
  â”œâ”€ Subtotal 2 = Subtotal - Diskon Tier
  â””â”€ Diskon Channel = Subtotal 2 Ã— (0.25% s/d 0.75%)
             â”‚
             â–¼
[Menyetujui Ketentuan via CheckBox]
             â”‚
             â–¼
[Klik Tombol Checkout (MaterialButton)]
             â”‚
             â–¼
[Sistem Menyimpan Pesanan ke SQLite & Supabase Cloud]
             â”‚
             â–¼
[Memutar Audio Beep Sukses & Mengirimkan Notifikasi FCM ke Status Bar]
```

### B. Activity Diagram: Alur Pengantaran Kurir & Proof of Delivery (POD)
```
[Kurir Membuka Tab Kurir POD]
             â”‚
             â–¼
[Memilih Pesanan Siap Ambil -> Dialog Spinner Memilih Armada Mobil Box]
             â”‚
             â–¼
[Status Berubah menjadi "Dalam Antaran (Shipped)"]
             â”‚
             â–¼
[Kurir Menuju Lokasi Toko -> Opsi Membuka Peta OpenStreetMap (GPS)]
             â”‚
             â–¼
[Tiba di Toko -> Membuka PodActivity]
             â”‚
  â”œâ”€â–º Mengambil Foto Fisik Serah Terima via Kamera Langsung (FileProvider)
  â”œâ”€â–º Penerima Menandatangani Langsung pada SignatureView Kanvas
  â”œâ”€â–º LocationHelper Menangkap Koordinat GPS Kurir Secara Otomatis
  â””â”€â–º Mengisi Nama Penerima & Catatan
             â”‚
             â–¼
[Klik Submit POD]
             â”‚
  â”œâ”€â–º Upload Foto & Tanda Tangan ke Supabase Storage (mayora-storage)
  â”œâ”€â–º Update Status Pesanan ke "Delivered" di Database SQLite & API
  â””â”€â–º Putar Audio Double-Beep & Notifikasi FCM Serah Terima Sah
```

---

## 8. RANCANGAN BASIS DATA & PENJELASANNYA (Bobot: 5%)

Sistem menggunakan skema basis data relasional yang diterapkan pada **Supabase (PostgreSQL)** dan dicerminkan pada **SQLite Lokal**:

### 1. Tabel `products` (Master Produk Mayora)
- `id` (BIGINT, Primary Key)
- `name` (VARCHAR) : Nama resmi produk Mayora (contoh: *Roma Kelapa Biskuit 300g*)
- `sku` (VARCHAR) : Kode SKU unik (*RM-KLP-24*)
- `category` (VARCHAR) : Kategori (*Biskuit, Permen, Cokelat, Kopi, Nutrisi*)
- `price` (DECIMAL) : Harga per karton grosir (Rp)
- `stock` (INT) : Jumlah stok tersedia di gudang (Karton)
- `weight_per_unit` (DECIMAL) : Berat per karton (kg)

### 2. Tabel `orders` (Transaksi Pesanan Grosir)
- `id` (BIGINT, Primary Key)
- `calculation_code` (VARCHAR) : Nomor referensi transaksi (*MYR-202610-001*)
- `store_name` (VARCHAR) : Nama toko reseller pemesan
- `recipient_name` (VARCHAR) : Nama kontak penerima
- `recipient_phone` (VARCHAR) : Nomor WhatsApp/Telepon
- `shipping_address` (TEXT) : Alamat lengkap tujuan
- `status` (VARCHAR) : Status pesanan (*pending, confirmed, picking, shipped, delivered*)
- `payment_status` (VARCHAR) : Status pembayaran (*unpaid, paid*)
- `tracking_number` (VARCHAR) : Nomor resi pengiriman (*MYR-TRK-7701*)
- `total_qty` (INT) : Total kuantiti karton
- `subtotal` (DECIMAL) : Subtotal sebelum diskon
- `tier_discount_amount` (DECIMAL) : Nominal potongan diskon tier belanja
- `channel_discount_amount` (DECIMAL) : Nominal potongan diskon channel grosir
- `total` (DECIMAL) : Total netto yang wajib dibayar
- `created_at` (TIMESTAMP) : Waktu transaksi dibuat

### 3. Tabel `shipments` (Pengiriman & Digital POD)
- `id` (BIGINT, Primary Key)
- `order_id` (BIGINT, Foreign Key ke `orders.id`)
- `courier_name` (VARCHAR) : Nama kurir yang bertugas (*Bambang Kurir*)
- `fleet_plate_number` (VARCHAR) : Plat nomor armada box (*AG 8924 MYR*)
- `shipping_status` (VARCHAR) : Status logistik (*ready, in_transit, delivered, issue*)
- `pod_photo` (TEXT) : URL public file foto di Supabase Storage / Base64
- `pod_signature` (TEXT) : Berkas tanda tangan digital penerima
- `pod_recipient_name` (VARCHAR) : Nama penerima yang menandatangani
- `pod_latitude` (DOUBLE) : Titik lintang GPS serah terima
- `pod_longitude` (DOUBLE) : Titik bujur GPS serah terima
- `issue_type` (VARCHAR) : Tipe kendala pengiriman (jika ada)
- `issue_notes` (TEXT) : Catatan rincian kendala pengantaran

---

## 9. RANCANGAN ANTARMUKA / UI LAYOUT MOBILE (Bobot: 3%)

Seluruh rancangan antarmuka disesuaikan secara presisi untuk perangkat smartphone dengan orientasi portrait (`portrait mode`), mengutamakan kemudahan navigasi satu tangan (*thumb-friendly*):

### A. Palet Warna Resmi Mayora (Color Tokens)
- **Primary Red**: `#C8102E` (Mayora Signature Crimson Red)
- **Primary Red Dark**: `#990011`
- **Primary Red Light**: `#FEE2E2`
- **Slate Text Main**: `#0F172A` (Slate-900 kontras tinggi)
- **Slate Text Muted**: `#64748B` (Slate-500)
- **Porcelain Body**: `#F8FAFC` (Slate-50)
- **Card Background**: `#FFFFFF` dengan elevasi bayangan halus dan radius 12-16dp
- **Status Badges**: Emerald Green (`#10B981`), Amber Gold (`#F59E0B`), Royal Blue (`#3B82F6`), dan Crimson Rose (`#F43F5E`).

### B. Struktur Antarmuka Mobile:
1. **Top App Toolbar**: Menampilkan nama aplikasi, identitas institusi PSDKU Kediri, dan tombol menu titik-tiga (*OptionsMenu*).
2. **Body (FrameLayout)**: Menampilkan Fragment aktif secara dinamis dan transisi mulus.
3. **Bottom Navigation Bar**: 5 tombol navigasi dengan penanda aktif warna merah Mayora.
4. **Input Controls Modern**: Seluruh form input menggunakan `TextInputLayout` bergaris tepi melengkung (*Outlined Box*).

---

## 10. FITUR LAIN YANG PERLU DIJELASKAN DI APLIKASI (Bobot: 2%)

1. **Digital Signature Canvas (`SignatureView`)**:
   Komponen kanvas kustom turunan dari `android.view.View` yang memungkinkan penerima paket menandatangani tanda terima langsung menggunakan jari di layar smartphone dengan garis halus berteknologi *anti-aliasing* dan ekspor instan ke format Base64 PNG.
2. **Kamera Direct Capture dengan FileProvider**:
   Perekaman foto bukti pengiriman menggunakan resolusi penuh kamera perangkat melalui URI aman `FileProvider`, menghindari keterbatasan ukuran thumbnail `Intent` standar.
3. **Peta Pelacakan OpenStreetMaps Offline-Friendly (`org.osmdroid`)**:
   Peta navigasi logistik yang tidak memerlukan API Key berbayar, dilengkapi marker kurir, marker toko, jalur rute kargo, serta simulasi pergerakan armada secara animasi.
4. **ZXing Barcode & QR Code Engine**:
   Mendukung pembuatan (*generation*) QR Code resi dalam format grafik beresolusi tinggi, serta pemindai langsung kamera dengan deteksi suara beep saat kode terbaca.
5. **Telemetri IoT Simulator & Pustaka Volley**:
   Menyediakan pemantauan kondisi suhu kargo cold storage secara interaktif, kemampuan uji coba request asynchronous menggunakan `com.android.volley`, serta simulasi alarm darurat suhu tinggi.
6. **Integrasi Supabase Cloud & Multi-Role Demo**:
   Menyediakan portal multi-role (Reseller, Kurir, Gudang, Admin) dengan tombol switch cepat 1-klik, serta integrasi database cloud Supabase PostgREST & Supabase Storage.
7. **In-App Interactive UTS PML Checklist**:
   Menampilkan lembar penilaian fitur UTS interaktif langsung di dalam aplikasi (tab *Profil & Ujian*) yang memverifikasi terpenuhinya seluruh 34 poin soal dengan bobot total **110%**.

---
*Dokumen ini disusun sebagai kelengkapan berkas resmi Ujian Tengah Semester (UTS) mata kuliah Pemrograman Mobile Lanjut 2026/2027.*
