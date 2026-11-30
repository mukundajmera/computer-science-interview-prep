# Common Pitfalls and Failure Traces

Each pitfall below pairs a concrete trace with the signal it produces and the fix the codebase applies. In an interview, volunteering the trace unprompted is the strongest signal here.

## 1. Lost Updates on Early WAL Deletion
- *Trace:* Write `k1=v1` -> WAL updated -> MemTable threshold met -> Flush starts -> **WAL deleted** -> System crashes before SSTable `fsync`.
- *Result:* `k1=v1` is permanently lost.
- *Fix:* The WAL file must only be deleted or truncated *after* the new SSTable is fully synced to disk and registered in the reading hierarchy.
- *Signal in the room:* the candidate names the exact ordering (flush, register, then drop WAL) without being asked about crashes.

## 2. Tombstone Resurrection
- *Trace:* `k1` written in SSTable 3 (oldest). `k1` deleted (Tombstone) in SSTable 2. Compaction merges SSTables 1 and 2, observes Tombstone, and discards it because the key is "deleted".
- *Result:* A subsequent read for `k1` misses the compacted table, hits SSTable 3, and returns the old, deleted value.
- *Fix:* Tombstones can only be discarded if it is guaranteed that no older SSTables contain the key, or during a full-database compaction.
- *Signal in the room:* the candidate treats the tombstone as data that must outlive intermediate merges, not as an immediate delete.

## 3. Concurrency Race Conditions (Synchronous Flush)
- *Trace:* Thread A triggers a flush and starts writing an SSTable. Thread B performs a write and modifies the same MemTable being flushed.
- *Result:* Interleaved data or `ConcurrentModificationException`.
- *Fix:* Use immutable snapshots of the MemTable for flushing, or enforce strict synchronization across file and memory operations.
- *Signal in the room:* the candidate separates the MemTable being written from the one being flushed.

## 4. Torn WAL Records on Crash
- *Trace:* A crash lands midway through appending `k1=v1`, leaving a partial line at the tail of `wal.log`.
- *Result:* A naive recovery replays the corrupt tail and serves garbage or throws on startup.
- *Fix:* Recovery validates each record and discards a truncated tail; idempotent replay makes re-applying complete lines harmless.
- *Signal in the room:* the candidate distinguishes "acknowledged" from "present in the file".

## 5. Trusting a Bloom Positive
- *Trace:* A Bloom filter reports "maybe present" for a key, and the reader returns a value from the filter's say-so alone.
- *Result:* False positives surface phantom values for keys never written.
- *Fix:* A Bloom positive strictly triggers an exact lookup in the SSTable; only a definite negative may skip I/O.
- *Signal in the room:* the candidate states which answer (negative vs positive) is trustworthy and why.

## 6. Unbounded File Growth Without Compaction
- *Trace:* Writes keep flushing, no compaction runs, and the SSTable count climbs.
- *Result:* Every read scans more files; read latency degrades linearly while disk fills with shadowed old versions.
- *Fix:* Trigger compaction when the table count crosses a limit, merging newest-wins and reclaiming space.
- *Signal in the room:* the candidate connects read-path cost to the number of live tables, not just to data size.

## 7. Duplicate Replay Treated as an Error
- *Trace:* The WAL holds a complete `put` line that was already flushed into an SSTable before an untimely crash; recovery replays it anyway.
- *Result:* A store that treats replay as "apply once" panics or double-counts; a store built on idempotent applies simply overwrites the same value.
- *Fix:* Make every replayed operation idempotent so replaying a prefix of already-applied history is safe.
- *Signal in the room:* the candidate says "idempotent replay" and can point at why a repeated `put` is harmless.

## Pattern Across All Seven
Every failure here is an ordering bug: something was deleted, trusted, or applied before its prerequisite was durable. Fixing the order, not adding machinery, is the defense.
Use the traces as rehearsal material: walk one of them aloud and the interviewer stops needing to ask.
