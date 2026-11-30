# Comparison: Typeahead Autocomplete

Trade-off comparisons for Typeahead Autocomplete across index data structures, offline aggregation pipelines, deployment strategies, the pack's `v1 → v2 → v3` progression, and how this pack differs from the sibling [Search Autocomplete](../search-autocomplete/) pack.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md)

---

## Typeahead Autocomplete vs. [Search Autocomplete](../search-autocomplete/)

This repository contains two sibling autocomplete packs. They solve related user-facing problems but deliberately emphasize **different latency budgets, serving architectures, and interview deep dives**:

| Dimension | Typeahead Autocomplete (This Pack) | [Search Autocomplete](../search-autocomplete/) | Key Difference |
|---|---|---|---|
| **Read latency SLA** | `< 50 ms` end-to-end | `< 100 ms` P99 end-to-end | Tighter per-keystroke budget forces direct in-memory Trie serving with minimal network hops. |
| **Traffic & amplification model** | `10M DAU`, `5 keystrokes/search` (`50 req/user/day`), `~12K` peak baseline, `100K QPS` headroom | `10M DAU`, `4 keystrokes/search` (`40 req/user/day`), `48K` peak QPS (10× burst) | Typeahead explicitly models keystroke amplification, per-keystroke latency budgets, and client-side abort/debounce mechanics. |
| **Primary serving layer** | **Sharded In-Memory Trie Fleet** with compacted top-5 IDs per node + edge cache for 1–2 char prefixes | **Distributed Redis Cache (`prefix → top-5 JSON`)** in front of a Trie Server cluster (cache-aside) | Typeahead serves directly from the sharded Trie structure; Search Autocomplete treats Redis as the primary read-through cache. |
| **Update & rollout pattern** | **Double-buffered versioned snapshot swap** (`active_shards` ↔ `snapshot_shards`) with `0.9/day` exponential decay | Periodic batch rebuild from Cassandra/SQL `query_frequency` table + Blue-Green cluster swap | Typeahead focuses on lock-free in-process pointer swaps, `2×` RAM budgeting, and explicit daily decay math. |
| **Advanced scope covered** | Typo fallback, locale/personalization merge, real-time blocklist overlay, cold-start seeding, multi-signal ranking | Core global prefix lookup, Redis caching, CDN offloading, and analytics sampling | Typeahead expands into production relevance, safety, and multi-locale edge cases. |
| **Code progression** | Runnable `v1-basic` (DFS) → `v2-scaled` (Top-K + `0.9` decay) → `v3-distributed` (`ShardedTrieManager` + snapshot swap) | Redis-cached query service + batch analytics focus | Typeahead directly mirrors its HLD deep dives in runnable Python and Java simulations. |

**When to study which:** Use this pack (`typeahead-autocomplete`) when preparing for `< 50 ms` keystroke-loop interviews centered on Trie memory compaction, atomic snapshot swaps, prefix sharding, and ranking/safety layers. Use [search-autocomplete](../search-autocomplete/) when preparing for cache-aside Redis + CDN + batch-aggregation interviews with a `< 100 ms` budget.

---

## Index Data Structure Alternatives

| Alternative | Lookup Complexity | Memory Footprint | Typo / Infix Support | Operational Complexity | When It Loses |
|---|---|---|---|---|---|
| **In-Memory Trie + Top-K per Node** *(Recommended)* | `O(p)` (`p ≤ 50`, sub-ms) | Medium (`~9 GB` compacted with `4 B` term IDs; `~25+ GB` naive) | Weak natively (needs separate typo fallback); prefix-only | High (custom binary snapshots, sharding, `2×` swap RAM) | Loses when you need arbitrary substring/infix matching, rich faceted filtering, or lack engineering bandwidth to maintain custom Trie servers. |
| **Sorted-Prefix Index (FST / Sorted Array / B-Tree)** | `O(log N)` binary search or `O(p)` FST traversal | Low (FSTs compress shared prefixes and suffixes aggressively) | Moderate (Levenshtein automata work directly over FSTs) | Medium–High (immutable FST builds, complex ranking weights) | Loses when frequent dynamic top-k re-ranking or simple in-memory prototyping is needed; raw B-tree range scans still must scan/sort matching rows unless top-k is materialized. |
| **Inverted Index + Edge N-Grams (Elasticsearch / Lucene)** | `O(1)` posting lookup + `O(T log k)` scoring | High (`1.5–3×` raw text due to edge n-gram expansion) | Strong (native fuzziness, multi-token infix, synonyms, filters) | Medium (managed clusters exist, but JVM GC & shard tuning hurt P99) | Loses on strict `< 50 ms` P99 at `100K QPS` and high keystroke amplification—scatter-gather across shards and JVM GC pauses create tail-latency spikes. |
| **Flat KV Prefix Cache (Redis `prefix → top-5`)** | `O(1)` hash lookup (`1–3 ms` over network) | High (repeats every prefix string as an independent key) | None (exact prefix only) | Low (standard Redis Cluster sharding & replication) | Loses on memory efficiency at `100M` vocabulary (no prefix compression across `"a"`, `"ap"`, `"app"`, `"appl"`) and adds an extra network hop vs. co-located Trie memory. |
| **Relational DB (`LIKE 'prefix%'` + B-Tree)** | `O(log N + M)` range scan + `ORDER BY freq` | Low (disk-backed) | Poor | Very Low | Loses immediately at scale: short prefixes like `'a%'` match millions of rows, saturating CPU/disk I/O and blowing the `< 50 ms` SLA well below `1,000 QPS`. |

**Recommendation:** Use a **compacted In-Memory Trie (or Radix Trie / FST) with pre-computed top-5 term IDs per node** for the `< 50 ms` global prefix hot path, paired with CDN/local caching for 1–2 character prefixes and a lightweight fallback index (SymSpell or misspelling map) only when exact matches return fewer than 5 suggestions. For product/catalog search requiring infix matching and filters, switch to an **Inverted Index** ([Search Systems](../../03-hld-concepts/search-systems/THEORY.md)).

---

## Offline Aggregation & Freshness Alternatives

| Strategy | Freshness | Throughput & Cost | Operational Risk | When It Loses |
|---|---|---|---|---|
| **Pure Batch (Hourly/Daily Spark)** | Hours to 1 day | Lowest compute cost; easy replay and exact global decay (`0.9/day`) | Low (read path stays up if batch fails) | Loses when breaking news, sports scores, or flash sales must surface in suggestions within minutes. |
| **Pure Streaming (Flink / Real-Time Trie Mutation)** | Seconds | High compute + lock contention or continuous snapshot churn | High (hard to debug state drift, partial failures, and GC pressure) | Loses on latency stability and operational simplicity—99% of autocomplete queries do not change minute-to-minute. |
| **Hybrid: Batch Base + Streaming Trending Overlay** *(Recommended at scale)* | Base: hourly/daily; Trends: `5–15 min` | Moderate (small heavy-hitter stream over top 10K surging terms) | Medium (read path merges 2 small lists; fails open to base trie) | Loses for early-stage/small teams where hourly batch is already fresh enough and the extra streaming job adds unnecessary moving parts. |

**Recommendation:** Start with **hourly/daily batch aggregation with `0.9/day` exponential decay** (as in [DESIGN.md](./DESIGN.md)), and add a **Flink heavy-hitter trending overlay** only when product requirements demand minute-level breaking-event suggestions.

---

## Snapshot Rollout Strategies

| Strategy | Memory Overhead | Rollback Speed | Downtime / Lock Contention | When It Loses |
|---|---|---|---|---|
| **In-Place Trie Mutation** | `1×` | Hard (requires reverse log) | Read/write lock contention degrades P99 latency | Loses under high read QPS (`12K–100K QPS`) where even brief write locks cause tail-latency spikes. |
| **Versioned Snapshot Swap (Double Buffering)** *(Recommended)* | `2×` briefly during load/swap | Instant (`O(1)` pointer flip back to `v(N-1)`) | Zero downtime, lock-free reads | Loses when hosts are already memory-bound near `> 60%` RAM and cannot spare temporary `2×` headroom (in which case Blue-Green clusters are safer). |
| **Blue-Green Fleet Swap** | `2×` fleet capacity during rollout | Fast (LB traffic shift) | Zero contention on active fleet | Loses on infrastructure cost if you refresh snapshots hourly and spin up an entire duplicate cluster each time. |

---

## Evolution Comparison (`v1` → `v2` → `v3` in This Pack)

| Feature | `v1-basic` | `v2-scaled` | `v3-distributed` |
|---|---|---|---|
| **Strategy** | In-memory Trie with DFS on read | Trie with `top_k` (`k=5`) cached at nodes | Sharded Trie across nodes (`ShardedTrieManager`) |
| **Read complexity** | `O(p + m)` (subtree DFS, alphabetical) | `O(p)` (pre-sorted by `(-frequency, word)`) | `O(p)` single-shard lookup |
| **Build / update process** | Online insert | Online insert with `0.9` decay | Offline `build_snapshot` + atomic `swap_snapshot` |
| **Target scale** | Small (`< 10K` users, prototype) | Medium (`~1M` users, single host) | Large (`10M–100M+` users, `100K QPS` headroom) |

---

*See [DESIGN](./DESIGN.md) for the core architecture and [STRONG-ANSWER](./STRONG-ANSWER.md) for how to justify these choices live in an interview.*
