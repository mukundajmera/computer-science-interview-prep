# Search Autocomplete - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the bands below. Calibrated to [DESIGN.md](./DESIGN.md).

## Scoring rubric

| Dimension | Weight | What strong answers show |
|---|---|---|
| Requirements & Estimation | 15% | Identifies core constraints (latency) and correctly calculates peak QPS (~48k in the DESIGN's worked scenario) and Trie memory needs (~100 GB). |
| Data Structures | 25% | Deeply understands Trie, O(p + m log k) traversal cost, and optimizes lookup to O(p) via node-level top-K caching. |
| Read/Write Path Separation | 25% | Explicitly decouples fast read path (Cache/Trie lookups) from slow write path (Analytics logging/Batch jobs). |
| Scale & Performance | 20% | Mentions CDN edge caching, browser caching, sampling rates for analytics, and Trie sharding strategies for a ~100 GB Trie. |
| Resilience & Trade-offs | 15% | Addresses cache stampede, stale data tolerance (availability > consistency), and real-time vs batch trade-offs. |

Note: the previous version of this rubric cited "27 GB RAM" as the Trie size; DESIGN.md's Deep Dive A uses ~100 GB, so the rubric now matches the DESIGN. Treat any specific figure as scenario-dependent - the signal is that the candidate computes one and designs around it.

## What Weak vs Strong Looks Like

1. **Requirements & Estimation (15%)**
   - Weak: jumps to "use a Trie" with no numbers.
   - Strong: derives QPS from DAU and keystrokes (10M x 40 = 400M/day, ~48k peak), states the latency target, and names the uncertain assumption (Zipf popularity distribution) that drives cache behavior.

2. **Data Structures (25%)**
   - Weak: knows a Trie exists; cannot cost a lookup.
   - Strong: prices standard traversal at O(p + m log k), shows node-level top-k caching reduces it to O(p), and states the memory cost of caching top-5 at every node.

3. **Read/Write Path Separation (25%)**
   - Weak: one service handles keystrokes and popularity updates.
   - Strong: immutable Trie snapshots rebuilt offline; the write path (analytics log -> Kafka -> aggregator -> frequency DB -> Trie Builder) never touches the read path; explains why synchronous updates break latency via lock contention.

4. **Scale & Performance (20%)**
   - Weak: "add more servers."
   - Strong: CDN edge caching for hot prefixes, debouncing (~20-30% load reduction), analytics sampling for cost, and consistent-hash prefix sharding that avoids hotspots on letters like 'a' or 's'.

5. **Resilience & Trade-offs (15%)**
   - Weak: no failure story.
   - Strong: fast timeouts with degraded mode (empty or browser-cached suggestions, never a blocked UI), availability-over-freshness when the pipeline fails, and the explicitly accepted cost of eventual consistency.

## Performance bands
- **Strong Hire:** Clear architecture separating read/write. Explains Trie optimization (caching top-5 at nodes). Handles scale well with sharding and edge caching.
- **Hire:** Solid architecture. Understands Trie structure. Might miss some optimizations like sampling analytics or edge caching.
- **No Hire:** Focuses heavily on synchronous real-time Trie updates. Fails to optimize read path latency. Cannot explain Trie complexities.

## Common Red Flags

- Real-time synchronous Trie updates proposed without recognizing lock contention.
- No memory estimate for the Trie, or a Trie assumed to fit on one machine without checking.
- Degraded mode undefined - the UI blocks when the suggestion tier is slow.
- Sharding proposed alphabetically with no hotspot analysis.

## Cross-links
- [Problem](PROBLEM.md)
- [Design](DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on data structures, loses resilience and estimation.
### Staff
- Scores throughout and volunteers the swap procedure, the trending fast path, and the cost levers without prompting.
