# Approach: LSM-Tree Key-Value Store

## 0. Frame Before Coding
- The store optimizes for writes: sequential appends to a log beat random in-place updates.
- Reads pay the price later by checking tiers newest-to-oldest, so compaction and Bloom filters exist to bound that cost.
- State the simulated durability contract up front: acknowledged operations survive injected crash points.

## 1. Write Path
- **WAL Append:** Every `put` or `delete` is first written to an append-only Write-Ahead Log to guarantee durability.
- **MemTable Insertion:** The entry is then added to the in-memory MemTable (a ConcurrentSkipListMap in Java, or a dict in Python).
- **Flushing:** Once the MemTable size hits a predefined threshold, its contents are written to a new SSTable file on disk. The MemTable is then cleared, and the WAL is truncated or deleted.
- In the Java v3 code this lives in `LSMStore.put`, guarded by `synchronized`, with `appendCrashPoint` and `flushCrashPoint` hooks modeling failures at the two dangerous instants.

## 2. Read Path
- **MemTable Lookup:** The query first checks the MemTable, as it contains the most recent updates.
- **SSTable Lookup:** If the key is not found, the system searches the SSTables starting from the most recently created one to the oldest.
- **Tombstone Handling:** If a tombstone marker is found during either lookup, the system returns `null`/`None`, indicating the key was deleted.
- Newest-to-oldest order is what makes "latest write wins" fall out naturally; the first hit for a key is the correct one.

## 3. Deletion
- Deletions are implemented as a special `put` operation where the value is set to a unique `<TOMBSTONE>` marker. This ensures that deletes are durable and correctly hide older values in SSTables.
- A tombstone must survive flush, compaction, and reopen until the merge that can prove no older SSTable still holds the key.

## 4. Compaction
- Over time, SSTables accumulate. Compaction reads multiple SSTables, merges them, resolves conflicts (keeping the newest value), drops tombstones if appropriate, and writes the result to a new, larger SSTable. It then deletes the old SSTables.
- Ordering rule inside the merge: when the same key appears in several tables, the value from the newest table wins.
- File-safety rule: old files are deleted only after the merged file exists, so a crash mid-compaction loses nothing.

## 5. Durability and Crash Recovery
- **Crash Points:** The implementation supports injected crash points during WAL append/flush and memtable/SST publication.
- **Recovery:** Acknowledged operations are recovered under the stated simulated durability contract. Corrupt or truncated records in the WAL are safely ignored/discarded during recovery, and idempotent duplicate replays are supported.
- On startup the WAL is replayed into a fresh MemTable; duplicate replay is harmless because re-applying a `put` is idempotent.

## 6. Advanced Lookups and Compaction Guarantees
- **Bloom Filters:** To reduce disk I/O, SSTables utilize Bloom filters. Since Bloom filters may yield false positives, any positive match strictly triggers an exact lookup fallback in the underlying SSTable data.
- **Tombstone Survival & Range Boundaries:** Latest-write/delete tombstones explicitly survive compaction merges and store reopens. Range boundary edge cases are explicitly handled and tested during both query and compaction phases.

## Time-Boxed Plan (45 minutes)
- **0-10m:** Requirements, durability contract, WAL/MemTable/SSTable sketch.
- **10-25m:** v1: `put`/`get` with WAL append and MemTable, restart recovery.
- **25-35m:** v2: threshold flush, tombstone delete, newest-first read scan.
- **35-45m:** v3 compaction plus the two classic failure defenses (early WAL deletion, tombstone resurrection).

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| MemTable structure | Sorted map (`ConcurrentSkipListMap`) | Sorted order makes flushes sequential and merge-ready. |
| Delete representation | `<TOMBSTONE>` value written like a put | Deletes stay durable and ordered with writes. |
| Read order | Newest to oldest | First hit wins, so latest-write semantics are free. |
| WAL lifecycle | Drop only after a successful flush | The gap between flush and WAL deletion is where data dies. |
