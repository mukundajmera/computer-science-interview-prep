# Search Autocomplete - Problem Statement

## Problem Statement

People expect suggestions within `50 ms` of each keystroke. Design a service that returns the top five completions for a typed prefix, ranked by historical query popularity, at about `60,000` queries per second on average and `120,000` at peak. Inappropriate suggestions must be filtered out. Availability matters more than freshness, so slightly stale suggestions are better than none.

## 1. Core User Value
Provide a system that suggests search queries as the user types, returning the top-k most relevant and popular suggestions in real-time to reduce typing effort and improve search discovery.

## 2. Functional Requirements
- Return top-5 suggestions matching a prefix in real time as the user types.
- Real-time response (<50ms P99) end-to-end latency.
- Rank suggestions by historical query frequency/popularity.
- Case-insensitive matching (lowercase English characters `[a-z]`).
- Blacklist/profanity filter to drop inappropriate suggestions.
- Offline frequency updates to recompute frequencies and rebuild Trie.

## 3. Non-Functional Requirements
- High availability (99.99%; stale suggestions preferred over outages).
- Low latency.
- Fault tolerance.
- Scalability: 5 Billion searches/day.

## 4. Sizing Math
- **Traffic**: 5 Billion searches/day = ~60,000 QPS average, ~120,000 peak QPS.
- **Storage**: Query length avg 20 chars. Total Trie storage ~100 GB.

## 5. API / System Interface

The worked design in [DESIGN.md](./DESIGN.md) exposes:

```http
GET /api/v1/search/autocomplete?q={prefix}
```

```json
{
  "prefix": "tw",
  "suggestions": ["twitter", "twitch", "twilight", "twins", "twister"]
}
```

Rate limiting: 100 requests per minute per user/IP; `400` invalid input, `429` throttled, `5xx` dependency failure.

## 6. Constraints
- Standard data privacy for query logs.
- High RAM usage is acceptable in exchange for low latency.
- CDN and multi-region deployment are available.

## 7. Out of Scope
- Spell check and auto-correction.
- Personalization based on user history.

## 8. Key Design Challenges
1. Serving top-5 lookups at tens of thousands of QPS within the latency budget.
2. Keeping a ~100 GB Trie in memory and sharding it without hotspots (popular prefixes like "a" or "th").
3. Updating frequencies and rebuilding the Trie without lock contention on the read path.
4. Preferring stale suggestions over outages, and degrading gracefully (empty suggestions or local browser cache) rather than blocking the UI.

## 9. Notes on Targets

This statement and the worked [DESIGN.md](./DESIGN.md) use different headline assumptions: PROBLEM targets 5B searches/day (~120k peak QPS, <50ms P99), while DESIGN works a more conservative scenario (10M DAU x 40 requests = 400M requests/day, ~48k peak QPS, <100ms P99). Both point at the same architecture; the DESIGN numbers are the ones its estimation, trade-offs, and deep dives use. In an interview, state which scenario you are designing to before estimating.

## Related links
- [HLD Design Template](../DESIGN-TEMPLATE.md)
- [Design](DESIGN.md)
