# Sync & Fetch Data

Catatan alur data KeuTrack saat ini.

| Dokumen | Isi |
|---------|-----|
| [DATA_FETCH_FLOW.md](./DATA_FETCH_FLOW.md) | Diagram Mermaid: kapan data ditarik dari Firestore, kapan hanya dibaca dari Room, dan kapan data lokal dikirim ke Firestore |

Prinsip yang berlaku di kode:

- UI membaca Room / DataStore.
- Firestore dipakai untuk sync, login profil, dan listener keanggotaan keluarga.
- Pull data finansial hanya terjadi di titik tertentu. `SyncWorker` hanya push data pending.
- Kategori atau transaksi keluarga dari anggota lain baru terlihat setelah Dashboard atau tab Family pull.
