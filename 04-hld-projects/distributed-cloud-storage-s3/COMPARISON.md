# Distributed Cloud Storage (S3) - Comparison

Alternatives for each major decision in [DESIGN.md](./DESIGN.md). Every option named is one the DESIGN names or directly weighs; the chosen row reproduces its trade-off table.

## Metadata Databases

| DB Type | Similarity | Key Difference |
|---|---|---|
| **CockroachDB / Spanner** | Both provide horizontal scalability and SQL-like interfaces. | Both provide strong consistency and distributed transactions, which is crucial for read-after-write consistency in object storage. |
| **Cassandra** | Highly scalable and distributed. | Eventually consistent by default. Multi-record ACID transactions are limited, making it difficult to guarantee atomicity when updating object pointers and deleting old chunks. |
| **HDFS NameNode (Classic)** | Manages metadata for distributed files. | Classic HDFS uses a single Active NameNode (kept in memory), which becomes a hard bottleneck for billions of small files. Modern object stores distribute the metadata. |

## Durability Mechanisms

| Mechanism | Storage Overhead | Compute Overhead | Fault Tolerance (Nodes lost) | Best For |
|---|---|---|---|---|
| **3x Replication** | 3.0x (200% extra) | Low | 2 | Small objects, high-performance local reads. |
| **Erasure Coding (8+4)** | 1.5x (50% extra) | High (Encoding/Decoding CPU) | 4 | Large objects, cold storage, massive scale cost savings. |

## Object Layout

| Option | Parallelism | Failure blast radius | Resume support | Verdict |
|:-------|:------------|:---------------------|:---------------|:--------|
| Whole file per node | None - one node's disk/NIC bounds the transfer | Losing the node loses the object until re-replicated | Restart from byte 0 | Rejected |
| Fixed-size chunks (chosen, e.g., 64MB) | Chunks fetch/store in parallel across the cluster | A node loss touches only its chunks, rebuilt independently | Multipart resumes at part granularity | Chosen: enables EC, load balance, and resumable upload at once |

## Write Ordering

| Option | Dangling-pointer risk | Read-after-write | Verdict |
|:-------|:----------------------|:-----------------|:--------|
| Metadata first, then data | Yes - GET can see metadata for chunks that never landed | Broken on failed uploads | Rejected |
| Data first, metadata commit last (chosen) | None - uncommitted chunks are invisible | Strong: GET after 200 resolves through the CP store to committed metadata | Chosen: the ordering IS the consistency mechanism |

## Background Repair

| Option | Bitrot exposure | Space hygiene | Verdict |
|:-------|:----------------|:--------------|:--------|
| No daemons | Silent corruption accumulates until reads fail | Orphaned chunks grow unbounded | Rejected |
| GC + scrubbing + lifecycle daemons (chosen) | Continuous checksum verification and rebuild from parity | Deleted/abandoned chunks are reclaimed | Chosen: durability is a process, not a write-time property |

## When Each Alternative Is Actually Right

- Cassandra-class metadata: acceptable if the product tolerates eventual read-after-write (some backup/archive products do).
- 3x replication everywhere: right for a small-object-heavy workload where EC CPU cost dominates.
- Whole-file layout: right for a bounded-scale system where operational simplicity beats efficiency.


## How to Use These Tables in an Interview

- Present the chosen option with its reason first; then show you know the alternative's cost.
- The strongest contrast in this design is the durability table: same durability target, half the storage spend.
- Every "Rejected" verdict is scoped to THIS design's NFRs - each rejected option has a workload where it wins, listed above.

## Beginner vs Staff

### Beginner
- Picks 3x replication for everything because "more copies = more durable."
### Staff
- Shows the cost math (150 PB vs 300 PB raw at the stated capacity) and the fault-tolerance inversion (EC 8+4 survives 4 losses, 3x survives 2) - EC is both cheaper AND more tolerant for large objects.
