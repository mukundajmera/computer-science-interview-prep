# Social Post Search - Common Pitfalls

Concrete failure modes for this domain, with the signal that exposes each one and the fix [DESIGN.md](./DESIGN.md) builds in. Scenario: 25K/s peak ingests, 150K/s peak queries, freshness p95 30s.

1. **Making post creation wait for the index.** Synchronous indexing couples the write path to index refresh.
   - *Signal:* post-create p99 climbs in lockstep with shard refresh time during event spikes.
   - *Fix:* commit to the post store, return `indexingStatus=PENDING`, index asynchronously via the outbox; track `post_committed_at -> indexed_at` as the freshness SLO.

2. **Leaking permissioned content through a stale index.** A post indexed as public goes followers-only, but search still serves it.
   - *Signal:* privacy-filter drop rate anomalies; users report seeing snippets of posts they cannot open.
   - *Fix:* deletes and visibility changes publish high-priority index events with tombstones; final allow/deny enforced at query time; deny-first (serve only public posts) when the privacy cache is stale beyond TTL.

3. **Tombstone-free deletes.** A deleted post reappears after a replay or reindex.
   - *Signal:* "zombie" documents for deleted post IDs after an indexer replay.
   - *Fix:* tombstone markers that survive replay and reindex so stale copies can never reappear.

4. **One viral author floods the pipeline.** A celebrity event hammers the same shards and terms.
   - *Signal:* per-shard CPU and refresh latency spike on the shards holding the event's vocabulary; index lag grows while other shards idle.
   - *Fix:* batch indexing by author and term to avoid over-refreshing the same shard; the recent-posts side index absorbs hot-event freshness.

5. **Ranking freshness confused with privacy freshness.** Teams tighten engagement-counter freshness when the real risk is visibility staleness.
   - *Signal:* effort spent shrinking counter lag while a takedown still takes minutes to disappear.
   - *Fix:* the DESIGN's explicit ordering - stale engagement counters may reorder results, stale visibility may never leak content; invest accordingly.

6. **Unstable pagination under concurrent indexing.** Page 2 skips or repeats results as scores shift.
   - *Signal:* users report duplicated items while scrolling during a live event.
   - *Fix:* cursor pagination encoding last score, created time, and shard tie-breaker so retries are stable.

7. **In-place analyzer changes.** Editing the live index mapping corrupts retrieval with no undo.
   - *Signal:* zero-result rate and query latency regress the moment an analyzer rolls out.
   - *Fix:* new index version with dual-write, shadow-read comparison, alias flip; rollback is switching the alias back.

8. **A single viral result set dominating every query.** One spam cluster or viral author fills every top-N.
   - *Signal:* per-author concentration metrics; users complain all results look identical.
   - *Fix:* per-author and per-language diversity in the rerank stage.

9. **Logging raw private text in query traces.**
   - *Signal:* private post content appears in search logs after an incident review.
   - *Fix:* traces carry `query_id`, `viewer_id_hash`, index version, and filter decision counts - never raw private text.

10. **Treating the outbox as a firehose with no contract.** Indexer falls permanently behind and nobody is alerted.
    - *Signal:* freshness p99 breaches 2 minutes; DLQ depth grows.
    - *Fix:* 14-day outbox retention after indexer ack, DLQ for poison events, alerts on index lag and per-language analyzer failures.

## Beginner vs Staff

### Beginner
- Optimizes query latency and discovers privacy and freshness in the incident review.
### Staff
- Names deny-first privacy, tombstoned deletes, and the freshness SLO before naming the index engine.
