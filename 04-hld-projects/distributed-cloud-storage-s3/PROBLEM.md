# Problem Statement: Distributed Cloud Storage (S3)

## Problem Statement
Design a distributed object storage system similar to Amazon S3.

## Core User Value
Provide highly durable, available, and infinitely scalable storage for unstructured data (objects) accessed via a REST API.

## Functional Requirements
- **PutObject:** Upload a new object or overwrite an existing object.
- **GetObject:** Retrieve an object by its key.
- **DeleteObject:** Delete an object.
- **ListBucketObjects:** List all object keys in a given bucket.
- **Multipart Upload:** Support uploading large files in parallel chunks and assembling them.

## Non-Functional Requirements
- **Durability:** 99.999999999% (11 9s) - strict durability guarantee.
- **Availability:** 99.99% uptime.
- **Consistency:** Strong read-after-write consistency (for PUTs of new objects and overwrites).
- **Scalability:** Must support elastic scale-out to exabytes of data.

## Traffic and Storage Sizing
- **Initial Capacity:** 100 Petabytes (PB).
- **Read QPS:** 50,000 requests per second.
- **Write QPS:** 5,000 requests per second.

## Users and Scope
- Clients are applications talking REST: buckets as namespaces, objects as opaque bytes from kilobytes to multi-terabyte videos.
- Metadata (bucket/object records, kilobytes, structured, needing ACID) lives on a control plane; object bytes (megabytes to gigabytes, append-mostly) live on a data plane. The planes scale independently, and bytes never pass through the metadata store.

## Constraints
- Strong read-after-write: a successful PUT's 200 response means an immediate GET sees the new version. This is achieved by commit ordering - chunks are stored and acknowledged first, then metadata commits in one transaction.
- Durability is a continuous process, not a write-time count: background garbage collection reclaims orphaned chunks, bitrot scrubbing repairs silent corruption, and abandoned multipart uploads are swept after a threshold (about 7 days).
- Erasure coding (8 data + 4 parity chunks) survives 4 fault-domain losses at 1.5x storage overhead; at 100 PB that is 150 PB of raw drives versus 300 PB for 3x replication.

## Example Scenarios
1. **Overwrite an object**: new chunks are written and acknowledged, the metadata commit swaps the version in one transaction, and the OLD chunks become garbage for the background collector - a reader never sees a torn state.
2. **Abandoned multipart upload**: a client uploads 3 parts of a 5 TB object and vanishes; after the threshold, the lifecycle sweeper reclaims those parts instead of leaking them.
3. **Read a large object**: the metadata lookup resolves chunk locations, the first chunk streams back while the rest fetch in parallel, keeping time-to-first-byte low.

## Out of Scope
- Cold-storage tiering and lifecycle policies (e.g., Glacier-class archival).
- Cross-region active-active replication.
- Fine-grained IAM/ACL policy evaluation.
