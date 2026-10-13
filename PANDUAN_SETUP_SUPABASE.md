# âš¡ Panduan Setup & Konfigurasi Supabase (Mayora Mobile Lanjut)

Kredensial Supabase Anda telah **ditempelkan secara langsung** ke dalam konfigurasi aplikasi mobile:
- **Supabase Project URL**: `https://bbpvnhnfwpmjslxedsfg.supabase.co`
- **Supabase API Key**: `sb_publishable_4yoX6q6Ax9_JIePsFPKgHQ_HStA8NYu`
- **Storage Bucket**: `mayora-storage`

---

## 1. Status Konfigurasi di Aplikasi Mobile
Kredensial di atas sudah aktif secara bawaan (*default*) di:
1. File [`SessionManager.kt`](file:///c:/Coding/semester%205/ptt/mayoramobilelanjut/app/src/main/java/com/example/mayoramobilelanjut/util/SessionManager.kt) baris 30â€“33.
2. Di aplikasi Android, Anda dapat menguji status koneksinya kapan saja melalui tombol **"âš™ï¸ Konfigurasi Supabase & API Server"** pada layar login atau tab **Profil**.

---

## 2. Skrip SQL Sinkronisasi Sesuai Proyek `mayoraintegrasi`

Untuk mengisi tabel cloud Supabase Anda agar isinya **100% sama dengan `mayoraintegrasi` (produk, harga, kategori, diskon tier, dan pesanan kurir)**:

1. Buka dashboard proyek Supabase Anda: [https://supabase.com/dashboard/project/bbpvnhnfwpmjslxedsfg](https://supabase.com/dashboard/project/bbpvnhnfwpmjslxedsfg)
2. Klik menu **SQL Editor** di sidebar kiri.
3. Klik **"New query"**, lalu **salin (copy) dan jalankan (run)** seluruh skrip SQL di bawah ini:

```sql
-- =========================================================================
-- 1. TABEL MASTER PRODUK (SESUAI mayoraintegrasi / HARGA PRODUK NETT)
-- =========================================================================
create table if not exists public.products (
    id bigint primary key generated always as identity,
    product_code text not null unique,
    product_name text not null,
    category text not null,
    price numeric not null,
    stock int not null default 100,
    unit text not null default 'Karton',
    image_url text,
    created_at timestamp with time zone default timezone('utc'::text, now())
);

-- Isi Data Master Produk Sesuai DatabaseSeeder.php mayoraintegrasi
insert into public.products (product_code, product_name, category, price, stock, unit)
values
    -- COFFEE
    ('TRB-BBK', 'TORABIKA BUBUK', 'COFFEE', 168000, 150, 'Karton'),
    ('TRC-CRM', 'TORACAFE CARAMEL LATTE', 'COFFEE', 170000, 120, 'Karton'),
    ('TRB-SSU', 'TORABIKA SUSU', 'COFFEE', 200000, 100, 'Karton'),
    ('TRB-DUO', 'TORABIKA DUO', 'COFFEE', 200000, 100, 'Karton'),
    ('TRB-CAP', 'TORABIKA CAPPUCINO', 'COFFEE', 252000, 90, 'Karton'),
    ('TRB-CRM', 'TORABIKA CREAMY LATTE', 'COFFEE', 189600, 110, 'Karton'),

    -- CEREAL
    ('DRK-BNG', 'DRINK BENG-BENG', 'CEREAL', 252000, 180, 'Karton'),
    ('ERG-CKL', 'ENERGEN COKELAT', 'CEREAL', 312000, 200, 'Karton'),
    ('ERG-VNL', 'ENERGEN VANILA', 'CEREAL', 312000, 150, 'Karton'),
    ('ERG-KCH', 'ENERGEN KACANG HIJAU', 'CEREAL', 312000, 120, 'Karton'),
    ('ERG-TOP', 'ENERGEN VAN TOPP BENG-BENG', 'CEREAL', 376000, 80, 'Karton'),

    -- INSTANT FOOD
    ('MGL-GRG', 'MIGELAS GORENG', 'INSTANT FOOD', 120000, 150, 'Karton'),
    ('MGL-ABW', 'MIGELAS AYAM BAWANG', 'INSTANT FOOD', 102000, 140, 'Karton'),
    ('MGL-STO', 'MIGELAS SOTO', 'INSTANT FOOD', 102000, 130, 'Karton'),
    ('SBR-CUP', 'SUPER BUBUR AYAM CUP', 'INSTANT FOOD', 114000, 110, 'Karton'),
    ('WOW-GRG', 'WOW SPAGETI GORENG', 'INSTANT FOOD', 112000, 160, 'Karton'),
    ('WOW-CRB', 'WOW SPAGETI CARBONARA', 'INSTANT FOOD', 112000, 140, 'Karton'),

    -- HOMECARE
    ('GG-TP-MB', 'GENTLE GEN TWINPACK MB', 'HOMECARE', 96000, 120, 'Karton'),
    ('GG-TP-PG', 'GENTLE GEN TWINPACK PG', 'HOMECARE', 96000, 100, 'Karton'),
    ('GG-PCH-360', 'GENTLE GEN POUCH 360ML', 'HOMECARE', 104400, 90, 'Karton'),
    ('KLN-210', 'KILAU NIPIS 210ML', 'HOMECARE', 86400, 80, 'Karton'),
    ('KLN-630', 'KILAU NIPIS 630ML', 'HOMECARE', 108600, 70, 'Karton')
on conflict (product_code) do update
set price = excluded.price, stock = excluded.stock;

-- =========================================================================
-- 2. TABEL DISCOUNT TIERS (SESUAI mayoraintegrasi)
-- =========================================================================
create table if not exists public.discount_tiers (
    id bigint primary key generated always as identity,
    min_qty numeric not null,
    max_qty numeric,
    discount_percent numeric not null,
    label text not null,
    is_active boolean default true
);

insert into public.discount_tiers (min_qty, max_qty, discount_percent, label, is_active)
values
    (500000, 999999, 0.75, 'â‰¥ Rp500 Rb', true),
    (1000000, 3999999, 1.25, 'â‰¥ Rp1 Jt', true),
    (4000000, 15999999, 1.75, 'â‰¥ Rp4 Jt', true),
    (16000000, null, 2.25, 'â‰¥ Rp16 Jt', true)
on conflict do nothing;

-- =========================================================================
-- 3. TABEL PESANAN & KURIR (SESUAI CourierDummyOrderSeeder.php)
-- =========================================================================
create table if not exists public.orders (
    id bigint primary key generated always as identity,
    calculation_code text,
    tracking_number text,
    store_name text,
    recipient_name text,
    shipping_address text,
    recipient_phone text,
    item_count int default 0,
    payment_status text default 'unpaid',
    shipping_status text default 'pending',
    subtotal numeric default 0,
    tier_discount_percent numeric default 0,
    tier_discount_amount numeric default 0,
    channel_discount_percent numeric default 0,
    channel_discount_amount numeric default 0,
    total numeric default 0,
    payment_proof_url text,
    created_at timestamp with time zone default timezone('utc'::text, now())
);

-- Data Sampel Pesanan Reseller Mayora
insert into public.orders (
    calculation_code, tracking_number, store_name, recipient_name, recipient_phone,
    shipping_address, payment_status, shipping_status, subtotal, total, item_count
)
values
    ('CALC-202609-001', 'MYR-BOX-260929-0001', 'Toko Berkah Jaya Abadi', 'Budi Santoso', '081234567890',
     'Jl. Merdeka No. 45, RT 02/RW 04, Kediri', 'paid', 'packed', 2450000, 2415000, 12),
    ('CALC-202609-002', 'MYR-BOX-260929-0002', 'Grosir Sumber Rejeki', 'H. Supratman', '085712345678',
     'Komplek Pertokoan Hayam Wuruk Blok C-12, Kediri', 'paid', 'shipped', 4820000, 4735000, 20),
    ('CALC-202609-003', 'MYR-BOX-260929-0003', 'Toko Barokah', 'Siti Aminah', '081398765432',
     'Jl. Ahmad Yani No. 10, Kediri', 'paid', 'delivered', 1880000, 1850000, 15)
on conflict do nothing;

-- =========================================================================
-- 4. KEAMANAN AKSES (RLS / ROW LEVEL SECURITY)
-- =========================================================================
alter table public.products enable row level security;
create policy "Allow public read on products" on public.products for select using (true);
create policy "Allow public insert on products" on public.products for insert with check (true);

alter table public.discount_tiers enable row level security;
create policy "Allow public read on discount_tiers" on public.discount_tiers for select using (true);

alter table public.orders enable row level security;
create policy "Allow public access on orders" on public.orders for all using (true);
```

---

## 3. Storage Bucket Supabase (Untuk Foto POD & Bukti Transfer)

Untuk mengaktifkan penyimpanan foto bukti pengiriman:
1. Buka menu **Storage** di dashboard Supabase Anda.
2. Klik **"New Bucket"**.
3. Beri nama: `mayora-storage`.
4. Centang **"Public bucket"** (Wajib dicentang agar foto struk dan foto serah terima dapat diakses).
5. Klik **Save**.
