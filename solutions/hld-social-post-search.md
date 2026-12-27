# Social Post Search — HLD

## The problem in one minute

Design a keyword search platform over public and viewer-authorized social posts where the post database is the source of truth and the search index is a derived, eventually consistent read model. Private-message search, ads ranking, and full social graph recommendations are out of scope. At scale, the system holds 500M active searchable posts (~500 GB index) and 5B archived posts (~5 TB), handles 3K post creates/sec average (25K/sec peak), and serves 20K search QPS average with 150K QPS peak.

## Requirements to confirm

- **Search and pagination:** Support `GET /search/posts?q=...&cursor=...&filters=...` returning ranked results, a stable cursor, rank version, and `freshnessLagMs`.
- **Privacy correctness:** Enforce visibility rules (public, followers-only, blocks, mutes, deletes, takedowns) at query time, failing closed even if ranking or freshness degrades.
- **Latency and freshness:** Target p95 search latency under 300 ms (p99 under 800 ms) and make new posts searchable within 30 seconds p95 (2 minutes p99).
- **Availability:** Maintain 99.95% search API availability by degrading expensive ranking or serving cached results without blocking post writes.

## Core design

Authors publish through an API Gateway (handling auth, abuse limits, and query budgets) to the Post Service, which writes the canonical post row and an outbox event in one database transaction and returns `PENDING` immediately. Indexing workers consume `PostCreated`, `PostEdited`, `PostDeleted`, and `VisibilityChanged` events from Kafka, tokenize text, enrich initial ranking features, and upsert documents into a distributed inverted index (such as Elasticsearch) behind a `posts_current` alias. A small recent-posts side index absorbs fresh writes so hot posts appear quickly. On reads, the Search API rewrites queries, fans out across shards, filters coarse visibility, applies viewer-specific rules via the Privacy Graph Cache, and reranks top candidates using recency and engagement signals.

## Key trade-offs

- **Asynchronous outbox indexing vs. synchronous dual-writes on post creation:** Async indexing decouples post write latency and availability from search cluster health, at the cost of bounded eventual consistency (`freshnessLagMs`).
- **Query-time privacy graph filtering vs. baking follower lists into every search document:** Checking a compact Privacy Graph Cache at query time avoids massive reindexing when follow or block edges change, though it requires failing closed if the cache is unavailable.
- **Recent-posts side index plus main time-bucketed index vs. frequent global shard refreshes:** A small side index hits the 30-second p95 freshness target without forcing expensive segment merges across 500 GB of active shards.

## Failure modes and follow-ups

- **Indexer lag or poison events:** When indexers lag during viral spikes, search continues serving older results with an explicit `freshnessLagMs` while post writes continue unaffected. Poison analyzer errors retry with backoff and route to an idempotent DLQ.
- **Privacy cache outage or stale visibility:** Never bypass privacy filters to save latency; fail closed on uncertain visibility state or restrict results to public posts only.
- **Risky analyzer or ranking rollouts:** Build a new index version, dual-write mutations, shadow-read production queries to compare overlap, and switch the `posts_current` alias so rollback is an instant alias flip.

## Go deeper

To view the complete coach answer, see the [Strong Answer](../04-hld-projects/social-post-search/STRONG-ANSWER.md).
