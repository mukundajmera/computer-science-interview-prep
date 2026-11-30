# Rubric: Typeahead Autocomplete

A structured scoring rubric for evaluating Typeahead Autocomplete system design interviews across 7 weighted dimensions, with concrete 1/3/5 anchors, red flags, and green flags.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [PITFALLS](./PITFALLS.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## Scoring Table

| Dimension | Weight | 1 (Weak) | 3 (Acceptable) | 5 (Strong) |
|---|---|---|---|---|
| **1. Requirements & Scope** | `10%` | Jumps into drawing boxes without clarifying latency, `k`, freshness, or scope; treats typeahead like full-text search. | Clarifies top-5 suggestions, `< 50 ms` latency, eventual write consistency, and basic out-of-scope boundaries. | Quantifies FR/NFRs (`99.99%`, `< 50 ms`, `100K QPS` headroom), asks about debouncing, locale, personalization, typos, safety takedowns, and cold start, and cleanly scopes out full-text search. |
| **2. Estimation & Latency Budget** | `15%` | Skips math or gives hand-wavy numbers; ignores keystroke amplification and RAM sizing. | Derives `~6K` avg / `~12K` peak QPS from `10M DAU × 50 req/day` and estimates rough Trie memory (`~5 GB`). | Shows full arithmetic for keystroke amplification, bandwidth, `< 50 ms` hop-by-hop latency budget, compacted `4 B` term-ID top-k RAM (`~9 GB`), and `2×` snapshot swap headroom (`~18 GB`), tying every number to a design choice. |
| **3. API & Client Mechanics** | `10%` | Vague endpoint with no error codes; treats autocomplete as backend-only with no client optimization. | Defines `GET /api/v1/autocomplete?prefix=...` with JSON response and mentions client debouncing. | Defines versioned read API + async telemetry ingestion, error codes (`400`, `429`, `503` fail-open), `50–100 ms` debouncing, `AbortController` cancellation, sequence-number race guard, and browser prefix caching for backspace. |
| **4. Data Model & Trie Memory** | `15%` | Proposes relational `LIKE 'prefix%'` without realizing it cannot meet `< 50 ms`, or runs DFS on every keystroke. | Chooses an in-memory Trie with `top_k` cached at each node and mentions an offline frequency table. | Contrasts Trie vs FST/sorted-prefix vs inverted index; eliminates duplicate strings via `4-byte` `term_id`s + flat term dictionary; bounds prefix length (`≤ 50`) and minimum frequency threshold; models versioned snapshot manifests and blocklist overlay. |
| **5. High-Level Architecture** | `15%` | Single monolithic diagram or mixes synchronous frequency writes into the read path. | Separates read path (`LB → API → Trie`) from async write path (`Kafka → Batch Builder → Trie`). | Designs a crisp two-plane architecture: client/CDN/API-local cache for hot 1–2 char prefixes → single-hop sharded in-memory Trie (read), plus Kafka → Flink/Spark with `0.9/day` decay → Object Store → atomic snapshot swap (write). |
| **6. Deep Dives (Scale, Freshness & Relevance)** | `25%` | Hand-waves sharding ("just shard by first letter") and updates ("rebuild at night") with no detail on hot keys, swaps, or safety. | Explains prefix sharding skew, offline snapshot swaps, and daily decay (`0.9/day`) at a solid conceptual level. | Solves hot short prefixes (edge + local replication + multi-char splits / consistent hashing), details zero-downtime double-buffered swaps (checksum + canary + RCU rollback), hybrid batch + streaming trending overlay, fail-open typo fallback, locale/personalization merge, cold-start seeding, and two-tier real-time safety blocklisting. |
| **7. Failure Modes & Trade-offs** | `10%` | Cannot name failure modes or defend choices; presents tools as dogma without trade-offs. | Covers basic node crashes, stale-over-error availability, and offline vs online update trade-offs. | Walks through shard OOM, corrupt snapshot rejection, Kafka lag, personalization timeout, and safety incidents; articulates explicit trade-offs with clear revisit triggers and `v1 → v2 → v3` evolution. |

---

## Red Flags

Immediate warning signs that typically cap an interview at **Lean No Hire** or **No Hire**:

- **Naive SQL `LIKE 'prefix%'` at scale**: Proposes querying a relational database on every keystroke without recognizing why disk I/O and sorting millions of matching rows breach `< 50 ms`.
- **Synchronous Trie mutations on the read path**: Updates frequencies and resorts `top_k` lists inline during search traffic, ignoring write-lock contention and tail-latency collapse.
- **Unbounded runtime DFS**: Traverses the entire subtree on `"a"` or `"s"` at read time instead of pre-computing node-level `top_k`.
- **Unchecked memory blow-up**: Stores full UTF-8 query strings in every ancestor node's `top_k` list without calculating RAM or `2×` snapshot swap overhead.
- **Blind first-letter sharding**: Shards `a–z` evenly without noticing `'s'`/`'c'`/`'a'` vs `'x'`/`'z'` skew or hot short-prefix traffic.
- **No failure or safety awareness**: Offers no plan when a snapshot build corrupts, a personalization store slows down, or an offensive term trends urgently.

---

## Green Flags

High-signal behaviors that distinguish **Strong Hire** (Senior / Staff) candidates:

- **End-to-end keystroke thinking**: Quantifies keystroke amplification, budgets every millisecond of the `< 50 ms` SLA, and pairs backend design with client debouncing, request cancellation, and sequence-number guards.
- **Memory-literate data structures**: Uses `4-byte` term IDs + a flat dictionary (or Radix/FST compression) and explicitly reserves `2×` host RAM for double-buffered atomic snapshot swaps.
- **Layered hot-prefix defense**: Replicates 1–2 character prefixes at the CDN and API-local layer so short prefixes never hammer Trie shards, while keeping deeper prefixes single-hop (zero scatter-gather).
- **Operational rigor on rollouts**: Validates snapshots with checksums and golden-prefix canaries before flipping the atomic pointer, keeps `v(N-1)` for instant rollback, and preserves `99.99%` availability if Kafka or the builder stalls.
- **Pragmatic freshness & safety separation**: Uses `0.9/day` batch decay for stable rankings, adds an optional Flink heavy-hitter overlay only when minute-level trends are required, and separates offline safety scrubbing from a seconds-fast real-time blocklist overlay.
- **Fail-open extensions**: Keeps typo tolerance (triggered only when exact `< 5`) and personalization (parallel `5 ms` timeout) strictly bounded so neither can degrade the core `< 50 ms` path.

---

## Quick Calibration Guide

| Weighted Score (1.0 – 5.0) | Rating | Recommendation |
|---|---|---|
| `4.3 – 5.0` | Strong Hire | Deep mastery of latency budgeting, Trie memory, sharding, snapshot safety, and trade-offs. |
| `3.3 – 4.2` | Hire | Solid end-to-end architecture with node-level top-k and offline builds; minor gaps in edge cases. |
| `2.3 – 3.2` | Lean No Hire | Understands Trie basics but misses memory math, hot-prefix sharding, or operational failure handling. |
| `1.0 – 2.2` | No Hire | Relies on SQL `LIKE` or synchronous Trie writes; lacks scale and latency reasoning. |

---

*Pair this rubric with [STRONG-ANSWER](./STRONG-ANSWER.md) for a worked 5/5 benchmark and [PITFALLS](./PITFALLS.md) for common failure patterns.*
