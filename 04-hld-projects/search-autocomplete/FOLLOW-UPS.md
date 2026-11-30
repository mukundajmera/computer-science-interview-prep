# Search Autocomplete - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md).

## Mid level

1. **How do you reduce the bandwidth cost of 48,000 QPS hitting your servers?**
   - **Expected direction:** Push work to the edges. Browser caching of previous responses; debouncing so requests fire only after the user pauses (~50-100ms, cutting unnecessary load 20-30% per the DESIGN trade-off); CDN edge caching for popular prefixes.
   - **Probe:** "Which of these also improves perceived latency?" (All three; CDN most of all.)

2. **How do you swap in a newly built Trie without dropping traffic?**
   - **Expected direction:** Immutable snapshots with atomic pointer swap or blue/green deployment of the Trie Server cluster; readers never see a half-built structure because updates happen offline.

3. **What happens when the cache or Trie tier is slow?**
   - **Expected direction:** Fast timeouts (~50ms) so the overall <100ms budget survives, then degraded mode: empty suggestions or browser-local cache. Stale or missing suggestions beat a blocked UI.

4. **How does the blacklist/profanity filter work without slowing the read path?**
   - **Expected direction:** Filter at build time, not query time - the Trie Builder drops blacklisted entries while constructing the snapshot, so the read path pays nothing. A blocklist update rides the next rebuild; urgent removals can be handled by a small runtime deny-list checked in the Query Service.

## Senior level

1. **The Trie grows beyond single-machine memory. How do you scale?**
   - **Expected direction:** Sharding. By prefix range ('a'-'c' on Server 1, ...) with awareness of skew; better, consistent hashing on the first 1-2 characters or the prefix hash, which spreads load evenly and avoids hotspots on popular letters ('a', 's'). With node-level top-k caching, hashing the exact prefix queried routes directly to one shard - no scatter-gather.

2. **How do you handle trending searches that need to appear in minutes, not days?**
   - **Expected direction:** A fast-path streaming aggregator (e.g., Flink) alongside the slow batch path, maintaining a smaller Trie of recent heavy hitters merged with main-Trie results at query time. Names the cost: a second system to keep correct.
   - **Probe:** "A celebrity scandal spikes one query 1000x in 5 minutes - what breaks first?" (The fast path's heavy-hitter detection and the CDN TTL; discuss cache stampede controls.)
   - **What strong sounds like:** quantifies how long the batch-only system takes to surface the trend, then shows the merged fast/slow path cuts that to minutes without touching the read latency budget.

3. **How do you keep the frequency pipeline honest?**
   - **Expected direction:** Append-only analytics log into Kafka; idempotent, replayable aggregation; time-partitioned frequency tables (hourly/daily rollups) supporting decay so old popularity fades. If the job fails, the current Trie keeps serving - availability over freshness.

## Staff level

1. **How does the design change for global users?**
   - **Expected direction:** Geo-localized Tries per language/region; replicate the read path (Trie/Cache) across regions in active-active; consolidate the write path into a central data lake for global popularity. Names the tension: regional relevance vs global trends.

2. **How do you reduce cloud cost by 30% without hurting the product?**
   - **Expected direction:** Increase CDN TTL on popular prefixes; sample the analytics log (e.g., 10% of queries) since frequency estimates tolerate sampling; right-size the node-level cache (top-5 at every node is the main memory multiplier). Each saving is tied to what it costs in freshness or accuracy.

3. **How would you add personalization later?**
   - **Expected direction:** Keep the global Trie as the base; look up the user's recent searches (fast KV store) at query time and merge a personalized top-k with the global top-k under a ranking rule. Names the cost: an extra read on the hot path and a privacy story for stored history.

4. **When would you abandon the custom Trie entirely?**
   - **Expected direction:** At startup scale, a relational DB with prefix indexes plus heavy Redis caching is simpler and good enough (the DESIGN's cost-optimized variant). Reintroduce the Trie when prefix volume and latency targets justify the operational cost - the decision is about scale and team, not elegance.

## Variants and extensions
- **Personalized Autocomplete:** Merging global popularity with user's historical searches. Requires a fast lookup of user history (e.g., Redis) and runtime merging with global Trie results.
- **Compliance-heavy variant:** Strict PII filtering on raw logs before persistence.

## Interviewer probes to prepare
- "What happens if a celebrity does something controversial and a specific query spikes 1000x in 5 minutes?"
- "Walk me through how you replace the old Trie with the newly built one without dropping traffic."

## Beginner vs Staff

### Beginner
- Answers each probe by adding a component.
### Staff
- Answers by identifying which assumption the probe breaks (freshness, even load, memory budget) and which dial already in the design absorbs it.
