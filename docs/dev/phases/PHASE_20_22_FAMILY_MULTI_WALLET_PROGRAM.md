# Program — Multi Wallet Keluarga, Kategori per Wallet, Budget Ganda

> **Status:** Phase 20 done (2026-12-24); Publish rules + QA 2 akun selesai. Phase 21 done (2026-12-24). Phase 22 done (2026-12-24); tes + assemble + QA 2 akun lulus.  
> **Desain (wireframe + alur):** [`../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md`](../design/FAMILY_MULTI_WALLET_AND_CATEGORY_DESIGN.md)  
> **Aturan:** komponen yang tidak terdampak tidak diubah. Personal tetap 1 wallet privat.

Ini indeks program. Detail task, file, AC, dan QA ada di masing-masing phase.

---

## Urutan ship

| Phase | Dokumen | Hasil yang bisa dipakai | Estimasi |
|-------|---------|-------------------------|----------|
| **20** | [`PHASE_20_FAMILY_MULTI_WALLET.md`](./PHASE_20_FAMILY_MULTI_WALLET.md) | Banyak wallet keluarga, arsip, Home expand, Recent hilang | 4–6 hari |
| **21** | [`PHASE_21_WALLET_SCOPED_CATEGORIES.md`](./PHASE_21_WALLET_SCOPED_CATEGORIES.md) | Kategori nempel wallet + CRUD + sync | 4–6 hari |
| **22** | [`PHASE_22_DUAL_FAMILY_WALLET_BUDGETS.md`](./PHASE_22_DUAL_FAMILY_WALLET_BUDGETS.md) | Budget keluarga default + budget per wallet | 3–5 hari |

Jangan mulai 21 sebelum 20. Jangan mulai 22 sebelum 21 (`defaultKey`). Total kasar **11–17 hari**.

---

## Keputusan yang sudah dikunci

1. Wallet personal tetap 1, tidak diubah jumlah/privasinya.
2. Wallet keluarga dibuat di grup dan otomatis shared.
3. Anggota boleh membuat wallet keluarga.
4. Rename/arsip: pembuat wallet dan owner grup.
5. Hapus = arsip; restore ditunda ke admin web.
6. Kategori melekat pada wallet.
7. Budget keluarga **dan** budget per wallet.
8. Budget keluarga hanya kategori default; kustom hanya di budget wallet.
9. Budget tetap owner only (Phase 11), kecuali keputusan baru.
10. Home family expand/collapse; Recent Home dihapus.
11. Donut Family Breakdown tetap di tab Family.
12. Komponen tidak terdampak tidak diubah.

---

## Yang tidak berubah

Auth, splash, kartu personal Home, Family month stepper, Family Breakdown donut, Shared Budgets chrome, Family History Log, Saving Together, Settings kartu Connected Wallet (hanya isi daftar), New Entry nominal/keypad/tanggal/catatan, swipe/ACL transaksi.

## Yang berubah tipis

Chip history memakai nama wallet. Wallet arsip tertulis `Arsip`. Form nama wallet berhenti di 40 karakter dan menampilkan hitungan `n/40`.

---

## Kenapa dipecah 3 phase

Perubahan major ada di sync: hari ini `syncFamilyData` membuang extra family wallet. Itu Phase 20.

Kategori hari ini 10 default global tanpa `walletId` dan tanpa `/categories` rules. Itu Phase 21.

Budget Phase 11 match `categoryId` transaksi. Setelah ID kategori family menjadi unik per wallet, matching wajib pindah ke `defaultKey` plus budget wallet. Itu Phase 22.

---

## Branch

- `feat/family-multi-wallet`
- `feat/wallet-scoped-categories`
- `feat/dual-family-wallet-budgets`

Docs boleh di-commit lebih dulu: `[DOCS] Add family multi wallet design and phase plans`
