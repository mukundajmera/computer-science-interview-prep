# Strong Answer: Typeahead Autocomplete

A worked, interview-order model answer for a 45-minute Typeahead Autocomplete system design interview, showing all arithmetic, core data structures, deep dives, failure handling, and trade-offs.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

**Opening anchor (say this first):** *"I will optimize the keystroke read path to stay under 50 ms end-to-end by serving pre-computed top-5 suggestions from a sharded, in-memory Trie, while decoupling all frequency tracking, decay, and safety rebuilds into an asynchronous offline snapshot-swap pipeline."*

---

## 1. Clarify (0–5 min)

### Clarifying Questions
1. "How many suggestions do we return per keystroke—is `k = 5` the target?"
2. "What is our end-to-end read latency SLA—`< 50 ms`?"
3. "Can the client debounce keystrokes (`50–100 ms`) and cancel stale in-flight requests?"
4. "Is eventual consistency (hourly/daily snapshot rebuilds) acceptable for ranking, or do we need minute-level trending terms?"
5. "Do we need locale-specific suggestions, user personalization, typo tolerance, or immediate safety takedowns?"

### Confirmed Scope
- **Functional**: Return top-5 suggestions for a prefix (`FR1`), ranked by decayed popularity (`FR2`), with asynchronous search-frequency tracking (`FR3`), locale normalization, and safety blocklisting.
- **Non-Functional**: `99.99%` availability (stale suggestions beat errors), `< 50 ms` read latency, async/eventual writes, `100K QPS` design headroom.
- **Out of Scope**: Full-text search execution, ad-auction suggestions, and synchronous LLM query rewriting.

---

## 2. Estimate (5–10 min)

All numbers below are labeled scenario assumptions aligned with [DESIGN.md](./DESIGN.md).

### Traffic & Keystroke Amplification

```text
Inputs (assumptions):
- DAU                        = 10,000,000 users
- Searches / user / day      = 10
- Keystrokes / search        = 5  (keystroke amplification after client debouncing)

Derived traffic:
- Requests / user / day      = 10 × 5 = 50
- Daily autocomplete reads   = 10,000,000 × 50 = 500,000,000 req/day
- Average read QPS           = 500,000,000 / 86,400 = 5,787 ≈ 6,000 QPS
- Peak read QPS (2× burst)   = 6,000 × 2 = 12,000 QPS
- Target headroom            = 100,000 QPS (handles viral spikes & ~10× growth)

Completed-search writes (for analytics log):
- Daily completed searches   = 10,000,000 × 10 = 100,000,000 / day
- Average write QPS          = 100,000,000 / 86,400 ≈ 1,157 ≈ 1,200 writes/sec
- Read : Write ratio         = 5 : 1 (keystroke reads vs completed search writes)
```

### Bandwidth

```text
- Avg response payload (5 suggestions × ~25 B + JSON framing) ≈ 250 bytes
- Average egress  = 6,000 QPS × 250 B  = 1.5 MB/s
- Peak egress     = 12,000 QPS × 250 B = 3.0 MB/s
- At 100K QPS     = 100,000 × 250 B    = 25 MB/s (easily handled by edge/LB)
```

### Per-Keystroke Latency Budget (`< 50 ms`)

```text
- Network + TLS (keep-alive HTTP/2) : ~20 ms round-trip
- Edge / Load Balancer routing      : ~4 ms
- API Server → Trie Shard lookup    : ~4 ms  (in-memory O(p), p ≤ 50)
- Blocklist + Personalization merge : ~4 ms  (in-memory filter + parallel user KV)
- Serialization + safety margin     : ~10 ms
- Total P99                         : ~42 ms (< 50 ms target)
```

### Memory & Top-K Storage Arithmetic

```text
Base Trie structure (from DESIGN.md):
- Vocabulary = 100M terms
- Core node overhead ≈ 50 bytes/char → ~5 GB for shared-prefix Trie nodes

Top-K per node (k = 5, assuming ~100M nodes):
- Naive (storing 5 full 20-byte strings on every node):
    100M × 5 × 20 B = 10 GB raw chars + string object headers → ~25–30 GB
- Compacted (5 × 4-byte integer term IDs per node + 1 flat term table):
    Top-k ID arrays : 100M × 5 × 4 B = 2.0 GB
    Term table      : 100M × 20 B    = 2.0 GB
    Base Trie       :                = 5.0 GB
    Compacted total :                ≈ 9.0 GB per full replica
- Double-buffered snapshot swap RAM (2× during load/swap): ~18 GB
```

**Design decision forced by the math:** `< 50 ms` rules out SQL `LIKE 'prefix%'` and subtree DFS. Compacting top-k into `4-byte` term IDs keeps a full replica at `~9 GB` (`~18 GB` during swap), and prefix sharding + edge caching let us scale cleanly to `100K QPS` and multi-locale vocabularies.

---

## 3. API (10–13 min)

### Autocomplete Read Endpoint

```http
GET /api/v1/autocomplete?prefix=app&limit=5&locale=en-US
X-Client-Seq: 14
```

**Response (`200 OK`):**
```json
{
  "prefix": "app",
  "snapshotVersion": "2026-11-28T00:00Z",
  "suggestions": [
    {"text": "apple", "score": 9820, "source": "global"},
    {"text": "apple store", "score": 8410, "source": "global"},
    {"text": "app store", "score": 7105, "source": "global"},
    {"text": "application form", "score": 4930, "source": "global"},
    {"text": "appointment", "score": 4120, "source": "global"}
  ]
}
```

- **Errors**: `400` (prefix length > 50 or invalid UTF-8), `429` (per-IP/session rate limit exceeded), `503` (degraded; client falls back to local prefix cache or renders empty dropdown without blocking input).
- **Client-side controls**: Debounce `50–100 ms`, cancel prior in-flight requests (`AbortController`), cache recent prefixes in browser memory for instant backspace, and discard any response whose `X-Client-Seq` is older than the latest keystroke.

### Async Telemetry Write Path
- When the user submits a search or clicks a suggestion, the Search API emits `(normalized_query, locale, user_id, clicked_suggestion, timestamp)` asynchronously to **Analytics Kafka**—never blocking the user's search or autocomplete response.

---

## 4. Data Model (13–16 min)

- **Serving `TrieNode` (in-memory)**:
  - `char`: 1-byte ASCII / compact UTF-8 codepoint
  - `children`: sorted array or compact radix edges (lower pointer overhead than hash maps)
  - `top_k`: fixed array of up to 5 `uint32` `term_id`s (pre-sorted by decayed score desc, text asc)
- **Serving Term Dictionary**: Contiguous byte buffer + offset array mapping `term_id → string` (eliminates duplicate string storage across ancestor nodes).
- **Offline Frequency Table (Distributed KV / Columnar Store)**:
  - Key: `(locale, normalized_query)`
  - Columns: `decayed_score (float64)`, `raw_count_24h (int64)`, `ctr (float32)`, `last_seen_ts (int64)`, `status (ACTIVE | BLOCKED)`
- **Versioned Snapshot Artifact (Object Store)**:
  - Immutable binary blob per `(locale, shard_id, version_id)` with SHA-256 checksum and metadata manifest.
- **Real-Time Blocklist Overlay (Config Store / In-Memory Set)**:
  - Exact terms and regex/prefix deny rules pushed to all API servers within seconds for emergency safety suppression.

---

## 5. Core Design (16–24 min)

```text
READ PATH (< 50 ms)
Client (debounce 50-100ms + local prefix cache)
  → CDN / Edge Cache (hot 1-2 char global prefixes, short TTL)
  → L7 Load Balancer (HTTP/2 keep-alive, rate limit)
  → Stateless Autocomplete API Service
       ├──(1) Normalize prefix (lowercase, trim, collapse spaces, cap 50 chars)
       ├──(2) Route to Sharded In-Memory Trie (single-hop O(p) lookup)
       ├──(3) Optional parallel lookup: User Recent History (Redis, 5 ms timeout)
       └──(4) Apply Real-Time Blocklist Overlay → merge & dedupe top-5 → return JSON

WRITE / AGGREGATION PATH (Async, Eventual)
Search API → Analytics Kafka (partitioned by normalized_query hash)
  → Flink / Spark Aggregator (tumbling windows, 0.9/day decay, PII & blocklist filter)
  → Distributed KV Frequency Store
  → Offline Trie Builder (computes top-k per node, compiles compact binary per shard)
  → Object Store (versioned immutable snapshot)
  → Sharded Trie Fleet (pulls new version → validates → atomic pointer swap)
```

---

## 6. Deep Dives (24–36 min)

### 6a. Top-K per Node & Memory Optimization
- Traversing a subtree on `"a"` could inspect millions of nodes (`O(p + m log k)`), blowing the `< 50 ms` budget. Pre-computing `top_k` at build time drops lookup to `O(p)` (at most 50 pointer hops).
- Memory optimizations: (1) store `4-byte` `term_id`s instead of strings; (2) compress single-child chains with a **Radix/Patricia Trie** or **FST**; (3) prune queries below a minimum frequency threshold (e.g., `< 5` searches/week) and cap prefix depth at `50` characters.

### 6b. Prefix Sharding & Hot Short Prefixes
- Naive first-letter sharding (`a-i`, `j-r`, `s-z` as in `v3-distributed`) creates severe skew because `'s'`, `'c'`, `'a'`, and `'t'` carry far more vocabulary and QPS than `'x'` or `'z'`.
- **Production sharding**:
  1. **Hot 1–2 char prefixes**: Replicate the top 2 levels (`~26 + 676 = 702` prefixes per locale, `< 100 KB`) directly into **CDN edge caches** and **API-server local memory**. With an assumed 5 keystrokes per query, the first 2 characters represent `2/5 = 40%` of keystroke QPS absorbed before touching a Trie shard.
  2. **Deeper prefixes (`len ≥ 3`)**: Use a **prefix-range shard map** tuned by historical query volume (e.g., split `sa–sh` and `si–sz` onto separate shards) or **consistent hashing on the normalized prefix** (valid because top-k is cached at every node, so lookup is an exact prefix match—no cross-shard scatter-gather needed).

### 6c. Offline Aggregation, Decay & Versioned Snapshot Swap
- **Exponential decay**: Each daily rollup updates `score_new = score_old × 0.9 + count_today`, matching [DESIGN.md](./DESIGN.md) and `trie_v2.py`. Old viral queries fade naturally (half-life `ln(0.5)/ln(0.9) ≈ 6.6 days`).
- **Batch vs Streaming freshness**: Run an hourly/daily Spark batch job for the full global snapshot, and optionally pair it with a lightweight Flink streaming heavy-hitter index (top 10K surging queries over a 5–15 min tumbling window) merged at read time for breaking news.
- **Zero-downtime versioned snapshot swap**:
  1. Shard downloads `snapshot_vN` from Object Store into standby memory (`snapshot_shards`).
  2. Verifies SHA-256 checksum, node count bounds, and runs golden-prefix canary queries (e.g., `"a"`, `"we"`, `"news"`).
  3. Performs an atomic pointer swap (`active_ref = next_ref`); in-flight readers finish safely on `old_ref` via epoch/RCU reclamation.
  4. Frees `old_ref` after a brief grace window (or swaps back instantly if error/empty-result rates spike).

### 6d. Ranking Signals, Personalization, Locale, Typo Tolerance, Safety & Cold Start
- **Ranking signals**: Offline score combines decayed query frequency, suggestion click-through rate (CTR), trending velocity, and locale weight.
- **Personalization & locale**: Build independent Trie snapshots per locale (`en-US`, `en-GB`, `hi-IN`). For logged-in users, fetch their last 20–50 searches from a fast KV cache (Redis) in parallel with a `5 ms` timeout; prefix-match locally and boost up to 2 personal hits into the top-5, deduplicating against global results.
- **Typo tolerance**: Keep the fast path exact. Only when exact prefix lookup returns `< 5` suggestions (and `len(prefix) ≥ 4`), consult a pre-built **common-misspelling map** or **edit-distance-1 deletion index (SymSpell)** to backfill remaining slots within the latency budget.
- **Blocklist & safety filtering**: Apply a strict profanity/PII/legal filter during offline build so unsafe terms never enter snapshots, **and** maintain an in-memory real-time deny-list pushed via config service in `< 10 seconds` to strip newly flagged terms at read time (over-fetch top-8 internally when filtering so 5 clean suggestions still remain).
- **Cold start**: For new locales or newly launched verticals with sparse query logs, seed the offline builder with curated catalog titles, popular entity names, and sibling-locale fallbacks weighted with a decaying prior until organic traffic takes over.

---

## 7. Failure Modes (36–41 min)

| Component | Failure Mode | Mitigation & Graceful Degradation |
|---|---|---|
| **Autocomplete API** | Instance crash or GC pause | Stateless behind L7 LB; ASG replaces unhealthy pods; hedged/fast-timeout calls. |
| **Trie Shard** | OOM during snapshot load | Enforce strict pre-load size budget (`≤ 45%` host RAM so `2×` swap fits); reject oversized snapshots before loading. |
| **Snapshot Build** | Corrupt artifact or empty trie | Checksum + golden-prefix canary gate blocks swap; fleet keeps serving `v(N-1)` indefinitely (`99.99%` availability). |
| **Hot Short Prefix** | Sudden viral spike on `"tr"` | Served from CDN edge + API local cache (top 2 levels replicated everywhere); per-IP rate limiting at gateway. |
| **Kafka / Builder** | Aggregation lag or outage | Read path is completely isolated; suggestions remain available with slight staleness until pipeline catches up. |
| **Personalization KV** | Redis timeout (`> 5 ms`) | Circuit breaker skips personal merge and returns pure global top-5 so P99 stays `< 50 ms`. |
| **Safety Incident** | Offensive term suddenly trends | Push term to real-time blocklist overlay (propagates in seconds); offline rebuild permanently purges it next cycle. |

---

## 8. Trade-offs & Wrap-up (41–45 min)

| Decision | Chosen Option | Alternative | Trade-off Accepted |
|---|---|---|---|
| **Trie updates** | Offline versioned snapshot swap | Synchronous real-time updates | Accepts hourly/daily lag for base rankings to eliminate write locks and protect `< 50 ms` P99. |
| **Top-k lookup** | Pre-computed `top_k` IDs per node | Dynamic subtree DFS | Trades extra RAM (`+4 GB` compacted) for `O(p)` deterministic reads. |
| **Hot prefixes** | Replicate 1–2 char prefixes at edge + API | Route all prefixes to Trie shards | Slight staleness (short CDN TTL) in exchange for eliminating hot-shard collapse. |
| **Typo tolerance** | Fallback only when exact `< 5` results | Always run fuzzy search | Keeps the vast majority of correctly spelled keystrokes on the ultra-fast exact path; accepts minor extra latency only on misses. |
| **Personalization** | Parallel KV lookup with `5 ms` timeout | Per-user tries | Keeps memory bounded; gracefully degrades to global suggestions under load. |

**Closing summary (60 seconds):** *"We designed a Typeahead Autocomplete service for 10M DAU (~12K baseline peak QPS, architected to 100K QPS) under a strict `< 50 ms` per-keystroke latency budget. Client debouncing and edge/local caching absorb short-prefix amplification, while a prefix-sharded in-memory Trie with compacted `4-byte` top-5 term IDs guarantees `O(p)` lookups. All frequency logging, `0.9/day` exponential decay, and safety filtering run asynchronously via Kafka and an offline builder that publishes versioned snapshots for lock-free atomic swaps, backed by a real-time blocklist overlay for urgent takedowns."*
