# Social Post Search - Design Option Comparison

Compares the options [DESIGN.md](./DESIGN.md) already names for each contested decision, with the trade-off that settled it. Scenario: 3K avg / 25K peak post creates per sec, 20K avg / 150K peak queries per sec, freshness p95 30s / p99 2min, search p95 < 300ms.

## Source of truth

| Option | How it works | Cost | Verdict |
|:-------|:-------------|:-----|:--------|
| Post DB owns writes; search index is derived | Mutations commit to the post store, then flow through an outbox to the indexer | Search is eventually consistent; needs lag SLOs and tombstones | Chosen - a search outage or bad analyzer can never corrupt canonical posts |
| Search index as primary store | Posts written straight into the inverted index | Reindex/mapping changes risk data loss; deletes and privacy changes are hard to replay | Rejected - derived views must be rebuildable |

## Freshness model

| Choice | Mechanism | Downside | Outcome |
|--------|-----------|----------|---------|
| Async indexing with explicit lag SLO | Outbox emits `PostCreated/Edited/Deleted/VisibilityChanged`; workers upsert into the active index; create returns `indexingStatus=PENDING` | Users may not find their own post for up to ~30s; a small "recent posts" side index covers hot events | Chosen - post-create latency stays flat through 25K/s event spikes |
| Synchronous index writes | Create call blocks until the document is searchable | Index refresh stalls become user-visible write latency; celebrity events cascade | Rejected - couples the write path to the heaviest consumer |

## Privacy enforcement

| Alternative | Approach | Weakness | Decision |
|:------------|:---------|:---------|:---------|
| Query-time final filtering | Index coarse visibility bits; enforce allow/deny (follows, blocks, mutes, takedowns) against graph-derived sets at query time; deny-first on stale privacy cache | Per-query filter cost; needs a fast privacy cache | Chosen - follow/block/takedown changes take effect without reindexing every edge |
| Index-time-only ACL expansion | Bake each post's allowed-viewer list into the document | Every follow/block change triggers a mass document update; a stale doc leaks content | Rejected - privacy must never be eventually consistent |

## Relevance ranking

| Candidate | Behavior | Liability | Result |
|:----------|:---------|:----------|:-------|
| Two-stage ranking | BM25 retrieval of top-N candidates per shard, then rerank a few hundred with engagement/diversity features | Feature freshness lags; ordering can be stale while visibility cannot | Chosen - meets p95 < 300ms at 150K QPS peak |
| One heavy ML pass on all matches | Score every matching document with the full model | Compute per query explodes; latency target fails at peak | Rejected - cost and latency both infeasible |

## Reindexing

| Path | Description | Drawback | Resolution |
|:-----|:------------|:---------|:-----------|
| New index version + alias flip | Dual-write during backfill, shadow-read sample queries, compare overlap, then atomically move alias `posts_current`; keep old index until rollback risk is low | Double storage during backfill | Chosen - rollback is an alias switch, source-of-truth writes untouched |
| In-place mapping mutation | Edit the live index's analyzer/mapping | Irreversible; a bad analyzer corrupts retrieval for live traffic | Rejected - no safe rollback |

## Beginner vs Staff

### Beginner
- Treats search as "put Elasticsearch in front of the database."
### Staff
- States the invariant ordering first: privacy correctness > write durability > freshness > ranking freshness, and shows each option against it.
