# Firestore Security Rules (KeuTrack)

**Last updated:** 24 December 2026 (Phase 21 — wallet-scoped categories)

This document explains the Firestore security rules used by KeuTrack and includes a copy you can paste into the Firebase Console.

> **Important:** These rules live in the Firebase project (Console or `firebase deploy`). This markdown file is documentation only — editing it does **not** change production rules until you publish them.

---

## Quick concepts

| Term | Meaning |
|------|---------|
| `rules_version = '2'` | Version of the **Rules language** (syntax engine). Not a version of “our” rules content. Keep `'2'`. |
| `request.auth` | The signed-in Firebase Auth user. `null` if logged out. |
| `request.resource.data` | Document fields **after** a create/update (the new data). |
| `resource.data` | Document fields **already stored** (used for update/delete/read checks). |
| `resource == null` | Document does **not** exist yet (important for `get` before create). |
| Default deny | Any path **without** a matching `allow` is denied. |

KeuTrack is offline-first: the app writes to Room first, then WorkManager syncs to Firestore. If rules block a path, sync fails and items stay `PENDING` / `FAILED` locally.

---

## What each collection allows

| Path | Who can access | Ownership field |
|------|----------------|-----------------|
| `/users/{uid}` | Only that user | Path `uid` == `request.auth.uid` |
| `/users/{uid}/category_summaries/{period}` | Only that user | Same as parent `uid` |
| `/wallets/{walletId}` | Owner **or** family member (read); creator write metadata/`storageLocation`/`archivedAt`/`balance`; family owner may update `name`/`storageLocation`/`archivedAt`; other members `balance` only; family wallet delete denied | `ownerId` / `familyId` |
| `/transactions/{txId}` | Author **or** family member (read); author create / update / delete | `userId` / `familyId` |
| `/budgets/{budgetId}` | Creator **or** family member (read/list); creator full write; members may update `spent` only | `userId` / `familyId` |
| `/categories/{categoryId}` | Personal: owner only (get/write). Family: any family member (get/write). Delete denied (archive instead) | `userId` / `familyId` |
| `/family_groups/{familyId}` | Signed-in members (create/join) | `ownerId` / `memberIds` |

### Phase 6 notes

- `/family_groups` enables create/join and invite-code lookup (`list` must allow signed-in users so join can query by `inviteCode`).
- **Join** uses `arrayUnion(uid)` on `memberIds`. The joiner is **not** a member yet, so `allow update` must include a dedicated join clause — member-only update will `PERMISSION_DENIED` on join.
- `/users/{uid}` already allows owner `update`, so writing `familyId` / `familyRole` via the membership API is covered (no separate field whitelist required).
- User profiles **cannot** be deleted from the client (`allow delete: if false`).

### Phase 6c notes (shared family data)

- Family members may **get** wallet/transaction docs when `isFamilyMember(resource.data.familyId)`.
- **List** on `/wallets` and `/transactions` is `allow list: if signedIn()` for MVP so clients can query `where familyId == F`. This is intentionally loose — harden with query-scoped constraints soon after green QA.
- Shared family wallet sync: when member B adds a transaction, Firestore updates `wallets/{id}.balance` via `FieldValue.increment`. Members must be allowed to change **only** `balance` on family wallets — otherwise SyncWorker stays on `RETRY` with `PERMISSION_DENIED`.
- Transaction **create / update / delete** stay author-only (`userId == request.auth.uid`). Family members may **read** shared txs. Phase 17e withdrew member write (16 P11). Wallet delete remains owner-only.
- Pull sync: equality-only `familyId` query (no composite index required for MVP).

### Phase 10 notes (personal wallet restore)

- Personal restore queries `wallets` with `where ownerId == uid` and `transactions` with `where userId == uid`. Both already pass `allow list: if signedIn()`.
- Filter `type == personal` and `walletId == canonical` on the client (equality-only; no composite index required for MVP).
- Phase 10 left `/budgets` `list: false`. Phase 11b loosens **list** (signed-in MVP) and **get** (creator or `isFamilyMember`) so Family tab can query `familyId` + `month`. **Delete** stays creator-only. Phase 17 lets members **update `spent` only** (create/edit/delete expense reverse).
- Orphan personal wallets from earlier reinstalls (extra `type=personal` docs for the same `ownerId`) are **not** auto-deleted remotely. Pick the oldest as canonical in the app; clean extras in Console if needed.
- Harden follow-up (same caveat as 6c): `list` + `resource.data` on queries does **not** always constrain the queried field. Do not treat query-scoped `ownerId == request.auth.uid` as a trivial rules change.

### Phase 17 notes (author-only tx write + budget `spent`)

- **17e:** `update`/`delete` on `/transactions` is **author-only**. History family stays readable. App + UX refuse edit/hapus row penulis lain.
- Budget `spent`: same pattern as wallet `balance`. Member create/edit/delete of **their own** family expense increments/reverses `spent`. Other budget fields stay creator-only.
- Category summaries stay owner-only. Do not loosen so a member can write another user’s summary.
- If Console still has 17d (`isFamilyMember` on tx `update`/`delete`), **revert and Publish**. Editing this markdown does not change live rules.

### Phase 20 notes (family multi wallet)

- Family members may **create** a wallet with `type == 'family'` when `familyId` is their group (`isFamilyMember`). Personal create stays `ownerId == uid` and does not require `familyId`.
- Wallet **creator** (`ownerId`) may update name / icon / color / `archivedAt` / `balance`. Identity fields `ownerId`, `familyId`, and `type` cannot change.
- Family **group owner** (`isFamilyOwner`) may update `name` / `storageLocation` / `archivedAt` on `type == 'family'` wallets of that group, even if they did not create the wallet.
- Other family members stay **balance-only** (transaction side-effects).
- Client **delete** of a family wallet is denied. Archive is an `archivedAt` update. Personal owner delete may remain.
- Docs without `archivedAt` are active. Publish these rules before 2-account QA.

### Phase 21 notes (wallet categories)

- A category belongs to a wallet (`walletId`). Family docs carry `familyId`; personal docs have `familyId == null` and `userId == auth`.
- `userId` is the **wallet** owner, so a member adding a category to another member's family wallet is authorised by `familyId` membership, not by `userId`.
- Only user changes are pushed. Untouched defaults are seeded on each device and have no document.
- Document id is the category id, except personal defaults: `{walletId}_{defaultKey}` (the local id `cat_*` is the same for every user).
- `walletId`, `familyId`, `userId`, and `defaultKey` cannot change. Client delete is denied; archive is an `archivedAt` update.
- `list` is signed-in only (same MVP caveat as 6c), so category **names** are readable by any signed-in user who queries them. Harden together with wallets/transactions.
- Until these rules are published, category changes stay local (`FAILED`, retried later); wallets, transactions, and budgets keep syncing.

### Phase 22 notes (family + wallet budgets)

- Family-scope budgets keep `familyId`, store `categoryId` as the default key (`cat_makanan`), and set `walletId` to null.
- Wallet-scope budgets keep `familyId` so the existing family pull hydrates them, and set `walletId` plus the wallet's own `categoryId`.
- Member expense create/edit/delete may increment `spent` on every matched budget document. Rules stay spent-only for members; no new Publish is required if Phase 17 spent updates are already live.
- Client budget upsert writes `spent` only when creating the document. Later limit edits leave remote `spent` unchanged so transaction increment/reverse stays the source of truth.

---

## Helper functions

```javascript
function signedIn() {
  return request.auth != null;
}

function isOwner(uid) {
  return signedIn() && request.auth.uid == uid;
}

function isFamilyMember(familyId) {
  return signedIn()
    && familyId is string
    && familyId.size() > 0
    && request.auth.uid in
      get(/databases/$(database)/documents/family_groups/$(familyId)).data.memberIds;
}

function isFamilyOwner(familyId) {
  return signedIn()
    && familyId is string
    && familyId.size() > 0
    && get(/databases/$(database)/documents/family_groups/$(familyId)).data.ownerId
      == request.auth.uid;
}
```

- `signedIn()` — user must be logged in.
- `isOwner(uid)` — logged-in user’s UID must match the path or document owner.
- `isFamilyMember(familyId)` — UID is listed in `family_groups/{familyId}.memberIds`.
- `isFamilyOwner(familyId)` — UID matches `family_groups/{familyId}.ownerId`.

---

## How create / get / update is checked

For top-level money collections (`wallets`, `transactions`, `budgets`):

1. **Create** — `request.resource.data.<ownerField> == request.auth.uid`  
   Client cannot create a document owned by someone else.
2. **Get (including missing docs)** — allow when `resource == null` **or** the existing doc belongs to the signed-in user **or** the user is a family member on `familyId` (wallets, transactions, **budgets**).  
   Required because sync does `get()` before create (idempotency). A rule that only checks `resource.data.userId` **denies** reads of non-existent docs → `PERMISSION_DENIED`.
3. **Update / delete**
   - **Wallets:** creator may update metadata, `storageLocation`, `archivedAt`, and `balance` without changing `ownerId`/`familyId`/`type`. Family owner may update `name`/`storageLocation`/`archivedAt` on family wallets of their group. Other members may change **only** `balance`. Family wallet delete is denied from the client.
   - **Transactions:** author-only update/delete (`userId == auth`). Family members may **get** shared txs. Create still requires `request.resource.data.userId == request.auth.uid`.
   - **Budgets:** creator full update/delete. Family members may update **only** `spent` (SyncWorker increment / reverse). They cannot change `limit` or delete the doc.
4. **List** — wallets/transactions/budgets allow signed-in list for family pull MVP. Harden later: query-scoped `familyId` + membership (same caveat as Phase 6c — `list` + `resource.data` does not always constrain the queried field).

---

## Why `get` must allow missing documents

`TransactionFirestoreDataSource.upsertTransactionWithSideEffects` runs inside a Firestore transaction:

1. `get(transactions/{id})` — check if already synced  
2. `set(transactions/{id})` — create if missing  
3. `update(wallets/{id})` — increment balance  
4. `set(users/{uid}/category_summaries/{period})` — upsert summary  

If step 1 is denied, the whole sync fails with `PERMISSION_DENIED` even when create rules are correct.

---

## Indexes (Phase 6c + Phase 10 + Phase 11b)

**Wallets / transactions (MVP):** family pull uses `whereEqualTo("familyId", …)` and personal restore uses `whereEqualTo("ownerId", …)` / `whereEqualTo("userId", …)` only, then sorts by `date` on device — **no composite index required**.

**Budgets (Phase 11b — required):** Family tab pull queries two equalities. Create this composite and wait until status is **Enabled** before QA 2 akun:

| Collection | Fields | Query |
|------------|--------|--------|
| `budgets` | `familyId` Asc, `month` Asc | `whereEqualTo("familyId", F).whereEqualTo("month", "yyyy-MM")` |

Firebase Console → Firestore → Indexes → Create index, or open the link from `FAILED_PRECONDITION: The query requires an index` in logcat (project `keutrack-dev`).

Optional later (server-side `orderBy` + `limit`, or two-field server filters):

| Collection | Fields | When |
|------------|--------|------|
| `transactions` | `familyId` Asc, `date` Desc | If you restore remote `orderBy` + `limit` |
| `wallets` | `familyId` Asc (+ optional `type` Asc) | Usually not needed for equality-only |
| `wallets` | `ownerId` Asc + `type` Asc | If personal restore queries both fields on the server |
| `transactions` | `userId` Asc + `date` Desc | If personal restore uses remote `orderBy` + `limit` |
| `transactions` | `walletId` Asc + `date` Desc | If restore switches to `getByWalletId` |

---

## Rules to publish

Copy the block below into **Firebase Console → Firestore → Rules**, then **Publish**.

```javascript
rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {

    function signedIn() {
      return request.auth != null;
    }

    function isOwner(uid) {
      return signedIn() && request.auth.uid == uid;
    }

    // Phase 6c: shared read for family wallet / transactions
    function isFamilyMember(familyId) {
      return signedIn()
        && familyId is string
        && familyId.size() > 0
        && request.auth.uid in
          get(/databases/$(database)/documents/family_groups/$(familyId)).data.memberIds;
    }

    function isFamilyOwner(familyId) {
      return signedIn()
        && familyId is string
        && familyId.size() > 0
        && get(/databases/$(database)/documents/family_groups/$(familyId)).data.ownerId
          == request.auth.uid;
    }

    // Profile: /users/{uid}
    match /users/{uid} {
      allow read: if isOwner(uid);
      allow create, update: if isOwner(uid);
      allow delete: if false;

      // Monthly rollups: /users/{uid}/category_summaries/{period}
      match /category_summaries/{period} {
        allow read, write: if isOwner(uid);
      }
    }

    // Wallets: ownership field = ownerId; family members may read/list (Phase 6c)
    match /wallets/{walletId} {
      allow create: if signedIn()
        && request.resource.data.ownerId == request.auth.uid
        && (
          request.resource.data.type != 'family'
          || (
            request.resource.data.familyId is string
            && request.resource.data.familyId.size() > 0
            && isFamilyMember(request.resource.data.familyId)
          )
        );

      allow get: if signedIn() && (
        resource == null
        || resource.data.ownerId == request.auth.uid
        || isFamilyMember(resource.data.familyId)
      );

      // MVP: signed-in list for pull by familyId — harden later
      allow list: if signedIn();

      // Creator: metadata / storageLocation / archivedAt / balance; identity fields stay put.
      // Family owner: name / storageLocation / archivedAt on family wallets of their group.
      // Other members: balance only (SyncWorker increment).
      allow update: if signedIn() && (
        (
          resource.data.ownerId == request.auth.uid
          && request.resource.data.ownerId == resource.data.ownerId
          && request.resource.data.type == resource.data.type
          && request.resource.data.get('familyId', null) == resource.data.get('familyId', null)
        )
        || (
          resource.data.type == 'family'
          && isFamilyOwner(resource.data.familyId)
          && request.resource.data.ownerId == resource.data.ownerId
          && request.resource.data.familyId == resource.data.familyId
          && request.resource.data.type == resource.data.type
          && request.resource.data.diff(resource.data).affectedKeys()
            .hasOnly(['name', 'storageLocation', 'archivedAt'])
        )
        || (
          isFamilyMember(resource.data.familyId)
          && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['balance'])
        )
      );

      allow delete: if signedIn()
        && resource.data.ownerId == request.auth.uid
        && resource.data.type != 'family';
    }

    // Transactions: ownership field = userId; family members may read/list (Phase 6c)
    match /transactions/{txId} {
      allow create: if signedIn()
        && request.resource.data.userId == request.auth.uid;

      // Required: SyncWorker does get() before create (idempotency check)
      allow get: if signedIn() && (
        resource == null
        || resource.data.userId == request.auth.uid
        || isFamilyMember(resource.data.familyId)
      );

      // MVP: signed-in list for pull by familyId — harden later
      allow list: if signedIn();

      // Phase 17e: only the author may update/delete (family or personal).
      allow update, delete: if signedIn()
        && resource.data.userId == request.auth.uid;
    }

    // Budgets: creator write; family members may read/list (Phase 11b)
    // and update spent only (Phase 17 — create/edit/delete expense reverse).
    match /budgets/{budgetId} {
      allow create: if signedIn()
        && request.resource.data.userId == request.auth.uid
        && (
          !(request.resource.data.familyId is string)
          || request.resource.data.familyId.size() == 0
          || isFamilyMember(request.resource.data.familyId)
        );

      allow get: if signedIn() && (
        resource == null
        || resource.data.userId == request.auth.uid
        || isFamilyMember(resource.data.familyId)
      );

      // MVP: signed-in list for pull by familyId + month — harden later
      allow list: if signedIn();

      allow update: if signedIn() && (
        resource.data.userId == request.auth.uid
        || (
          isFamilyMember(resource.data.familyId)
          && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['spent'])
        )
      );

      allow delete: if signedIn()
        && resource.data.userId == request.auth.uid;
    }

    // Categories (Phase 21): owned by a wallet; archive instead of delete.
    match /categories/{categoryId} {
      function isPersonalCategory(data) {
        return data.get('familyId', null) == null
          && data.userId == request.auth.uid;
      }

      allow get: if signedIn() && (
        resource == null
        || isPersonalCategory(resource.data)
        || isFamilyMember(resource.data.get('familyId', null))
      );

      // MVP: signed-in list for pull by familyId / userId — harden later
      allow list: if signedIn();

      allow create: if signedIn()
        && request.resource.data.walletId is string
        && request.resource.data.walletId.size() > 0
        && (
          isPersonalCategory(request.resource.data)
          || isFamilyMember(request.resource.data.get('familyId', null))
        );

      allow update: if signedIn()
        && (
          isPersonalCategory(resource.data)
          || isFamilyMember(resource.data.get('familyId', null))
        )
        && request.resource.data.walletId == resource.data.walletId
        && request.resource.data.get('familyId', null) == resource.data.get('familyId', null)
        && request.resource.data.userId == resource.data.userId
        && request.resource.data.get('defaultKey', null) == resource.data.get('defaultKey', null);

      allow delete: if false;
    }

    // Family groups (Phase 6): create / join / invite
    match /family_groups/{familyId} {
      allow get: if signedIn()
        && (resource == null
          || request.auth.uid in resource.data.memberIds
          || request.auth.uid == resource.data.ownerId);

      // Needed so join can query by inviteCode
      allow list: if signedIn();

      allow create: if signedIn()
        && request.resource.data.ownerId == request.auth.uid
        && request.auth.uid in request.resource.data.memberIds;

      // Owner/members may update; non-members may only arrayUnion themselves into memberIds.
      allow update: if signedIn() && (
        request.auth.uid == resource.data.ownerId
        || request.auth.uid in resource.data.memberIds
        || (
          !(request.auth.uid in resource.data.memberIds)
          && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['memberIds'])
          && request.resource.data.memberIds is list
          && request.resource.data.memberIds.size() == resource.data.memberIds.size() + 1
          && request.resource.data.memberIds.hasAll(resource.data.memberIds)
          && request.auth.uid in request.resource.data.memberIds
        )
      );

      allow delete: if signedIn()
        && request.auth.uid == resource.data.ownerId;
    }
  }
}
```

---

## Publish checklist

1. Paste rules in Firebase Console (or deploy via Firebase CLI), then **Publish**.
2. Confirm you are signed in on the device under test.
3. Add a transaction in the app (online), or open the dashboard to retry pending sync.
4. In Firestore Console, confirm documents appear under `wallets` and `transactions`.
5. On the dashboard, the **Local** / **Gagal sync** chip should clear after a successful sync (`SYNCED`).
6. Phase 6: create a family from the Family tab, then confirm a doc appears under `family_groups`. Join with invite code from another account if available.
7. Phase 6c: after A syncs a family transaction, B opens Family tab (pull) and sees History from A. Confirm indexes exist if query fails.
8. Phase 11b: publish these rules, then create composite index `budgets` `familyId` ASC + `month` ASC and wait until **Enabled**. Owner sets a category limit online → doc has `familyId` / `month` / `limit`. Member B opens Family tab → same cap. B cannot change `limit` or delete the owner’s budget; SyncWorker may update `spent` only.
9. Phase 17e: **Publish** author-only tx write. A syncs a family expense → B sees it in History, tap does **not** open edit. B can edit/delete **B’s** family tx; A pull matches. B cannot update/delete A’s family or personal tx (`PERMISSION_DENIED` if forced).
10. Phase 20: **Publish** family multi-wallet rules. Member B creates a second family wallet → doc appears with B as `ownerId`. A (group owner) can rename/archive B’s wallet. B cannot rename A’s wallet. Family wallet delete from client is denied.
11. Phase 21: **Publish** the `/categories` block. A adds a category to a family wallet → B sees it after opening the Family tab; rename and archive propagate the same way. A's personal category is not visible to B.

If sync or membership still fails with `PERMISSION_DENIED`:

- Confirm these rules were **Published** (not only saved in this markdown file).
- Check ownership fields match the app (`ownerId` on wallets, `userId` on transactions/budgets).
- Confirm `transaction.userId` equals the signed-in Firebase Auth UID.
- Confirm the wallet document already exists in Firestore before transaction side-effect `update` runs.
- For create/join family: confirm the `family_groups` match block is present and published (including the join `memberIds` append clause — not member-only update).
- For family pull (wallets/tx/budgets): confirm `isFamilyMember` helper is published and B is in `memberIds`.
- For budget list `PERMISSION_DENIED`: confirm `/budgets` `allow list: if signedIn()` is **Published** (markdown edit alone does nothing).
- For `FAILED_PRECONDITION` on `budgets` `familyId` + `month`: create the composite index and wait until **Enabled**.
- For member transaction sync stuck on RETRY: confirm wallet `allow update` includes the family-member `balance`-only clause (side-effect increment on shared wallet).
- For member **edit/delete of their own** family tx stuck on RETRY: confirm they are the document `userId`, and wallet `balance` / budget `spent` member clauses are **Published**. Member write of someone else’s tx is **denied** (17e).
- For member expense create/edit/delete stuck on RETRY when incrementing budget: confirm `/budgets` `allow update` includes the family-member `spent`-only clause (mirrors wallet `balance`).
- For member create family wallet `PERMISSION_DENIED`: confirm create allows `type == 'family'` + `isFamilyMember(familyId)`, and these rules were **Published**.
- For group owner rename/archive of another member’s wallet failing: confirm `isFamilyOwner` and the `name`/`storageLocation`/`archivedAt` update clause are **Published**.

---

## Temporary open rules (debug only)

Do **not** use in production. Useful only for a short debug window:

```javascript
match /{document=**} {
  allow read, write: if request.auth != null
    && request.time < timestamp.date(2026, 8, 5);
}
```

This expires on the date in `timestamp.date(...)`. Prefer the owner-based rules above.
