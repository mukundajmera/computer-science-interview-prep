# Approach: Typeahead Autocomplete

A time-boxed, step-by-step walk-through for structuring a 45-minute Typeahead Autocomplete system design interview, from initial scoping to distributed sharding and zero-downtime snapshot swaps.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Interview Time Plan (45 Minutes)

| Phase | Time Box | Primary Goal |
|---|---|---|
| **1. Requirements & Scope** | `0–5 min` | Lock down `k=5`, `< 50 ms` read budget, async freshness, and out-of-scope boundaries. |
| **2. Estimation & Latency Budget** | `5–10 min` | Quantify keystroke amplification, QPS, per-keystroke latency budget, and Trie RAM cost. |
| **3. API & Data Model** | `10–16 min` | Define `GET /api/v1/autocomplete`, client debouncing, `TrieNode`, and string-ID storage. |
| **4. High-Level Architecture** | `16–24 min` | Separate the ultra-fast read path from the offline Kafka → Builder → Snapshot Swap write path. |
| **5. Deep Dives** | `24–36 min` | Tackle top-k memory cost, hot short-prefix sharding, versioned snapshot swap, decay, safety, typos, and personalization. |
| **6. Failure Modes & Evolution** | `36–41 min` | Walk through failure traces and the `v1 → v2 → v3` scaling trajectory. |
| **7. Trade-offs & Wrap-up** | `41–45 min` | Summarize key decisions, revisit triggers, and open questions cleanly. |

---

## Phase 1: Requirements & Scope (0–5 min)

Start by anchoring on the product constraint that makes typeahead distinct from regular search: **keystroke-rate reads with a `< 50 ms` budget**.

1. **Confirm functional scope**:
   - Return top `k = 5` suggestions matching a prefix (`FR1`).
   - Rank by decayed historical frequency (`FR2`) and track completed queries asynchronously (`FR3`).
   - Clarify whether locale scoping, typo tolerance, personalization, and safety blocklisting are required now or as extensions.
2. **State non-functional targets explicitly**:
   - **Availability**: `99.99%` — stale results beat empty boxes or timeouts.
   - **Read latency**: `< 50 ms` end-to-end per keystroke.
   - **Write consistency**: Eventual — searches do not mutate serving tries inline.
   - **Throughput**: `~12K` peak baseline QPS, designed with headroom for `100K QPS`.
3. **Draw the out-of-scope line**: Exclude full document search, ad auctions, and deep semantic LLM rewrites so you do not burn time on unrelated systems.

---

## Phase 2: Back-of-the-Envelope Estimation (5–10 min)

Only compute numbers that force an architectural choice, and state every assumption aloud.

### 1. Keystroke Amplification & QPS

```text
Assumptions:
- DAU = 10M users
- Searches/user/day = 10
- Keystroke amplification = 5 requests per search (after client debouncing)

Math:
- Requests/user/day = 10 × 5 = 50
- Daily requests    = 10M × 50 = 500M requests/day
- Average QPS       = 500M / 86,400 ≈ 5,787 ≈ 6,000 QPS
- Peak QPS (2×)     = ~12,000 QPS
- Design headroom   = 100,000 QPS (handles regional bursts and ~10× growth)
```

*Why keystroke amplification matters*: Without client debouncing, a 15-character query triggers 15 RPCs instead of 5 (3× higher backend QPS). Debouncing (`50–100 ms`) plus browser-side prefix caching directly cuts backend load.

### 2. Per-Keystroke Latency Budget (`< 50 ms` Total)

Break the `< 50 ms` budget down so the interviewer sees why disk I/O and DFS are impossible:

| Hop | Target Budget | Notes |
|---|---|---|
| Client → Edge/CDN (request leg) | `10–15 ms` | Reuse HTTP/2 or HTTP/3 keep-alive connections (assumed regional RTT `20–30 ms`) |
| Edge/LB → API Service | `3–4 ms` | Regional PoP / L7 routing |
| API → Sharded Trie Lookup | `2–4 ms` | Single in-memory `O(p)` traversal (prefix capped at `p ≤ 50`) |
| Blocklist + Personalization Merge | `2–4 ms` | In-memory hash/trie filter + parallel user-history fetch |
| Serialization + Return leg | `10–15 ms` | Tiny JSON payload (`~200–400 bytes` for 5 suggestions) |
| **Total P99 Budget** | **`27–42 ms (< 50 ms)`** | Leaves zero room for disk seeks or cross-shard scatter-gather |

### 3. Memory & Top-K Storage Sizing

```text
Base Trie (from DESIGN.md):
- Vocabulary = 100M words/queries
- Base node storage ≈ 50 bytes/char → ~5 GB for shared-prefix core trie

Top-K Cache Overhead (naive vs compacted):
- Assume ~100M trie nodes and k = 5 suggestions per node
- Naive (storing 5 full 20-byte strings per node):
    100M × 5 × 20 B = 10 GB (just raw strings) + pointer/object overhead → 20–30+ GB
- Compacted (storing 5 × 4-byte term IDs per node + 1 flat term dictionary):
    Term IDs: 100M × 5 × 4 B = 2 GB
    Term dictionary: 100M × 20 B = 2 GB
    Total compacted Trie ≈ 5 GB + 2 GB + 2 GB = ~9 GB
- Double-buffered snapshot swap headroom: 2× working set ≈ 18 GB per full replica
```

*Decision forced by the math*: A `~9–18 GB` single-locale trie fits in RAM on one high-memory host, **but** multi-locale vocabularies, growth to `100K QPS`, and `2×` snapshot swap headroom justify sharding by prefix across a serving fleet.

---

## Phase 3: API Contract & Data Model (10–16 min)

### 1. Read & Telemetry Endpoints

- **Read**: `GET /api/v1/autocomplete?prefix=app&limit=5&locale=en-US`
  - Returns `200 OK` with `prefix`, `version` (snapshot ID), and ranked `suggestions` array (`text`, `score`, `type`).
  - Client sends an `AbortController` signal to cancel superseded requests and includes a monotonic client sequence number so out-of-order responses never overwrite newer keystrokes.
- **Write (Async Telemetry)**: Completed searches hit `Search API` (or `POST /api/v1/autocomplete/events` on suggestion click), which emits an asynchronous event `(normalized_query, locale, user_id, timestamp)` to Kafka.

### 2. Core Data Structures

- **In-Memory `TrieNode`**: `char`, compact child map/array, and `top_k: list[term_id]` (sorted by decayed score descending, tie-broken lexicographically).
- **Term Dictionary**: Contiguous array mapping `term_id → UTF-8 query string` so popular phrases are stored once, not duplicated across hundreds of ancestor nodes.
- **Offline Frequency Store**: Distributed Key-Value / columnar store holding `(locale, query, decayed_score, raw_count, last_updated)` backed by Object Storage for versioned immutable Trie snapshots (`snapshot_v{timestamp}.bin`).

---

## Phase 4: High-Level Architecture (16–24 min)

Draw two cleanly decoupled planes:

1. **Read Plane (Synchronous, `< 50 ms`)**:
   - `Client (debounce + local cache)` → `CDN / Edge Cache` (caches ultra-hot 1–2 char prefixes for global queries) → `Load Balancer` → `Autocomplete API Service` → `Sharded Trie Cache`.
   - The API Service normalizes the prefix (lowercase, trim, collapse spaces), routes to the responsible shard (single hop, no scatter-gather), applies the real-time blocklist overlay, optionally blends user-recent history, and returns top-5.
2. **Write & Build Plane (Asynchronous, Eventual)**:
   - `Search API` → `Analytics Kafka` → `Flink/Spark Aggregator` (aggregates tumbling windows, applies `0.9/day` exponential decay, removes blocklisted/PII queries, enforces minimum frequency thresholds) → `Offline Trie Builder` → `Object Store (versioned snapshot)` → `Sharded Trie Cache` pulls and atomically swaps pointers.

---

## Phase 5: Deep Dives (24–36 min)

Pick 2–3 deep dives based on interviewer cues, and be ready to touch the rest briefly:

1. **Top-K per Node & Memory Compaction**: Explain why standard DFS is `O(p + m log k)` and fails `< 50 ms` on short prefixes like `"a"`, while pre-computed top-k per node is `O(p)`. Show how storing `4-byte` term IDs and pruning nodes below a frequency threshold or beyond `max_prefix_len = 50` prevents OOM.
2. **Prefix Sharding & Hot Short Prefixes**: Single-letter sharding (`a`–`z`) is severely skewed (`s`, `c`, `a` get far more traffic and keys than `x`, `z`). Mitigate with multi-character range splits (`sa`–`sh`, `si`–`sz`) or consistent hashing on normalized prefix, plus **replicating 1–2 character prefixes** onto edge/CDN and API-local caches so hot prefixes never overload a shard.
3. **Versioned Snapshot Swap (Zero-Downtime Updates)**: Each shard holds an `active_snapshot` pointer and builds/loads `next_snapshot` off the read path (matching `active_shards` / `snapshot_shards` in `v3-distributed`). After checksum and canary sanity checks pass, perform an atomic reference swap (`O(1)` lock-free pointer flip). Keep the previous snapshot warm briefly for instant rollback.
4. **Offline Aggregation, Decay & Freshness**: Explain daily exponential decay (`new_score = old_score × 0.9 + today_count`) from [DESIGN.md](./DESIGN.md). Discuss batch (simple, hourly/daily) vs streaming (Flink heavy-hitter trending overlay merged at read time for minute-level breaking news).
5. **Ranking Signals, Personalization, Locale, Typos, Safety & Cold Start**:
   - **Ranking**: Blend decayed frequency, click-through rate (CTR), trending velocity, and locale affinity.
   - **Locale & Personalization**: Partition tries by locale (`en-US`, `hi-IN`, `de-DE`); keep a small per-user recent-queries list in Redis/local storage and merge at read time (boost personal matches to slots 1–2).
   - **Typo Tolerance**: Trigger fuzzy fallback (edit distance 1 via SymSpell/deletion index or common-misspelling rewrite map) only when exact prefix lookup returns `< 5` results, keeping the common path `O(p)`.
   - **Blocklist & Safety**: Two-tier defense — strip banned terms during offline build **and** enforce an in-memory real-time blocklist overlay (pushed via config bus in seconds) so emergency takedowns do not wait for the next snapshot.
   - **Cold Start**: Seed new locales or domains from curated catalog titles, editorial queries, or sibling-locale fallbacks with smoothing weights until organic query logs surpass the minimum threshold.

---

## Phase 6: Failure Modes & `v1 → v2 → v3` Evolution (36–41 min)

Tie the architecture to the progressive code track in this folder:

- **`v1-basic` (`trie_v1.py`, `Trie.java`)**: Single-node in-memory Trie with DFS on read; alphabetical ordering, no frequency tracking. Good for `< 10K` users and proving prefix mechanics.
- **`v2-scaled` (`trie_v2.py`, `Trie.java`)**: Adds node-level `top_k` caching (`k = 5`) sorted by `(-frequency, word)` and exponential `decay(factor=0.9)`. Handles single-region medium scale (`~1M` users) with `O(p)` reads.
- **`v3-distributed` (`trie_v3.py`, `ShardedTrieManager.java`)**: Introduces `ShardedTrieManager` with prefix routing and double-buffered `active_shards` / `snapshot_shards` (`build_snapshot` + `swap_snapshot`) for zero-downtime offline builds. Scales to `100M+` users and `100K QPS` when paired with dynamic prefix splitting, edge caching, and multi-region replicas.

Cover key failure modes: API node crash (stateless ASG replacement), Trie shard OOM (strict memory caps + snapshot size gate before load), corrupt snapshot (checksum + golden-prefix canary gate + instant pointer rollback), and Kafka/builder lag (keep serving last valid snapshot; `99.99%` availability preserved).

---

## Phase 7: Trade-offs & Wrap-up (41–45 min)

Close in 60–90 seconds by restating:
1. **Core driver**: `< 50 ms` keystroke latency at `12K` peak / `100K` headroom QPS.
2. **Core architecture**: Client debouncing + edge caching for short prefixes + sharded in-memory Trie with compacted top-5 node caches + Kafka/Flink offline snapshot swap.
3. **Intentional trade-off**: Chose eventual consistency (offline snapshot swap with `0.9/day` decay) over synchronous trie writes to eliminate lock contention and protect P99 latency; added a lightweight real-time blocklist overlay and optional trending overlay where freshness truly matters.
4. **Next scale step**: Multi-region active-active read replicas and locale-partitioned shards with dynamic hot-prefix splitting.
