# Pitfalls: Typeahead Autocomplete

Twelve common mistakes candidates make in a Typeahead Autocomplete system design interview, why each breaks down at scale, and what stronger designs do instead.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## 1. Storing Full Strings in Every Node's Top-K List (Memory Exhaustion)

- **Pitfall**: Caching the full text of the top-5 query strings inside every `TrieNode` across a `100M`-term vocabulary.
- **Why it hurts**: A popular 20-byte phrase gets duplicated across every ancestor node along its prefix path, inflating RAM from `~5 GB` base trie storage to `25–30+ GB` (and `50–60+ GB` during a `2×` snapshot swap), triggering OOM crashes.
- **Better**: Store `4-byte` integer `term_id`s in each node's `top_k` array (`100M × 5 × 4 B = ~2 GB`) and resolve them through a single contiguous term dictionary (`~2 GB`), keeping the compacted Trie near `~9 GB`.

## 2. Sharding Blindly by First Character (Hot Partitions)

- **Pitfall**: Partitioning the Trie into fixed alphabetical buckets (`a`–`z` or `a-i`, `j-r`, `s-z`) without accounting for character skew and short-prefix traffic.
- **Why it hurts**: Letters such as `'s'`, `'c'`, `'a'`, and `'t'` hold vastly more queries and receive orders of magnitude more QPS than `'x'` or `'z'`, causing hot shards to saturate CPU while cold shards sit idle.
- **Better**: Replicate the top 1–2 character prefixes into CDN edge caches and API-local memory, and partition deeper prefixes using volume-balanced multi-character prefix ranges (e.g., `sa–sh`, `si–sz`) or consistent hashing on the normalized prefix.

## 3. Updating the Serving Trie Synchronously on Every Search (Write Contention)

- **Pitfall**: Mutating node frequencies and resorting `top_k` lists inline on the serving Trie whenever a user completes a search.
- **Why it hurts**: Write locks stall concurrent readers, cause heap fragmentation and GC pauses, and break the `< 50 ms` read SLA under `12K–100K QPS` traffic.
- **Better**: Emit completed searches asynchronously to Kafka, aggregate counts offline (with `0.9/day` decay), build immutable versioned snapshots, and swap them atomically onto the serving fleet.

## 4. Using SQL `LIKE 'prefix%'` or Runtime Subtree DFS

- **Pitfall**: Backing autocomplete with a relational database prefix query or traversing the entire Trie subtree (`O(p + m log k)`) on every keystroke.
- **Why it hurts**: Short prefixes like `"a"` or `"th"` match millions of rows or trie nodes; scanning and sorting them on the hot path blows past `< 50 ms` even at modest QPS.
- **Better**: Pre-compute and store sorted top-5 `term_id`s at each Trie node during the offline build so every read is a deterministic `O(p)` lookup (`p ≤ 50`).

## 5. Ignoring Keystroke Amplification and Client-Side Mechanics

- **Pitfall**: Treating autocomplete as a backend-only problem and firing an uncanceled HTTP request on every raw keystroke.
- **Why it hurts**: Typing a 15-character query fires 15 requests instead of ~5 (3× unnecessary backend load), and out-of-order network responses can overwrite newer suggestions with stale results from an earlier keystroke.
- **Better**: Debounce client requests by `50–100 ms`, abort superseded in-flight requests (`AbortController`), cache recent prefixes in browser memory for instant backspace, and discard responses older than the latest client sequence number.

## 6. Omitting Frequency Decay (Stale Dominance)

- **Pitfall**: Accumulating raw all-time search counts forever without decaying older counts.
- **Why it hurts**: Historical mega-queries (e.g., past elections or discontinued products) accumulate insurmountable counts and permanently crowd out current trends.
- **Better**: Apply periodic exponential decay (e.g., multiplying historical scores by `0.9` every day so the half-life is `~6.6 days`) during offline aggregation, and optionally blend a small streaming heavy-hitter overlay for breaking events.

## 7. Swapping Snapshots Without `2×` RAM Headroom or Canary Validation

- **Pitfall**: Loading a newly built Trie snapshot onto a host already running at `80%` RAM, or blindly flipping the active pointer without validating the artifact.
- **Why it hurts**: Loading the second buffer triggers the OS OOM killer mid-swap, and a truncated or corrupt offline build can blank out autocomplete across the entire fleet simultaneously.
- **Better**: Cap active snapshot memory at `≤ 45%` of host RAM (reserving `2×` headroom for double buffering), verify SHA-256 checksums and golden-prefix canary queries before flipping the atomic pointer, and retain `v(N-1)` briefly for instant rollback.

## 8. Waiting for Offline Rebuilds for Safety and Blocklist Takedowns

- **Pitfall**: Filtering offensive, legally sensitive, or PII-leaking suggestions only inside the hourly or daily offline Trie builder.
- **Why it hurts**: When an unsafe or defamatory query suddenly goes viral, it remains live in autocomplete suggestions for hours until the next snapshot rollout finishes.
- **Better**: Enforce two-tier safety filtering—strip banned terms during offline build **and** apply an in-memory real-time blocklist overlay (pushed via config service in seconds) on the API read path, over-fetching top-8 internally so 5 clean suggestions still remain.

## 9. Running Fuzzy Typo Search on Every Keystroke

- **Pitfall**: Running edit-distance-1/2 fuzzy traversal across the Trie on every incoming request to provide typo tolerance.
- **Why it hurts**: Fuzzy branching multiplies CPU work by `10–50×` on short prefixes, spiking P99 latency well above `< 50 ms` and wasting compute on the large majority of prefixes that are spelled correctly.
- **Better**: Keep the fast path strictly exact (`O(p)`); trigger typo fallback (a pre-built common-misspelling map or SymSpell deletion index) only when exact prefix lookup returns fewer than `5` suggestions and `len(prefix) ≥ 4`.

## 10. Blocking the Read Path on Personalization Lookups

- **Pitfall**: Synchronously querying a remote user-history database before calling the Trie, or building a separate full Trie per user.
- **Why it hurts**: Per-user tries are infeasible in RAM at `10M` DAU, while a slow synchronous user-DB call turns a Redis/DB hiccup into a `< 50 ms` SLA breach for every keystroke.
- **Better**: Fetch the user's compact recent-queries list (last 20–50 searches) from a fast KV cache in parallel with the global Trie lookup under a strict `5 ms` timeout, and fail open to pure global suggestions if the cache times out.

## 11. Skipping Per-Keystroke Latency Budget Math

- **Pitfall**: Stating `< 50 ms` as a requirement without accounting for network RTT, TLS, routing, lookup, and serialization.
- **Why it hurts**: Candidates casually add three serial microservice hops or a cross-shard scatter-gather without realizing that network RTT alone consumes `~20–30 ms`, leaving under `10 ms` for backend execution.
- **Better**: Budget every millisecond explicitly (keep-alive HTTP/2, edge caching for hot prefixes, single-hop `O(p)` shard lookup in `2–5 ms`, parallel personalization) so every box in the diagram earns its latency cost.

## 12. Ignoring Cold Start and Locale Fragmentation

- **Pitfall**: Assuming a single English-only Trie populated by rich organic logs works for every new country, language, or product vertical.
- **Why it hurts**: New locales start with empty logs and return zero suggestions, while mixing languages into one Trie surfaces irrelevant foreign completions and breaks Unicode normalization.
- **Better**: Partition Tries by locale with proper Unicode/case normalization, and seed new locales from curated catalog titles, editorial terms, or sibling-locale fallbacks with decaying prior weights until organic logs accumulate.

---

## Quick checklist

- [ ] Did I derive QPS (`~6K` avg, `~12K` peak, `100K` headroom) from keystroke amplification (`10 searches × 5 keystrokes`)?
- [ ] Did I break down the `< 50 ms` per-keystroke latency budget across network, edge, API, and Trie lookup?
- [ ] Did I store compact `4-byte` term IDs (not full strings) in node-level `top_k` lists and budget `2×` RAM for snapshot swaps?
- [ ] Did I separate the synchronous read path from the asynchronous Kafka → Flink/Spark → Offline Builder write path?
- [ ] Did I address hot 1–2 character prefixes via CDN/API-local replication and balanced prefix sharding for deeper prefixes?
- [ ] Did I explain exponential frequency decay (`0.9/day`) and how breaking trends can be overlaid without locking the main Trie?
- [ ] Did I include checksum + golden-prefix canary validation and instant rollback in the versioned snapshot swap?
- [ ] Did I add a real-time blocklist overlay on top of offline safety filtering for urgent takedowns?
- [ ] Did I specify client-side debouncing (`50–100 ms`), request cancellation (`AbortController`), sequence-number guards, and browser prefix caching?
- [ ] Did I keep typo tolerance and personalization fail-open so neither can breach `< 50 ms` P99?
