# Search Autocomplete - Common Pitfalls

## 1. Synchronous Trie Updates
- **Failure Signal:** Designing the system to update the Trie synchronously on every keystroke or search submission.
- **Root Cause:** Misunderstanding read-vs-write ratios and lock contention in high-concurrency environments.
- **Mitigation:** Use an append-only log for analytics and rebuild/update the Trie offline in batch.
- **Validation Signal:** Throughput tests show severe degradation under concurrent writes.

## 2. Inefficient Trie Traversal
- **Failure Signal:** Computing top-5 suggestions dynamically during read requests by traversing the entire subtree.
- **Root Cause:** Not recognizing that O(p + m log k) is too slow for <100ms latency at high QPS.
- **Mitigation:** Pre-compute and cache the top-5 queries at every Trie node (O(1) lookup since prefix length is capped).
- **Validation Signal:** Load tests reveal P99 read latency exceeding 100ms.

## 3. Ignoring Client-Side Optimizations
- **Failure Signal:** Sending a request for every single keystroke without debouncing.
- **Root Cause:** Treating the system only as a backend problem.
- **Mitigation:** Discuss debouncing, browser caching, and cancelling stale AJAX requests.
- **Validation Signal:** Network logs show an excessive number of duplicate or overlapping API calls.

## 4. Overcomplicating Real-Time Updates
- **Failure Signal:** Building a complex streaming pipeline (Flink/Storm) to update autocomplete instantly.
- **Root Cause:** Ignoring the business requirement that stale data is acceptable (most popular searches don't change by the second).
- **Mitigation:** Acknowledge that a small delay (hours/days) in trending searches is a valid trade-off for simplicity and performance.
- **Validation Signal:** Architectural complexity significantly increases without noticeable user benefit.

## 5. One Trie on One Machine
- **Failure Signal:** The whole trie is served from a single server's memory with no distribution story.
- **Root Cause:** Missing the sizing step: at this unit's scale the trie is ~100 GB, which exceeds one machine's practical limits, and ~48K peak QPS needs headroom a single node cannot offer.
- **Mitigation:** Partition the trie (by prefix range or hash) across a serving cluster, with snapshots rebuilt offline and rolled out to nodes.
- **Validation Signal:** Memory estimate per node exceeds hardware, or QPS per node exceeds its tested ceiling.

## 6. Top-K Caching Without a Memory Budget
- **Failure Signal:** Pre-computing top-5 suggestions at every trie node with no bound on the memory cost.
- **Root Cause:** Node-level caching trades memory for O(p) reads; applied blindly to every node of a ~100 GB trie it multiplies the footprint.
- **Mitigation:** Cache top-k only on high-traffic prefixes (or cap cached nodes by frequency), and state the trade-off explicitly.
- **Validation Signal:** The memory estimate for the cache layer is larger than the trie itself.
