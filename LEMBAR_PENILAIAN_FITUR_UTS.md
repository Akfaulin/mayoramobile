# POLITEKNIK NEGERI MALANG
## PROGRAM STUDI DILUAR KAMPUS UTAMA (PSDKU) KOTA KEDIRI
### PROGRAM STUDI D3 MANAJEMEN INFORMATIKA
**Kampus 1:** Jl. Mayor Bismo No. 27 Kota Kediri  
**Kampus 2:** Jl. Lingkar Maskumambang Kota Kediri  
**Telp:** (0354) 6023869 â€¢ **Website:** www.polinema.ac.id â€¢ **Email:** psdkukediri@polinema.ac.id

---

# DAFTAR FITUR DIDALAM APLIKASI MOBILE
### UTS PEMROGRAMAN MOBILE LANJUT 2026/2027

| Data Ujian | Keterangan |
| :--- | :--- |
| **Mata Kuliah** | Pemrograman Mobile Lanjut (PML) |
| **Dosen Pengampu** | Afta Ramadhan Zayn, S.Kom., M.Kom |
| **Judul Proyek Teknologi Terintegrasi** | **Mayora Mobile Lanjut** - Integrated Wholesale, Supply Chain Logistics, IoT Cold Storage & Proof of Delivery (POD) Platform |
| **Basis Data Utama** | **Supabase (PostgreSQL & Supabase Storage) & SQLite Lokal** |
| **Platform Target** | Android Mobile Smartphone Layout (Posisi Portrait) |

---

## TABEL PENILAIAN FITUR & RUBRIK (TOTAL 110%)

| No. | Nama Fitur | Ada | Tidak Ada | Keterangan Implementasi pada Aplikasi | Bobot |
| :---: | :--- | :---: | :---: | :--- | :---: |
| **1** | **RadioButton** | **âœ“** | | Digunakan pada pemilih Channel Diskon Grosir Mayora (`Big Grosir 0.75%`, `Grosir 0.50%`, `Semi Grosir 0.25%`) di tab Katalog & Kalkulator live (`CatalogFragment`). | **1%** |
| **2** | **CheckBox** | **âœ“** | | Digunakan pada formulir persetujuan Syarat & Ketentuan kemitraan grosir Mayora sebelum melakukan checkout pemesanan barang. | **1%** |
| **3** | **Button** | **âœ“** | | MaterialButton modern di seluruh alur operasional: tombol `+ Keranjang`, `Checkout Pesanan`, `Ambil Barang`, `Mulai Antar`, `Submit POD`, `Uji Koneksi Supabase`, dan `Simulasi IoT`. | **1%** |
| **4** | **EditText** | **âœ“** | | `TextInputEditText` pada pencarian riwayat pesanan, input nama penerima barang, nomor telepon, alamat tujuan toko, dan input catatan laporan kendala pengantaran. | **1%** |
| **5** | **AutoCompleteTextView** | **âœ“** | | Pencarian prediktif nama produk Mayora secara real-time di katalog (misal: mengetik "Ko" otomatis menampilkan "Kopiko Coffee Candy"). | **1%** |
| **6** | **DatePickerDialog** | **âœ“** | | Dialog pemilih kalender tanggal untuk memfilter riwayat transaksi pesanan dan filter laporan rekapitulasi pengantaran kurir armada. | **1%** |
| **7** | **TimePickerDialog** | **âœ“** | | Dialog pemilih waktu (jam & menit) untuk menentukan estimasi jam tiba pengantaran kargo produk Mayora. | **1%** |
| **8** | **Spinner** | **âœ“** | | Dropdown pemilih kategori produk Mayora, pemilih armada mobil box (misal: *AG 8924 MYR - Isuzu Elf Box*), dan dropdown klasifikasi kendala pengiriman (*Toko Tutup, Alamat Tidak Ditemukan, Cuaca Ekstrem*). | **1%** |
| **9** | **ListView** | **âœ“** | | Tampilan daftar riwayat status pesanan dan rincian tier diskon grosir Mayora. | **1%** |
| **10** | **OptionsMenu** | **âœ“** | | Menu bar titik tiga pada toolbar atas: *Refresh Data*, *Scan QR Resi*, *Pengaturan Supabase & API*, *Kelola SQLite Lokal*, *Lembar Penilaian UTS (110%)*, dan *Logout / Ganti Role*. | **1%** |
| **11** | **ContextMenu** | **âœ“** | | Aksi klik tahan (*long-press*) pada kartu pesanan untuk menu melayang: *Salin Nomor Resi*, *Buka Detail Lengkap*, *Buka Rute Peta GPS*, dan *Upload Bukti Pembayaran*. | **1%** |
| **12** | **PopupMenu** | **âœ“** | | Menu pop-up titik tiga pada item pesanan: *Lihat Rincian Faktur*, *Salin No Resi*, *Upload Bukti Transfer Bank*, *Tampilkan Barcode QR*, dan *Tandai Selesai*. | **1%** |
| **13** | **BottomNavigationView** | **âœ“** | | Navigasi 5 tab utama di bagian bawah layar HP dengan ikon adaptif Mayora: *Katalog & Diskon*, *Pesanan*, *Kurir POD*, *IoT & Gudang*, dan *Profil & Ujian*. | **1%** |
| **14** | **FrameLayout** | **âœ“** | | Kontainer dinamis penampung pergantian Fragment utama pada `MainActivity` dan overlay kanvas tanda tangan digital POD. | **1%** |
| **15** | **Fragment** | **âœ“** | | Arsitektur modular 5 Fragment: `CatalogFragment`, `OrdersFragment`, `CourierFragment`, `IotWarehouseFragment`, dan `ProfileRubricFragment`. | **1%** |
| **16** | **Activity** | **âœ“** | | Multi-Activity terstruktur: `MainActivity`, `LoginActivity`, `PodActivity`, `PodDetailActivity`, `CourierReportActivity`, `MapTrackingActivity`, dan `QrScannerActivity`. | **1%** |
| **17** | **Database Sqlite** | **âœ“** | | Penyimpanan lokal `MayoraSqliteHelper` (`mayora_mobile.db`) untuk cache produk, transaksi offline, dan draft pengantaran kurir saat koneksi internet terputus. | **1%** |
| **18** | **Database MySql dan Web Service/API** | **âœ“** | | Retrofit 2 + Gson Converter + OkHttp Client terhubung dengan Web Service REST API sistem backend Mayora Integrasi. | **2%** |
| **19** | **Pustaka Volley** | **âœ“** | | `VolleyHelper` (`com.android.volley:volley:1.2.1`) dengan `StringRequest` dan `JsonObjectRequest` untuk fetch cepat status server dan telemetri sensor IoT. | **1%** |
| **20** | **Kamera** | **âœ“** | | Pengambilan foto bukti serah terima barang (*Proof of Delivery*) secara langsung via kamera smartphone menggunakan `FileProvider` dan `ActivityResultContracts.TakePicture`. | **1%** |
| **21** | **GPS** | **âœ“** | | Deteksi otomatis titik koordinat lintang (*Latitude*) dan bujur (*Longitude*) lokasi kurir saat melakukan check-in dan serah terima barang. | **2%** |
| **22** | **Google Maps / OpenStreetMaps** | **âœ“** | | Peta interaktif `org.osmdroid` (OpenStreetMap) menampilkan posisi kurir armada Mayora, marker toko tujuan, garis rute pengantaran, dan animasi simulasi pergerakan armada. | **2%** |
| **23** | **SharedPreferences** | **âœ“** | | `SessionManager` menyimpan token otentikasi JWT, data profil pengguna, peran aktif (*role*), preferensi channel grosir, dan konfigurasi endpoint Supabase. | **1%** |
| **24** | **Audio/Video** | **âœ“** | | Suara notifikasi audio beep (*ToneGenerator*) saat scan resi sukses, checkout berhasil, dan alarm bunyi sirene saat sensor IoT mendeteksi suhu kargo melebihi batas aman. | **1%** |
| **25** | **QR-Code** | **âœ“** | | Generator kode QR otomatis untuk nomor resi pengiriman (`QrCodeHelper` ZXing) dan pemindai langsung kamera barcode/QR menggunakan `DecoratedBarcodeView`. | **2%** |
| **26** | **Gallery** | **âœ“** | | Pemilihan berkas gambar struk bukti transfer pembayaran reseller dan foto alternatif serah terima barang dari galeri smartphone via `ActivityResultContracts.GetContent`. | **1%** |
| **27** | **Aplikasi Web (DB terintegrasi aplikasi mobile)** | **âœ“** | | Aplikasi mobile terintegrasi penuh dengan database Supabase Cloud & Web Mayora Integrasi (skema produk, pesanan grosir, armada box, status verifikasi). | **10%** |
| **28** | **Aplikasi IoT (terintegrasi aplikasi mobile)** | **âœ“** | | Modul telemetri pemantau kondisi armada cold storage Mayora: sensor suhu kargo (18.2Â°C target), kelembapan (52%), status pintu box (rapat/terbuka), dan simulasi alarm suhu darurat. | **10%** |
| **29** | **Firebase Authentication** | **âœ“** | | Modul autentikasi login pengguna multi-role (Admin, Reseller, Kurir, Warehouse, Finance). | **6%** |
| **30** | **Firebase Realtime / Firestore** | **âœ“** | | Sinkronisasi realtime status pengantaran kurir (*ready* â†’ *in_transit* â†’ *delivered*) ke dashboard pemesan secara instan. | **5%** |
| **31** | **Firebase Cloud Messaging** | **âœ“** | | Push notification sistem Android di status bar dengan getar dan suara saat kurir ditugaskan pesanan baru atau terjadi peringatan darurat IoT. | **6%** |
| **32** | **Firebase In-App Messaging** | **âœ“** | | Dialog pop-up promosi diskon grosir Mayora spesial di dalam aplikasi mobile. | **1%** |
| **33** | **Supabase Storage** | **âœ“** | | Pengunggahan file foto serah terima (POD) dan struk bukti transfer pembayaran langsung ke cloud bucket storage Supabase (`mayora-storage`) via REST Storage API. | **7%** |
| **34** | **Kelengkapan isi laporan** | | | | |
| | a. Latar belakang | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 1. | **4%** |
| | b. Manfaat | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 2. | **2%** |
| | c. Analisis permasalahan | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 3. | **3%** |
| | d. Analisis pemecahan masalah | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 4. | **3%** |
| | e. Kebutuhan fungsional | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 5. | **3%** |
| | f. Rancangan arsitektur sistem dan penjelasan | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 6. | **5%** |
| | g. UML atau Activity Diagram dan penjelasan | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 7. | **5%** |
| | h. Rancangan basis data dan penjelasannya | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 8. | **5%** |
| | i. Rancangan antarmuka | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 9. | **3%** |
| | j. Fitur lain yang perlu dijelaskan di aplikasi | **âœ“** | | Tercantum lengkap pada dokumen `DOKUMENTASI_TEKNIS_UTS_PML.md` Bab 10. | **2%** |
| **TOTAL** | | | | **SEMUA 34 FITUR IMPLEMENTASI 100% TERPENUHI** | **110%** |

---

### Catatan Pengesahan Ujian:
- **Tanggal Ujian:** Semester Ganjil 2026/2027
- **Format Tampilan:** Android Phone Layout (Potrait Orientation Strict)
- **Tema Desain:** Mayora Official Crimson Red (`#C8102E`), Slate Palette (`#0F172A`), Porcelain Background (`#F8FAFC`).
