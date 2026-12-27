# Alur Fetch Data

Dokumen ini mencatat alur fetch/sync yang **sedang berjalan di kode**, per 27 Desember 2026.

Sumber utama:

- `DashboardViewModel.onScreenRendered`
- `FamilyViewModel.onScreenRendered` / `createFamily` / `joinFamily`
- `TransactionHistoryViewModel.onScreenRendered`
- `SyncRepositoryImpl.syncPersonalData` / `syncFamilyData` / `syncAll`
- `SyncWorker` + `SyncScheduler`
- `WalletRepositoryImpl.ensureDefaultPersonalWallet`
- `JoinFamilyGroupUseCase` / `CreateFamilyGroupUseCase`
- `UserRepositoryImpl` + `FamilyRepositoryImpl.observeCurrentFamily`

## 1. Gambaran besar

Layar observe Room atau DataStore. Pull Firestore hanya dipicu di beberapa titik, lalu hasilnya ditulis ke Room. UI tidak fetch transaksi, wallet, kategori, atau budget langsung dari Firestore.

```mermaid
flowchart TD
    UI[Layar / ViewModel] --> Room[(Room / DataStore)]
    Room --> UI

    Splash[Splash] --> Profile[syncUserProfile]
    Settings[Settings] --> Profile
    Login[Login / Register] --> PersistProfile[Baca / tulis profil Firestore]
    Profile --> Firestore[(Firestore)]
    Profile --> DataStore[(DataStore sesi user)]
    PersistProfile --> Firestore
    PersistProfile --> DataStore

    Dashboard[Tab Dashboard] --> PullPersonal[syncPersonalData]
    Dashboard --> PullFamily[syncFamilyData]
    FamilyTab[Tab Family] --> PullFamily
    Join[Gabung keluarga] --> PullFamily
    CreateFamilyTab[Buat keluarga dari tab Family] --> PullFamily
    FirstWallet[Wallet personal belum ada di Room] --> PullPersonal

    PullPersonal --> Firestore
    PullFamily --> Firestore
    PullPersonal --> Room
    PullFamily --> Room

    FamilyListen[observeCurrentFamily] --> Firestore
    FamilyListen --> UI

    WriteLocal[Simpan transaksi / kategori / budget / wallet] --> Room
    WriteLocal --> Worker[SyncWorker]
    History[History dibuka] --> Retry[retryPendingSync]
    Dashboard --> Retry
    Retry --> Worker
    Worker --> Firestore
```

## 2. Siapa yang pull, siapa yang hanya baca Room

```mermaid
flowchart LR
    subgraph Pull["Pull Firestore ke Room"]
        D[Dashboard]
        F[Tab Family]
        J[Join keluarga]
        C[Buat keluarga di tab Family]
        P[Restore wallet personal]
    end

    subgraph LocalOnly["Hanya baca Room"]
        WD[Detail wallet]
        MC[Kelola kategori]
        NE[New Entry]
        H[History]
        BT[Sheet Atur Target]
    end

    subgraph PushOnly["Push pending, tanpa pull"]
        SW[SyncWorker]
        HRetry[History onScreenRendered]
    end
```

| Layar / kejadian | Pull Firestore? | Yang terjadi |
|------------------|-----------------|--------------|
| Splash | Profil user | `syncUserProfile` jika ada sesi |
| Login Google / Register | Profil user | Upsert `/users/{uid}`, lalu persist DataStore |
| Login email | Profil user | Baca `/users/{uid}`, lalu upsert ringan + persist |
| Settings | Profil user | `syncUserProfile` saat ViewModel dibuat |
| Dashboard | Ya | Pull personal + keluarga paralel, lalu retry push jika Room masih pending/failed |
| Tab Family | Ya | Pull keluarga |
| Buat keluarga di tab Family | Ya | Create + push wallet, lalu `syncFamilyData` |
| Buat keluarga di Settings | Tidak langsung | Create + push wallet; pull berikutnya di Dashboard / tab Family |
| Join keluarga | Ya | `JoinFamilyGroupUseCase` pull sampai 4 kali; tab Family pull lagi |
| History | Tidak | Hanya `retryPendingSync` jika Room masih pending/failed |
| Detail wallet | Tidak | Observe Room + listener keluarga |
| Kelola kategori | Tidak | Observe Room; seed lokal jika wallet belum punya kategori |
| New Entry | Tidak | Observe Room |
| Sheet Atur Target | Tidak | Observe Room |
| `SyncWorker` | Tidak | Push wallet, budget, transaksi, kategori pending |

Akibatnya, kategori keluarga yang baru ditambah user lain belum muncul di Kelola kategori / New Entry / History sampai Dashboard atau tab Family sempat pull.

```mermaid
sequenceDiagram
    participant A as User A
    participant RoomA as Room A
    participant FS as Firestore
    participant RoomB as Room B
    participant B as User B

    A->>RoomA: Tambah kategori Transportasi PENDING
    RoomA->>FS: SyncWorker push kategori
    Note over B,RoomB: Kelola kategori B masih baca Room B
    B->>RoomB: Buka Kelola kategori
    RoomB-->>B: Transportasi belum ada
    B->>FS: Buka Dashboard atau tab Family
    FS-->>RoomB: syncFamilyData pull kategori
    B->>RoomB: Buka Kelola kategori lagi
    RoomB-->>B: Transportasi muncul
```

## 3. Buka aplikasi

```mermaid
flowchart TD
    Start[App dibuka] --> Splash[SplashViewModel]
    Splash --> Session{Ada sesi lokal?}
    Session -->|Tidak| Auth[Login / Register]
    Session -->|Ya| SyncProfile[syncUserProfile]
    SyncProfile --> Home[Masuk Home]
    Auth --> AuthOk{Auth sukses?}
    AuthOk -->|Tidak| Auth
    AuthOk -->|Ya| PersistProfile[Tulis / baca profil Firestore]
    PersistProfile --> Home
    Home --> Dash[Dashboard onScreenRendered]
```

`getCurrentUser()` membaca DataStore. Saat flow dimulai, identitas Auth disegarkan ke sesi lokal. Field membership dan currency tetap dari data lokal sampai `syncUserProfile` selesai.

`syncUserProfile` bersifat best-effort: gagal tidak men-sign-out user.

## 4. Dashboard: pull personal dan keluarga

Dipanggil dari `DashboardScreen` lewat `LaunchedEffect(Unit)` → `DashboardViewModel.onScreenRendered()`.

```mermaid
flowchart TD
    Open[Dashboard tampil] --> Parallel[Jalankan paralel]
    Parallel --> Personal[syncPersonalData]
    Parallel --> Family[syncFamilyData]
    Personal --> After[Setelah keduanya selesai]
    Family --> After
    After --> Pending{Room masih PENDING / FAILED?}
    Pending -->|Ya| Enqueue[enqueuePendingSync force]
    Pending -->|Tidak| Done[Selesai]
    Enqueue --> Done
```

Jika pull personal atau keluarga gagal, Dashboard menampilkan error sync. Retry push tetap dicoba.

`syncFamilyData()` tanpa argumen memakai `familyId` dari sesi user. Jika user belum punya keluarga, pull keluarga no-op.

## 5. Pull data personal

`SyncPersonalDataUseCase` → `SyncRepositoryImpl.syncPersonalData(userId)`.

```mermaid
flowchart TD
    Start[syncPersonalData] --> Blank{userId kosong?}
    Blank -->|Ya| Stop[No-op]
    Blank -->|Tidak| RemoteWallets[Ambil wallet PERSONAL milik user]
    RemoteWallets --> Empty{Ada wallet remote?}
    Empty -->|Tidak| Stop
    Empty -->|Ya| Canonical[Pilih wallet tertua sebagai kanonis]
    Canonical --> Extra[Hapus wallet personal lokal ekstra tanpa tx pending/failed]
    Extra --> Tx[Ambil 200 transaksi terbaru user, lalu filter wallet kanonis]
    Tx --> UpsertTx[Upsert transaksi remote ke Room]
    UpsertTx --> Sweep[Hapus transaksi lokal SYNCED yang tidak ada di pull]
    Sweep --> Wallet[Update wallet kanonis + saldo dari transaksi]
    Wallet --> Seed[Seed kategori default jika belum ada]
    Seed --> Cats[Pull kategori personal wallet itu]
    Cats --> Summary[Rebuild category summary personal]
```

Catatan pull personal:

- Jika Firestore tidak punya wallet personal, fungsi berhenti. Pembuatan `Dompet Utama` baru dilakukan oleh `ensureDefaultPersonalWallet`.
- Wallet lokal `PENDING`, atau wallet yang masih punya transaksi `PENDING` / `FAILED`, tidak ditimpa.
- Wallet lokal `FAILED` tanpa transaksi pending/failed bisa ditimpa.
- Transaksi lokal `PENDING` tidak ditimpa. Transaksi `FAILED` bisa ditimpa.
- Transaksi yang ada di outbox hapus dilewati.
- `getByUserId` mengambil 200 transaksi terbaru milik user, termasuk transaksi keluarga yang ia catat. Baru setelah itu difilter ke wallet personal kanonis.
- Kategori lokal `PENDING` / `FAILED` tidak ditimpa.
- Pull kategori personal memakai `getByUserId`, lalu hanya menerima kategori tanpa `familyId` dan `walletId` = wallet kanonis.
- Budget personal **tidak** ditarik di `syncPersonalData`. `BudgetFirestoreDataSource` hanya punya `getByFamilyId`.

## 6. Pull data keluarga

`SyncFamilyDataUseCase` → `SyncRepositoryImpl.syncFamilyData(familyId)`.

Dipakai oleh:

- Dashboard
- Tab Family
- Join keluarga
- Buat keluarga dari tab Family

```mermaid
flowchart TD
    Start[syncFamilyData] --> Blank{familyId kosong?}
    Blank -->|Ya| Stop[No-op]
    Blank -->|Tidak| Wallets[Ambil wallet by familyId]
    Wallets --> Tx[Ambil 200 transaksi keluarga terbaru]
    Tx --> UpsertTx[Upsert transaksi remote ke Room]
    UpsertTx --> Sweep[Hapus transaksi keluarga SYNCED yang tidak ada di pull]
    Sweep --> EachWallet[Untuk setiap wallet remote]
    EachWallet --> SkipWallet{Wallet lokal PENDING atau ada tx pending/failed?}
    SkipWallet -->|Ya| NextWallet[Lewati overwrite wallet]
    SkipWallet -->|Tidak| SaveWallet[Simpan wallet + saldo dari transaksi]
    SaveWallet --> FixRemote{Saldo remote beda?}
    FixRemote -->|Ya| SetBalance[setBalance di Firestore]
    FixRemote -->|Tidak| Seed
    SetBalance --> Seed[Seed kategori default wallet]
    NextWallet --> Seed
    Seed --> More{Masih ada wallet?}
    More -->|Ya| EachWallet
    More -->|Tidak| Cats[Pull kategori by familyId]
    Cats --> Budgets[Pull budget keluarga bulan kalender ini + bulan lalu]
```

Catatan pull keluarga:

- Transaksi lokal `PENDING` tidak ditimpa. Transaksi `FAILED` bisa ditimpa.
- Wallet lokal `PENDING`, atau wallet yang masih punya transaksi `PENDING` / `FAILED`, tidak ditimpa.
- Kategori dan budget lokal `PENDING` / `FAILED` tidak ditimpa.
- Pull transaksi keluarga meremap id kategori default lama ke `{walletId}_{defaultKey}`.
- Pull kategori keluarga memakai `getByFamilyId`. Error pull kategori ditelan; kategori seed lokal tetap dipakai.
- Budget keluarga diambil per `familyId` untuk `YearMonth.now()` dan bulan sebelumnya. Ini bulan kalender, bukan siklus gajian.
- Budget keluarga default disimpan dengan `walletId = null`. Budget wallet keluarga tetap membawa `walletId`.
- Seed kategori tetap dijalankan meski overwrite wallet dilewati.

## 7. Restore wallet personal pertama kali

`observeWallets()`, `observeWalletsByType()`, dan `getPersonalWallet()` memanggil `ensureDefaultPersonalWallet()` jika Room belum punya wallet personal.

```mermaid
flowchart TD
    Need[Butuh wallet personal] --> Local{Room sudah punya personal?}
    Local -->|Ya| UseLocal[Pakai wallet lokal]
    Local -->|Tidak| Auth{Ada uid?}
    Auth -->|Tidak| None[Tidak membuat wallet]
    Auth -->|Ya| Pull[syncPersonalData]
    Pull --> After{Sekarang ada di Room?}
    After -->|Ya| UseLocal
    After -->|Tidak| Create[Buat Dompet Utama lokal PENDING]
    Create --> Seed[Seed 10 kategori default]
    Seed --> Push[enqueueSync]
```

Ini yang membuat install ulang + login akun yang sama bisa mengembalikan wallet personal kanonis, selama pull berhasil.

## 8. Tab Family, buat keluarga, dan join

```mermaid
flowchart TD
    FamilyOpen[Tab Family tampil] --> Pull[syncFamilyData]
    Pull --> Observe[UI observe Room + listener keluarga]

    CreateTab[Buat keluarga di tab Family] --> Create[CreateFamilyGroupUseCase]
    CreateSettings[Buat keluarga di Settings] --> Create
    Create --> WriteFamily[Tulis family_groups]
    WriteFamily --> Membership[Update familyId user]
    Membership --> FamilyWallet[Buat wallet keluarga lokal]
    FamilyWallet --> PushWallet[syncPendingWallets]
    PushWallet --> FromTab{Dibuat dari tab Family?}
    FromTab -->|Ya| PullAfterCreate[syncFamilyData]
    FromTab -->|Tidak| WaitPull[Pull berikutnya di Dashboard / tab Family]

    Join[Join dengan kode undangan] --> Find[Cari family_groups by inviteCode]
    Find --> Add[Tambah member]
    Add --> PullJoin[syncFamilyData, sampai 4 kali, jeda 1 detik]
    PullJoin --> HasWallet{Wallet keluarga sudah ada di Room?}
    HasWallet -->|Ya| Ready[Siap dipakai]
    HasWallet -->|Tidak| Later[Dashboard / tab Family pull lagi nanti]
    Ready --> FromFamilyJoin{Join dari tab Family?}
    FromFamilyJoin -->|Ya| PullAgain[syncFamilyData lagi]
    FromFamilyJoin -->|Tidak| Ready
```

`FamilyRepositoryImpl.observeCurrentFamily()` mendengar dokumen keluarga di Firestore secara live. Nama anggota dan membership bisa berubah tanpa pull Dashboard. Listener ini dipakai Dashboard, Detail wallet, History, tab Family, dan Settings.

Create keluarga mencoba push wallet pending dulu supaya anggota lain bisa pull id yang sama. Jika push langsung gagal, worker di-enqueue.

Join tidak membuat UUID wallet keluarga baru. Jika pull belum menemukan wallet, membership tetap tersimpan dan hydrate ditunda ke pull berikutnya.

## 9. Push data lokal ke Firestore

Arah ini **bukan fetch**. Worker hanya mengirim data yang belum `SYNCED`.

```mermaid
flowchart TD
    Change[User simpan / ubah / hapus] --> Room[(Room PENDING)]
    Room --> Enqueue[SyncScheduler.enqueueSync]
    History[History dibuka] --> Retry{Ada PENDING / FAILED?}
    Dashboard[Dashboard selesai pull] --> Retry
    Retry -->|Ya| EnqueueForce[enqueueSync force REPLACE]
    Retry -->|Tidak| Idle[Tidak enqueue]
    Enqueue --> Online{Ada jaringan?}
    EnqueueForce --> Online
    Online -->|Tidak| Wait[WorkManager menunggu CONNECTED]
    Online -->|Ya| Worker[SyncWorker.syncAll]
    Wait --> Worker
    Worker --> Wallets[Push wallet pending]
    Wallets --> Budgets[Push budget pending]
    Budgets --> Tx[Push outbox hapus, lalu transaksi pending]
    Tx --> Cats[Push kategori pending]
```

Urutan `syncAll()`:

1. Wallet
2. Budget
3. Transaksi
4. Kategori

`getPending()` di Room mencakup `PENDING` dan `FAILED`, jadi retry ikut mengirim ulang yang gagal.

`SyncWorker` tidak memanggil `syncPersonalData` atau `syncFamilyData`. Jika worker gagal, WorkManager retry dengan backoff eksponensial mulai 30 detik.

Tulis lokal yang men-enqueue worker: transaksi, kategori, budget, wallet.

## 10. Baca lokal di layar

Setelah Room terisi, layar hanya observe data lokal. Listener keluarga adalah pengecualian: membership dibaca live dari Firestore.

```mermaid
flowchart TD
    Dash[Dashboard] --> Room[(Room)]
    Family[Tab Family] --> Room
    Detail[Detail wallet] --> Room
    Manage[Kelola kategori] --> Room
    Entry[New Entry] --> Room
    History[History] --> Room
    Settings[Settings] --> Session[(DataStore sesi + preferensi)]
    Dash --> LiveFamily[Listener family_groups]
    Family --> LiveFamily
    Detail --> LiveFamily
    History --> LiveFamily
    Settings --> LiveFamily
```

| Data | Sumber baca UI | Sumber pull |
|------|----------------|-------------|
| Sesi user | DataStore | Splash / Settings / Login |
| Family group | Listener Firestore | Live, bukan Room |
| Wallet | Room | Dashboard, Family, restore personal, join |
| Transaksi | Room | Dashboard, Family, restore personal, join |
| Kategori | Room | Dashboard, Family, restore personal, join |
| Budget keluarga / wallet keluarga | Room | `syncFamilyData` |
| Budget personal | Room | Tidak ditarik oleh `syncPersonalData` |
| Preferensi periode / UI wallet | DataStore | Lokal saja |

## 11. Batas dan skip

| Aturan | Nilai / perilaku |
|--------|------------------|
| Limit transaksi personal | 200 transaksi terbaru milik user, lalu filter wallet kanonis |
| Limit transaksi keluarga | 200 transaksi keluarga terbaru |
| Urutan pull transaksi | Query equality, sort + limit di klien |
| Budget yang ditarik | Keluarga, bulan kalender ini + bulan lalu |
| Skip overwrite wallet | Lokal `PENDING`, atau masih ada tx `PENDING` / `FAILED` |
| Skip overwrite transaksi | Lokal `PENDING`, atau id ada di outbox hapus |
| Skip overwrite kategori / budget | Lokal `PENDING` atau `FAILED` |
| Sweep transaksi | Hanya lokal `SYNCED` yang tidak ada di hasil pull, dan tidak lebih lama dari transaksi tertua yang ditarik. Jika pull kosong, semua `SYNCED` di slice itu dihapus |
| Kategori pull gagal | Diabaikan; seed lokal tetap tampil |
| Retry pending | Dashboard dan History; enqueue hanya jika Room masih `PENDING` / `FAILED` |
| Worker | Push only, butuh jaringan `CONNECTED` |
