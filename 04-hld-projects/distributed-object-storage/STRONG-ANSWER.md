# Distributed Object Storage - Strong Answer

A strong answer for S3-class storage opens by splitting control plane from data plane, then earns the durability number. All figures are the [DESIGN.md](./DESIGN.md) planning scenario: 100 PB, ~0.68B objects, 10K write / 100K read QPS.

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---------|------|---------|
| Requirements | 0-6 min | Buckets, CRUD, versioning, multipart, prefix listing; 11 nines vs 99.99% |
| Estimation | 6-12 min | 100 PB / 0.68B objects; the 3x-vs-EC cost math |
| Data model | 12-19 min | Cassandra metadata; containers + SQLite on chunk servers |
| Read/write paths | 19-30 min | PUT with 8+4 EC and quorum commit; GET with parity rebuild |
| Durability process | 30-38 min | Scrubbers, repair service, GC |
| Edge cases + wrap-up | 38-45 min | Server death, SQLite corruption, throttled rebuilds, variants |

## Overview

> Say: "To design a distributed object storage system like S3 handling 100 PB of data, we must fundamentally decouple the architecture into a control plane and a data plane. A massive relational database cannot handle petabytes of binary blobs, and a standard distributed filesystem cannot handle 100,000 QPS of complex metadata lookups. We'll use a scalable NoSQL database for metadata and dedicated, dumb chunk servers for raw bytes."

## Capacity and Trade-offs

> Say: "When storing 100 PB, the two biggest enemies are storage cost and OS inode exhaustion. Standard 3x replication would require 300 PB of raw storage. Instead, I'll use Erasure Coding, specifically Reed-Solomon 8+4. This gives us 11-nines of durability with only a 50% storage overhead. Additionally, to avoid running out of inodes and wasting block space on small 1KB objects, the chunk servers will group objects into 1GB append-only container files, indexed locally via SQLite."

Expand it: the EC choice trades CPU and rebuild bandwidth for half the raw storage. The container choice trades compaction work (GC reclaims dead space from fragmented containers) for escaping per-file inode and seek limits.

## Read and Write Paths

> Say: "For the Write Path, when a client uploads an object, the API Gateway routes it to a Storage Router. The Router buffers the stream, computes the Erasure Coding chunks, and writes 12 chunks to 12 distinct chunk servers. Once a quorum acknowledges the write, the Router commits the object's `(bucket_name, object_name)` mapping to our Cassandra Metadata DB. The Read Path is the inverse: the Router fetches the logical routing metadata from Cassandra, requests the 8 data chunks from the respective chunk servers, reassembles the payload on the fly, and streams it back to the client."

Expand it: the quorum order matters - shards first, metadata commit after - so a read-after-overwrite with a QUORUM metadata read always resolves the newest `version_id`. If a data chunk is missing on read, the router fetches a parity chunk and rebuilds on the fly; the client never sees the failure.

## Multipart and Small Objects

> Say: "Small objects never become individual files: they are packed into the 1GB append-only containers, which is what kills inode exhaustion at 0.68B objects. Multipart exists for the other end - large objects arrive as parallel part streams and assemble on complete."

## Prefix Listing

> Say: "Prefix listing is a metadata problem, not a data-plane one: object names are clustered under the bucket partition in Cassandra, so a prefix scan is a sequential read of one partition slice with a continuation token. It never touches chunk servers."

## Handling Failures

> Say: "To maintain our 11-nines durability guarantee, we cannot wait for users to report missing data. We will deploy background scrubbers on every chunk server to continuously verify checksums. If a disk fails, a dedicated Placement and Repair Service will coordinate reading the surviving chunks from other nodes, recalculating the missing parity or data chunk, and writing it to a healthy node before a subsequent failure can cause permanent data loss."

Expand it: rebuilds are throttled under network saturation - EC's 4-shard loss tolerance buys the time - but the repair queue must drain faster than failures accumulate, so queue depth vs failure rate is the alert that matters. Local SQLite corruption is handled by rescanning container headers to rebuild the index; global truth stays in Cassandra.

## Consistency on Overwrite

> Say: "A PUT is only acknowledged after the 12 shards land on 12 distinct chunk servers AND the versioned metadata record commits to Cassandra with quorum. A reader does a strong-consistency metadata read, gets the newest `version_id`, and fetches those chunks - so read-after-overwrite never serves the old bytes."

## Versioning and Multipart

> Say: "Every overwrite creates a new version with TIMEUUID ordering, and a delete writes a delete marker rather than removing data - so accidental deletes and overwrites are recoverable by listing versions. Large uploads use multipart: initiate once, stream parts in parallel to the router, then a complete call assembles them into one object record. A crashed upload abandons parts, and a sweeper reclaims them."

## Numbers to Have on Call

- 100 PB logical; 150 PB raw with EC 8+4 (50% overhead) vs 300 PB raw with 3x replication (200%).
- ~0.68B objects; 10K write QPS, 100K read QPS; 99.99% availability, 11 nines durability.
- Any 8 of 12 shards rebuild an object; one missing chunk costs ~8x its size in rebuild reads.
- 1GB append-only containers; per-chunk SHA-256 verified by background scrubbers.

## Beginner vs Staff

### Beginner
- Describes a file server with more disks.
### Staff
- Opens with the control/data plane split, justifies EC with the overhead math, and treats durability as a continuous scrub-and-repair process rather than a replication count.
- Closes with the failure tour: disk loss, server loss, SQLite corruption, saturated rebuild network - each with its absorbing component.
