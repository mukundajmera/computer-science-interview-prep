
# Social Post Search LLD

Interview-focused LLD module with Java/Python parity and progressive versions.

## Files

- [PROBLEM](./PROBLEM.md)
- [APPROACH](./APPROACH.md)
- [DESIGN](./DESIGN.md)
- [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md)

## Versions

- `java/v1-basic`, `java/v2-extended`, `java/v3-optimized`
- `python/v1-basic`, `python/v2-extended`, `python/v3-optimized`

## What This Module Covers

Keyword indexing pipeline with query planning and a ranking abstraction: ingesting posts into an in-memory `InvertedIndex`, tokenizing text (with stopwords removed), planning queries over posting sets, and ranking results with a deterministic BM25 scorer.

The core types you will meet in the code are `PostIngestionService`, `InvertedIndex`, `QueryPlanner`, and `SearchRankingService`.

## How to Study It

1. Read [PROBLEM](./PROBLEM.md) first: keyword indexing, query support, ranking, and the version roadmap.
2. Read [APPROACH](./APPROACH.md) for the architectural stance: an in-memory inverted index with deterministic BM25 ranking.
3. Read [DESIGN](./DESIGN.md) for the class-level structure: PostIngestionService, InvertedIndex, QueryPlanner, and SearchRankingService.
4. Read [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) last, with the code open, tracing one query from tokenizing to ranked results.
5. Compare that query's path across v1, v2, and v3: the differences are the interview.

## Version Progression

- `v1-basic`: in-memory baseline with the core data structures and happy-path operations.
- `v2-extended`: abstraction boundaries, richer query flows, and safer state transitions.
- `v3-optimized`: distributed-friendly interfaces, thread-safe structures, and idempotency hooks.

## Interview Focus

Expect questions on why an inverted index beats full-text scans on a relational store, near-real-time index updates, BM25 ranking determinism, idempotent ingestion via `idempotencyKey`, and correct handling of document deletes.

## Key Invariants

- Tokenization removes stopwords (e.g., `a`, `an`, `the`, `and`); empty tokens and missing terms are ignored.
- The index tracks `docLengths` and `termFreqs` alongside postings so BM25 scoring stays deterministic.
- v3 ingestion dedupes duplicate submissions within a short TTL via `idempotencyKey`.
- Deletes remove the document from the term index and update document count and term frequencies.

## Study Checklist

- [ ] Trace one post from ingestion through tokenization into the inverted index.
- [ ] Explain what a posting list is and how the query planner intersects them.
- [ ] Walk the BM25 score for one document and name each input.
- [ ] Show where the idempotency key is checked and what the TTL guards.
- [ ] Trace a document delete through every metadata structure.

## What Interviewers Probe

- Why not `LIKE '%term%'` queries on the posts table?
- How does the index stay near real-time under heavy write throughput?
- What makes the BM25 ranking deterministic across runs?
- How would you shard the index by document ID, and what changes in query planning?

## Common Mistakes

- Searching with substring scans instead of an inverted index.
- Forgetting stopword removal or mishandling empty tokens.
- Ranking without term frequency and document length metadata.
- Losing metadata on deletes: stale postings or wrong document counts.
- Treating a duplicate submission as a new post before the v3 idempotency hook.

## Java/Python Parity

Both language trees implement the same contracts and the same version roadmap. When preparing, pick one language, then verify the other agrees on behavior; interviewers may probe cross-language consistency of the design, not syntax.
