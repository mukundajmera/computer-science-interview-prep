# Distributed Object Storage - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong); weight, sum, and map to the bands. Calibrated to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements | 10% | Critical correctness and scope boundaries are explicit |
| Estimation | 10% | Numbers influence architecture choices |
| API Design | 15% | Contracts include pagination/idempotency/error semantics |
| Data Model | 15% | Entities and access patterns are coherent |
| Architecture | 20% | Read/write/async paths are clear |
| Deep Dives | 20% | Addresses bottlenecks and failure modes precisely |
| Trade-offs | 10% | Choices tied to measurable goals |

## What Weak vs Strong Looks Like

1. **Requirements (10%)**
   - Weak: "store files, get them back."
   - Strong: names the full contract - bucket ops, object CRUD, versioning (TIMEUUID + delete markers), multipart upload, prefix listing - and the durability/availability split: 11 nines durability vs 99.99% availability are different promises, and says what is out of scope (ACLs, lifecycle, cross-region, events).

2. **Estimation (10%)**
   - Weak: "a lot of data."
   - Strong: anchors on 100 PB / ~0.68B objects / 10K write / 100K read QPS, and does the replication-cost math (3x = 300 PB raw, 200% overhead vs EC 8+4 = 150 PB, 50%) that decides the storage engine before any box is drawn.

3. **API Design (15%)**
   - Weak: PUT/GET/DELETE only.
   - Strong: multipart upload as three calls (initiate, upload parts in parallel, complete assembly), ETag + version metadata in response headers, prefix listing with continuation, and delete markers as the delete semantics.

4. **Data Model (15%)**
   - Weak: "a filesystem with folders."
   - Strong: strict metadata/blob separation - Cassandra keyed by bucket hash for object records and versions; chunk servers with 1GB append-only containers plus a local SQLite index mapping chunk ID to `(container_id, offset, length)` - and can say why containers beat direct filesystem files (inode exhaustion, seek thrashing on small objects).

5. **Architecture (20%)**
   - Weak: one storage tier doing everything.
   - Strong: control plane (API Gateway, Metadata Service) vs data plane (Storage Router, chunk servers) drawn separately; the PUT path (router applies 8+4 EC, streams 12 shards to 12 distinct servers, commits metadata after quorum) and the GET path (metadata lookup, fetch 8 data chunks, rebuild from parity if one is missing, stream back) both walkable end to end.

6. **Deep Dives (20%)**
   - Weak: "replicate for safety."
   - Strong: durability as a continuous process - background SHA-256 scrubbers, Placement & Repair rebuilding lost chunks from any 8 surviving shards, throttled under load - plus GC compacting fragmented containers and the SQLite-corruption recovery (rescan container headers, rebuild the index).

7. **Trade-offs (10%)**
   - Weak: "Cassandra vs HDFS."
   - Strong: EC vs 3x argued from the 50% vs 200% overhead math; containers vs direct files argued from inode/seek physics; quorum metadata commit argued from read-after-overwrite consistency - each tied to a number or an invariant.

## Common Red Flags

- 3x replication proposed at 100 PB without flinching at 300 PB raw.
- Metadata and blobs in the same store.
- Durability claimed with no scrubber/repair story - "the replicas handle it."
- Small objects as individual filesystem files.
- Delete implemented as immediate physical removal (no versioning, no delete markers).

## Score Bands

- 30-35: Strong hire signal
- 22-29: Hire
- 15-21: Lean no hire
- <15: No hire

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design Document](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on the CRUD surface, loses the durability process and the EC recovery math.
### Staff
- Scores throughout and volunteers the 8-of-12 rebuild argument, the repair-throttling tension, and container GC without prompting.
