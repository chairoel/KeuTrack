# Phase 22 — Budget Keluarga Default + Budget per Wallet

> **Modul target:** `:core:domain` + `:core:data` (matching spent ganda, lookup wallet budget) → `:features:family` (Shared Budgets tetap; matching `defaultKey`) → `:features:dashboard` (atur budget wallet di detail)
> **Estimasi:** ~3–5 hari · **22a** ~1.5–2 hari (matching + seed spent) · **22b** ~1–1.5 hari (authoring wallet + UI) · **22c** ~0.5–1 hari (sync reverse edit/delete + QA)
> **Prasyarat:** Phase 11 ✅ (authoring + pull budget keluarga) · Phase 20 ✅ (banyak wallet) · Phase 21 ✅ (`defaultKey` + kategori per wallet)
> **Status:** **done** (2026-12-24) · tes + assemble + QA 2 akun lulus
> **Desain:** [`../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md`](../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md) §5.10–5.11, §6.4
> **Sebelumnya:** [`PHASE_21_WALLET_SCOPED_CATEGORIES.md`](./PHASE_21_WALLET_SCOPED_CATEGORIES.md)
> **Hasil akhir:** Owner mengatur budget keluarga hanya untuk kategori default (spent lintas wallet keluarga aktif). Owner juga mengatur budget per wallet (default + kustom). Satu expense default menaikkan **kedua** spent jika kedua limit ada. Anggota melihat progress, tidak menulis limit.

---

## Progress

| Slice | Task | Status |
|-------|------|--------|
| 22a | Task 1–3 — lookup ganda + increment/reverse | ✅ Done |
| 22b | Task 4–6 — upsert/delete wallet budget + UI detail | ✅ Done |
| 22c | Task 7 — tes + assemble + QA 2 akun | ✅ Done |

**Verifikasi 2026-12-24:** unit test `testDevDebugUnitTest` (budget/tx/sync/family/wallet mapper) hijau, `assembleDevDebug` sukses. Room 4→5 di 2 emulator. QA owner emulator-5556 + anggota emulator-5554: langkah 1–10 lulus.

**Penyesuaian saat implementasi:**

- Budget keluarga existing distem `walletId = null` lewat migrasi Room 4→5; pull menormalisasi `walletId` family-scope ke null.
- Upsert budget yang sudah ada di Firestore hanya menulis `limit` dan `walletId`. `spent` tetap milik increment/reverse transaksi, supaya sync budget lalu sync tx tidak menghitung dua kali.
- Create tx remote melewati increment jika budget dibuat setelah transaksi itu, karena seed spent sudah memasukkan nominalnya.
- Display Shared Budgets dan budget wallet tetap memakai sum transaksi (Phase 11 P13). Baris QA yang sempat double-count sebelum perbaikan upsert bisa masih drift di field `spent` tersimpan; UI mengikuti sum tx.

---

## Daftar Isi

1. [Konteks & Tujuan](#1-konteks--tujuan)
2. [Inventory](#2-inventory)
3. [Keputusan Produk](#3-keputusan-produk)
4. [Scope dikerjakan](#4-scope--apa-yang-dikerjakan)
5. [Scope tidak dikerjakan](#5-scope--apa-yang-tidak-dikerjakan)
6. [Prasyarat](#6-prasyarat)
7. [File referensi](#7-file-referensi)
8. [File tidak boleh diubah](#8-file-yang-tidak-boleh-diubah)
9. [File boleh diubah](#9-file-yang-boleh-diubah--dibuat)
10. [Struktur file](#10-struktur-file-target)
11. [Desain UX](#11-desain-ux)
12. [Desain matching & authoring](#12-desain-matching--authoring)
13. [Pemetaan UI](#13-pemetaan-ui--state--use-case)
14. [Task breakdown](#14-task-breakdown-detail)
15. [Acceptance criteria](#15-acceptance-criteria)
16. [Arsitektur](#16-catatan-arsitektur)
17. [Dependency graph](#17-dependency-graph)
18. [Risiko](#18-risiko--mitigasi)
19. [Urutan](#19-urutan-pengerjaan)
20. [Relasi phase](#20-relasi-ke-phase-lain)
21. [Commit](#21-rencana-commit)
22. [QA](#22-manual-test-plan)

---

## 1. Konteks & Tujuan

Phase 11: satu budget keluarga per `(familyId, categoryId, month)`. Matching:

```kotlin
getByMonthCategoryAndFamily(month, categoryId, familyId)
```

`UpsertFamilyBudgetUseCase` men-stamp `walletId` = wallet family **tertua**. `seedSpent` memfilter `categoryId` transaksi.

Setelah Phase 21, tx family Makanan di wallet Anak ber-`categoryId = "{anakId}_cat_makanan"`. Budget keluarga masih `categoryId = "cat_makanan"`. Matching lama **gagal**. User juga ingin budget per wallet, termasuk kustom.

**Tujuan 22a:**

1. Expense family default menaikkan budget keluarga by `defaultKey`.
2. Expense wallet menaikkan budget wallet by `walletId + categoryId`.
3. Edit/delete/sync reverse **kedua** spent.
4. Tx wallet **arsip** tidak menambah spent aktif (atau reverse jika diarsip setelahnya — MVP: spent mengikuti tx yang masih dihitung insights; exclude wallet arsip dari seed/display).
5. Personal budget matching tidak berubah (tetap personal + categoryId).

**Tujuan 22b:**

6. `UpsertWalletBudgetUseCase` / `DeleteWalletBudgetUseCase` owner only.
7. Detail wallet: Atur budget wallet (desain §5.11).
8. Shared Budgets Family **tetap** kartu Phase 11; angka spent = sum expense default lintas wallet aktif.

**Tujuan 22c:** tes + QA.

**Bukan tujuan:** budget personal Dashboard, copy-forward bulan, anggota menulis limit, restore arsip.

---

## 2. Inventory

| Item | Sekarang | vs 22 |
|------|----------|-------|
| `Budget.walletId` | Ada; family stamp tertua | Family budget: `walletId` boleh null atau diabaikan saat match; wallet budget: wajib |
| `Budget.familyId` | Family set; personal null | Wallet budget family: `familyId` tetap terisi agar pull 11b |
| `getByMonthCategoryAndFamily` | LIMIT 1 family+category | Family match harus `defaultKey`; tambah lookup wallet |
| `findBudgetForExpense` | Satu budget | Harus bisa kembalikan 0–2 budget |
| `TransactionRepositoryImpl` add/update/delete | Increment 1 budget | Increment/reverse semua match |
| `SyncRepositoryImpl.budgetMatch` | 1 budget remote side-effect | Side-effect Firestore harus update semua budget match |
| `UpsertFamilyBudgetUseCase` | categoryId + oldest wallet | categoryId = defaultKey; seedSpent by defaultKey lintas wallet aktif |
| `FamilyUiMapper` Shared Budgets | Group tx by categoryId | Group by defaultKey |
| `FamilyBudgetTargetSheet` | Expense categories | Default only (21 sudah) |
| Detail wallet 20/21 | Belum budget wallet | Tambah section + sheet |

Firestore tx write hari ini meng-increment **satu** `budgetId`. 22 wajib mengubah side-effect menjadi daftar budget IDs.

---

## 3. Keputusan Produk

| # | Keputusan | Pilihan | Alasan |
|---|-----------|---------|--------|
| P1 | Dua scope | Keluarga + per wallet | D8 |
| P2 | Budget keluarga | Hanya `defaultKey` | D9 |
| P3 | Budget wallet | Default + kustom wallet itu | D9 |
| P4 | Authoring | Owner grup only | D10 / Phase 11 P5 |
| P5 | Spent keluarga | Sum expense wallet **aktif**, kategori `defaultKey` sama | Lintas wallet |
| P6 | Spent wallet | Sum expense wallet itu + `categoryId` | Scoped |
| P7 | Dual increment | Ya, jika kedua limit ada | Satu tx, dua progress |
| P8 | Kustom | Hanya budget wallet | Tidak masuk Shared Budgets |
| P9 | Family budget `walletId` | `null` (scope keluarga) | Jangan stamp tertua |
| P10 | Wallet budget `familyId` | Isi `familyId` wallet | Pull anggota 11b |
| P11 | Uniqueness keluarga | 1 row `(familyId, defaultKey, month)` `walletId IS NULL` | |
| P12 | Uniqueness wallet | 1 row `(walletId, categoryId, month)` | |
| P13 | Display spent | Mapper lebih percaya sum tx (Phase 11) | Drift aman |
| P14 | Tone bar | 4 awareness Phase 11 **tidak** diubah | |
| P15 | Kartu Shared Budgets | Tidak di-redesign | D14 |
| P16 | Wallet arsip | Tidak masuk spent aktif / picker budget | Phase 20 |
| P17 | Personal | Tidak ada budget personal UI | Phase 11 out of scope |

---

## 4. Scope — Apa yang Dikerjakan

### 22a

1. `Category.defaultKey` dipakai matching
2. DAO: `findFamilyBudget(familyId, defaultKey, month)` where `walletId IS NULL`
3. DAO: `findWalletBudget(walletId, categoryId, month)`
4. `findBudgetsForExpense(tx)` → list
5. Add/update/delete tx apply delta ke setiap match
6. SyncWorker Firestore increment/reverse setiap budget match
7. `UpsertFamilyBudgetUseCase.seedSpent` by defaultKey + wallet aktif
8. Family mapper group by defaultKey

### 22b

9. Upsert/Delete wallet budget use cases
10. Seed spent wallet dari tx wallet itu
11. Detail: section Budget wallet + sheet Atur Target wallet
12. Pull 11b sudah by familyId — wallet budgets ikut ter-hydrate
13. Anggota read-only

### 22c

14. Tes matching ganda, reverse, mapper defaultKey
15. `assembleDevDebug` + QA

---

## 5. Scope — Apa yang TIDAK Dikerjakan

| Item | Alasan |
|------|--------|
| Budget personal Dashboard | P17 |
| Anggota tulis limit | P4 |
| Copy-forward | Phase 11 |
| Redesign Shared Budgets / tone | P14 P15 |
| Kategori baru | Phase 21 |
| Multi wallet personal | Phase 20 |
| Restore arsip | Phase 20 |

---

## 6. Prasyarat

- [x] Phase 21: setiap kategori wallet punya `defaultKey` atau kustom
- [x] Phase 21: family budget sheet sudah default-only
- [x] Phase 11 pull budgets by familyId
- [x] Branch: `feat/dual-family-wallet-budgets`

---

## 7. File Referensi

| File | Kenapa |
|------|--------|
| `PHASE_11_FAMILY_SHARED_BUDGET_AUTHORING.md` | Authoring + tone + seed |
| `BudgetExpenseLookup.kt` | Match sekarang 1 budget |
| `TransactionRepositoryImpl` / `SyncRepositoryImpl.budgetMatch` | Increment/reverse |
| `UpsertFamilyBudgetUseCase` | Seed + oldest wallet |
| `FamilyUiMapper` Shared Budgets | Group categoryId |
| Desain §5.10–5.11 | UX |
| `TransactionFirestoreDataSource` side-effects | 1 budgetId hari ini |

---

## 8. File yang TIDAK BOLEH Diubah

- Auth / splash / User* / build-plugin / settings.gradle
- Tone 4 warna / `KeuTrackProgressBar` kecuali bug
- Kartu Family Breakdown / History / Saving / stepper visual
- Home kartu personal
- Rules budget `spent` member (17) — tetap; yang berubah jumlah dokumen yang di-increment
- Category CRUD (21)

---

## 9. File yang BOLEH Diubah / Dibuat

| Path | Aksi |
|------|------|
| `BudgetDao` + local DS | Lookup family vs wallet |
| `BudgetExpenseLookup.kt` | Return list |
| `BudgetRepository` | find wallet / family |
| `TransactionRepositoryImpl` | Multi delta |
| `SyncRepositoryImpl` + Firestore tx DS | Multi budget side-effect |
| `UpsertFamilyBudgetUseCase` | defaultKey + seed lintas wallet |
| `UpsertWalletBudgetUseCase` / `DeleteWalletBudgetUseCase` | **Baru** |
| `FamilyUiMapper` | Group defaultKey |
| Wallet detail dashboard | Budget section + sheet |
| Tes budget / tx / family mapper | Update |

`Budget` entity tidak wajib field baru jika `walletId == null` = family scope dan `walletId != null` + `familyId != null` = wallet scope. Dokumentasikan invariant ini.

---

## 10. Struktur File Target

```
core/data/.../datasource/local/BudgetExpenseLookup.kt  ← list match
core/domain/.../usecase/
├── UpsertFamilyBudgetUseCase.kt     ← defaultKey + seed
├── UpsertWalletBudgetUseCase.kt     ← BARU
└── DeleteWalletBudgetUseCase.kt     ← BARU

features/dashboard/.../wallet/
└── WalletBudgetTargetSheet.kt       ← BARU (boleh clone Family sheet)

features/family/.../FamilyUiMapper.kt ← group defaultKey
```

Jangan depend family ↔ dashboard. Sheet wallet di dashboard; sheet keluarga tetap di family.

---

## 11. Desain UX

- Family Shared Budgets + Atur Target: **tidak** diubah chrome. Picker default. Progress spent lintas wallet aktif.
- Detail wallet: section Budget wallet + **Atur budget wallet** hanya owner.
- Sheet wallet: kategori wallet itu (default + kustom). Copy `Atur Target wallet {nama}`.
- Anggota: lihat progress, tidak ada CTA tulis.
- Wallet arsip: detail read-only; tidak atur budget baru.

---

## 12. Desain Matching & Authoring

### 12.1 Invariant Budget

| Jenis | familyId | walletId | categoryId disimpan |
|-------|----------|----------|---------------------|
| Personal (masa depan) | null | personal id | category.id |
| Keluarga | family | **null** | **defaultKey** (`cat_makanan`) |
| Wallet keluarga | family | wallet id | **category.id** wallet itu |

Migrasi 22: budget keluarga existing yang `walletId` = tertua → set `walletId = null`. `categoryId` sudah defaultKey dari Phase 11/21.

### 12.2 Match expense

```
jika personal:
  [ findPersonal(month, categoryId) ]
jika family:
  keys = []
  cat = categoryById(tx.categoryId)
  jika cat.defaultKey != null:
    keys += findFamily(familyId, cat.defaultKey, month)  // walletId IS NULL
  keys += findWallet(tx.walletId, tx.categoryId, month)
  return keys non-null
```

Income: tidak match.

### 12.3 Seed family

Sum expense family bulan/periode itu yang:

- wallet aktif
- category.defaultKey == budget.defaultKey

Jangan filter `tx.categoryId == "cat_makanan"` setelah 21.

### 12.4 Seed wallet

Sum expense `walletId` + `categoryId` bulan itu.

### 12.5 Firestore side-effect

Hari ini satu `budgetId`. Ubah ke `budgetIds: List<String>` atau dua field. Create/update/delete harus increment/reverse **semua**. Member tetap hanya boleh update `spent`.

Jika satu budget gagal rules, seluruh tx sync gagal — lebih aman daripada spent drift.

### 12.6 Upsert family

Sama Phase 11, plus:

- tolak categoryId yang bukan defaultKey katalog
- `walletId = null`
- find `walletId IS NULL`

### 12.7 Upsert wallet

- owner only
- wallet aktif, family wallet
- category milik wallet itu
- uniqueness wallet+category+month

---

## 13. Pemetaan UI → State / Use Case

| Event | Aksi |
|-------|------|
| Family Atur / tap row | existing; categoryId = defaultKey |
| Detail Atur budget wallet | sheet wallet |
| Simpan wallet budget | `UpsertWalletBudgetUseCase` |
| Hapus | `DeleteWalletBudgetUseCase` |
| Shared Budgets rows | mapper defaultKey + sum tx aktif |

---

## 14. Task Breakdown Detail

### Task 1 — DAO + lookup list + tes

Expense family default → 2 match jika kedua budget ada. Kustom → hanya wallet. Personal → personal saja.

### Task 2 — Tx repo + SyncWorker multi spent

Add/edit/delete/reverse. Tes tidak menaikkan budget personal.

### Task 3 — Family upsert seed + mapper defaultKey

Budget Makanan keluarga naik dari tx Rumah **dan** Anak.

### Task 4 — Use case wallet budget + tes owner

### Task 5 — UI detail + sheet

### Task 6 — Migrasi budget keluarga `walletId=null`

### Task 7 — Tes + assemble + QA 2 akun

```bash
./gradlew :core:data:testDevDebugUnitTest --tests "*Budget*" --tests "*TransactionRepositoryImpl*" --tests "*SyncRepositoryImpl*"
./gradlew :core:domain:testDebugUnitTest --tests "*Budget*"
./gradlew :features:family:testDevDebugUnitTest
./gradlew assembleDevDebug
```

---

## 15. Acceptance Criteria

- [x] Owner set budget keluarga Makanan; tx Rumah Makanan menaikkan spent
- [x] Tx Anak Makanan juga menaikkan budget keluarga yang sama
- [x] Owner set budget wallet Anak / Uang Saku; tx itu menaikkan budget wallet
- [x] Tx Anak Makanan menaikkan budget wallet Anak Makanan **dan** budget keluarga Makanan jika keduanya ada
- [x] Tx kustom tidak muncul di Shared Budgets keluarga
- [x] Hapus/edit tx reverse kedua spent
- [x] Anggota melihat limit keluarga dan wallet; tidak bisa simpan
- [x] Wallet arsip tidak menambah spent aktif
- [x] Tone 4 warna Shared Budgets tidak berubah
- [x] Kartu Family lain tidak berubah
- [x] Pull anggota melihat budget wallet + keluarga
- [x] `assembleDevDebug`

---

## 16. Catatan Arsitektur

- Matching di data layer, bukan ViewModel.
- Display spent Family tetap boleh dari sum tx (Phase 11).
- `CancellationException` rethrow.
- Amount `Long`.
- Offline-first PENDING.

---

## 17. Dependency Graph

```
addTransaction family
  ├─ category.defaultKey → family budget spent
  └─ walletId+categoryId → wallet budget spent

UpsertFamilyBudgetUseCase → defaultKey, walletId null
UpsertWalletBudgetUseCase → wallet categories

syncFamilyData pull budgets familyId (11b)
  └── termasuk wallet budgets (familyId terisi)
```

---

## 18. Risiko & Mitigasi

| Risiko | Dampak | Mitigasi |
|--------|--------|----------|
| Match masih `tx.categoryId` | Spent keluarga 0 setelah 21 | Task 1–3 wajib |
| Sync hanya 1 budgetId | Remote spent wallet/keluarga drift | Task 2 Firestore list |
| Family budget tetap stamp tertua | Lookup `walletId IS NULL` miss | Migrasi P9 |
| Group mapper by categoryId | Shared Budgets pecah per wallet | Group defaultKey |
| Seed family LIMIT tx | Spent kurang | Sum DAO, jangan observe limit 50 |
| Member increment 2 docs | Rules spent harus allow keduanya | 17 sudah spent-only; QA 2 akun |

---

## 19. Urutan Pengerjaan

1. Lookup + migrasi invariant
2. Increment/reverse lokal + remote
3. Family seed/mapper
4. Wallet authoring UI
5. QA 2 akun

Stop-the-line: jika Task 1 belum hijau, jangan QA transaksi baru.

---

## 20. Relasi ke Phase Lain

| Phase | Relasi |
|-------|--------|
| 11 | Authoring keluarga + tone tetap; matching diganti defaultKey |
| 16–17 | Edit/delete reverse harus multi budget |
| 20 | Banyak wallet; arsip exclude |
| 21 | defaultKey + category.id |
| Future | Budget personal; copy-forward; member write |

---

## 21. Rencana Commit

Branch: `feat/dual-family-wallet-budgets`

```
[FEAT] Match family budgets by default category key
[FEAT] Increment family and wallet budget spent together
[FEAT] Let owners set per-wallet budget targets
[TEST] Cover dual budget matching and reverse
```

---

## 22. Manual Test Plan

| # | Langkah | Expected |
|---|---------|----------|
| 1 | Owner set keluarga Makanan 2jt | Shared Budgets spent/limit |
| 2 | Tx Rumah Makanan 100rb | Spent keluarga +100rb |
| 3 | Tx Anak Makanan 50rb | Spent keluarga +50rb lagi |
| 4 | Owner set Anak Makanan 300rb | Detail Anak progress wallet |
| 5 | Tx Anak Makanan 20rb | Wallet +20rb dan keluarga +20rb |
| 6 | Tx Anak Uang Saku | Hanya budget wallet; Shared Budgets tidak menambah baris kustom |
| 7 | Hapus tx Anak Makanan | Kedua spent turun |
| 8 | Buka Family di akun B | Limit sama |
| 9 | B tap Atur | Tidak bisa tulis |
| 10 | Arsip wallet Anak | Spent aktif tidak termasuk tx Anak baru; history tetap; chip Riwayat `Arsip` |

**Hasil QA 2026-12-24 (owner emulator-5556 Keutrack Test1, anggota emulator-5554 Keutrack Test2):**

1. Owner set keluarga Makanan 2jt. Shared Budgets 762.000 / 2.000.000; seed dari wallet aktif; wallet arsip QA Anak 10rb tidak masuk.
2. Tx `Dompet KeutrackTest` Makanan 100rb → spent keluarga 862.000.
3. Tx Liburan Makanan 50rb → 912.000.
4. Owner set Liburan Makanan 300rb. Detail wallet 459.000 / 300.000.
5. Tx Liburan Makanan 20rb → wallet 479.000 dan keluarga 932.000.
6. Tx kustom Uang Saku 30rb → budget wallet 30.000 / 200.000; Shared Budgets tidak menambah baris kustom; keluarga Makanan tetap 932.000.
7. Hapus tx Liburan 20rb → keluarga 912.000 dan wallet 459.000.
8. Anggota melihat limit keluarga 912.000 / 2.000.000 dan limit wallet yang sama.
9. Anggota tidak melihat Atur / Atur budget wallet; tap baris tidak membuka sheet tulis.
10. Wallet `QA Anak 22` dibuat, tx Makanan 40rb menaikkan spent keluarga, lalu diarsip. Daftar aktif menyembunyikan wallet itu, spent Makanan turun 40rb, History Log tetap menampilkan `QA22 Anak Makanan`. Riwayat Keluarga menampilkan baris itu dengan chip `Arsip`. Picker New Entry tidak menawarkan wallet arsip. Anggota pull hasil yang sama.

---

## Appendix — Invariant lookup

```sql
-- keluarga
SELECT * FROM budgets
WHERE month = :month
  AND familyId = :familyId
  AND categoryId = :defaultKey
  AND walletId IS NULL
LIMIT 1

-- wallet
SELECT * FROM budgets
WHERE month = :month
  AND walletId = :walletId
  AND categoryId = :categoryId
LIMIT 1
```

Jangan `LIMIT 1` hanya `month + categoryId`.
