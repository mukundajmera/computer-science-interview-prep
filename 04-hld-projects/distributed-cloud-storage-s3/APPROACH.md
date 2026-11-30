# Approach: Distributed Cloud Storage (S3)

## Goal
To build a highly available, scalable, and extremely durable object storage system suitable for handling unstructured data spanning from small files to multi-terabyte videos.

## High-Level Strategy
1. **Separation of Concerns:** Separate metadata storage from actual object data storage. Metadata operations require ACID properties to prevent concurrency anomalies (e.g., two users creating the same bucket, or overwriting an object concurrently). The actual object storage requires pure scale and high throughput, usually appended continuously without modification to chunks.
2. **Chunking Data:** To achieve high throughput, load-balance storage optimally, and use erasure coding effectively, large files are broken down into fixed-sized chunks (e.g., 64MB).
3. **Optimized Durability (Erasure Coding):** Instead of simple 3x replication which introduces 200% overhead, we will use Erasure Coding for chunks. For instance, 8 data chunks + 4 parity chunks = 12 total chunks spread across 12 different fault domains. This allows the system to lose up to 4 domains simultaneously without data loss, while only having a 50% storage overhead.
4. **Strong Consistency:** When a client successfully PUTs an object and receives an HTTP 200, any immediate GET must read the new version. We guarantee this by committing the chunk metadata into a strongly consistent database (like CockroachDB/Spanner) *after* the blob nodes have safely stored the data chunks.
5. **Background Lifecycle Management:** Garbage collection (cleaning up orphaned chunks), bitrot scrubbing (validating checksums on disks), and multipart upload cleanup are completely decoupled into asynchronous background processes.

## Alternatives Considered
- **All-in-one Storage (e.g., HDFS):** Typically has a single metadata node (NameNode), which becomes a bottleneck at billions of objects. A distributed metadata service is crucial for S3's scale.
- **Cassandra for Metadata:** Cassandra's eventual consistency means read-after-write can fail without quorum, and multi-record transactions (updating object metadata and marking old chunks for deletion) are hard. We chose Spanner/CockroachDB.

## Interview Flow (45 Minutes)

| Phase | Time | Expected Outcome |
|:---|:---|:-----|
| Requirements + NFRs | 5 min | APIs, 11 nines, strong read-after-write, 100 PB |
| Estimates | 5 min | QPS asymmetry; why metadata must distribute |
| API + data model | 8 min | REST surface + the four-table schema |
| Architecture | 12 min | Decoupled planes; write/read path walk-through |
| Deep dives | 10 min | EC math + background daemons |
| Wrap-up | 5 min | Trade-offs, variants (versioning, tiering, CRR) |

## The Order That Builds Itself

1. **Start with the APIs** - PUT/GET/DELETE/List/Multipart. Multipart is the one candidates forget and interviewers probe.
2. **Let the NFRs force the architecture.** 100 PB says metadata cannot live on one node; 11 nines says replication strategy plus repair; strong read-after-write says CP metadata store. State each inference as you make it.
3. **Draw the two planes separately.** A stateless API Gateway coordinating a Metadata Service (control plane) and Blob Nodes (data plane). Resist putting bytes in the metadata DB.
4. **Walk the write path slowly.** Allocate chunk IDs and placement from the metadata service; stream chunks with EC; collect acks; commit metadata in one transaction. This ordering is the consistency story - spend time here.
5. **Walk the read path fast.** Resolve key to chunk locations, fetch in parallel, stream back. Note it hits the < 100ms TTFB target because the first chunk streams while the rest fetch.

## Deep Dives to Prepare

- **Erasure coding math:** 8+4 survives 4 node losses at 1.5x overhead; 3x replication survives 2 at 3.0x. At 100 PB that is 150 PB vs 300 PB of raw drives - the cost argument is the design argument.
- **The three daemons:** GC (reclaim deleted/orphaned chunks), scrubbing (detect and repair bitrot from parity), multipart lifecycle (sweep abandoned uploads after a threshold, e.g., 7 days). Each one protects a specific NFR; name which.

## Where Candidates Lose the Thread

- Treating durability as a write-time replication count instead of a continuous repair process.
- Forgetting that overwrites must also garbage-collect the OLD chunks, not just write new ones.
- Hand-waving "the database handles consistency" without the commit-ordering argument.

## Beginner vs Staff

### Beginner
- Draws clients, a load balancer, a database, and some disks; durability is "we replicate."
### Staff
- Draws two planes, derives the architecture from the NFRs one requirement at a time, and gives the background daemons as much attention as the request path.

## Pre-Written Openings

- "The two requirements that design this system are 11 nines of durability and strong read-after-write. Everything else follows from those plus the 100 PB scale."
- "Metadata and data have opposite needs: metadata wants transactions, data wants throughput. So they get separate planes with a stateless coordinator between them."
