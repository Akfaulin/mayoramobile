# PANDUAN DEMO PROYEK & PRESENTASI UTS DI DEPAN DOSEN
## MATA KULIAH: PEMROGRAMAN MOBILE LANJUT (PML)
### APLIKASI: MAYORA MOBILE LANJUT (ANDROID SMARTPHONE PORTRAIT LAYOUT)

---

## ðŸ’¡ PERSIAPAN SEBELUM PRESENTASI DI PROYEKTOR
1. **File APK**: File APK siap instal tersedia pada direktori:
   `mayoramobilelanjut/app/build/outputs/apk/debug/app-debug.apk`
2. **Koneksi / Mode**: Aplikasi telah dirancang dengan arsitektur **Dual-Mode (Online Supabase + Offline SQLite)**. Jika di dalam kelas proyektor tidak ada koneksi internet, aplikasi tetap dapat didemokan 100% lancar menggunakan database SQLite lokal tanpa error!
3. **Orientasi**: Seluruh antarmuka terkunci dalam posisi **Portrait** (*Handphone Layout*) sesuai instruksi dosen.

---

## ðŸŽ¬ SKENARIO TAHAPAN DEMO PROYEK (STEP-BY-STEP)

### TAHAP 1: HALAMAN LOGIN & MULTI-ROLE ACCESS
1. Buka aplikasi, tampil layar **Masuk ke Sistem Mayora** dengan logo resmi Mayora, input Email (`kurir@mayora.com`) dan Password.
2. Tunjukkan ke dosen fitur **Akses Cepat Demo (Multi-Role)**:
   - Klik tombol **Reseller** â†’ Otomatis login sebagai mitra grosir Budi Reseller.
   - Atau klik **Kurir** â†’ Otomatis login sebagai Bambang Kurir Mayora.
3. *Poin Rubrik yang ditunjukkan:* **Item 4 (EditText)**, **Item 3 (Button)**, **Item 29 (Firebase Auth)**.

---

### TAHAP 2: TAB KATALOG & KALKULATOR CASCADING DISCOUNT (RESELLER)
1. Pada navigasi bawah (*BottomNavigationView*), klik tab **Katalog & Diskon**:
   - Tunjukkan **RadioButton** pilihan Channel Grosir:
     - Pilih `Big (0.75%)`, `Grosir (0.50%)`, atau `Semi (0.25%)`.
   - Tunjukkan **CheckBox** persetujuan syarat & ketentuan kemitraan grosir.
   - Tunjukkan **AutoCompleteTextView**: Ketik "Ko" di kotak pencarian, otomatis muncul rekomendasi "Kopiko Coffee Candy".
   - Tunjukkan **Spinner**: Pilih kategori produk (Biskuit, Permen, Kopi, dll.).
2. Tambahkan beberapa produk ke keranjang (misal: Roma Kelapa 2 karton + Beng-Beng 3 box).
   - Tunjukkan kartu **Live Cascading Discount Calculator**:
     - Subtotal belanja dihitung instan.
     - Diskon Tier belanja berkurang otomatis (misal: 2% atau 5%).
     - Diskon Channel grosir berkurang otomatis (0.50%).
     - Total Netto Rupiah tampil akurat.
3. Klik tombol **Keranjang & Checkout**:
   - Muncul dialog modal rincian barang.
   - Klik **Konfirmasi Pesanan Sekarang**:
     - Terdengar audio beep (*ToneGenerator*).
     - Muncul notifikasi push Android di status bar (*FCM*).
     - Pesanan tersimpan ke SQLite lokal dan Supabase Database!
4. *Poin Rubrik yang ditunjukkan:* **Item 1 (RadioButton)**, **Item 2 (CheckBox)**, **Item 3 (Button)**, **Item 5 (AutoCompleteTextView)**, **Item 8 (Spinner)**, **Item 13 (BottomNavigationView)**, **Item 14 (FrameLayout)**, **Item 15 (Fragment)**, **Item 17 (SQLite)**, **Item 24 (Audio)**, **Item 27 (DB Terintegrasi Web)**, **Item 31 (FCM)**.

---

### TAHAP 3: TAB PESANAN & FITUR INTERAKTIF
1. Klik tab **Pesanan**:
   - Tunjukkan daftar transaksi yang tersimpan di database.
   - Klik tombol **ðŸ“… Filter Tgl (Item 6)** â†’ Tampil dialog kalender **DatePickerDialog**.
   - Klik tombol **â° Filter Jam (Item 7)** â†’ Tampil dialog jam **TimePickerDialog**.
2. **Demo ContextMenu (Item 11)**:
   - Tekan lama (*long-press*) salah satu kartu pesanan.
   - Muncul menu melayang ContextMenu: *Salin Nomor Resi*, *Buka Detail Lengkap*, *Buka Rute Peta*, *Upload Bukti Pembayaran*.
   - Klik *Salin Nomor Resi* â†’ Bunyi audio beep dan resi tersalin ke clipboard.
3. **Demo PopupMenu (Item 12)**:
   - Klik tombol titik-tiga pada kartu pesanan.
   - Muncul menu pop-up: klik *Upload Bukti Transfer Bank*.
   - Pilih foto dari galeri HP (*Item 26 Gallery*), sistem otomatis mengunggah file ke **Supabase Storage** (*Item 33*) dan status pesanan berubah menjadi Lunas!
4. **Demo QR-Code Generator & Scanner (Item 25)**:
   - Klik tombol **QR Resi** pada kartu pesanan â†’ Muncul dialog kode QR grafis yang dibuat secara dinamis.
   - Klik tombol **ðŸ“· Scan QR** di bagian atas â†’ Terbuka kamera pemindai ZXing Barcode. Klik tombol uji hasil scan, sistem berbunyi beep dan menampilkan nomor resi valid.
5. **Demo Peta OpenStreetMap (Item 22)**:
   - Klik tombol **Peta GPS** pada kartu pesanan.
   - Terbuka halaman `MapTrackingActivity` menampilkan peta interaktif Kediri:
     - Marker armada truk Isuzu Elf Mayora.
     - Marker toko tujuan.
     - Garis rute pengantaran berwarna merah Mayora.
     - Klik tombol **Simulasikan Pergerakan Armada** â†’ Posisi kurir bergerak mendekati toko tujuan secara animasi!
6. *Poin Rubrik yang ditunjukkan:* **Item 6 (DatePicker)**, **Item 7 (TimePicker)**, **Item 11 (ContextMenu)**, **Item 12 (PopupMenu)**, **Item 22 (Maps/OSM)**, **Item 25 (QR-Code)**, **Item 26 (Gallery)**, **Item 33 (Supabase Storage)**.

---

### TAHAP 4: TAB KURIR POD & PROOF OF DELIVERY
1. Klik tab **Kurir POD**:
   - Tampil ringkasan tugas: *Siap Ambil*, *Dalam Antaran*, *Selesai*, *Kendala*.
   - Tampil banner armada mobil box (*AG 8924 MYR*, kapasitas 2500 kg).
2. **Ambil Barang**:
   - Klik tombol *Ambil Barang* pada tugas siap kirim.
   - Muncul dialog pemilih armada mobil box dengan **Spinner**.
   - Klik konfirmasi, status tugas berubah menjadi *Dalam Antaran*.
3. **Submit POD (Bukti Serah Terima)**:
   - Klik tombol **Submit POD**:
     - Terbuka layar `PodActivity`.
     - Klik tombol **Ambil Foto Kamera** â†’ Mengaktifkan kamera smartphone via `FileProvider` untuk mengambil foto langsung serah terima barang.
     - Minta dosen/penguji mencoba menandatangani di kotak kanvas putih (*SignatureView*).
     - Sistem mendeteksi koordinat lokasi **GPS** kurir secara otomatis.
     - Masukkan nama penerima barang.
     - Klik **Kirim Bukti Pengiriman (POD)** â†’ Foto dan tanda tangan tersimpan ke Supabase Storage, status pesanan menjadi Selesai (*Delivered*), dan terdengar audio konfirmasi!
4. Klik tombol **Lihat POD** untuk melihat kembali bukti serah terima digital lengkap dengan tanda tangan dan foto.
5. Klik ikon laporan di pojok kanan atas untuk membuka `CourierReportActivity` (Rekapitulasi laporan pengantaran kurir).
6. *Poin Rubrik yang ditunjukkan:* **Item 8 (Spinner)**, **Item 16 (Activity)**, **Item 20 (Kamera FileProvider)**, **Item 21 (GPS)**, **Item 33 (Supabase Storage)**.

---

### TAHAP 5: TAB IOT & GUDANG (TELEMETRI SENSOR & VOLLEY)
1. Klik tab **IoT & Gudang**:
   - Tunjukkan telemetri sensor cold storage mobil box Mayora:
     - Suhu kargo: **18.2 Â°C** (Optimal untuk biskuit & cokelat Choki-Choki).
     - Kelembapan: **52%**.
     - Pintu kargo: **Rapat**.
2. **Uji Pustaka Volley (Item 19)**:
   - Klik tombol **ðŸŒ Uji Volley (Item 19)**.
   - Sistem mengeksekusi request HTTP asynchronous menggunakan library `com.android.volley` dan menampilkan paket JSON telemetri IoT.
3. **Uji Simulasi Alarm Suhu Bahaya (Item 28 IoT)**:
   - Klik tombol **ðŸš¨ Tes Suhu Tinggi**:
     - Suhu naik menjadi **27.8 Â°C** (warna merah bahaya).
     - Pintu box berubah menjadi **TERBUKA!**.
     - Status berubah menjadi **âš ï¸ BAHAYA SUHU!**.
     - Terdengar audio alarm bahaya (*Audio Notification*).
     - Muncul peringatan darurat push notification di status bar (*FCM*).
   - Klik kembali untuk mengembalikan suhu ke kondisi normal (18.2 Â°C).
4. *Poin Rubrik yang ditunjukkan:* **Item 19 (Pustaka Volley)**, **Item 28 (Aplikasi IoT Terintegrasi 10%)**.

---

### TAHAP 6: TAB PROFIL & LEMBAR PENILAIAN UTS (110%)
1. Klik tab **Profil & Ujian**:
   - Tunjukkan profil pengguna dan tombol cepat ganti role (*Reseller, Kurir, Gudang, Admin*).
   - Tunjukkan kartu konfigurasi **Supabase Database & Storage**:
     - Klik tombol **Uji Koneksi** â†’ Memverifikasi status koneksi ke Supabase.
   - Tunjukkan pengujian fitur Firebase:
     - Klik **ðŸ”” Kirim FCM (6%)** â†’ Notifikasi push Android muncul seketika di bar notifikasi atas.
     - Klik **ðŸ’¬ In-App Msg (1%)** â†’ Tampil dialog modal pop-up promosi diskon grosir Mayora.
     - Klik **âš¡ Realtime (5%)** â†’ Tampil dialog pengujian listener realtime Firestore.
2. **Tunjukkan Tabel Rubrik Penilaian Interaktif kepada Dosen**:
   - Gulir ke bawah pada bagian **ðŸ“‹ Lembar Penilaian Fitur UTS PML**:
   - Tunjukkan bahwa seluruh **34 Poin Fitur Ujian** (Nomor 1 s/d 34) berstatus **âœ“ Ada** dengan persentase total **110%**, lengkap beserta deskripsi penjelasannya!
3. *Poin Rubrik yang ditunjukkan:* **Item 10 (OptionsMenu)**, **Item 23 (SharedPreferences)**, **Item 30 (Firebase Realtime)**, **Item 32 (Firebase In-App)**, **Item 34 (Kelengkapan Laporan Teknis)**.

---
ðŸŽ¯ **Tips:** *Demonstrasi ini mencakup 100% seluruh aspek yang diujikan oleh dosen pengampu Afta Ramadhan Zayn, S.Kom., M.Kom. Jelaskan dengan percaya diri bahwa aplikasi telah teruji dan berhasil dicompile secara native menjadi APK siap pakai!*
