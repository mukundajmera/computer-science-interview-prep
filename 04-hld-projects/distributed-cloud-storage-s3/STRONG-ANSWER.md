# Strong Answer: Distributed Cloud Storage (S3)

*This is an example of how a candidate might present the design in an interview.*

## 1. Overview and Requirements
**Say:** "To build an S3-like object storage system, we need to support extreme durability (11 nines), high availability, and massive scale—starting at 100 PB. We'll support standard APIs: PUT, GET, DELETE, and Multipart Uploads. Crucially, the system must provide strong read-after-write consistency for new objects and overwrites."

## 2. Decoupled Architecture
**Say:** "The core of the architecture is decoupling metadata from the actual object data.
- We will have a **Stateless API Gateway** handling auth and routing.
- The **Metadata Service** will store bucket, object, and chunk mappings. I'll use a strongly consistent distributed SQL database like Spanner or CockroachDB for this to guarantee ACID properties and read-after-write consistency.
- The **Blob Storage Nodes** will store the actual bits of data. They are simple servers full of disks (JBOD) running a chunk management daemon."

## 3. The Write Path
**Say:** "When a user PUTs an object, the API gateway breaks the object into fixed-size chunks (e.g., 64MB). It queries the Metadata Service for where to put them, streams the chunks to the Blob Nodes, and waits for successful ACKs. **Only after** the chunks are durably written to the Blob Nodes does the API Gateway commit the final object metadata to the Spanner database. This two-phase approach prevents dangling metadata."

## 4. Durability and Erasure Coding
**Say:** "At 100 PB, standard 3x replication is too expensive—it would require 300 PB of raw storage. Instead, I'll use **Erasure Coding**. If we use an 8+4 scheme, we break a chunk into 8 data pieces and 4 parity pieces, spreading them across 12 different racks. We can lose any 4 of those machines and still reconstruct the data. This gives us higher durability than 3x replication but with only a 1.5x storage overhead (150 PB total)."

## 5. Background Daemons
**Say:** "To maintain the system, we need a few asynchronous daemons.
- A **Garbage Collector** to delete orphaned chunks when objects are overwritten or multipart uploads are abandoned.
- A **Scrubber Daemon** that continuously reads chunks on disks to verify checksums and fix silent bitrot using the erasure-coded parity shards."

## 6. The Read Path and Consistency, Out Loud
**Say:** "GET is the mirror image: resolve the key through the Metadata Service to chunk locations, fetch the chunks in parallel from Blob Nodes, and stream the object back - the first bytes leave while later chunks are still being read, which keeps TTFB under 100ms. Because the read resolves through the same strongly consistent store that the write committed into, read-after-write holds by construction: a racing reader sees the old object or the new one, never a dangling pointer."

## 7. Multipart Uploads
**Say:** "Large objects upload as parallel parts against an uploadId; each part is chunked and stored exactly like the write path. On completion, the metadata transaction assembles the part manifest into one logical object. Abandoned uploads are why the lifecycle daemon exists - parts older than a threshold are swept and their chunks reclaimed."

## 8. Failure Stories to Tell Proactively
**Say:** "If a Blob Node dies, its chunks live on as erasure shards elsewhere - reads reconstruct transparently, and a background process rebuilds the lost shards onto healthy nodes to restore the durability margin. If the metadata store loses a replica, its own consensus handles it; the gateway is stateless, so gateway loss is just capacity. The interesting failures are the slow ones - bitrot and orphaned storage - and those are exactly what the scrubber and GC daemons patrol."

## 9. Trade-offs to Own
**Say:** "Three choices I would defend: a CP metadata store over an eventually consistent one, because read-after-write is in the requirements; erasure coding over replication for large objects, because at 100 PB the 1.5x vs 3x overhead difference is 150 PB of drives; and chunking over whole-file layout, because parallelism, placement flexibility, and resumable uploads all come from the same decision."

## 10. What I Would Defer
**Say:** "Tiered storage, object versioning, and cross-region replication are the named extensions. They layer onto this design as placement policy, an added version dimension in the schema, and an async event-driven copy pipeline respectively - none of them changes the two-plane core."

## Ninety-Second Version
**Say:** "Separate metadata from data. Metadata goes in a strongly consistent distributed SQL store; data goes on JBOD chunk servers as 64MB erasure-coded chunks. Writes stream chunks first and commit metadata last, which is what makes read-after-write strong. Durability comes from 8+4 erasure coding across fault domains plus scrubbing and GC daemons that repair decay continuously. The gateway is stateless and scales horizontally; the metadata store is the component to watch at 10x."


## Probes to Invite

- "Why not put small objects directly in the metadata DB?" - the data plane exists because blob throughput and metadata transactions scale on different axes; mixing them couples their failure and capacity stories.
- "How do you hit 11 nines?" - independent fault domains for the 12 shards, continuous scrubbing to catch silent corruption, and fast rebuilds so the at-risk window stays short.
- "What breaks at exabyte scale?" - metadata row counts and hot sequential keys; the answers are internal key hashing and metadata sharding by bucket.
- "How does a delete work?" - mark the object/chunk rows deleted, return success, and let GC reclaim the physical chunks asynchronously; capacity accounting follows the daemons, not the API call.

## Numbers an Interviewer Might Probe

- 100 PB logical becomes 150 PB raw under 8+4 EC, or 300 PB under 3x replication - the entire durability debate in one subtraction.
- 8+4 tolerates 4 simultaneous node losses; 3x replication tolerates 2 - the cheaper option is also the more tolerant one for large objects.
- 50K read QPS vs 5K write QPS: the system is read-heavy, which is why the read path streams in parallel and the write path pays the two-phase cost.

## Beginner vs Staff

### Beginner
**Say:** "Clients upload files to servers, and we replicate each file three times for safety."
### Staff
**Say:** "The design is two planes and an ordering: a CP metadata plane, a throughput-optimized data plane, and a write path that commits metadata only after chunks are durable. Durability is not the replication factor - it is the continuous repair loop of scrubbing, rebuild, and garbage collection that keeps the modeled failure probability honest."
