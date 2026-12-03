
# Social Post Search LLD

## Problem Statement

Keyword indexing pipeline with query planning and ranking abstraction.

---

### Scope and users

The unit models the backend of a keyword search feature: one writer path (ingest or re-ingest a post's text) and one reader path (keyword queries with ranked results). The "users" are caller services, not end users. In scope: tokenization, an inverted index, AND/OR query planning, deterministic ranking, and delete/re-ingest consistency; v3 adds idempotent writes. Out of scope: persistence, real distribution, and the `region` parameter on v3's API, which is accepted but unused in both languages (the Python comment says routing would happen "in a real distributed system").

## Functional Requirements

1. Support core operations with clear request/response contracts.
2. Validate mutations and reject invalid transitions.
3. Provide read views for latest state and recent activity.

## Non-Functional Requirements

1. Deterministic behavior for repeated requests (idempotency support in v3).
2. Thread-safe structure for concurrent access in scaled versions.
3. Extensible interfaces for alternate persistence/backing stores.

## Core Types

- `PostIngestionService`
- `InvertedIndex`
- `QueryPlanner`
- `SearchRankingService`

### Concrete example scenarios

1. **Tokenization (v2/v3, both languages).** "The quick, THE fox!" is lowercased, matched against `\b\w+\b`, and filtered through the 15 stop words ("a", "an", "the", "and", "or", ...) leaving [quick, fox]. The same `Tokenizer` runs on ingestion and on query terms, so both sides normalize identically.
2. **AND/OR planning (v2/v3, both languages).** `QueryPlanner` splits the raw query into OR-groups, treats AND as a no-op separator, intersects postings within a group, and unions across groups: "cats AND dogs OR birds" evaluates as (cats AND dogs) OR birds. AND binds tighter by construction; there are no parentheses or NOT.
3. **Ranking and tie-break (v2/v3, both languages).** BM25 with k1 = 1.5 and b = 0.75; scores sort descending and ties break by post id ascending. Python v1's separate `_rank_results` instead sums raw term frequencies and breaks ties by post id descending - the opposite tie order for equal scores. Java v1 is a third design: it ranks by post timestamp descending (recency) and tracks no term frequencies at all.
4. **Idempotent ingest (v3, both languages).** `upsert` with key K records its timestamp; a second upsert with K within 60 seconds (60000 ms in Java) returns false and skips indexing, and after the window it reprocesses and refreshes the timestamp. Java keeps the keys in a `ConcurrentHashMap`; Python uses a plain dict.

## Version Roadmap

- `v1-basic`: in-memory baseline.
- `v2-extended`: abstraction boundaries and richer query flows.
- `v3-optimized`: distributed-friendly interfaces and idempotency hooks.
