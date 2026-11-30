# Follow-Up Questions: Distributed Cloud Storage (S3)

Grouped by level, with the expected answer direction. Everything builds on [DESIGN.md](./DESIGN.md): decoupled metadata (CockroachDB/Spanner) and data planes (64MB chunks, 8+4 EC on JBOD nodes), metadata-commit-after-data writes, and background GC/scrubbing/lifecycle daemons.

## Mid Level

### 1. Hot Partitions in Metadata DB
**Q:** What happens if a user uploads millions of objects sequentially with keys like `logs/2023-10-24/0001`, `logs/2023-10-24/0002`?
**A:** In a distributed database like Spanner, sequential keys often land on the same partition (tablet), creating a hot spot and throttling write QPS. To mitigate this, we can suggest users prepend a random hash to the key (e.g., `a7c-logs/...`, `b29-logs/...`) to distribute the writes across multiple partitions, or the metadata service can automatically hash the keys internally before storing them in the DB.

### 2. Multipart Upload State
**Q:** If a user initiates a multipart upload, uploads 5 out of 10 parts, and then abandons it, what happens to the stored data?
**A:** It wastes space. We need a background Garbage Collection (GC) daemon or Lifecycle Manager that sweeps the `MultipartUpload` metadata tables. If an upload is older than a configured threshold (e.g., 7 days) and hasn't been completed, the GC daemon marks the associated data chunks for deletion and cleans up the upload metadata.

### 3. Bitrot and Silent Data Corruption
**Q:** How do you ensure the 11 9s of durability when hard drives silently flip bits (bitrot)?
**A:** A background Scrubber daemon continuously reads chunks from disk during idle periods, calculates their checksum, and compares it against the expected checksum. If there's a mismatch (bitrot), it fetches the parity chunks from other nodes, reconstructs the original chunk, and writes it to a healthy disk.

### 4. Why is the read path parallel across chunk servers?
**A:** *Direction: One Blob Node's disk and NIC bound single-stream throughput. Since objects are already split into 64MB chunks across nodes, the gateway fetches chunks in parallel and reassembles in order, which is how the < 100ms TTFB target coexists with large objects - the first chunk starts streaming while later chunks are still being fetched.*

## Senior Level

### 5. Cross-Region Replication (CRR)
**Q:** How would you support asynchronously replicating a bucket to another geographical region?
**A:** The API Gateway or Metadata Service can emit an event to a message queue (e.g., Kafka) when an object is successfully written. A cross-region replication worker consumes this event, reads the object from the source region, and PUTs it to the destination region asynchronously.

### 6. Read-After-Write Consistency Mechanics
**Q:** How does the system ensure strong read-after-write consistency if metadata is committed after data?
**A:** *Direction: The ordering IS the mechanism. Chunks are streamed and acknowledged first; only then does the metadata commit land in the strongly consistent DB in one transaction. Any GET after the 200 resolves through that same strongly consistent store, so it must see the committed object. A GET racing the write either sees the old committed state or the new one - never a dangling pointer, because uncommitted chunks are invisible.*

### 7. How do you scale the API Gateway to handle high-throughput video streams?
**A:** *Direction: The gateway is stateless, so it scales horizontally behind the load balancer; the real constraint is per-connection bandwidth, not request rate. Chunking helps here too - one object streams from many Blob Nodes, so no single backend bounds the stream. For very large media, multipart downloads (range GETs) let clients parallelize across gateways.*

### 8. Small objects: same design or different?
**A:** *Direction: The DESIGN's own carve-out - 3x replication instead of erasure coding. EC's encode/decode CPU cost and 12-way placement overhead dominate for tiny payloads, while replication is cheap at small sizes and recovery is a simple copy. The metadata path is unchanged; placement policy is per-object.*

### 9. What happens when a Blob Node dies?
**A:** *Direction: Chunks on it are down to surviving shards. With 8+4 EC the data tolerates up to 4 simultaneous losses, so there is no availability event; the background tier detects the missing chunk copies (heartbeat or scrub), re-replicates or reconstructs them onto healthy nodes, and updates the chunk table. Durability dips temporarily, which is why rebuild priority follows replication factor.*

## Staff Level

### 10. Derive the durability story end to end. Where can 11 nines fail?
**A:** *Direction: 11 nines is a modeled property of independent failure domains plus continuous repair. It fails if: shard placement is not truly independent (same rack/AZ/power), rebuild time exceeds the mean time between failures of the remaining shards (correlated failure window), or scrubbing falls behind the corruption rate. The design controls all three: placement across fault domains, rebuild priority queues, and scrub throughput targets.*

### 11. Object versioning: what changes in the data model and the daemons?
**A:** *Direction: The Object table's `version_id` becomes load-bearing: PUT creates a new version row and new chunks instead of overwriting; deletes become delete markers. Consequences cascade to the daemons - GC reclaims chunks of superseded versions, lifecycle policies expire old versions, and storage overhead becomes a policy question (how many versions, how long).*

### 12. Tiered storage (Hot, Warm, Cold/Glacier): what actually moves?
**A:** *Direction: Only placement and encoding policy. Cold tiers trade availability and latency for cost - deeper EC (e.g., 12+4), slower media, possibly offline reconstruction delays. Metadata stays hot and strongly consistent regardless of tier; the tier is a chunk-placement attribute. The API contract is identical, which is why tiering is a variant and not a redesign.*

### 13. Where does this architecture break first at 10x - 1 EB, 500K read QPS?
**A:** *Direction: Not the data plane - chunk servers scale by adding JBOD nodes. The stress lands on metadata: row counts in the billions, hot-partition amplification, and transaction throughput on the CP store. The escape valves are metadata sharding by bucket, caching hot object mappings at the gateway, and pushing listing/index workloads off the transactional path.*

## Signals of a Strong Answer

- Anchors every answer in the write-path ordering (data first, metadata commit last).
- Distinguishes the durability model (EC + scrubbing) from the availability model (parallel reads, stateless gateways).
- Treats the background daemons as first-class components, not operational footnotes.

## Beginner vs Staff

### Beginner
- Answers each question with a new box on the diagram.
### Staff
- Answers from the invariants: metadata-after-data ordering, independent fault domains, and continuous repair.
