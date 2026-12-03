# Design: LSM-Tree Key-Value Store

## Architecture

The system consists of three main storage tiers: the Write-Ahead Log (WAL), the MemTable, and the SSTables.

### Diagram
```mermaid
graph TD
    Client((Client))
    MemTable["MemTable (Memory)"]
    WAL["Write-Ahead Log (Disk)"]
    Bloom["Bloom Filter (Memory)"]
    SST1["SSTable 1 (Newest)"]
    SST2["SSTable 2"]
    SST3["SSTable N (Oldest)"]

    Client -- "1. write(k,v)" --> WAL
    Client -- "2. write(k,v)" --> MemTable
    MemTable -- "3. flush threshold met" --> SST1
    
    Client -. "read(k)" .-> MemTable
    MemTable -. "miss" .-> Bloom
    Bloom -. "positive (needs exact lookup)" .-> SST1
    Bloom -. "negative (skip)" .-> SST2
    SST1 -. "miss" .-> SST2
    SST2 -. "miss" .-> SST3
```

## Data Model

- **MemTable:** `ConcurrentSkipListMap<String, String>` maintaining sorted order of keys.
- **WAL:** Append-only text file (`wal.log`), formatting entries as `key=value\n`.
- **SSTable:** Immutable text files named sequentially (e.g., timestamp or counter `.sst`), formatting entries identically to the WAL but inherently sorted.

## Components Breakdown
- **LSMStore:** The main facade handling `put`, `get`, and `delete`.
- **Flush Mechanism:** Triggered when MemTable size >= threshold. Writes all entries to a new `.sst` file.
- **Compaction Mechanism:** Triggered when the number of SSTables exceeds a limit. Merges all SSTables into one, dropping overridden values and tombstones.

### Worked flush and compaction example (illustrative)

With a threshold of 3 and compaction when more than 2 files exist: after three flushes there are three `.sst` files, so the third flush triggers a merge into one `_compacted.sst`. The merge reads files from oldest to newest, so a newer value for a key replaces an older one.

### Read path and failure points

`get` checks the memtable, then each `.sst` from newest to oldest, and returns the first hit. A tombstone hit returns nothing without looking at older files. In v3 each file also has a 64-bit mask (`bloom_filters`). A clear bit skips the file, and a set bit still reads the file, so a positive is never trusted alone.

A write goes to `wal.log` before the memtable, so a crash after the append loses nothing. A crash between writing the `.sst` and deleting the WAL replays the WAL on reopen, which writes the same keys again and is harmless.

### Where the code differs from the text above

This section says compaction drops tombstones. The v3 code keeps them: `_compact` and `compact` copy every merged value, including `<TOMBSTONE>`, into the new file, which matches the problem's rule that tombstones survive compaction. Also, the Python memtable is a dict sorted at flush time, while the Java memtable is a `ConcurrentSkipListMap`.

## Class Diagram

This diagram restates "Data Model" and "Components Breakdown" above. Relationships are inferred from those descriptions.

```mermaid
classDiagram
    class LSMStore {
        +put(key, value)
        +get(key)
        +delete(key)
    }
    class MemTable {
        sorted by key
    }
    class WAL {
        append-only wal.log
    }
    class SSTable {
        immutable sorted file
    }

    LSMStore --> MemTable : writes and reads
    LSMStore --> WAL : appends
    LSMStore --> SSTable : flush and compaction
```

Flush and compaction are mechanisms of the store, not classes, in "Components Breakdown", so they appear only as the label on the `SSTable` link.

## Version-Specific APIs & Contracts

*   **v1-basic API:** `put(String key, String value)`, `get(String key)`. Expects deterministic test fixtures for exact inputs/outputs.
*   **v2-extended API:** Adds `delete(String key)` emitting tombstone markers, and an internal `compact()` trigger.
*   **v3-optimized API:** Adds Bloom filter configurations.
*   **Component Contracts & Crash Points:** The system explicitly defines points of simulated failure (e.g., partial WAL writes). Acknowledged operations before a crash must strictly recover.
