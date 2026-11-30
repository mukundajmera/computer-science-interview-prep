# Social Post Search - Interview Scoring Rubric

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
   - Weak: "type keywords, get posts."
   - Strong: separates the four SLAs - freshness p95 30s / p99 2min, search p95 < 300ms, 99.95% availability, privacy enforcement - and states that the index is a derived view while the post store is truth.

2. **Estimation (10%)**
   - Weak: one QPS number.
   - Strong: splits write vs read peaks (25K/s creates vs 150K/s queries), notes the spike asymmetry, and sizes indexing throughput and shard count from the freshness SLO rather than from averages.

3. **API Design (15%)**
   - Weak: `GET /search?q=`.
   - Strong: create returning `indexingStatus=PENDING`, cursor pagination carrying (score, created time, shard tie-breaker), a reindex endpoint, and explicit error/degradation semantics for privacy-cache outages.

4. **Data Model (15%)**
   - Weak: "documents in Elasticsearch."
   - Strong: inverted index with time-bucketed indices (hot 90 days, warm 2 years), sharded by term/doc hash, outbox table with `(post_id, version)` uniqueness and 14-day retention, tombstones, and the document field set (text, author, created, language, engagement counters, visibility bits).

5. **Architecture (20%)**
   - Weak: DB -> Elasticsearch arrow, done.
   - Strong: write path (post DB commit -> outbox -> Kafka -> tokenize/enrich/upsert) drawn separately from the read path (coordinator fans out to shards, BM25 candidates, query-time privacy filter, rerank), plus the recent-posts side index for hot events.

6. **Deep Dives (20%)**
   - Weak: "scale ES with more nodes."
   - Strong: query-time privacy with deny-first fallback, two-stage ranking with the freshness ordering (visibility > engagement), celebrity batching by author/term, and versioned reindexing with dual-write, shadow reads, and alias flip.

7. **Trade-offs (10%)**
   - Weak: "ES vs Solr."
   - Strong: async indexing vs synchronous tied to write-latency predictability, query-time vs index-time ACLs tied to privacy correctness, two-stage vs single-pass ranking tied to p95 cost - each argued from the SLA table.

## Common Red Flags

- Privacy enforced only at index time.
- Deletes without tombstones.
- Synchronous indexing on the create path.
- In-place analyzer/mapping edits on the live index.
- Raw private text in logs or traces.

## Score Bands

- 30-35: Strong hire signal
- 22-29: Hire
- 15-21: Lean no hire
- <15: No hire

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [System Design](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on architecture boxes, loses privacy ordering and reindex safety.
### Staff
- Scores throughout and volunteers the derived-view boundary, deny-first filtering, and the alias-flip rollback without prompting.
