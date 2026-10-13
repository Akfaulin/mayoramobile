# MAYORA MOBILE LANJUT: DOKUMENTASI SISTEM & ARSITEKTUR LENGKAP
### Sistem Distribusi Grosir, Kemitraan Reseller, Logistik Armada & Proof of Delivery (POD) Terintegrasi Supabase Cloud & WhatsApp Gateway

---

## 1. DESKRIPSI & RINGKASAN EKSEKUTIF SISTEM
**Mayora Mobile Lanjut** adalah aplikasi Android enterprise berbasis Kotlin yang dikembangkan untuk mendigitalkan rantai pasok (*supply chain*) produk FMCG PT Mayora Indah Tbk di Regional Hub Kediri. Aplikasi ini merupakan transformasi mobile dari web platform **Mayora Integrasi**, dirancang khusus untuk penggunaan smartphone layar portrait secara ergonomis, cepat, dan terhubung langsung ke cloud database **Supabase** serta gateway notifikasi WhatsApp **Fonnte** dan payment gateway **Midtrans**.

Aplikasi ini mengimplementasikan seluruh kebutuhan pada dokumen spesifikasi **SRS UTS (Kelompok 3)** dengan alur kerja 5 peran pengguna terintegrasi:
1. **Mitra Reseller**: Belanja grosir 22 produk Mayora, perhitungan diskon otomatis berbasis ambang belanja (*minimal purchase threshold*), simulasi pembayaran Midtrans QRIS/VA, dan penerimaan invoice resmi via WhatsApp.
2. **Kurir Logistik**: Pengelolaan tugas pengantaran armada mobil box resmi (*Daihatsu Gran Max Box 1.5 DOHC*), alur serah terima gudang, pencatatan kendala, hingga perekaman bukti serah terima sah (*Proof of Delivery - POD*) berupa foto, tanda tangan kanvas, dan koordinat GPS.
3. **Operasional Gudang**: Manajemen stok barang, pemenuhan barang (*order picking*), dan pelepasan pengiriman (*dispatch shipping*).
4. **Executive Administrator**: Monitoring performa seluruh cabang, persetujuan reseller baru, dan audit transaksi real-time.
5. **Regional Finance**: Rekapitulasi kas masuk/keluar, pemantauan status pelunasan faktur, dan konfirmasi pembayaran.

---

## 2. ARSITEKTUR TEKNOLOGI & STACK SISTEM

| Komponen | Teknologi / Library | Keterangan & Konfigurasi |
|---|---|---|
| **Bahasa Pemrograman** | Kotlin 1.9.x | Strict null safety, coroutine, and functional collections |
| **Sistem Operasi Target** | Android 7.0 (API 24) s/d Android 14 (API 34) | Dioptimalkan untuk mode portrait smartphone |
| **Desain & UI/UX** | Google Material Design 3 | MaterialCardView, TextInputLayout, BottomNavigationView, CoordinatorLayout |
| **Cloud Database** | **Supabase (PostgreSQL Cloud)** | URL: `https://bbpvnhnfwpmjslxedsfg.supabase.co`<br>Anon Key: `sb_publishable_4yoX6q6Ax9_JIePsFPKgHQ_HStA8NYu` |
| **Cloud Object Storage** | Supabase Storage (`pod_photos`) | Penyimpanan foto POD & foto struk pembayaran |
| **Database Offline** | SQLite (Android native Helper) | Cache offline transaksional untuk area minim sinyal |
| **Payment Gateway** | Midtrans Snap Sandbox | Client Key: `Mid-client-_7i6dgByX9M0-C4G`<br>Simulasi QRIS, BCA VA, Mandiri Bill |
| **WhatsApp Gateway** | Fonnte API (`api.fonnte.com/send`) | Token: `vJ5emDYhMAChaeKyecZ7`<br>Kirim invoice otomatis ke nomor pembeli (`628...`) |
| **Kamera & Canvas** | Camera Intent, Bitmap Canvas Base64 | Digital POD (Foto + Tanda Tangan interaktif) |
| **Geolokasi** | Android LocationManager (GPS Provider) | Rekam lintang & bujur kurir saat serah terima barang |
| **Audio & Notifikasi** | ToneGenerator & Firebase Cloud Messaging Simulator | Feedback suara beep ganda saat transaksi berhasil |

---

## 3. INTEGRASI BASIS DATA SUPABASE CLOUD

Sistem menggunakan Supabase REST API v1 sebagai sumber kebenaran (*single source of truth*) yang tersinkronisasi langsung dengan platform web.

### A. Tabel `products` (Katalog Master Produk)
Menyimpan 22 jenis produk FMCG resmi Mayora di regional Kediri:
```sql
CREATE TABLE products (
    id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    product_code VARCHAR(50) UNIQUE NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    category VARCHAR(50) NOT NULL,
    price DOUBLE PRECISION NOT NULL,
    stock INT NOT NULL DEFAULT 100,
    unit VARCHAR(30) DEFAULT 'Karton',
    image_url TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
```
*Kategori Produk yang didukung*: `COFFEE`, `BISCUIT`, `WAFER`, `CANDY`, `NOODLE / INSTANT`, `CHOCOLATE`.

### B. Tabel `orders` (Transaksi Pesanan Grosir)
Mencatat seluruh transaksi reseller dan status pemrosesan logistik:
```sql
CREATE TABLE orders (
    id BIGINT PRIMARY KEY GENERATED ALWAYS AS IDENTITY,
    calculation_code VARCHAR(50) UNIQUE NOT NULL,
    tracking_number VARCHAR(50) UNIQUE NOT NULL,
    store_name VARCHAR(150) NOT NULL,
    recipient_name VARCHAR(100) NOT NULL,
    recipient_phone VARCHAR(30) NOT NULL,
    shipping_address TEXT NOT NULL,
    item_count INT NOT NULL DEFAULT 1,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'unpaid', -- 'unpaid' | 'paid'
    shipping_status VARCHAR(30) NOT NULL DEFAULT 'ready',   -- 'ready' | 'packed' | 'shipped' | 'delivered'
    subtotal DOUBLE PRECISION NOT NULL DEFAULT 0,
    tier_discount_percent DOUBLE PRECISION NOT NULL DEFAULT 0,
    tier_discount_amount DOUBLE PRECISION NOT NULL DEFAULT 0,
    channel_discount_percent DOUBLE PRECISION NOT NULL DEFAULT 0,
    channel_discount_amount DOUBLE PRECISION NOT NULL DEFAULT 0,
    total DOUBLE PRECISION NOT NULL DEFAULT 0,
    payment_proof_url TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
```

---

## 4. ATURAN BISNIS & KALKULATOR KEMITRAAN RESELLER (SESUAI WEB & SRS)

Sesuai dokumen SRS KEL 3 UTS (`UR-01` & `UR-10`) dan halaman web `SalesCalculatorPage.jsx`, penentuan diskon **TIDAK DIPILIH SECARA MANUAL**, melainkan dihitung otomatis berdasarkan **Ambang Batas Nilai Belanja (Minimal Purchase)**:

```
[ Subtotal Belanja Grosir ]
         │
         ├── < Rp 4.000.000 ──────────────> [ Tier: GROSIR ]
         │                                   Diskon Channel: 0.50%
         │                                   Diskon Tier: 0.00%
         │
         ├── Rp 4.000.000 s/d 16.000.000 ─> [ Tier: SEMI GROSIR ]
         │                                   Diskon Channel: 0.25%
         │                                   Diskon Tier: 1.75%
         │
         └── >= Rp 16.000.000 ────────────> [ Tier: BIG GROSIR ]
                                             Diskon Channel: 0.75%
                                             Diskon Tier: 2.25%
```

### Rumus Perhitungan Diskon Bertingkat (*Cascading Discount*):
1. $\text{Tier Discount Amount} = \text{Subtotal} \times \left(\frac{\text{Tier Percent}}{100}\right)$
2. $\text{Subtotal Setelah Tier} = \text{Subtotal} - \text{Tier Discount Amount}$
3. $\text{Channel Discount Amount} = \text{Subtotal Setelah Tier} \times \left(\frac{\text{Channel Percent}}{100}\right)$
4. $\text{Total Netto} = \text{Subtotal} - (\text{Tier Discount Amount} + \text{Channel Discount Amount})$

Fitur ini dilengkapi dengan **Badge Status Kemitraan Interaktif** dan **Progress Bar** yang menginformasikan kepada reseller sisa nominal belanja yang dibutuhkan untuk naik ke tingkatan diskon berikutnya.

---

## 5. ALUR KERJA KURIR LOGISTIK (SESUAI SRS GAMBAR 4.20 - 4.22)

Alur kurir dirombak total agar setia pada spesifikasi dokumen kebutuhan SRS (menghapus fitur non-SRS seperti sensor suhu boks pendingin dan rute navigasi peta GPS eksternal).

### Informasi Armada Resmi:
- **Model Kendaraan**: Daihatsu Gran Max Box 1.5 DOHC
- **Nomor Polisi**: `AG 9421 PQR`
- **Kapasitas Angkut**: 1.500 kg
- **Pangkalan Hub**: Pusat Distribusi Logistik Regional Kediri

### Alur 4 Tahap Pengantaran:
```
[1. Siap Diambil] ────> [2. Dalam Antaran] ────> [3. Rekam Bukti POD] ────> [4. Terkirim (Selesai)]
(Pickup Gudang)          (Mobil Box Jalan)        (Foto, Tanda Tangan, GPS)   (Status Supabase Update)
```
1. **Tahap 1: Serah Terima dari Gudang (`ready` / `packed`)**
   - Kurir memilih order pada daftar tugas.
   - Menekan tombol **"Serah Terima dari Gudang"** untuk mengonfirmasi koli fisik dimuat ke mobil box.
   - Status pesanan di Supabase terupdate menjadi `shipped`.
2. **Tahap 2: Dalam Antaran (`shipped` / `in_transit`)**
   - Tersedia tombol cepat **"Hubungi Toko"** (Intent Dial `tel:...`).
   - Tersedia opsi **"Lapor Kendala"** jika toko tutup, penerima tidak ada di tempat, atau bencana alam.
3. **Tahap 3: Rekam Bukti Serah Terima Sah (*Proof of Delivery - POD*)**
   - Dilakukan di `PodActivity.kt` saat tiba di toko mitra:
     * **Foto Serah Terima**: Ambil langsung via kamera ponsel atau galeri.
     * **Tanda Tangan Digital**: Penerima membubuhkan tanda tangan langsung di layar sentuh pada `SignatureView`.
     * **Nama Penerima & Catatan**: Input identitas resmi penerima barang.
     * **Stempel GPS**: Mengunci koordinat latitude dan longitude kurir.
4. **Tahap 4: Konfirmasi Terkirim (`delivered`)**
   - Berkas foto diunggah ke Supabase Cloud Storage bucket `pod_photos`.
   - Status order di Supabase diperbarui menjadi `delivered`.
   - Kurir dapat melihat arsip bukti selesai kapan saja di `PodDetailActivity`.

---

## 6. NOTIFIKASI OTOMATIS WHATSAPP INVOICE (FONNTE GATEWAY)

Sistem mobile terhubung langsung dengan gateway WhatsApp resmi Fonnte (`https://api.fonnte.com/send`) menggunakan token web `vJ5emDYhMAChaeKyecZ7`.

### A. Normalisasi Nomor Telepon Otomatis:
Nomor telepon tujuan dibersihkan dan diformat ke standar internasional Indonesia:
- Format input: `0813-3597-4917` $\rightarrow$ Normalisasi: `6281335974917`.
- Jika nomor kosong atau berupa nomor dummy, otomatis dialihkan ke nomor pengujian resmi: `6281335974917`.
- Parameter API Fonnte: `countryCode = "0"` (mengikuti file `SendInvoiceWhatsApp.php` pada web).

### B. Template Pesan Invoice Resmi:
Template disamakan 100% dengan standar web Mayora Integrasi:
```text
Halo *{nama_pemilik}* (*{nama_toko}*) 👋
Pembayaran pesanan *{kode_pesanan}* telah kami terima (*LUNAS*). ✅

📦 *Rincian Pesanan:*
• {nama_produk} ({qty} ctn) — Rp {subtotal}
• Potongan Diskon Kemitraan: -Rp {diskon}

💰 *Total Bayar: Rp {total_bayar}* ({total_qty} ctn)

📄 Invoice resmi dapat dicek & dicetak langsung di *Dashboard Reseller*.
Pesanan segera disiapkan untuk pengiriman ke {alamat}. Terima kasih! 🙏✨
```

---

## 7. STRUKTUR & ORGANISASI KODE PROYEK

```
mayoramobilelanjut/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/mayoramobilelanjut/
│   │   │   ├── adapter/
│   │   │   │   ├── CartAdapter.kt           # Adapter daftar item dalam keranjang belanja
│   │   │   │   ├── CourierReportAdapter.kt   # Adapter riwayat laporan pengantaran kurir
│   │   │   │   ├── OrderAdapter.kt           # Adapter kartu pesanan & pelacakan status
│   │   │   │   ├── ProductAdapter.kt         # Adapter katalog produk & counter kuantitas
│   │   │   │   └── TaskAdapter.kt            # Adapter tugas pengantaran armada kurir
│   │   │   ├── model/
│   │   │   │   └── Models.kt                 # Data classes: Product, Order, User, Fleet, Shipment
│   │   │   ├── supabase/
│   │   │   │   └── SupabaseClient.kt         # Client REST API Supabase (Products, Orders, Storage)
│   │   │   ├── ui/
│   │   │   │   ├── LoginActivity.kt          # Autentikasi 5 role & registrasi mitra
│   │   │   │   ├── MainActivity.kt           # Host utama bottom navigation per role
│   │   │   │   ├── CatalogFragment.kt        # Katalog belanja, auto tier, checkout
│   │   │   │   ├── OrdersFragment.kt         # Riwayat pesanan, status pembayaran, Midtrans
│   │   │   │   ├── CourierFragment.kt        # Dashboard tugas armada kurir Gran Max
│   │   │   │   ├── PodActivity.kt            # Layar rekam POD (Kamera, Tanda Tangan, GPS)
│   │   │   │   ├── PodDetailActivity.kt      # Penampil bukti POD yang telah selesai
│   │   │   │   ├── CourierReportActivity.kt  # Laporan rekapitulasi harian kurir
│   │   │   │   └── ProfileRubricFragment.kt  # Info profil akun, uji WA invoice, logout
│   │   │   ├── util/
│   │   │   │   ├── AudioNotificationHelper.kt# Bunyi beep sukses/peringatan transaksi
│   │   │   │   ├── FormatUtils.kt            # Formatter mata uang Rupiah & tanggal
│   │   │   │   ├── LocationHelper.kt         # Pengambil koordinat GPS penerimaan barang
│   │   │   │   ├── MidtransHelper.kt         # Gateway simulasi pembayaran Midtrans Snap
│   │   │   │   ├── SessionManager.kt         # Manajemen sesi login & SharedPreferences
│   │   │   │   └── WhatsAppHelper.kt         # Pengirim invoice otomatis via Fonnte API
│   │   │   └── view/
│   │   │       └── SignatureView.kt          # Custom view kanvas gambar tanda tangan digital
│   │   ├── res/
│   │   │   ├── layout/                       # Berkas tata letak XML Material 3
│   │   │   ├── menu/                         # Menu bottom navigation & options menu
│   │   │   └── values/                       # colors.xml, strings.xml, themes.xml
```

---

## 8. AKUN PENGUJIAN SISTEM (SRS ROLE DEMO)

Untuk menguji seluruh sudut pandang operasional, telah disediakan akun siap pakai pada `LoginActivity`:

| Role Pengguna | Email Masuk | Kata Sandi | Halaman Utama |
|---|---|---|---|
| **Mitra Reseller** | `reseller@mayora.com` | `password` | Katalog Belanja Grosir & Keranjang |
| **Kurir Logistik** | `kurir@mayora.com` | `password` | Tugas Armada Pengantaran (Gran Max Box) |
| **Operasional Gudang** | `warehouse@mayora.com` | `password` | Stok Inventori & Picking Barang |
| **Executive Admin** | `admin@mayora.com` | `password` | Dashboard Eksekutif & Manajemen Reseller |
| **Finance Regional** | `finance@mayora.com` | `password` | Rekapitulasi Kas & Faktur Pembayaran |

---

## 9. PANDUAN RUNNING & INSTALASI APLIKASI

### Langkah 1: Prasyarat Lingkungan
- **JDK**: Versi 17 atau Embedded JBR Android Studio (`set JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr`).
- **Android SDK**: Build-Tools 34.0.0, Platform API 34.
- **Perangkat**: Smartphone Android fisik dengan USB Debugging aktif atau Android Emulator.

### Langkah 2: Kompilasi APK Debug
Buka terminal pada root direktori `mayoramobilelanjut` dan jalankan:
```bash
# Windows PowerShell / CMD
.\gradlew.bat assembleDebug
```
*Hasil APK*: `app/build/outputs/apk/debug/app-debug.apk`

### Langkah 3: Instalasi ke Smartphone
```bash
# Cek ketersediaan perangkat
adb devices

# Install APK ke perangkat
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Jalankan Activity Login
adb shell am start -n com.example.mayoramobilelanjut/.ui.LoginActivity
```

---

## 10. KESIMPULAN & VALIDASI SISTEM
Sistem **Mayora Mobile Lanjut** telah berhasil diselaraskan secara menyeluruh dengan:
1. **Dokumen SRS Kelompok 3 UTS**: Seluruh alur kalkulasi kemitraan, validasi transaksi, dan tahapan tugas kurir telah memenuhi spesifikasi kebutuhan.
2. **Platform Web Mayora Integrasi**: Menggunakan data produk asli Supabase, tabel transaksi yang sama, format mata uang, serta integrasi gateway Midtrans dan Fonnte WhatsApp yang identik.
3. **Kualitas Tampilan Mobile**: Bebas dari tabrakan status bar, bebas karakter rusak (*mojibake*), responsif di layar sentuh portrait, dan menyediakan alur kerja terpadu bagi seluruh pengguna ekosistem Mayora.

---

## 11. TIM PENGEMBANG & KONTRIBUTOR
- **Akfaulin Nuha** ([@Akfaulin](https://github.com/Akfaulin)) - *Repository Owner & Lead Developer*
- **Ali Shofwan / Shafw00n** ([@Shafw00n](https://github.com/Shafw00n)) - *Core Contributor & Mobile UI/UX Specialist*
