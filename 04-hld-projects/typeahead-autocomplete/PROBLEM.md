# Problem Statement: Typeahead Autocomplete

> **See also:** [Search Autocomplete](../search-autocomplete/PROBLEM.md) - both tackle prefix suggestions as the user types; this project emphasizes scalability of the typeahead pipeline, while the sibling frames requirements around top-k real-time retrieval.

## Problem Statement

Design a low-latency, horizontally scalable typeahead autocomplete system that serves ranked top-5 prefix suggestions on every keystroke within a strict `< 50 ms` read budget.

> **Related docs:** [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Core User Value & Scope

Provide fast, relevant search suggestions as users type in a search box, improving search experience and reducing typing effort. Unlike full-text document search, a typeahead system fires on every character (or debounced pause) and must return a short ranked list of candidate queries before the user types the next letter.

### Functional Requirements

1. **Top-5 prefix suggestions (`FR1`)**: Given a user-typed prefix, return up to `k = 5` matching autocomplete suggestions.
2. **Popularity-based ranking (`FR2`)**: Rank suggestions by historical popularity/frequency, decayed over time so recent trends overtake stale queries.
3. **Frequency tracking (`FR3`)**: Asynchronously record completed searches and suggestion selections to update term frequencies without slowing down the read path.
4. **Locale and safety hygiene**: Support case-insensitive normalization, locale-scoped vocabularies, and blocklist/profanity filtering so unsafe suggestions never appear.
5. **Cold-start and typo resilience**: Return sensible suggestions for new locales/domains with sparse logs and gracefully handle minor single-character typos when exact prefix matches fall short.

### Non-Functional Requirements

| Requirement | Target | Design Implication |
|---|---|---|
| **Availability** | `99.99%` | Stale suggestions are preferable to errors or blocking the search box; serve last known good snapshot on pipeline failure. |
| **Read latency** | `< 50 ms` end-to-end | Rules out disk-backed DB scans (`LIKE 'prefix%'`) and dynamic subtree DFS; forces in-memory prefix lookup with pre-computed top-k. |
| **Write latency** | Async (eventual consistency) | Completed queries log to Kafka; frequency updates reach the serving fleet via offline snapshot builds rather than synchronous writes. |
| **Throughput** | `~12,000` peak QPS baseline; `100K QPS` design headroom | Requires stateless API scaling, edge/serving caching for hot short prefixes, and prefix-sharded in-memory tries. |
| **Memory efficiency** | Bounded RAM per node | Must avoid storing raw duplicate strings at every trie node and budget `2×` memory during zero-downtime snapshot swaps. |

### Explicit Out of Scope

- Full-text document retrieval, inverted-index scoring (BM25), and search results page rendering (see [Search Systems](../../03-hld-concepts/search-systems/THEORY.md)).
- Sponsored/ad-auction suggestion bidding and billing pipelines.
- Deep multi-hop semantic/LLM query rewriting on the synchronous keystroke path.
- User authentication, account lifecycle, and full search-history management UI.
- Complex multi-sentence grammar correction (only lightweight single-edit typo tolerance is in scope).

---

## Scale Assumptions (Labeled Scenario Inputs)

All figures below are scenario assumptions consistent with [DESIGN.md](./DESIGN.md):

| Metric | Assumed Value | Derivation / Notes |
|---|---|---|
| **DAU** | `10M` users | Scenario input |
| **Searches per user per day** | `10` searches | Scenario input |
| **Keystroke amplification** | `5` requests per search | Average typed prefix requests per query (after client debouncing) |
| **Requests per user per day** | `50` requests | `10 searches × 5 keystrokes` |
| **Daily autocomplete requests** | `500M` requests/day | `10M DAU × 50 requests/user/day` |
| **Average read QPS** | `~6,000 QPS` | `500M / 86,400 ≈ 5,787 QPS` |
| **Peak read QPS (baseline)** | `~12,000 QPS` | `~6,000 × 2` diurnal peak multiplier |
| **Target throughput headroom** | `100K QPS` | Architecture headroom for regional bursts and ~10× traffic growth |
| **Vocabulary size** | `100M` distinct terms | Scenario input |
| **Base trie node storage** | `~50 bytes` per char (`~5 GB` base trie) | Core character-node structure before top-k payload overhead |
| **Daily frequency decay** | `0.9 / day` | Prevents old popular queries from permanently dominating top-5 |

---

## Clarifying Questions to Ask in an Interview

Ask 4–6 targeted questions in the first 3–5 minutes to bound the problem before drawing boxes:

1. **Keystroke behavior & debouncing**: Are requests fired on every raw keystroke, or can the client debounce (e.g., `50–100 ms`) and cancel stale in-flight requests?
2. **Freshness SLA**: Is hourly or daily eventual consistency acceptable for new trends, or must breaking events surface within minutes?
3. **Personalization & locale**: Are suggestions purely global by frequency, or should we scope by language/locale and blend in the user's recent searches?
4. **Match semantics**: Is strict prefix matching enough, or do we need single-character typo tolerance and middle-of-phrase matching?
5. **Safety & compliance**: How quickly must a newly banned or sensitive query be suppressed—can it wait for the next snapshot build, or do we need an emergency real-time blocklist?
6. **Vocabulary & cold start**: Are we bootstrapping from existing query logs, or must we seed suggestions from a product/content catalog for new markets?

---

## High-Level Design Outline

- **Serving (Read) Path**: `Client (debounce + local cache) → CDN/Edge Cache (hot 1–2 char prefixes) → Load Balancer → Autocomplete API Service → Sharded In-Memory Trie Fleet (pre-computed top-5 per node + real-time blocklist overlay)`.
- **Aggregation (Write) Path**: `Search API → Analytics Kafka → Flink/Spark Aggregator (tumbling windows + 0.9/day decay + offline safety filter) → Distributed KV / Object Store → Offline Trie Builder → Versioned Snapshot Swap`.
- **Core API**: `GET /api/v1/autocomplete?prefix={str}&limit=5&locale={code}`

---

## Related Links

- [DESIGN](./DESIGN.md) — Core architecture, Mermaid diagrams, and scaling notes
- [APPROACH](./APPROACH.md) — Time-boxed 45-minute interview walk-through
- [STRONG-ANSWER](./STRONG-ANSWER.md) — Worked end-to-end answer with arithmetic
- [COMPARISON](./COMPARISON.md) — Index, pipeline, and sibling pack comparison (including [search-autocomplete](../search-autocomplete/))
- [PITFALLS](./PITFALLS.md) — Common mistakes and pre-flight checklist
- [RUBRIC](./RUBRIC.md) — Scoring rubric with red and green flags
- [FOLLOW-UPS](./FOLLOW-UPS.md) — Mid, Senior, and Staff follow-up questions
- [Search Systems Concept](../../03-hld-concepts/search-systems/THEORY.md) · [Caching](../../03-hld-concepts/caching/) · [Consistent Hashing](../../03-hld-concepts/consistent-hashing/) · [Kafka](../../03-hld-concepts/kafka/)
