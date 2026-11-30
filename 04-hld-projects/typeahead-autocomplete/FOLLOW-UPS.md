# Follow-Ups: Typeahead Autocomplete

Level-calibrated follow-up questions (Mid, Senior, and Staff) with concise 3-to-6 sentence model answers covering memory bounds, decay, snapshot swaps, hot prefixes, safety, typos, personalization, and multi-region scale.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [COMPARISON](./COMPARISON.md)

---

## Mid-level questions

### 1. How do you limit the memory size of the Trie so it does not exhaust host RAM?

Start by capping indexed prefix depth at a practical limit (such as `50` characters) and pruning tail queries that fall below a minimum frequency threshold during offline aggregation. Instead of duplicating full UTF-8 query strings inside every ancestor node's `top_k` list, store compact `4-byte` integer `term_id`s and resolve them through a single flat term dictionary (`~9 GB` total instead of `25–30+ GB` for `100M` terms). You can compress single-child chains further using a Radix/Patricia Trie or an immutable FST so sparse suffixes do not allocate one node per character. Finally, enforce a pre-load snapshot size budget (`≤ 45%` of host RAM) so double-buffered snapshot swaps always have `2×` headroom.

### 2. How does the decay factor prevent older popular terms from permanently dominating top-k results?

Without decay, historical queries accumulate raw counts over months or years that newly trending topics can never overtake. During each daily offline rollup, we multiply every existing term's score by a decay factor such as `0.9` before adding today's count (`score_new = score_old × 0.9 + count_today`). Because `0.9` gives a half-life of roughly `6.6` days, an older term whose daily volume drops off loses half its weight every week and naturally drops out of the top-5. Meanwhile, a fresh query receiving steady daily traffic quickly surpasses decayed legacy terms while keeping long-running evergreens stable.

### 3. How do client-side debouncing and request handling protect the `< 50 ms` UX and cut backend QPS?

Without client controls, a user typing a 15-character query triggers 15 backend requests, amplifying QPS by 3× over a debounced `5`-request average. Adding a `50–100 ms` client debounce waits for a brief typing pause before firing, while a local browser prefix cache serves backspace keystrokes instantly with zero network traffic. Because network responses can arrive out of order, the client should also abort superseded in-flight requests via `AbortController` and attach a monotonic sequence number so any late response from an earlier prefix is discarded. Together, these client mechanics reduce backend load and prevent the dropdown from flickering backward.

### 4. How do you handle cold start for a new locale or vertical that has almost no query logs yet?

When launching in a new language or product vertical, organic query logs are too sparse to populate useful top-5 suggestions. We bootstrap the offline Trie builder with curated seed sources—such as product catalog titles, popular entity names, editorial queries, and high-frequency phrases from a closely related sibling locale—assigned a modest initial prior score. As real users begin searching, the daily `0.9` decay naturally erodes those synthetic prior weights while organic query counts and click-through rates take over. This avoids empty autocomplete boxes on day one without locking the ranking to static editorial lists.

---

## Senior-level questions

### 5. Explain the versioned snapshot swap process and how it achieves zero downtime.

Each Trie shard maintains two memory slots: an immutable `active` snapshot serving live traffic and a standby `snapshot` slot for loading the next version (matching `active_shards` and `snapshot_shards` in `v3-distributed`). When the offline builder publishes `snapshot_vN` to Object Storage, the shard downloads it into standby memory off the read path, verifies its SHA-256 checksum and memory footprint, and runs a suite of golden-prefix canary queries to confirm non-empty, valid suggestions. Once validation passes, the shard flips a single atomic reference pointer so new requests immediately read `vN` with zero write locks or dropped requests. In-flight readers finish safely on `v(N-1)` via epoch/RCU reclamation, and the old snapshot is retained briefly for an instant `O(1)` rollback if error or empty-result rates spike.

### 6. How do you add typo tolerance without blowing the `< 50 ms` per-keystroke latency budget?

Running fuzzy edit-distance traversal on every keystroke multiplies CPU work dramatically and hurts P99 latency for the vast majority of correctly spelled prefixes. Instead, keep the primary serving path strictly exact (`O(p)`) and trigger typo fallback only when the exact lookup returns fewer than `5` suggestions and the prefix is at least `4` characters long. For the fallback, maintain a compact in-memory common-misspelling rewrite map (mined offline from user query reformulations) backed by a SymSpell edit-distance-1 deletion index capped to a strict `5–8 ms` compute budget. Merge any fuzzy candidates beneath exact matches and fail open to the exact results if the fallback budget expires.

### 7. How do you handle urgent safety or legal blocklist takedowns if snapshots only rebuild hourly or daily?

Relying solely on the offline Trie builder means an offensive, harmful, or legally restricted suggestion could stay live for hours after an incident breaks. We use a two-tier defense: the offline builder permanently strips blocklisted and PII-matching queries before compiling snapshots, while every API server also holds a lightweight in-memory real-time blocklist overlay pushed via a config distribution bus in under `10` seconds. On the read path, the Trie returns up to `8` internal candidates per node (or over-fetches slightly), the API filters out any match against the real-time deny-list in microseconds, and then trims the clean output to `5`. This guarantees seconds-level takedown speed without introducing write locks into the Trie.

### 8. How do you support locale isolation and user personalization without building a Trie per user?

Storing a full Trie per user is impossible in RAM at `10M` DAU, so we partition the global Trie by **locale** (e.g., `en-US`, `en-GB`, `hi-IN`) using locale-aware Unicode and case normalization. For personalization, we store only each user's compact recent-search history (the last 20–50 normalized queries) in a fast distributed KV cache such as Redis. When a keystroke arrives, the API server queries the locale's sharded global Trie and the user's recent-history key in parallel, enforcing a strict `5 ms` timeout on the personalization fetch. The API prefix-matches the small personal list in memory, promotes up to 2 personal hits into the top-5 while deduplicating against global results, and degrades cleanly to pure global suggestions if Redis times out.

---

## Staff-level questions

### 9. How do you handle hot shards when a short prefix (such as `'a'` or `'th'`) receives far more traffic than others?

Short prefixes of length 1–2 account for a huge share of total keystrokes and exhibit extreme skew across letters, so routing them to alphabetical Trie shards quickly overloads `'s'`, `'c'`, and `'a'` nodes. Because there are only `~700` 1-to-2 character ASCII prefixes per locale (under `100 KB` of top-5 payloads), we replicate those top two levels directly into CDN edge caches (with a short TTL) and API-server local memory, absorbing up to `2/5` (`40%`, under our 5-keystroke assumption) of QPS before any Trie shard is touched. For prefixes of length `≥ 3`, we avoid blind single-letter buckets by using volume-balanced multi-character range splits (such as splitting `sa–sh` and `si–sz`) or consistent hashing on the exact normalized prefix, which works in a single hop because top-k is cached at every node. If a specific deeper prefix still goes viral, the serving layer auto-promotes that hot key into the API local LRU cache with a 30–60 second TTL to shield the backing shard.

### 10. How do you surface breaking-news trending searches in minutes while keeping the base Trie offline?

Rebuilding and distributing a full `100M`-term Trie every minute is expensive and risky, yet daily batch decay is too slow for live breaking events. A Staff-level solution pairs the hourly/daily batch Trie with a small, fast-path streaming aggregator (such as Flink) that tracks heavy-hitter query velocity over 5-to-15 minute tumbling windows using Count-Min Sketch or Space-Saving counters. The streaming job publishes a tiny "trending overlay" Trie (only the top `10K` surging terms, fitting in a few megabytes) to all API servers every 1–2 minutes. At read time, the API merges the base Trie's top-5 with any matching trending overlay entries using a blended recency-and-velocity score, and fails open to the base Trie if the streaming path lags.

### 11. What ranking signals should replace raw frequency as the system matures, and how do you avoid feedback loops?

Pure query frequency rewards repetitive navigational typing and creates a rich-get-richer feedback loop where position-1 suggestions get clicked simply because they appear first. A mature offline ranker combines decayed query frequency with suggestion click-through rate (CTR), completion-to-search conversion rate, trending velocity, and locale/geo affinity, using position-debiased click models so top slots do not self-reinforce blindly. To guard against manipulation or bot spikes, the aggregation pipeline deduplicates repeated identical queries per user/session within short windows and down-weights anomalous IP bursts before updating scores. Finally, we evaluate new ranking weights via online A/B tests measuring keystrokes saved, selection rate, and zero-result search rate before promoting a new offline model.

### 12. How would you roll out snapshots and operate this system active-active across multiple regions?

To preserve `< 50 ms` end-to-end latency globally, every region runs a complete, self-contained read stack (CDN PoPs, stateless API servers, and regional Sharded Trie replicas) so user keystrokes never cross oceans. Completed search logs are collected in regional Kafka clusters and aggregated either per-region (for local language and geo relevance) or mirrored asynchronously to a central analytics pipeline that produces locale-scoped snapshots. Snapshots are replicated to regional Object Stores and rolled out in canary waves—one region and a small shard slice first—gated on automated latency, empty-result rate, and click-through monitors before global promotion. If an entire region fails, DNS/anycast routes keystrokes to the nearest healthy region with minimal latency impact, while the regional write pipeline buffers safely until recovery.
