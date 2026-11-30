# Search Autocomplete - Comparison

## System Storage Strategies

| Concern | Trie Server (In-Memory) | Key-Value Store (Redis) | Relational DB |
|---|---|---|---|
| Latency | Ultra-low (sub-millisecond) | Low (< 5ms) | High (disk I/O) |
| Scalability | Complex sharding | Out-of-the-box cluster | Hard at 48k QPS |
| Complexity | High (Custom build) | Medium | Low |
| Cost | High (RAM is expensive) | High (RAM) | Low (Disk) |

**Key difference:** While an in-memory Trie server is the most optimal for traversal, a distributed Key-Value store (where Key = prefix, Value = Top 5 suggestions JSON) is much easier to scale and maintain operationally. 

The DESIGN uses both: Redis as the prefix cache in front of a custom Trie Server cluster, so the expensive structure is only hit on cache misses.

## Aggregation Pipelines

| System | Similarity | Key difference |
|---|---|---|
| Real-time Streaming (Flink) | Both aggregate query streams to update search frequencies. | Updates happen in seconds, but complexity is very high. |
| Batch Processing (Hadoop/Spark) | Both aggregate query streams to update search frequencies. | Updates take hours/days, but architecture is robust and simpler. |

## Trie Update Strategy (DESIGN Trade-off)

| Option | Read-path impact | Freshness | Verdict |
|:-------|:-----------------|:----------|:--------|
| Real-time synchronous updates | Lock contention breaks the latency budget | Immediate | Rejected |
| Offline batch rebuild + swap (chosen) | None - readers see immutable snapshots | Eventual (hours) | Chosen; revisit if minute-level trending becomes a requirement |

## Suggestion Lookup Strategy (DESIGN Trade-off)

| Option | Lookup cost | Memory cost | Verdict |
|:-------|:------------|:------------|:--------|
| Dynamic subtree traversal | O(p + m log k) - too slow at peak | Baseline | Rejected |
| Node-level top-k caching (chosen) | O(p), effectively O(1) with capped prefix length | Top-5 stored at every node | Chosen; revisit if the Trie outgrows memory capacity |

## Trie Sharding Strategy

| Option | Hotspot behavior | Lookup shape | Verdict |
|:-------|:-----------------|:-------------|:--------|
| Alphabetical partition (a-c, d-f, ...) | Popular letters ('a', 's') overload their shard | Direct routing | Rejected at scale |
| Consistent hashing on prefix (chosen) | Load spreads evenly across shards | Hash the exact prefix queried | Chosen per Deep Dive A |

## Client Request Strategy (DESIGN Trade-off)

| Option | Server load | User experience | Verdict |
|:-------|:------------|:----------------|:--------|
| Request per keystroke | 4x the necessary QPS (per the DESIGN's 10 searches x 4 keystrokes model) | Instant | Rejected |
| Debouncing ~50ms (chosen) | Reduces unnecessary load by 20-30% | Imperceptible delay | Chosen |

## Cross-links
- [Design](DESIGN.md)
- [Approach](APPROACH.md)

## Beginner vs Staff

### Beginner
- Argues about which database is fastest.
### Staff
- Argues about which consistency and freshness guarantees the product can relax, then picks the cheapest structure that meets the remaining contract.
