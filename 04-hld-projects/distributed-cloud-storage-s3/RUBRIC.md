# Grading Rubric: Distributed Cloud Storage (S3)

Scored criteria calibrated to [DESIGN.md](./DESIGN.md). Score each dimension 0 (missing), 1 (okay), 2 (strong) against the signals below; weights follow the four sections. A senior-level hire signal is a weighted score at or above 70% with no zero on Architecture or Durability.

## Requirements & Estimation (20%)
- **Strong:** Identifies that scale (100 PB) demands decoupling metadata from data. Realizes 99.999999999% durability means multiple AZ redundancy and specific data protection schemes.
- **Okay:** Estimates sizes but doesn't connect it to architectural choices. Misses some core APIs like Multipart Upload.
- **Weak:** Struggles with the API design, or tries to put the object data in a SQL database.

## Architecture & Data Model (30%)
- **Strong:** Clearly decouples Metadata DB (strongly consistent) and Blob Nodes. Understands the chunking mechanism and the mapping between logical objects and physical chunks.
- **Okay:** Has separate metadata and blob storage, but doesn't mention chunking. Tries to store whole objects on single nodes.
- **Weak:** Couples metadata and data, or uses a centralized metadata node that would bottleneck.

## Durability & Scalability (Deep Dive) (30%)
- **Strong:** Explains the math and mechanism of Erasure Coding vs Replication. Understands the 1.5x vs 3x storage overhead tradeoff. Explains bitrot scrubbing and garbage collection daemons.
- **Okay:** Mentions replication (e.g., 3x) but doesn't mention Erasure Coding. Misses background scrubbing.
- **Weak:** Doesn't explain how durability is achieved at all.

## Consistency & Trade-offs (20%)
- **Strong:** Explains how strong read-after-write consistency is achieved by writing to blob nodes first, then committing metadata transactionally to a CP database (CockroachDB/Spanner).
- **Okay:** Mentions consistency but waves hands on how the two-phase write (blob then metadata) actually works.
- **Weak:** Chooses an eventually consistent DB for metadata without understanding the read-after-write implications for PUTs.

## Dimension-by-Dimension Detail

1. **Requirements & Estimation.**
   - What moves the needle: connecting each NFR to a design consequence - 100 PB forces distributed metadata; 11 nines forces EC plus repair daemons; strong read-after-write forces a CP metadata store; 50K/5K QPS read/write asymmetry informs where optimization effort goes.

2. **Architecture & Data Model.**
   - What moves the needle: the four-table schema (Bucket, Object, ObjectMapping, Chunk) or an equivalent; the statelessness of the API Gateway; the observation that chunking is what enables parallel transfer, EC placement, and resumable uploads simultaneously.

3. **Durability & Scalability.**
   - What moves the needle: doing the overhead arithmetic out loud (3x = 300 PB raw vs 1.5x = 150 PB raw at the stated capacity), naming the 8+4 scheme's 4-node fault tolerance, and naming all three background daemons (GC, scrubbing, multipart lifecycle) with what each protects.

4. **Consistency & Trade-offs.**
   - What moves the needle: the write-path ordering argument (chunks acked, then one metadata transaction) and why a racing GET sees old or new but never dangling; explicit rejection of Cassandra-style eventual consistency for metadata with the read-after-write reasoning.

## Common Red Flags

- Object bytes stored in the relational metadata database.
- Durability claimed from replication count alone, with no scrubbing or rebuild story.
- Metadata committed before data lands, creating a dangling-pointer window.
- "We shard everything" with no answer for sequential-key hot partitions.

## Cross-links

- [Problem](./PROBLEM.md)
- [Design](./DESIGN.md)
- [Pitfalls](./PITFALLS.md)

## Beginner vs Staff

### Beginner
- Scores 2 on Requirements, loses Durability and Consistency.
### Staff
- Scores 2 across the board and extends into versioning, tiering, and the 10x metadata bottleneck without prompting.
