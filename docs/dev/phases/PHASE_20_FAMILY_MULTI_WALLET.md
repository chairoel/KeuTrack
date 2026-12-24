# Phase 20 — Multi Wallet Keluarga, Arsip, Home Expand

> **Modul target:** `:core:domain` + `:core:data` (wallet `archivedAt`, sync tanpa drop extra family wallet, rules) → `:features:dashboard` (Home expand, hapus Recent, detail/buat/arsip wallet) → `:features:family` (daftar wallet) → `:features:transaction` (picker banyak wallet; chip history nama wallet / `Arsip`) → `:features:settings` (daftar Connected Wallets, kartu tidak di-redesign) → `:app` (route detail)
> **Estimasi:** ~4–6 hari · **20a** ~1.5–2 hari (schema + sync + rules) · **20b** ~1.5–2 hari (use case + detail) · **20c** ~1–1.5 hari (Home / Family / picker / Settings) · **20d** ~0.5 hari (tes + assemble + QA)
> **Prasyarat:** Phase 6c ✅ (family wallet pull) · Phase 10 ✅ (personal canonical tetap) · Phase 11 ✅ (budget keluarga 1 wallet — **jangan** diubah di 20) · Phase 19 ✅
> **Status:** **done** (2026-12-24) — kode 20a–20d, Publish rules, dan QA 2 akun selesai. Follow-up chip history: wallet aktif menampilkan nama wallet; wallet arsip tertulis `Arsip` (2026-12-24)
> **Desain:** [`../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md`](../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md)
> **Lanjutan:** Phase 21 kategori per wallet · Phase 22 budget ganda
> **Hasil akhir:** Satu keluarga punya banyak wallet FAMILY aktif. Personal tetap 1. Anggota boleh buat wallet. Pembuat dan owner grup boleh rename/arsip. Home kartu family expand/collapse. Recent Transactions hilang dari Home. Komponen yang tidak terdampak tidak diubah.

---

## Progress

| Slice | Task | Status |
|-------|------|--------|
| 20a | Task 1–3 — Room `archivedAt` + sync multi wallet + rules | Done (Publish Console 2026-12-24) |
| 20b | Task 4–6 — use case buat/rename/arsip + detail wallet | Done |
| 20c | Task 7–10 — Home expand, hapus Recent, Family list, picker, Settings | Done |
| 20d | Task 11 — tes + preview + `assembleDevDebug` + QA | Done (QA 2 akun + Publish rules 2026-12-24) |

**Berikutnya:** Phase 21. Follow-up chip history sudah ditutup: nama wallet aktif, `Arsip` untuk wallet arsip.

---

## Daftar Isi

1. [Konteks & Tujuan](#1-konteks--tujuan)
2. [Inventory — Apa yang Sudah Ada](#2-inventory--apa-yang-sudah-ada)
3. [Keputusan Produk](#3-keputusan-produk)
4. [Scope — Apa yang Dikerjakan](#4-scope--apa-yang-dikerjakan)
5. [Scope — Apa yang TIDAK Dikerjakan](#5-scope--apa-yang-tidak-dikerjakan)
6. [Prasyarat (Definition of Ready)](#6-prasyarat-definition-of-ready)
7. [File Referensi (Read-Only)](#7-file-referensi-read-only)
8. [File yang TIDAK BOLEH Diubah](#8-file-yang-tidak-boleh-diubah)
9. [File yang BOLEH Diubah / Dibuat](#9-file-yang-boleh-diubah--dibuat)
10. [Struktur File Target](#10-struktur-file-target)
11. [Desain UX](#11-desain-ux)
12. [Desain Domain, Data, Sync, Rules](#12-desain-domain-data-sync-rules)
13. [Pemetaan UI → State / Use Case](#13-pemetaan-ui--state--use-case)
14. [Task Breakdown Detail](#14-task-breakdown-detail)
15. [Acceptance Criteria](#15-acceptance-criteria)
16. [Catatan Arsitektur & Konvensi](#16-catatan-arsitektur--konvensi)
17. [Dependency Graph](#17-dependency-graph)
18. [Risiko & Mitigasi](#18-risiko--mitigasi)
19. [Urutan Pengerjaan yang Disarankan](#19-urutan-pengerjaan-yang-disarankan)
20. [Relasi ke Phase Lain](#20-relasi-ke-phase-lain)
21. [Rencana Commit](#21-rencana-commit)
22. [Manual Test Plan](#22-manual-test-plan)

---

## 1. Konteks & Tujuan

Hari ini kontrak produk adalah **1 wallet personal + 1 wallet family canonical**.

| Permukaan | Perilaku sekarang |
|-----------|-------------------|
| Create family | `CreateFamilyGroupUseCase` mint 1 wallet `Dompet {nama}` |
| Join family | Pull canonical; **tidak** mint UUID kedua |
| `syncFamilyData` | Upsert semua remote wallet, lalu **hapus lokal** yang bukan tertua |
| `GetWalletSummaryUseCase` | Sudah menjumlahkan **semua** family wallet |
| Dashboard footer | Sudah `Shared with N wallets` |
| New Entry picker | Personal + family wallets dari summary; praktiknya 1 family |
| Family insights | `resolveFamilyWallet` memilih **tertua** |
| Home | Kartu personal + kartu family + **Recent Transactions** |
| Wallet update/delete rules | `ownerId` saja; member hanya `balance` |
| Hapus wallet | `deleteWallet` ada di repo; tidak ada UI arsip |

User ingin beberapa wallet keluarga yang sudah dikelompokkan, semuanya shared. Wallet personal tidak berubah jumlahnya.

**Tujuan 20a — Data & sync:**

1. `Wallet.archivedAt` nullable. `null` = aktif.
2. Room version 2 → 3 dengan migration eksplisit.
3. `syncFamilyData` **berhenti** drop extra family wallet. Pull semua wallet family, termasuk arsip.
4. Personal sync **tetap** canonical tertua (Phase 10).
5. Rules: anggota family boleh create wallet `type=family` + `familyId` miliknya. Update nama/`archivedAt`: pembuat (`ownerId`) **atau** owner grup. Delete keras tetap dilarang dari klien untuk wallet family yang sudah dipakai; arsip = update.

**Tujuan 20b — Use case & detail:**

6. `CreateFamilyWalletUseCase` — anggota atau owner.
7. `RenameFamilyWalletUseCase` / `ArchiveFamilyWalletUseCase` — pembuat atau owner grup.
8. Layar detail wallet (saldo, rename, arsip). Kategori/budget wallet **belum** (Phase 21/22).

**Tujuan 20c — Permukaan yang berubah:**

9. Home: hapus Recent. Kartu family + expand/collapse daftar wallet aktif. Kartu personal **tidak** diubah.
10. Family: section **Dompet keluarga** + Tambah wallet. Stepper, donut, Shared Budgets, History Log, Saving Together **tidak** diubah visualnya.
11. New Entry picker: semua family wallet **aktif**.
12. Settings Connected Wallets: tampilkan setiap family wallet aktif. Kartu tidak di-redesign. Tap → detail.

**Tujuan 20d:** tes + `assembleDevDebug` + QA 2 akun.

**Bukan tujuan Phase 20:** kategori custom, budget per wallet, restore arsip, admin web, banyak wallet personal.

---

## 2. Inventory — Apa yang Sudah Ada

### Domain / data

| Item | Lokasi | Status vs Phase 20 |
|------|--------|-------------------|
| `Wallet` | `core/domain/.../model/Wallet.kt` | Belum `archivedAt` |
| `WalletEntity` | Room | Belum kolom arsip; `AppDatabase` version **2** |
| `WalletDao.getByFamilyId` | Room | Sudah list by family |
| `WalletDao.getPersonal()` | Room | `LIMIT 1` personal — **biarkan** |
| `WalletRepository.createWallet` / `updateWallet` / `deleteWallet` | domain | Create/update ada; delete jangan dipakai untuk arsip UI |
| `CreateFamilyGroupUseCase.ensureFamilyWallet` | domain | Tetap mint wallet **pertama** |
| `JoinFamilyGroupUseCase.ensureSharedFamilyWallet` | domain | Cek “ada ≥1 family wallet”; setelah 20a pull mengisi semua |
| `SyncRepositoryImpl.syncFamilyData` | data | **Drop extras** setelah upsert — wajib dihapus |
| `SyncRepositoryImpl.syncPersonalData` | data | Canonical personal — **jangan** diubah semantiknya |
| `GetWalletSummaryUseCase` | domain | Sudah `familyWallets: List` + sum; filter arsip di 20 |
| `WalletFirestoreDataSource` | data | Belum field `archivedAt` |
| Rules `/wallets` | `docs/database/firestore-rules.md` | Create signed-in + `ownerId`; update owner atau member `balance` only; delete owner |

### Feature

| Item | Status vs Phase 20 |
|------|-------------------|
| `WalletSummaryCard` personal/family | Chrome tetap; family boleh dapat slot expand **di dalam** footer/body tanpa ganti label |
| `RecentTransactionsSection` | Hapus dari `DashboardScreen` |
| `DashboardUiMapper.familySharedSummary` | Sudah N wallets — biarkan |
| `FamilyScreen` | Sisip section wallet; komponen insights tetap |
| `FamilyUiMapper.resolveFamilyWallet` | Masih canonical tertua — longgarkan ke “ada wallet aktif” |
| `WalletPickerBottomSheet` | Sudah list opsi; sumber harus semua family aktif |
| `SettingsUiMapper.mapConnectedWallets` | Sudah map `familyWallets` list |
| Route wallet detail | Belum ada |

### Modul

`settings.gradle.kts` **protected**. Jangan buat `:features:wallet`. Host layar wallet di `:features:dashboard`. Family/Settings/Transaction navigasi lewat `:app`.

---

## 3. Keputusan Produk

| # | Keputusan | Pilihan | Alasan |
|---|-----------|---------|--------|
| P1 | Personal | Tetap 1, privat | D1 desain |
| P2 | Asal wallet family | Dibuat di grup, langsung shared | D2 D3 |
| P3 | Siapa buat | Anggota + owner | D4 |
| P4 | Rename / arsip | Pembuat wallet **atau** owner grup | D5 |
| P5 | Hapus berisi tx | Arsip (`archivedAt`) | D6 |
| P6 | Restore | Tidak di Android | Admin web nanti |
| P7 | Wallet pertama | Create family tetap mint 1 wallet | Jangan pecah join 6c |
| P8 | Nama wallet pertama | Tetap `Dompet {nama keluarga}` | Jangan ubah create/join copy |
| P9 | Nama wallet tambahan | User isi, 2–40 karakter setelah trim; form cap + hitungan `n/40` | Sama validasi nama family |
| P10 | Home expand | Default tertutup; daftar aktif | D11 |
| P11 | Recent Home | Dihapus | D12 |
| P12 | Donut Family | Tetap per anggota, lintas wallet **aktif** | D13 |
| P13 | Komponen lama | Tidak diubah | D14 |
| P14 | Budget 20 | Tetap 1 budget keluarga / kategori default global | Phase 22 |
| P15 | Kategori 20 | Tetap 10 default global | Phase 21 |
| P16 | Host UI wallet | `:features:dashboard` | `settings.gradle.kts` protected |
| P17 | `ownerId` wallet baru | UID pembuat | Rules create sudah `ownerId == uid` |
| P18 | Saldo Home family | Jumlah wallet **aktif** saja | Arsip tidak masuk Available Shared |
| P19 | History family | Tetap `familyId`; tx wallet arsip tetap tampil; chip = nama wallet atau `Arsip` | Data tidak dihapus |
| P20 | Hard delete klien | Tidak untuk family wallet | Arsip saja |
| P21 | Migration Room | Eksplisit 2→3 | Jangan andalkan destructive fallback untuk data uang |
| P22 | Copy | Hardcoded ID, pola existing | Jangan i18n baru |

Phase 10 personal canonical **tetap**. Jangan longgarkan drop extra personal.

---

## 4. Scope — Apa yang Dikerjakan

### 20a — Schema, sync, rules

1. `Wallet.archivedAt: Instant?`
2. Room `wallets.archivedAtEpochMs` + migration 2→3 + mapper + Firestore field
3. Observe/summary: default **aktif saja** untuk Home/Family/picker/Settings; API terpisah jika history/detail arsip perlu
4. Hapus blok drop extra family wallet di `syncFamilyData`
5. Pull family: upsert semua remote family wallets; skip overwrite `PENDING`
6. Recalc balance per wallet (sudah per `wallet.id`)
7. Rules + docs: create family wallet by member; update name/`archivedAt` by creator or family owner; member tetap `balance` only selain itu
8. Tes sync: 2 family wallet remote → 2 lokal; personal extra tetap di-drop

### 20b — Use case + detail

9. `CreateFamilyWalletUseCase`
10. `RenameFamilyWalletUseCase`
11. `ArchiveFamilyWalletUseCase`
12. Seed: wallet baru **belum** kategori sendiri (Phase 21)
13. Route `WalletDetailRoute(walletId)`
14. Detail: saldo, shared/pembuat, Rename, Arsip. Sembunyikan aksi jika tidak berhak
15. Sheet Tambah wallet keluarga
16. Dialog konfirmasi arsip

### 20c — Home / Family / picker / Settings / nav

17. Hapus Recent dari Home
18. Expand/collapse di kartu family; tap baris → detail
19. Family section Dompet keluarga + Tambah wallet
20. Picker New Entry: family aktif
21. Settings list family aktif; tap → detail
22. Wire `:app` NavHost
23. Family insights: `hasFamilyWallet` = ada ≥1 aktif; donut/history tetap `familyId` (tx wallet arsip tetap masuk history; **exclude** expense wallet arsip dari donut/budget display bulan berjalan jika mudah — wajib exclude dari saldo Home)

### 20d

24. Tes use case / sync / VM
25. Preview Home expand, Family list, detail, sheet
26. `assembleDevDebug`

---

## 5. Scope — Apa yang TIDAK Dikerjakan

| Item | Alasan |
|------|--------|
| Banyak wallet personal | P1 |
| Pindah personal → family | P2 |
| Kategori CRUD / `walletId` kategori | Phase 21 |
| Budget per wallet / matching `defaultKey` | Phase 22 |
| Restore arsip | P6 |
| Admin web | D6 |
| Filter history per wallet | Follow-up |
| Ubah kartu personal, donut, Shared Budgets chrome, Saving Together, auth, splash | P13 |
| Modul Gradle baru | P16 |
| Hard delete family wallet dari UI | P20 |
| Ubah `CreateFamilyGroupUseCase` dialog | P7 P8 |
| Realtime listener wallet | Pull existing cukup |

---

## 6. Prasyarat (Definition of Ready)

- [x] Phase 6c pull family wallet + tx
- [x] Phase 10 personal canonical
- [x] `GetWalletSummaryUseCase.familyWallets`
- [x] Footer Home sudah N wallets
- [x] Settings mapper sudah list family wallets
- [x] Desain dikunci di `docs/dev/design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md`
- [x] Branch: `feat/family-multi-wallet`
- [x] Baca desain + file ini sebelum coding

Build hijau sebelum mulai:

```bash
./gradlew :core:domain:compileDebugKotlin
./gradlew :core:data:compileDevDebugKotlin
./gradlew assembleDevDebug
```

---

## 7. File Referensi (Read-Only)

| File | Kenapa |
|------|--------|
| Desain §5.1–5.4, §5.12, §6.1, §6.5, §6.6 | Wireframe + alur |
| `PHASE_6C_SHARED_FAMILY_DATA_SYNC.md` | Canonical family lama |
| `PHASE_10_PERSONAL_WALLET_RESTORE_SYNC.md` | Personal jangan diubah |
| `SyncRepositoryImpl.syncFamilyData` | Blok drop extras |
| `CreateFamilyGroupUseCase` / `JoinFamilyGroupUseCase` | Wallet pertama |
| `WalletSummaryCard` | Chrome yang tidak di-redesign |
| `firestore-rules.md` `/wallets` | Update owner-only hari ini |
| `DatabaseModule` + `migration1To2` | Pola migration |

---

## 8. File yang TIDAK BOLEH Diubah

- `features/auth/**`, `features/splashscreen/**`
- `User.kt`, `AuthResult.kt`, `TokenResult.kt`, `UserRepository`, `UserRepositoryImpl`
- `build-plugin/**`, `settings.gradle.kts`, `gradle.properties`, `local.properties`
- Semantik `syncPersonalData` canonical personal
- Kartu personal Home (`WalletSummaryCardKind.Personal` visual)
- `FamilyBreakdownCard`, `FamilyMonthStepper`, `FamilySharedBudgetsCard`, `FamilyHistoryLogSection`, `FamilySavingTogetherCard` — **jangan** redesign; Family Screen hanya **menyisipkan** section baru
- `FamilyMembershipDialog`
- Budget matching / `UpsertFamilyBudgetUseCase` (Phase 22)
- Category seed / `GetCategoriesUseCase` (Phase 21)
- Token warna Atelier

`CreateFamilyGroupUseCase` boleh disentuh **hanya** jika perlu memanggil seed yang sama; jangan ubah syarat create / nama wallet pertama.

---

## 9. File yang BOLEH Diubah / Dibuat

### Domain

| Path | Aksi |
|------|------|
| `model/Wallet.kt` | `archivedAt` |
| `repository/WalletRepository.kt` | Observe aktif vs semua jika perlu |
| `usecase/GetWalletSummaryUseCase.kt` | Family aktif saja di list/sum default |
| `usecase/CreateFamilyWalletUseCase.kt` | **Baru** |
| `usecase/RenameFamilyWalletUseCase.kt` | **Baru** |
| `usecase/ArchiveFamilyWalletUseCase.kt` | **Baru** |

### Data

| Path | Aksi |
|------|------|
| `WalletEntity`, `WalletDao`, `WalletMapper`, `WalletFirestoreDataSource` | `archivedAt` |
| `AppDatabase` version 3 + `migration2To3` | Wajib |
| `DatabaseModule` | `addMigrations(migration2To3)` |
| `WalletRepositoryImpl` | Map field baru |
| `SyncRepositoryImpl.syncFamilyData` | Jangan drop extras; hydrate `archivedAt` |
| `docs/database/firestore-rules.md` | Create/update family wallet |

### Dashboard (host wallet UI)

| Path | Aksi |
|------|------|
| `DashboardScreen.kt` | Hapus Recent; expand family |
| `DashboardViewModel` / `DashboardUIState` | List family wallet + expanded |
| `WalletCards.kt` | Slot expand **tanpa** ganti label/chrome |
| `RecentTransactionsSection.kt` | Boleh dibiarkan unused atau dihapus jika tidak ada konsumen |
| `wallet/WalletDetail*` | **Baru** |
| `wallet/CreateFamilyWalletSheet*` | **Baru** |
| navigation route detail | **Baru** |

### Family / transaction / settings / app

| Path | Aksi |
|------|------|
| `FamilyScreen` + VM + UIState | Section daftar + CTA; callback navigasi |
| `FamilyUiMapper.resolveFamilyWallet` | Aktif / any, bukan “hanya tertua” untuk `hasFamilyWallet` |
| `NewEntryViewModel` / mapper picker | Family aktif |
| `SettingsScreen` | Tap connected wallet → callback; kartu visual tetap |
| `KeuTrackNavHost` / `HomeShell` | Route detail + create |

---

## 10. Struktur File Target

```
core/domain/.../model/Wallet.kt                 ← archivedAt
core/domain/.../usecase/
├── CreateFamilyWalletUseCase.kt                ← BARU
├── RenameFamilyWalletUseCase.kt                ← BARU
└── ArchiveFamilyWalletUseCase.kt               ← BARU

core/data/.../db/
├── AppDatabase.kt                              ← version 3
├── Migrations.kt                               ← migration2To3
└── entity/WalletEntity.kt                      ← archivedAtEpochMs

features/dashboard/.../presentation/
├── DashboardScreen.kt                          ← no Recent; expand
├── wallet/
│   ├── WalletDetailScreen.kt                   ← BARU
│   ├── WalletDetailViewModel.kt                ← BARU
│   └── CreateFamilyWalletSheet.kt              ← BARU
└── navigation/                                 ← WalletDetailRoute

features/family/.../FamilyScreen.kt             ← sisip Dompet keluarga
```

Tidak ada modul baru. Tidak ada perubahan auth.

---

## 11. Desain UX

Ikuti desain §5.1–5.4, §5.12, §5.13. Ringkas implementasi:

### 11.1 Home

Urutan: greeting → kartu personal (**sama**) → kartu family (**chrome sama** + expand) → FAB. **Tidak** ada Recent.

Expand default `false`. Persist di VM/`SavedStateHandle` opsional; rotation boleh reset tertutup.

Tap **History** family tetap riwayat keluarga, bukan expand.

### 11.2 Family

Sisip setelah invite / no-wallet banner, **sebelum** `FamilyMonthStepper`:

```
Dompet keluarga
Rumah          Rp …
Anak           Rp …
[ Tambah wallet ]
```

Jangan pindahkan stepper, donut, budgets, history, saving.

### 11.3 Detail (Phase 20)

Saldo + shared/pembuat + Rename + Arsip. **Jangan** tampilkan Kelola kategori / Atur budget wallet dulu (itu 21/22). Placeholder dilarang.

### 11.4 Personal detail

Tidak wajib di 20. Settings tap personal boleh no-op atau history personal existing.

---

## 12. Desain Domain, Data, Sync, Rules

### 12.1 Model

```kotlin
data class Wallet(
    // existing...
    val archivedAt: Instant? = null,
) {
    val isArchived: Boolean get() = archivedAt != null
}
```

`createdAt` tetap. Jangan reuse `createdAt` sebagai arsip.

### 12.2 Room

```sql
ALTER TABLE wallets ADD COLUMN archivedAtEpochMs INTEGER
```

`null` = aktif. Index opsional `archivedAtEpochMs`. Version **3**. Daftarkan migration; destructive fallback boleh tetap sebagai jaring pengaman, **bukan** jalur utama.

### 12.3 Summary

`GetWalletSummaryUseCase`:

- `personalWallet` = personal aktif (tetap 1)
- `familyWallets` = family **aktif**, `createdAt` ASC
- `totalFamilyBalance` = sum aktif

History/detail boleh `observeWalletById` termasuk arsip.

### 12.4 Sync family

Hapus seluruh blok:

```kotlin
// Keep one canonical wallet locally (oldest FAMILY). Drop extras ...
```

Ganti:

1. Pull `getByFamilyId`
2. Upsert tiap wallet remote (termasuk arsip), skip lokal `PENDING`
3. Recalc balance per wallet dari tx remote wallet itu
4. Jangan delete lokal hanya karena “bukan tertua”
5. Wallet lokal `PENDING` yang belum remote tetap

Personal: **tidak** berubah.

Join: `hasFamilyWallet` true jika ≥1 family wallet ter-hydrate. Retry existing tetap.

### 12.5 Create wallet tambahan

```
validasi user.familyId
validasi nama 2–40 setelah trim
form create/rename cap 40 + hitungan n/40
create Wallet(
  ownerId = uid,
  familyId = user.familyId,
  type = FAMILY,
  name = trimmed,
  balance = 0,
  PENDING,
)
enqueue sync
```

Tidak seed budget. Tidak mint personal.

### 12.6 Rename / arsip

Izin: `wallet.ownerId == uid` **atau** `family.ownerId == uid` (baca `FamilyGroup.ownerId`).

Arsip: `archivedAt = now()`, `PENDING`. Jangan `deleteWallet`. Jangan hapus tx.

Tolak arsip wallet personal.

Tolak arsip jika itu satu-satunya family wallet aktif? **Tidak wajib** di MVP; empty family wallet sudah punya banner. Boleh izinkan 0 aktif + CTA Tambah.

### 12.7 Rules (docs; Publish manual)

Helper baru:

```javascript
function isFamilyOwner(familyId) {
  return signedIn()
    && familyId is string
    && familyId.size() > 0
    && get(/databases/$(database)/documents/family_groups/$(familyId)).data.ownerId
      == request.auth.uid;
}
```

`/wallets/{id}`:

- **create:** signed-in, `ownerId == uid`. Jika `type == 'family'`, `familyId` string dan `isFamilyMember(familyId)`. Personal create tetap `familyId` null/absen.
- **update:**
  - creator (`ownerId`) boleh name / icon / color / `archivedAt` (bukan ganti `ownerId`/`familyId`/`type`)
  - family owner boleh name / `archivedAt` pada wallet `type==family` grupnya
  - member lain tetap **hanya** `balance`
- **delete:** family wallet **false** dari klien (arsip). Personal delete owner boleh tetap seperti sekarang jika sudah ada; 20 tidak menambah UI delete personal.

Publish + QA 2 akun wajib sebelum close phase.

### 12.8 Firestore mapper

Tulis/baca `archivedAt` Timestamp nullable. Doc lama tanpa field = aktif.

---

## 13. Pemetaan UI → State / Use Case

### Dashboard

| Field | Sumber |
|-------|--------|
| `familyWallets` | summary aktif: id, name, balanceLabel |
| `isFamilyWalletsExpanded` | VM |
| `familyBalance` | sum aktif (sudah) |
| Recent fields | hapus dari state jika tidak dipakai |

| Event | Aksi |
|-------|------|
| Toggle expand | VM |
| Tap wallet row | navigate detail |
| History family | existing |

### Family

| Event | Aksi |
|-------|------|
| Tambah wallet | sheet / navigate create |
| Tap row | detail |
| Insights | tidak berubah |

### Detail

| Event | Aksi |
|-------|------|
| Rename | `RenameFamilyWalletUseCase` |
| Arsip | konfirmasi → `ArchiveFamilyWalletUseCase` → pop |

---

## 14. Task Breakdown Detail

Kerjakan **20a → 20b → 20c → 20d**. Jangan UI multi wallet sebelum sync berhenti drop extras.

### Task 1 — Schema + mapper

- `archivedAt` domain/entity/Firestore
- migration 2→3
- Verify compile domain/data

### Task 2 — Sync + summary

- Hapus drop extras
- Summary filter aktif
- Tes: 2 remote family wallets → 2 lokal; personal extra tetap drop

### Task 3 — Rules docs

- Update `firestore-rules.md`
- Jangan close phase sebelum Publish

### Task 4 — Use cases + tes

- Create / rename / archive
- Member create OK; member rename wallet orang lain ditolak; owner grup OK

### Task 5 — Detail + sheet + dialog

- Screen + VM + preview
- Personal wallet: rename/arsip family **tidak** tampil

### Task 6 — Compile dashboard

```bash
./gradlew :features:dashboard:compileDevDebugKotlin
```

### Task 7 — Home

- Hapus Recent
- Expand
- Personal card tidak berubah

### Task 8 — Family list

- Sisip section
- Insights tidak diubah

### Task 9 — Picker + Settings + nav

- Family aktif di picker
- Settings tap
- NavHost

### Task 10 — Family mapper `hasFamilyWallet`

- Jangan andalkan hanya wallet tertua jika tertua terarsip dan ada wallet lain aktif

### Task 11 — Tes + assemble + QA

```bash
./gradlew :core:data:testDevDebugUnitTest --tests "*SyncRepositoryImpl*"
./gradlew :features:dashboard:testDevDebugUnitTest
./gradlew assembleDevDebug
```

---

## 15. Acceptance Criteria

### 20a

- [x] Room 2→3 tidak menghapus wallet/tx existing
- [x] 2 family wallet di Firestore → 2 di Room setelah pull
- [x] Personal extra lokal tetap di-drop (Phase 10)
- [x] Wallet arsip ter-hydrate; tidak masuk summary aktif

### 20b

- [x] Anggota bisa buat wallet keluarga
- [x] Wallet baru muncul di device anggota lain setelah pull
- [x] Pembuat atau owner grup bisa rename/arsip
- [x] Anggota lain tidak melihat Rename/Arsip
- [x] Arsip tidak menghapus transaksi

### 20c

- [x] Home tidak menampilkan Recent
- [x] Kartu personal identik
- [x] Kartu family: chrome lama + expand/collapse
- [x] Family: section wallet + Tambah; donut/stepper/budgets/history/saving tetap
- [x] Picker New Entry menampilkan semua family aktif
- [x] History chip menampilkan nama wallet aktif; wallet arsip `Arsip`
- [x] Settings menampilkan tiap family aktif; kartu tidak di-redesign

### 20d

- [x] Tes sync + use case hijau
- [x] `assembleDevDebug`
- [x] Auth/splash tidak disentuh
- [x] Publish Firestore rules
- [x] QA 2 akun (§22)

### Sengaja belum

- [ ] Kategori per wallet
- [ ] Budget per wallet
- [ ] Restore arsip

---

## 16. Catatan Arsitektur & Konvensi

- Feature tidak saling depend. Detail wallet di dashboard; Family/Settings emit callback; `:app` navigate.
- Feature → UseCase → Repository.
- `CancellationException` di-rethrow.
- Uang `Long`.
- `KeuTrackTheme`, Material 2, Kotlin only.
- Offline-first: tulis Room `PENDING`, enqueue sync.
- Jangan `Dispatchers.IO` hardcoded; `CommonDispatcher` di VM.

---

## 17. Dependency Graph

```
CreateFamilyGroupUseCase ── mint wallet pertama (tetap)
CreateFamilyWalletUseCase ── wallet tambahan
        │
        ▼
WalletRepository ── Room + PENDING
        │
        ▼
syncPendingWallets / syncFamilyData (semua family wallets)

Home expand / Family list / Picker / Settings
        └── GetWalletSummaryUseCase (aktif)

ArchiveFamilyWalletUseCase ── archivedAt, bukan delete
```

---

## 18. Risiko & Mitigasi

| Risiko | Dampak | Mitigasi |
|--------|--------|----------|
| Lupa hapus drop extras | Wallet baru hilang setelah sync | Task 2 wajib + tes 2 wallet |
| Rules update masih owner-only | Owner grup gagal rename wallet anggota | P4 + Publish |
| Member update selain balance/name/arsip | Rules longgar | `affectedKeys` ketat |
| Destructive migration | Data lokal hilang | P21 migration 2→3 |
| `resolveFamilyWallet` tertua terarsip | Family kira tidak ada wallet | Task 10 |
| Recent dihapus tapi View All hilang | User tidak bisa buka history All | History tetap dari kartu History |
| Buat modul baru | Langgar protected settings.gradle | P16 host dashboard |
| Join race mint wallet kedua | Split-brain lama | Join tetap tidak mint |

---

## 19. Urutan Pengerjaan yang Disarankan

1. Task 1–3 data/sync/rules
2. Task 4–6 use case + detail
3. Task 7–10 permukaan
4. Task 11 tes + QA 2 akun
5. Publish rules
6. Baru mulai Phase 21

Jangan merge 20a tanpa 20c: API multi wallet tanpa UI picker/list membuat data yatim di UX lama.

---

## 20. Relasi ke Phase Lain

| Phase | Relasi |
|-------|--------|
| 6c / 10 | Canonical family **dicabut**; canonical personal **tetap** |
| 11 | Budget keluarga tetap; matching kategori global sampai 21/22 |
| 13–19 | Filter history tidak berubah; chip baris = nama wallet, wallet arsip = `Arsip` |
| 21 | Kategori nempel wallet yang dibuat di 20 |
| 22 | Budget wallet butuh walletId 20 + kategori 21 |
| Future | Restore arsip, admin web, filter history per wallet |

---

## 21. Rencana Commit

Branch: `feat/family-multi-wallet`

```
[DOCS] Add family multi wallet design and phase plans
[FEAT] Add wallet archive field and keep all family wallets
[FEAT] Allow members to create rename and archive family wallets
[FEAT] Show family wallet list on Home and Family
[FEAT] Open family wallet detail from picker and settings
[TEST] Cover family multi wallet sync and permissions
```

Satu PR 20a–20d. Jangan campur Phase 21.

---

## 22. Manual Test Plan

Pakai 2 akun A owner, B anggota.

| # | Langkah | Expected |
|---|---------|----------|
| 1 | A create family | 1 wallet pertama seperti sekarang |
| 2 | B join | Melihat wallet yang sama |
| 3 | B Tambah wallet Anak | Muncul di B; setelah pull muncul di A |
| 4 | Home A expand | Rumah + Anak; kartu personal sama |
| 5 | Home | Tidak ada Recent |
| 6 | Family | Section wallet; donut/budgets/history tetap |
| 7 | New Entry picker | Personal + semua family aktif |
| 8 | B rename wallet A | Ditolak / aksi tidak tampil |
| 9 | A rename wallet B | Berhasil |
| 10 | B arsip wallet B | Hilang dari list aktif; tx tetap di history; chip `Arsip` |
| 11 | Settings | Connected Wallets menampilkan family aktif |
| 12 | Offline buat wallet | Muncul lokal; sync kemudian |
| 13 | Auth / splash | Tidak berubah |

**QA 2 akun (2026-12-24):** langkah 1–13 lulus setelah Publish rules. Owner grup bisa rename/arsip wallet anggota. Transaksi wallet arsip tetap di history.

**Follow-up chip history (2026-12-24):** Riwayat Keluarga/Personal menampilkan nama wallet aktif. Transaksi wallet arsip berchip `Arsip`, dicek di owner emulator-5556 dan anggota emulator-5554.

---

## Appendix — Sync yang harus dihapus

```kotlin
// HAPUS di syncFamilyData:
if (remoteWallets.isNotEmpty()) {
    val canonicalId = familyTyped.minByOrNull { it.createdAt }?.id
    walletLocal.getByFamilyId(familyId)
        .filter { it.id != canonicalId }
        .forEach { extra -> walletLocal.delete(extra.id) }
}
```

Jangan salin pola drop ini ke wallet tambahan.
