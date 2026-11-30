# Distributed Object Storage - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 100 PB, ~0.68B objects, 10K write / 100K read QPS, 8+4 erasure coding.)

## Mid level

1. **Why split metadata and blob storage instead of one system for both?**
   - **Expected direction:** The two workloads have nothing in common: metadata is small, hot, and needs rich queries (100K read QPS of lookups), while blobs are huge, streamed, and append-mostly (100 PB). A NoSQL store (Cassandra-class, partitioned by bucket hash) serves the first; dumb chunk servers with 1GB append-only containers serve the second. Coupling them forces the worse tool onto one of the two jobs.
   - **Probe:** "Why not store blobs directly in Cassandra?" (Wide-column stores are not built for multi-MB streaming values; compaction and repair costs explode.)

2. **Why erasure coding 8+4 instead of 3x replication?**
   - **Expected direction:** Cost at 100 PB: 3x replication means 300 PB raw (200% overhead); EC 8+4 needs 150 PB raw (50% overhead) while reaching 11-nines durability, because any 8 of 12 shards rebuild the object. The price is CPU for encoding and slower failure recovery (read 8 shards to rebuild one), which the background repair service absorbs.

3. **How do you handle rapid bucket listings (e.g., millions of objects with a specific prefix)?**
   - **Expected direction:** Object names indexed by prefix in the metadata store - Cassandra wide-column features with the object name as a clustering key under the bucket partition, so prefix scans are sequential reads of one partition. A dedicated search index (Elasticsearch-class) or Trie cache is the fallback for richer listing patterns; the naive answer, scanning all objects, dies at 0.68B objects.

## Senior level

1. **How does the system enforce strict consistency if a client reads an object immediately after overwriting it?**
   - **Expected direction:** The write only acknowledges after quorum commits: 12 shards written across distinct chunk servers (quorum e.g. 8 data + at least 2 parity), THEN the versioned metadata record commits to Cassandra. Reads use strong-consistency metadata reads (QUORUM) to get the latest `version_id` before fetching chunks. Versioning with TIMEUUID ordering and delete markers makes "latest" unambiguous.

2. **What happens if a Chunk Server completely dies and its data needs rebuilding, but the network is saturated?**
   - **Expected direction:** Repair is background work and must be traffic-shaped: the Placement & Repair Service rate-limits rebuilds during peak hours so user reads/writes keep their latency. The safety margin is durability math - EC tolerates 4 shard losses per object - so brief rebuild throttling is acceptable, but the rebuild must complete before correlated failures stack up; alert on rebuild queue depth vs failure rate.

3. **Walk me through exactly what happens when one of your Erasure Coded disks fails. How much data is read to rebuild a 1GB file?**
   - **Expected direction:** The scrubber's SHA-256 verification (or a heartbeat miss) flags the lost chunks. For each missing chunk, repair reads 8 surviving shards of that object's stripe (any 8 of the remaining 11), recomputes the missing shard, and writes it to a healthy server. So rebuilding one missing 1GB-scale stripe chunk reads roughly 8x that chunk's size from the surviving stripe - bandwidth cost is the known EC trade-off.

## Staff level

1. **Your SQLite metadata per chunk server seems like a single point of failure. What happens if that SQLite file gets corrupted?**
   - **Expected direction:** It is rebuildable, not a SPOF: container chunks carry their own IDs in headers, so a background scan of the container file reconstructs the SQLite index from scratch. The global truth (which chunks belong to which object) lives in Cassandra, not on the chunk server.

2. **Cold Storage (Glacier-like) variant: what changes?**
   - **Expected direction:** Tiering touches metadata and placement, not the write path: flag objects `COLD` in the metadata DB, migrate their containers to cheaper media (powered-down arrays/tape), and require an async restore job before reads. The durability model is unchanged; availability for cold objects drops by design, and the read API must distinguish "restorable" from "missing."

3. **Cross-Region Replication variant: what changes?**
   - **Expected direction:** Async, not synchronous: a worker tails metadata changes and copies chunks to the secondary region; the object is readable remotely only after both chunks and metadata land. RPO is nonzero by design. The hard part is conflict semantics for overwrites/deletes - TIMEUUID versioning gives a total order, so last-writer-wins per version is well-defined.

4. **What breaks first at 10x - 1 PB/day ingest and 1M read QPS?**
   - **Expected direction:** Metadata, not bytes: Cassandra partitions by bucket hash stay fine, but hot buckets (one bucket holding a disproportionate share of QPS) need sub-partitioning; the router tier scales statelessly; chunk servers scale by adding containers. The repair service becomes the bottleneck - rebuild bandwidth at 10x failure volume needs fleet-level throttling policy, not per-node limits.

## Variants and extensions

- **Cold Storage (Glacier-like):** Extend the design to support tiering. Move rarely accessed 1GB container files to slower, cheaper magnetic tapes or power-down disk arrays. Update the metadata DB to flag objects as `COLD`, requiring an async restore job.
- **Cross-Region Replication:** Support buckets that automatically replicate objects to a secondary continent. Involves an async worker tailing the Metadata DB changes and copying chunks across regions.

## Interviewer probes to prepare

- "Walk me through exactly what happens when one of your Erasure Coded disks fails. How much data is read to rebuild a 1GB file?"
- "Your SQLite metadata per chunk server seems like a single point of failure. What happens if that SQLite file gets corrupted?" *(Answer: The container file's chunks have headers with their own IDs. A background script can scan the container and rebuild the SQLite index from scratch).*

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design Document](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Answers with more hardware.
### Staff
- Answers from the durability math and the control-plane/data-plane split, and knows which component absorbs each failure.
