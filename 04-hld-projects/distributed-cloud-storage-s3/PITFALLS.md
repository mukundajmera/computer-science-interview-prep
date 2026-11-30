# Distributed Cloud Storage (S3) - Common Pitfalls

Concrete failure modes with the signal that exposes each one and the fix. Anchored to the decoupled architecture in [DESIGN.md](./DESIGN.md): a Stateless API Gateway coordinating a strongly consistent Metadata Service (CockroachDB/Spanner) and JBOD Blob Nodes storing 64MB chunks with 8+4 erasure coding, plus background GC and bitrot-scrubbing daemons.

## 1. Using a centralized metadata node
- **Failure Signal:** Designing the metadata service as a single MySQL instance or an HDFS NameNode.
- **Root Cause:** Failing to appreciate the scale of object storage (billions of small objects), which quickly exhausts the memory or I/O capacity of a single machine.
- **Mitigation:** Distribute the metadata using a horizontally scalable, strongly consistent database like Spanner or CockroachDB.

## 2. Storing entire large files on a single node
- **Failure Signal:** No chunking mechanism; assigning an entire 100GB video file to a single Blob Node.
- **Root Cause:** Missing the need for load balancing and parallel throughput. A single node's network or disk I/O would bottleneck the upload/download, and if the node fails, moving 100GB is slow.
- **Mitigation:** Break files into chunks (e.g., 64MB) and distribute them across the cluster.

## 3. Ignoring cost at Exabyte scale (Overusing Replication)
- **Failure Signal:** Suggesting 3x or 5x replication for everything.
- **Root Cause:** Not calculating the cost of overhead. At 100 PB, a 3x overhead means buying and maintaining 300 PB of drives.
- **Mitigation:** Use Erasure Coding (e.g., 8+4 or 12+4) for large chunks to achieve higher durability with much lower overhead (e.g., 1.5x).

## 4. Metadata consistency bugs
- **Failure Signal:** Committing metadata before the data chunks are durably written.
- **Root Cause:** Misunderstanding the write path. If metadata is written first and the data upload fails, a GET request will see the metadata but fail to find the data chunks (a dangling pointer).
- **Mitigation:** Write data chunks first, gather their success acks, and *then* commit the metadata to the DB in a single transaction.

## 5. Claiming 11 nines of durability with no repair machinery
- **Failure Signal:** The design stores replicas or shards and stops there - nothing ever verifies that stored bytes are still correct.
- **Root Cause:** Treating durability as a static property of the write path. Drives fail silently (bitrot), and replicas decay; without repair, the modeled durability erodes over time.
- **Mitigation:** The Scrubbing Daemon continuously reads chunks, verifies checksums, and rebuilds corrupted data from parity shards or replicas. Durability is an ongoing process, not a write-time property.

## 6. Leaking storage through abandoned multipart uploads
- **Failure Signal:** Raw disk consumption grows faster than the sum of listed object sizes; orphaned chunks accumulate invisibly.
- **Root Cause:** Multipart uploads allocate chunks per part, but clients abandon uploads (crash, network loss, changed minds) and nothing reclaims the parts.
- **Mitigation:** A lifecycle manager sweeps multipart metadata older than a configured threshold (e.g., 7 days), marks the chunks deleted, and lets GC free them.

## 7. Hot partitions on sequential object keys
- **Failure Signal:** A tenant writing `logs/2023-10-24/0001`, `.../0002`, ... throttles far below the cluster's aggregate write capacity while other tenants are fine.
- **Root Cause:** Range-sharded metadata places lexicographically adjacent keys on the same tablet, so one partition absorbs the entire sequential write stream.
- **Mitigation:** Hash or prefix-spread keys before they hit the metadata DB - automatically inside the metadata service, or by recommending randomized key prefixes to tenants.

## 8. Letting deleted objects' chunks linger as used capacity
- **Failure Signal:** Deletes and overwrites return success and free logical space, but physical free space never recovers.
- **Root Cause:** Overwrites and deletes only flip metadata status (`deleted`); no background process translates that into freed chunks on the Blob Nodes.
- **Mitigation:** The Garbage Collection daemon scans for chunks marked deleted, removes them from Blob Nodes, and only then clears the metadata rows.

## 9. Choosing an eventually consistent store for metadata to simplify scaling
- **Failure Signal:** A client PUTs an object, gets HTTP 200, immediately GETs it and receives 404 or a stale version.
- **Root Cause:** The strong read-after-write requirement is incompatible with default eventual consistency; quorum tricks add latency and still complicate multi-record transactions (object row + old-chunk deletion).
- **Mitigation:** Keep metadata on a CP database (CockroachDB/Spanner). Scale it horizontally instead of weakening consistency.

## Quick Self-Check

- Metadata commits strictly after durable chunk writes.
- Every durability claim names its repair mechanism (scrubbing, GC, rebuild).
- Cost math is done at the stated scale: 1.5x vs 3x on 100 PB.
- Sequential-key write storms land on many partitions, not one.

## Beginner vs Staff

### Beginner
- Designs the happy path: PUT writes data, GET reads it.
### Staff
- Designs the background: scrubbing, GC, multipart lifecycle - and can show how each one protects a stated NFR.
