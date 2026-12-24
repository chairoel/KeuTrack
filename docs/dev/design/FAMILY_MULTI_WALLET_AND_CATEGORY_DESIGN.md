# Desain — Multi Wallet Keluarga, Kategori per Wallet, Budget Ganda

> **Status:** dikunci untuk perencanaan (2026-12-20)  
> **Plan implementasi:**  
> - [`../phases/PHASE_20_FAMILY_MULTI_WALLET.md`](../phases/PHASE_20_FAMILY_MULTI_WALLET.md) — multi wallet + arsip + Home expand + hapus Recent  
> - [`../phases/PHASE_21_WALLET_SCOPED_CATEGORIES.md`](../phases/PHASE_21_WALLET_SCOPED_CATEGORIES.md) — kategori per wallet  
> - [`../phases/PHASE_22_DUAL_FAMILY_WALLET_BUDGETS.md`](../phases/PHASE_22_DUAL_FAMILY_WALLET_BUDGETS.md) — budget keluarga + budget wallet  
> **Aturan desain:** komponen yang tidak terdampak **tidak diubah**.

Dokumen ini adalah sumber desain UX. Implementasi mengikuti wireframe dan alur di bawah, plus keputusan produk yang sudah dikunci.

---

## 1. Keputusan produk

| # | Keputusan |
|---|-----------|
| D1 | Wallet personal tetap **1** wallet, privat. Tidak ada CRUD banyak wallet personal. |
| D2 | Wallet keluarga dibuat **langsung di grup**. Tidak ada pindah wallet personal → family. |
| D3 | Wallet yang sudah di family **otomatis shared** ke semua anggota. |
| D4 | **Anggota boleh membuat** wallet keluarga. |
| D5 | Rename / arsip wallet keluarga: **pembuat wallet** dan **owner grup keluarga**. |
| D6 | Hapus wallet yang sudah berisi transaksi = **arsip**. Data tetap ada untuk history dan admin web nanti. |
| D7 | Kategori **melekat pada wallet**. |
| D8 | Budget keluarga **dan** budget per wallet keluarga. |
| D9 | Budget keluarga hanya **kategori default**. Kategori kustom hanya di budget wallet. |
| D10 | Budget tetap **owner only**, sama seperti Phase 11, kecuali diputuskan lain nanti. |
| D11 | Home: kartu family punya **expand / collapse**. |
| D12 | Home: section **Recent Transactions dihilangkan**. |
| D13 | Circular chart **Family Breakdown** tetap di tab Family, per anggota, lintas wallet keluarga aktif. |
| D14 | Komponen yang tidak terdampak tidak diubah. |

---

## 2. Model informasi

```text
User
 ├─ Dompet Utama (PERSONAL, 1 wallet, privat)
 │    └─ kategori wallet personal
 └─ FamilyGroup
      ├─ Wallet Rumah     → kategori Rumah     → budget wallet Rumah
      ├─ Wallet Anak      → kategori Anak      → budget wallet Anak
      ├─ Wallet arsip     → tersembunyi dari daftar aktif
      └─ Budget keluarga  → hanya kategori default, lintas wallet aktif
```

Setiap wallet baru mendapat salinan 10 kategori default yang sama (`Makanan`, `Transport`, …). ID dokumen unik per wallet. Untuk budget keluarga, default dikenali lewat `defaultKey` yang stabil (`cat_makanan`, `cat_transport`, …).

---

## 3. Peta layar

| Layar | Status | Perubahan |
|-------|--------|-----------|
| Splash, Login, Register | Tetap | Tidak diubah |
| Home / Dashboard | Berubah sebagian | Kartu personal tetap. Kartu family + expand/collapse. Recent dihapus. |
| Family | Berubah sebagian | Tambah daftar wallet + Tambah wallet. Komponen insights lama tetap. |
| Detail wallet | Baru | Saldo, kategori, budget wallet, rename, arsip |
| Transaksi baru | Berubah sebagian | Picker banyak wallet keluarga. Kategori mengikuti wallet. Form lain tetap. |
| Riwayat personal | Berubah tipis | Chip baris = nama wallet (`Dompet Utama`); filter/periode tetap |
| Riwayat keluarga | Berubah tipis | Chip baris = nama wallet aktif; wallet arsip = `Arsip`; filter/periode/penulis tetap |
| Settings | Berubah tipis | Kartu Connected Wallets tetap; daftar bisa >1 family wallet |
| Kelola kategori | Baru | Sheet/daftar kategori wallet |
| Budget keluarga | Berubah tipis | Sheet yang sama; hanya kategori default |
| Budget wallet | Baru | Sheet target per wallet |
| Arsip wallet | Baru | Konfirmasi arsip |

---

## 4. Komponen: tetap vs berubah

### Tidak diubah

- `WalletSummaryCard` personal: `PERSONAL WALLET`, toggle saldo, History, Current Balance, footer bulan
- Chrome kartu family yang sudah ada: `FAMILY WALLET`, toggle saldo, History, Available Shared, footer `Shared with N wallets` + avatar
- Family: invite banner, `FamilyMonthStepper`, `FamilyBreakdownCard` (donut), `FamilySharedBudgetsCard`, `FamilyHistoryLogSection`, `FamilySavingTogetherCard`
- Auth, splash, bottom nav, FAB
- History: swipe edit/delete, filter periode/penulis
- Settings: profil, Family Network, kartu Connected Wallet, periode, Google Sheets, Sign Out
- New Entry: nominal, keypad, tanggal, catatan

### Boleh diubah / ditambah

- Home: hapus `RecentTransactionsSection`
- Kartu family Home: tambah expand/collapse daftar wallet **di dalam** kartu yang sama
- Family: section baru daftar wallet + Tambah wallet
- `WalletPickerBottomSheet`: banyak wallet keluarga aktif
- Sumber kategori New Entry: filter `walletId`
- Settings: mapper daftar Connected Wallets (kartu tidak di-redesign)
- History: chip baris memakai nama wallet; wallet arsip tertulis `Arsip`
- Layar/sheet baru di §3

---

## 5. Wireframe

Angka di wireframe ilustratif.

### 5.1 Home — kartu family tertutup

```text
┌─────────────────────────────┐
│ KeuTrack              ⚙     │
│ Welcome back, Budi          │
│ Dashboard                   │
│ ┌─────────────────────────┐ │
│ │ PERSONAL WALLET  History│ │  ← tidak berubah
│ │ Current Balance         │ │
│ │ Rp 4.250.000            │ │
│ │ +2.4% this month        │ │
│ └─────────────────────────┘ │
│ ┌─────────────────────────┐ │
│ │ FAMILY WALLET    History│ │  ← chrome tetap
│ │ Available Shared        │ │
│ │ Rp 3.180.000        Buka│ │  ← baru: expand
│ │ (B)(S) Shared with 2    │ │
│ │        wallets          │ │
│ └─────────────────────────┘ │
│                          [+]│
│ Home    Family    Settings  │
└─────────────────────────────┘
```

Recent Transactions **tidak** ada.

### 5.2 Home — kartu family terbuka

```text
│ ┌─────────────────────────┐ │
│ │ FAMILY WALLET    History│ │
│ │ Available Shared        │ │
│ │ Rp 3.180.000       Tutup│ │
│ │ (B)(S) Shared with 2    │ │
│ │        wallets          │ │
│ │ Rumah     Rp 2.100.000  │ │
│ │ Anak      Rp 1.080.000  │ │
│ └─────────────────────────┘ │
```

Default: tertutup. Ketuk area expand untuk buka/tutup. History tetap membuka riwayat keluarga. Tap baris wallet membuka detail wallet.

### 5.3 Family — daftar wallet + komponen lama

```text
┌─────────────────────────────┐
│ Family              BDI-42X │
│ Kode undangan: BDI-42X      │  ← tetap
│ Dompet keluarga             │  ← baru
│ Rumah          Rp 2.100.000 │
│ Anak           Rp 1.080.000 │
│ [ Tambah wallet ]           │
│ ‹  Desember 2026  ›         │  ← tetap
│ Pulse Report                │
│ Family Breakdown            │  ← donut tetap
│     (donut per anggota)     │
│ Shared Budgets         Atur │  ← tetap
│ Family History Log  View All│  ← tetap
│ Saving Together             │  ← tetap
│ Home    Family    Settings  │
└─────────────────────────────┘
```

Donut tetap **per anggota**, menjumlahkan expense semua wallet keluarga **aktif**.

### 5.4 Sheet tambah wallet keluarga

```text
┌─────────────────────────────┐
│ Tambah wallet keluarga      │
│ [ Liburan                 ] │
│ Langsung terlihat semua     │
│ anggota.            7/40    │
│ Kategori default terisi     │
│ otomatis.                   │
│ [ Simpan wallet ]           │
└─────────────────────────────┘
```

Anggota dan owner boleh menyimpan. Nama di-trim saat simpan. Form berhenti di 40 karakter dan menampilkan hitungan `n/40`. Rename memakai batas yang sama.

### 5.5 Detail wallet keluarga

```text
┌─────────────────────────────┐
│ ← Anak              Family  │
│ Saldo wallet                │
│ Rp 1.080.000                │
│ Shared · dibuat Sari        │
│ Kategori wallet             │
│ [Sekolah] [Jajan] [Uang     │
│  Saku] [Lainnya]            │
│ Budget wallet               │
│ Uang Saku  120rb / 300rb    │
│ [ Kelola kategori ]         │
│ [ Atur budget wallet ]      │  ← owner
│ [ Rename wallet ]           │  ← pembuat atau owner
│ [ Arsipkan wallet ]         │  ← pembuat atau owner
└─────────────────────────────┘
```

Anggota lain melihat detail + kategori, tanpa rename/arsip/budget.

### 5.6 Detail wallet personal

Kartu personal Home tetap. Kelola kategori personal dibuka dari Settings → Connected Wallet personal, atau dari detail `Dompet Utama`. Jumlah wallet personal tidak berubah. Tidak ada arsip personal di fase ini.

```text
┌─────────────────────────────┐
│ ← Dompet Utama     Personal │
│ Current Balance             │
│ Rp 4.250.000                │
│ Kategori wallet             │
│ [Makanan] [Transport] ...   │
│ [ Kelola kategori ]         │
└─────────────────────────────┘
```

### 5.7 Transaksi baru — picker wallet

```text
┌─────────────────────────────┐
│ Pilih Dompet                │
│ Dompet Utama      Personal  │
│ Rumah             Family    │
│ Anak              Family  ✓ │
└─────────────────────────────┘
```

Wallet arsip tidak muncul. Setelah pilih wallet, chip kategori = kategori wallet itu.

### 5.8 Transaksi baru — kategori mengikuti wallet

```text
│ Nominal                     │
│ Rp 50.000                   │
│ Wallet              Anak    │
│ Kategori wallet Anak        │
│ [Sekolah] [Jajan] [Uang     │
│  Saku] [Lainnya]            │
│ [ Simpan ]                  │
```

Nominal, tanggal, catatan, keypad **tidak berubah**.

### 5.9 Kelola kategori

```text
┌─────────────────────────────┐
│ Kategori wallet Anak        │
│ Makanan          Bawaan     │
│ Sekolah          Bawaan     │
│ Uang Saku        Kustom     │
│ [ Tambah kategori ]         │
└─────────────────────────────┘

┌─────────────────────────────┐
│ Tambah kategori             │
│ [ Uang Saku               ] │
│ [Pengeluaran] [Pemasukan]   │
│ Hanya berlaku di wallet ini │
│ [ Simpan kategori ]         │
└─────────────────────────────┘
```

Kategori default boleh di-rename di wallet itu; `defaultKey` tetap agar budget keluarga tidak pecah. Kategori kustom hanya hidup di wallet itu.

### 5.10 Budget keluarga

Sheet Phase 11 tetap (`Atur Target`). Daftar kategori **hanya default**. Shared Budgets di Family tetap.

```text
┌─────────────────────────────┐
│ Atur Target                 │
│ Bulan: Desember 2026        │
│ [Makanan] [Transport] ...   │
│ [ Rp 2.000.000            ] │
│ [ Simpan target ]           │
└─────────────────────────────┘
```

Spent keluarga `Makanan` = semua expense wallet keluarga aktif yang kategorinya `defaultKey = cat_makanan`.

### 5.11 Budget wallet

```text
┌─────────────────────────────┐
│ Atur Target wallet Anak     │
│ [Makanan] [Uang Saku] ...   │
│ [ Rp 300.000              ] │
│ Boleh default dan kustom    │
│ [ Simpan target ]           │
└─────────────────────────────┘
```

Satu expense di wallet Anak / Uang Saku menaikkan budget wallet itu. Jika kategorinya default `Makanan`, expense yang sama juga menaikkan budget keluarga `Makanan`.

### 5.12 Arsip wallet

```text
┌─────────────────────────────┐
│ Arsipkan wallet Anak?       │
│ Wallet hilang dari daftar   │
│ aktif. Transaksi, saldo,    │
│ dan kategori tetap          │
│ tersimpan.                  │
│ [ Arsipkan wallet ]         │
│ [ Batal ]                   │
└─────────────────────────────┘
```

Setelah arsip: hilang dari Home expand, Family list, picker, Settings aktif, donut, dan budget aktif. History lama tetap bisa dibuka; chip baris tertulis `Arsip`. Restore ditunda ke admin web.

### 5.13 Settings — Connected Wallets

Kartu `SettingsConnectedWalletCard` tidak di-redesign. Daftar menampilkan personal + setiap family wallet aktif.

```text
│ Connected Wallets           │
│ Dompet Utama   Personal     │
│ Rumah          Family       │
│ Anak           Family       │
```

Tap kartu membuka detail wallet.

---

## 6. Alur

### 6.1 Buat wallet keluarga

```mermaid
flowchart TD
  A[Tab Family] --> B[Tambah wallet]
  B --> C[Isi nama]
  C --> D[Simpan]
  D --> E[Wallet FAMILY + familyId]
  E --> F[Seed kategori default wallet]
  F --> G[Sync ke anggota]
  G --> H[Muncul di Family, Home expand, picker]
```

### 6.2 Catat transaksi keluarga

```mermaid
flowchart TD
  A[FAB Home atau Family] --> B[Transaksi Baru]
  B --> C[Pilih wallet aktif]
  C --> D[Kategori wallet itu]
  D --> E[Simpan]
  E --> F[Saldo wallet itu berubah]
  F --> G[Budget wallet jika ada]
  G --> H[Budget keluarga jika kategori default]
```

### 6.3 Atur kategori

```mermaid
flowchart TD
  A[Detail wallet] --> B[Kelola kategori]
  B --> C[Tambah atau ubah]
  C --> D[Simpan di wallet itu]
  D --> E[Anggota lain pull kategori wallet shared]
```

### 6.4 Atur budget

```mermaid
flowchart TD
  A[Owner] --> B{Scope}
  B -->|Keluarga| C[Shared Budgets / Atur]
  C --> D[Hanya kategori default]
  B -->|Wallet| E[Detail wallet / Atur budget]
  E --> F[Default + kustom wallet itu]
```

### 6.5 Arsip wallet

```mermaid
flowchart TD
  A[Detail wallet] --> B{Pembuat atau owner?}
  B -->|Tidak| C[Aksi arsip tidak tampil]
  B -->|Ya| D[Konfirmasi arsip]
  D --> E[archivedAt terisi]
  E --> F[Hilang dari daftar aktif]
  F --> G[Data tetap di Room dan Firestore]
```

### 6.6 Expand Home

```mermaid
flowchart TD
  A[Home] --> B[Kartu family tertutup]
  B --> C[Ketuk Buka]
  C --> D[Daftar wallet keluarga aktif]
  D --> E[Ketuk wallet]
  E --> F[Detail wallet]
  D --> G[Ketuk Tutup]
  G --> B
```

---

## 7. Izin

| Aksi | Personal owner | Anggota keluarga | Pembuat wallet keluarga | Owner grup |
|------|----------------|------------------|-------------------------|------------|
| Lihat wallet personal sendiri | Ya | — | — | — |
| Lihat wallet keluarga aktif | — | Ya | Ya | Ya |
| Buat wallet keluarga | — | Ya | Ya | Ya |
| Catat transaksi di wallet keluarga | — | Ya | Ya | Ya |
| Edit/hapus transaksi | Penulis saja | Penulis saja | Penulis saja | Penulis saja |
| Kelola kategori wallet keluarga | — | Ya, wallet shared | Ya | Ya |
| Rename / arsip wallet keluarga | — | Tidak | Ya, wallet sendiri | Ya, semua |
| Atur budget keluarga / wallet | — | Tidak | Tidak | Ya |
| Lihat wallet arsip di daftar aktif | — | Tidak | Tidak | Tidak |

Kelola kategori wallet keluarga dibuka untuk semua anggota karena kategori shared harus bisa disepakati di pemakaian harian. Jika nanti ingin lebih ketat, itu keputusan terpisah.

---

## 8. Copy UI

| Konteks | Copy |
|---------|------|
| Expand tertutup | Buka |
| Expand terbuka | Tutup |
| Section Family | Dompet keluarga |
| CTA | Tambah wallet |
| Sheet buat | Tambah wallet keluarga |
| Arsip | Arsipkan wallet |
| Chip history wallet aktif | Nama wallet |
| Chip history wallet arsip | Arsip |
| Budget keluarga | Atur Target |
| Budget wallet | Atur Target wallet {nama} |
| Kategori | Kelola kategori |
| Empty wallet keluarga | Belum ada wallet keluarga. Tambah wallet untuk mulai mencatat bersama. |

Label komponen lama (`PERSONAL WALLET`, `Available Shared`, `Family Breakdown`, `Shared Budgets`, `History`) **tidak diganti**.

---

## 9. Empty, error, edge

| Kasus | Perilaku |
|-------|----------|
| Belum join family | Home family card seperti sekarang; Family banner join/create tetap |
| Family tanpa wallet aktif | Banner/empty + Tambah wallet untuk anggota |
| Wallet arsip dipilih dari history lama | Detail read-only; tidak muncul di picker; chip baris `Arsip` |
| Wallet history tidak ketemu / nama kosong | Chip `Dompet` |
| Ganti wallet di New Entry | Kategori yang tidak ada di wallet baru di-reset |
| Nama wallet kosong / < 2 setelah trim | Tolak, sama pola validasi family name |
| Nama wallet > 40 | Form tidak menerima ketikan lebih; simpan tetap menolak jika lolos |
| Anggota C rename wallet B | Ditolak |
| Offline buat wallet | Room PENDING, sync kemudian; anggota lain melihat setelah pull |

---

## 10. Di luar desain ini

- Banyak wallet personal
- Pindah wallet personal ke family
- Unshare / kembalikan wallet keluarga ke personal
- Restore arsip di Android
- Admin web
- Filter history per wallet (boleh follow-up)
- Hapus Recent sudah masuk desain Home; jangan kembalikan tanpa keputusan baru
