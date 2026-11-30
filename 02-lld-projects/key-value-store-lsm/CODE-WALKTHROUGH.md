# Code Walkthrough

This document traces the evolution of the LSM-Tree Key-Value Store from a basic in-memory map to an optimized, compacted multi-tier storage engine.

## Class and File Map
- `LSMStore` (Java: `java/v*/LSMStore.java`; Python: `python/v*/lsm_store.py`) is the single facade. Its constructor takes a directory and a flush threshold: `LSMStore(String dir, int threshold)`.
- `wal.log` holds live entries as `key=value` lines; numbered `.sst` files hold flushed, sorted, immutable snapshots.
- Java exposes two test hooks, `appendCrashPoint` and `flushCrashPoint`, as `Runnable` fields invoked at the WAL-append and flush instants to simulate crashes.
- `KeyValueStoreLsm` (v2) and the `tests/` trees pin the version contracts with deterministic fixtures.

## Entry APIs
- `put(key, value)`: Inserts or updates a value.
- `get(key)`: Retrieves a value or returns null/None if absent.
- `delete(key)`: Issues a tombstone marker for deletion.
- All three Java entry points are `synchronized`; one store-wide monitor is the concurrency story in this exercise.

## Version Delta Table

| Version | Features | Complexity | Correctness Invariants |
|---------|----------|------------|------------------------|
| **v1: Basic** | WAL, MemTable (ConcurrentSkipListMap/dict) | Write: O(log N) (Java) / O(1) amortized (Python). Read: O(log N) / O(1). Space: O(N) memory. | Writes are appended to WAL before MemTable. Restart rebuilds exact MemTable state. Memory unbounded. |
| **v2: Extended** | SSTable flushing, Tombstone deletes | Write: O(log N) + Flush O(M). Read: O(log N) + O(K * M) (K SSTables, M entries). Space: Disk bounded by flush size. | MemTable flushed sequentially when threshold met. WAL deleted only *after* successful flush. Deletions tracked via `<TOMBSTONE>`. |
| **v3: Optimized** | Foreground Compaction | Write: O(log N) + Flush/Compact. Read: O(log N) + O(C * M) (C <= threshold). | Compaction prioritizes newer SSTables over older ones. Tombstones only dropped when merged across all tables. File deletion happens *after* compacted file creation. |

## Path Execution Examples
1. **Write (v1-v3):** `put("k1", "v1")` -> append `k1=v1` to `wal.log` -> insert into `MemTable`.
2. **Read (v3):** `get("k1")` -> check `MemTable` (miss) -> open newest `.sst` (miss) -> open oldest `.sst` (hit).
3. **Delete (v2-v3):** `delete("k2")` -> `put("k2", "<TOMBSTONE>")` -> flush propagates tombstone -> read stops at tombstone returning null.
4. **Crash replay:** kill the process at `appendCrashPoint`; restart replays only the complete WAL lines and rebuilds the MemTable, so a torn final line is discarded.

## Reading Order for the Code
1. Start in v1 `LSMStore`: see the two-step write (WAL then MemTable) and the replay-on-construction recovery.
2. Move to v2: find where the threshold triggers a flush, where the old WAL is dropped, and how `delete` becomes a tombstone `put`.
3. Finish in v3: read the compaction merge loop and confirm newer tables override older ones key by key.

## Correctness Invariants Recap
- The WAL is written before the MemTable on every mutation, so replay can always reconstruct acknowledged writes.
- Tombstones are ordinary entries until a merge proves every older copy of the key is inside the same merge.
- No file is deleted before its replacement is fully written, so a crash never leaves a gap in the read hierarchy.

## What to Point at in the Room
- The `synchronized` methods: name the monitor and say what it serializes, then note what a finer-grained scheme would unlock.
- The crash-point hooks: they are the test seam, and walking one injected failure end to end is worth more than any diagram.
- The read scan order: newest-to-oldest is a small line of code carrying the whole "latest write wins" guarantee.

## Interview Pacing (45 minutes)
- **0-10m:** Walk the write path in v1 with one concrete key, showing the WAL line and the MemTable entry side by side.
- **10-25m:** Live-trace a flush in v2: threshold hit, new `.sst` file, MemTable cleared, WAL dropped only after the flush lands.
- **25-35m:** Delete and re-add the same key, then trace the read stopping at the tombstone across a restart.
- **35-45m:** v3 compaction merge on two overlapping tables, then one injected crash at `flushCrashPoint` and its recovery.
