# Phase 21 — Kategori Melekat pada Wallet

> **Modul target:** `:core:domain` + `:core:data` (Category `walletId` + `defaultKey`, seed per wallet, CRUD, sync `/categories`, rules) → `:features:transaction` (chip kategori ikut wallet) → `:features:dashboard` (detail wallet + kelola kategori)
> **Estimasi:** ~4–6 hari · **21a** ~1.5–2 hari (schema + migrasi + seed) · **21b** ~1–1.5 hari (CRUD + sync + rules) · **21c** ~1–1.5 hari (New Entry + kelola UI) · **21d** ~0.5 hari (tes + QA)
> **Prasyarat:** Phase 20 ✅ (banyak wallet family + detail) · Phase 5 ✅ (10 kategori default lokal) · Phase 11 ✅ (budget keluarga pakai `categoryId` default)
> **Status:** **done** (2026-12-24) · rules `/categories` published + QA 2 akun sync kategori lulus
> **Desain:** [`../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md`](../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md) §5.6–5.9, §6.3
> **Sebelumnya:** [`PHASE_20_FAMILY_MULTI_WALLET.md`](./PHASE_20_FAMILY_MULTI_WALLET.md) · **Lanjutan:** [`PHASE_22_DUAL_FAMILY_WALLET_BUDGETS.md`](./PHASE_22_DUAL_FAMILY_WALLET_BUDGETS.md)
> **Hasil akhir:** Setiap wallet punya set kategorinya sendiri. Default 10 kategori di-seed per wallet. User bisa menambah kategori kustom di wallet itu. New Entry menampilkan kategori wallet terpilih. Kategori family wallet ter-sync ke anggota.

---

## Progress

| Slice | Task | Status |
|-------|------|--------|
| 21a | Task 1–3 — schema + migrasi data lama + seed per wallet | ✅ Done |
| 21b | Task 4–6 — CRUD + Firestore pull/push + rules | ✅ Done (rules published 2026-12-24) |
| 21c | Task 7–9 — New Entry filter wallet + UI kelola | ✅ Done |
| 21d | Task 10 — tes + assemble + QA | ✅ Done |

**Verifikasi 2026-12-24:** unit test devDebug + domain hijau, `assembleDevDebug` sukses. Migrasi 3→4 di atas data QA Phase 20 (2 emulator): 7 wallet × 10 kategori, 47/48 transaksi tetap menunjuk kategori wallet-nya. Di satu emulator: detail wallet, tambah + arsip kategori, New Entry ganti wallet, tab Family.

**QA setelah rules published (2026-12-24):** kategori kustom yang dibuat dan diarsipkan di emulator-5554 terkirim (`SYNCED`, tanpa `PERMISSION_DENIED`) dan muncul di emulator-5556 setelah pull. Ubah nama dari A terlihat di B; ubah nama dan arsip dari B terlihat di A (kategori hilang dari daftar aktif).

**Penyesuaian saat implementasi:**

- Dokumen Firestore default personal ber-id `{walletId}_cat_*` (id lokal tetap `cat_*`), karena `cat_*` sama untuk semua user dan akan bentrok di `/categories`.
- Transaksi family kini ber-`categoryId` `{walletId}_cat_*`, jadi matching budget keluarga Phase 11 memakai `defaultKey` sejak Phase 21 (tidak menunggu 22).
- `Lainnya` tidak bisa diarsipkan.
- Kategori kustom tampil di Shared Budgets (spent) tetapi tidak bisa diberi target.
- Kedua device perlu build baru; build lama tidak mengenal id `{walletId}_cat_*`.

---

## Daftar Isi

1. [Konteks & Tujuan](#1-konteks--tujuan)
2. [Inventory — Apa yang Sudah Ada](#2-inventory--apa-yang-sudah-ada)
3. [Keputusan Produk](#3-keputusan-produk)
4. [Scope — Apa yang Dikerjakan](#4-scope--apa-yang-dikerjakan)
5. [Scope — Apa yang TIDAK Dikerjakan](#5-scope--apa-yang-tidak-dikerjakan)
6. [Prasyarat](#6-prasyarat)
7. [File Referensi](#7-file-referensi)
8. [File yang TIDAK BOLEH Diubah](#8-file-yang-tidak-boleh-diubah)
9. [File yang BOLEH Diubah / Dibuat](#9-file-yang-boleh-diubah--dibuat)
10. [Struktur File Target](#10-struktur-file-target)
11. [Desain UX](#11-desain-ux)
12. [Desain Domain, ID, Migrasi, Sync](#12-desain-domain-id-migrasi-sync)
13. [Pemetaan UI → State / Use Case](#13-pemetaan-ui--state--use-case)
14. [Task Breakdown Detail](#14-task-breakdown-detail)
15. [Acceptance Criteria](#15-acceptance-criteria)
16. [Catatan Arsitektur](#16-catatan-arsitektur)
17. [Dependency Graph](#17-dependency-graph)
18. [Risiko & Mitigasi](#18-risiko--mitigasi)
19. [Urutan Pengerjaan](#19-urutan-pengerjaan)
20. [Relasi ke Phase Lain](#20-relasi-ke-phase-lain)
21. [Rencana Commit](#21-rencana-commit)
22. [Manual Test Plan](#22-manual-test-plan)

---

## 1. Konteks & Tujuan

Kategori hari ini:

| Item | Sekarang |
|------|----------|
| Sumber | 10 default lokal, ID stabil `cat_makanan` … `cat_lainnya` |
| Scope | Global satu tabel; tidak ada `walletId` |
| CRUD | Tidak ada |
| Sync | `CategoryFirestoreDataSource.upsertCategory` ada, **tidak** dipakai repo |
| Rules `/categories` | Belum ada — write akan ditolak |
| New Entry / Family sheet | `GetCategoriesUseCase` semua kategori |
| History label | `getCategoryById` |

Keputusan user: **kategori melekat pada wallet**. Wallet Rumah dan wallet Anak boleh punya daftar berbeda.

**Tujuan 21a:**

1. `Category.walletId` wajib setelah migrasi.
2. `Category.defaultKey` untuk default (`cat_makanan`, …); kustom `null`.
3. ID dokumen unik per wallet.
4. Migrasi: kategori global lama di-assign ke wallet personal; family wallet existing dapat salinan default; transaksi lama di-remap ke ID kategori wallet-nya.
5. Seed saat wallet baru dibuat (termasuk wallet pertama create family).

**Tujuan 21b:**

6. Tambah / rename kategori. Default boleh rename; `defaultKey` tetap.
7. Arsip kategori yang sudah dipakai transaksi (jangan hard delete).
8. Push/pull `/categories`. Personal: owner. Family: anggota grup.
9. Rules `/categories`.

**Tujuan 21c:**

10. New Entry: kategori = wallet terpilih. Ganti wallet → reset kategori jika tidak ada di wallet baru.
11. Detail wallet: Kelola kategori (desain §5.5–5.9).
12. Family budget sheet Phase 11: tetap daftar **default unik by `defaultKey`**, bukan kategori kustom. Jangan tampilkan kustom di Atur Target keluarga.

**Bukan tujuan 21:** budget per wallet, matching spent ganda (Phase 22).

---

## 2. Inventory — Apa yang Sudah Ada

| Item | Lokasi | Status vs 21 |
|------|--------|--------------|
| `Category` | domain | `userId`/`familyId` opsional; belum `walletId` / `defaultKey` |
| `CategoryEntity` | Room | Belum kolom baru |
| `CategoryDao` | Room | `observeAll` / `observeByType` global |
| `CategoryRepository` | domain | observe + seed; **tanpa** create/update |
| `CategoryRepositoryImpl` | data | Seed sekali jika `count()==0`; ID global |
| `GetCategoriesUseCase` | domain | Tanpa `walletId` |
| `CategoryFirestoreDataSource` | data | Upsert saja; field lama |
| Rules `/categories` | docs | “Not covered yet” |
| New Entry chips | transaction | Semua kategori by type |
| Family `expenseCategories` | family | Semua expense global |
| History mapper | transaction | Resolve nama by `categoryId` |
| `AppDatabase` | data | Setelah 20 = version 3 |

---

## 3. Keputusan Produk

| # | Keputusan | Pilihan | Alasan |
|---|-----------|---------|--------|
| P1 | Pemilik kategori | Wallet | D7 desain |
| P2 | Default | 10 kategori yang sama, di-seed tiap wallet | User langsung bisa catat |
| P3 | ID default | Unik per wallet; `defaultKey` = ID lama (`cat_makanan`) | Room PK = `id` |
| P4 | Personal lama | Pertahankan ID `cat_*` pada wallet personal jika memungkinkan | Tx personal lama tidak perlu remap jika ID tetap |
| P5 | Family lama | Salin default ke wallet family canonical; remap tx family `cat_*` → ID baru wallet itu | Tx family harus menunjuk kategori wallet |
| P6 | Budget keluarga 21 | Masih Phase 11: simpan `categoryId` = `defaultKey` | Jangan pecah 11 sebelum 22 |
| P7 | Rename default | Boleh; `defaultKey` tidak berubah | Budget keluarga tidak pecah |
| P8 | Kustom | Hanya di wallet itu | D7 |
| P9 | Hapus kategori terpakai | Arsip (`archivedAt` / `isArchived`) | Sama semangat D6 |
| P10 | Siapa kelola kategori family wallet | Semua anggota grup | Desain §7; shared harian |
| P11 | Siapa kelola personal | Owner personal | Privat |
| P12 | Sync | Family categories by `familyId`; personal by `userId`+`walletId` | Offline-first |
| P13 | Family budget picker 21 | Distinct `defaultKey` expense | P6 |
| P14 | Ikon/warna kustom | Default `MoreHoriz` / `#78909C` jika user tidak pilih | Jangan picker kompleks di MVP |
| P15 | Copy | Hardcoded ID | Pola existing |

**Catatan P4 vs P5:** personal wallet boleh keep `id = cat_makanan` **dan** `defaultKey = cat_makanan`. Family wallet **tidak boleh** memakai `id = cat_makanan` karena bentrok PK dengan personal. Family: `id = "{walletId}_cat_makanan"`, `defaultKey = "cat_makanan"`.

---

## 4. Scope — Apa yang Dikerjakan

### 21a

1. Field `walletId`, `defaultKey`, `archivedAt` (atau `isArchived`)
2. Room 3→4 + migration data
3. Seed per wallet; hentikan seed global tunggal
4. `CreateFamilyWalletUseCase` / create family / create personal wallet memanggil seed
5. Remap `transactions.categoryId` family lama
6. `GetCategoriesUseCase` terima `walletId`

### 21b

7. `CreateCategoryUseCase` / `RenameCategoryUseCase` / `ArchiveCategoryUseCase`
8. Repo CRUD + PENDING jika perlu kolom `syncStatus` kategori — **tambah** `syncStatus` di Category jika belum ada
9. Push pending categories; pull family + personal
10. Rules + index `walletId` / `familyId`

### 21c

11. New Entry observe by wallet
12. History tetap resolve by id (ID baru)
13. Detail wallet + Kelola kategori + sheet tambah
14. Family Atur Target: opsi defaultKey, bukan kustom
15. Dashboard recent sudah dihapus di 20 — tidak relevan

### 21d

16. Tes migrasi/seed/use case/VM New Entry
17. `assembleDevDebug` + QA 2 akun

---

## 5. Scope — Apa yang TIDAK Dikerjakan

| Item | Alasan |
|------|--------|
| Budget per wallet | Phase 22 |
| Matching spent by `defaultKey` | Phase 22 |
| Banyak wallet personal | Phase 20 P1 |
| Ikon picker lengkap | P14 |
| Hapus keras kategori terpakai | P9 |
| Restore kategori | Future |
| Ubah 10 default nama/warna seed | Jangan |
| Auth/splash/settings visual kartu | Protected / P13 desain |
| Redesign Family insights | Hanya sumber kategori budget sheet |

---

## 6. Prasyarat

- [ ] Phase 20 merged / wallet family tambahan bisa dibuat
- [ ] Detail wallet 20 ada sebagai tempat “Kelola kategori”
- [ ] 10 default ID lama masih di Room sebelum migrasi 21
- [ ] Branch: `feat/wallet-scoped-categories`

---

## 7. File Referensi

| File | Kenapa |
|------|--------|
| Desain §5.6–5.9, §6.2–6.3 | UX |
| `CategoryRepositoryImpl.DEFAULT_CATEGORIES` | Seed sumber |
| `GetCategoriesUseCase` | Call site New Entry / Family / History |
| `NewEntryViewModel` | Ganti wallet |
| `UpsertFamilyBudgetUseCase` | Masih `categoryId` default |
| `CategoryFirestoreDataSource` | Perluas field + query |
| `firestore-rules.md` | Tambah `/categories` |

---

## 8. File yang TIDAK BOLEH Diubah

- Auth / splash / User* / build-plugin / `settings.gradle.kts`
- Kartu Home personal/family chrome
- Family donut / stepper / history / saving visual
- `syncPersonalData` canonical personal
- Phase 20 archive wallet semantics
- Matching budget spent (Phase 22) — 21 hanya jaga `defaultKey`

---

## 9. File yang BOLEH Diubah / Dibuat

| Path | Aksi |
|------|------|
| `Category.kt`, `CategoryEntity`, `CategoryDao`, mapper | Field baru |
| `CategoryRepository` + Impl | Observe by wallet + CRUD |
| `GetCategoriesUseCase` | `walletId` |
| `CreateCategoryUseCase` dll. | **Baru** |
| `AppDatabase` v4 + migration | Wajib |
| `CategoryFirestoreDataSource` | get/list + field baru |
| `SyncRepository` | push/pull categories |
| `CreateFamilyGroupUseCase` / `CreateFamilyWalletUseCase` | Seed setelah wallet |
| Personal wallet ensure (jika ada) | Seed personal |
| New Entry VM/screen | Filter wallet |
| Dashboard wallet detail | Kelola kategori |
| Family budget sheet | DefaultKey options |
| `firestore-rules.md` | `/categories` |
| Tes terkait | Update stub kategori |

---

## 10. Struktur File Target

```
core/domain/.../model/Category.kt
core/domain/.../usecase/
├── GetCategoriesUseCase.kt          ← walletId
├── CreateCategoryUseCase.kt         ← BARU
├── RenameCategoryUseCase.kt         ← BARU
└── ArchiveCategoryUseCase.kt        ← BARU

core/data/.../db/entity/CategoryEntity.kt
core/data/.../repository/CategoryRepositoryImpl.kt

features/transaction/.../NewEntryViewModel.kt
features/dashboard/.../wallet/ManageCategories*.kt   ← BARU
```

---

## 11. Desain UX

Ikuti desain §5.6–5.9.

Detail wallet Phase 20 + tombol **Kelola kategori**.

New Entry: setelah pilih wallet, chip hanya kategori aktif wallet itu. Label boleh `Kategori wallet {nama}` sesuai wireframe; form nominal/tanggal/catatan tidak berubah.

Family Atur Target: daftar default (`Makanan`, `Transport`, …) sekali, bukan per wallet.

Personal: Kelola kategori dari detail `Dompet Utama` (Settings tap personal → detail). Kartu personal Home **tidak** ditambah tombol baru.

---

## 12. Desain Domain, ID, Migrasi, Sync

### 12.1 Model

```kotlin
data class Category(
    val id: String,
    val walletId: String,
    val userId: String? = null,
    val familyId: String? = null,
    val name: String,
    val icon: String,
    val color: String,
    val type: CategoryType,
    val isDefault: Boolean = false,
    val defaultKey: String? = null,
    val archivedAt: Instant? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)
```

`walletId` wajib setelah migrasi. `userId`/`familyId` disalin dari wallet untuk rules/query.

### 12.2 ID

| Wallet | Default Makanan |
|--------|-----------------|
| Personal | `id=cat_makanan`, `defaultKey=cat_makanan` |
| Family `W` | `id={W}_cat_makanan`, `defaultKey=cat_makanan` |
| Kustom | `id=UUID`, `defaultKey=null` |

### 12.3 Migrasi data (sekali, di migration atau startup idempotent)

Urutan aman:

1. Tambah kolom nullable
2. Ambil wallet personal canonical
3. Set kategori global existing: `walletId=personal.id`, `defaultKey=id` jika `isDefault`
4. Untuk setiap family wallet existing: insert 10 default baru ID `{walletId}_cat_*` jika belum ada
5. Update tx `familyId != null` AND `categoryId` in default keys → `{tx.walletId}_cat_*`
6. Tx personal tetap `cat_*`
7. Budget keluarga Phase 11: `categoryId` tetap `cat_makanan` (= defaultKey)
8. Hapus kategori global tanpa `walletId` jika masih ada setelah assign
9. Seed wallet yang belum punya kategori

Startup seed harus idempotent: `observe` by wallet; jika kosong, insert default wallet itu. Jangan `count()==0` global.

### 12.4 GetCategories

```kotlin
data class Params(
    val walletId: String,
    val type: CategoryType? = null,
    val includeArchived: Boolean = false,
)
```

Call site lama tanpa wallet **tidak boleh** diam-diam mengembalikan semua. Update semua call site.

History label: `getCategoryById` tetap; ID tx sudah wallet-scoped.

### 12.5 CRUD

- Create kustom: nama 2–40, type expense/income/both, wallet harus visible ke user
- Rename: nama baru; defaultKey tetap
- Archive: set `archivedAt`; New Entry hide; history lama tetap resolve nama
- Family wallet: anggota grup
- Personal: `wallet.ownerId == uid`

### 12.6 Sync

- Push kategori `PENDING`
- Pull personal: `userId == uid` atau `walletId` personal
- Pull family: `familyId == current`
- Skip overwrite lokal PENDING
- Wallet family baru di device B: pull wallet (20) lalu pull categories; jika kosong, **jangan** seed lokal ID berbeda — tunggu seed pembuat, atau seed deterministik `{walletId}_cat_*` agar ID sama di semua device

**Wajib deterministik:** default family ID = `{walletId}_{defaultKey}`. Dua device seed wallet yang sama menghasilkan ID sama. `OnConflict` REPLACE/IGNORE aman.

### 12.7 Rules `/categories/{id}`

- Personal: `userId == uid` read/write
- Family: `isFamilyMember(familyId)` read; write anggota (P10)
- Create: `walletId` + (`userId==uid` personal atau member family)
- Jangan `list: if signedIn()` lebih longgar dari wallets jika bisa query `familyId`/`userId`; MVP boleh mirror wallets `list signedIn` + dokumentasikan harden

Publish sebelum close 21b.

---

## 13. Pemetaan UI → State / Use Case

| Event | Aksi |
|-------|------|
| New Entry pilih wallet | `GetCategories(walletId, type)` |
| Ganti wallet | reload chips; clear selected jika tidak ada |
| Kelola kategori | observe wallet itu |
| Tambah kategori | `CreateCategoryUseCase` |
| Rename / arsip | use case terkait |
| Family Atur Target | list distinct defaultKey expense dari wallet family mana pun / katalog default |

---

## 14. Task Breakdown Detail

### Task 1 — Schema + model

Field baru, DAO `observeByWalletId`, compile.

### Task 2 — Migrasi + seed per wallet

Migration 3→4 + remap tx family. Tes Room/repo: personal keep `cat_makanan`; family tx ter-remap.

### Task 3 — GetCategories by wallet

Update New Entry, Family, History, Dashboard jika masih observe kategori.

### Task 4 — Use case CRUD + tes izin

### Task 5 — Sync + Firestore DS

### Task 6 — Rules docs

### Task 7 — New Entry chips

### Task 8 — UI kelola kategori + personal detail entry

### Task 9 — Family budget sheet defaultKey

### Task 10 — Tes + assemble + QA

```bash
./gradlew :core:data:testDevDebugUnitTest --tests "*Category*"
./gradlew :features:transaction:testDevDebugUnitTest --tests "*NewEntry*"
./gradlew assembleDevDebug
```

---

## 15. Acceptance Criteria

- [ ] Wallet personal punya 10 default; ID personal default tetap `cat_*`
- [ ] Wallet family baru otomatis 10 default ID `{walletId}_cat_*`
- [ ] Tx family lama tetap punya nama kategori setelah remap
- [ ] New Entry wallet Anak tidak menampilkan kustom wallet Rumah
- [ ] Tambah kustom di Anak hanya muncul di Anak
- [ ] Anggota B melihat kustom A setelah pull
- [ ] Rename default Makanan → `defaultKey` tetap `cat_makanan`
- [ ] Atur Target keluarga tidak menampilkan kustom
- [ ] Budget keluarga Phase 11 masih bisa di-set (categoryId = defaultKey)
- [ ] History menampilkan nama kategori benar
- [ ] `assembleDevDebug`
- [ ] Komponen tidak terdampak tidak berubah

### Sengaja belum

- [ ] Spent budget wallet
- [ ] Increment ganda family+wallet

---

## 16. Catatan Arsitektur

- Seed deterministik, bukan UUID untuk default.
- Jangan observe semua kategori lalu filter di UI setelah limit.
- Feature tidak tulis Firestore langsung.
- `CancellationException` rethrow.
- Host kelola kategori di dashboard (detail 20).

---

## 17. Dependency Graph

```
Wallet created (20)
  └── seed default categories (deterministic ids)

New Entry selectedWalletId
  └── GetCategoriesUseCase(walletId)

Manage categories
  └── Create/Rename/Archive → Room PENDING → /categories

Family budget sheet
  └── defaultKey catalog (bukan kustom)
```

---

## 18. Risiko & Mitigasi

| Risiko | Dampak | Mitigasi |
|--------|--------|----------|
| Dua device seed UUID default | Kategori dobel / tx miss | ID deterministik |
| Lupa remap tx family | History “kategori hilang” | Task 2 tes remap |
| Budget 11 match ID family baru | Spent keluarga berhenti naik | P6 simpan defaultKey sampai 22 |
| Seed `count()==0` global | Wallet kedua kosong | Seed per wallet |
| Rules `/categories` belum publish | Sync FAILED | Jangan close 21b |
| GetCategories tanpa wallet | Chip campur semua wallet | Update semua call site |

---

## 19. Urutan Pengerjaan

1. Schema + migrasi + seed
2. GetCategories call sites
3. CRUD + sync + rules
4. UI New Entry + kelola
5. Family sheet defaultKey
6. QA 2 akun
7. Phase 22

---

## 20. Relasi ke Phase Lain

| Phase | Relasi |
|-------|--------|
| 5 | New Entry kategori; sekarang scoped |
| 11 | Budget keluarga tetap defaultKey |
| 20 | Wallet adalah induk kategori |
| 22 | Spent keluarga match `defaultKey`; spent wallet match `categoryId` |
| 19 | History filter penulis tidak berubah |

---

## 21. Rencana Commit

Branch: `feat/wallet-scoped-categories`

```
[FEAT] Scope categories to wallets and migrate defaults
[FEAT] Add wallet category create rename and archive
[FEAT] Sync wallet categories and publish category rules
[FEAT] Show wallet categories on new entry and wallet detail
[TEST] Cover wallet category seed migration and picker
```

---

## 22. Manual Test Plan

| # | Langkah | Expected |
|---|---------|----------|
| 1 | Buka New Entry personal | 10 default lama |
| 2 | History personal lama | Nama kategori tetap |
| 3 | Buat wallet Anak | Detail Anak punya 10 default |
| 4 | Tambah kustom Uang Saku di Anak | New Entry Anak melihatnya |
| 5 | New Entry Rumah | Tidak ada Uang Saku |
| 6 | B pull | Melihat Uang Saku di Anak |
| 7 | Rename Makanan di Anak | Budget keluarga Phase 11 tetap bisa pilih Makanan |
| 8 | Atur Target keluarga | Tidak ada Uang Saku |
| 9 | Tx family lama | Nama kategori tidak kosong |
| 10 | Offline tambah kategori | Muncul lokal; sync kemudian |

---

## Appendix — Jangan

```kotlin
categoryDao.observeAll() // lalu filter di Screen
id = UUID.randomUUID()   // untuk kategori default
GetCategoriesUseCase()   // tanpa walletId setelah 21
```
