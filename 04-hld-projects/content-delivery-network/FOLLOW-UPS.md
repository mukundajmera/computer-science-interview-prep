# CDN HLD Interview Follow-Ups

Grouped by level, with the expected answer direction. Everything builds on [DESIGN.md](./DESIGN.md): hybrid Anycast/GeoDNS routing, 2-tier Edge -> Shield -> Origin hierarchy with coalescing, 2 MB chunk caching, and the Redis Pub/Sub purge tree with tombstone soft-deletes.

## Mandatory Interview Baseline
*These are standard probes candidates should expect during the main 45-minute session.*

1. **How do you handle HTTPS/TLS termination at the edge?**
   - *Expected:* Edge nodes must hold the customer's TLS certificate. To do this securely at scale without distributing private keys to 10,000 nodes, use Keyless SSL (where edge nodes perform the symmetric key exchange, but the private key operation is done by a centralized secure key server) or heavily restricted short-lived proxy certs.

2. **What happens if the Origin Shield region goes down?**
   - *Expected:* Edge PoPs must failover to a secondary Origin Shield in a different region, or, as a last resort, fetch directly from the Customer Origin, though this risks overwhelming it if caches are cold.

3. **How do you prevent malicious users from bypassing the cache with random query parameters (e.g., `?cb=123`)?**
   - *Expected:* Implement Cache Key Normalization at the Edge Router. Strip unknown or unapproved query parameters before hashing the URL to check the cache.

## Mid Level

4. **Walk a cache miss end to end. Where can latency hide?**
   - *Direction: Client -> Anycast/BGP to nearest PoP -> consistent-hash to an edge node -> miss -> Shield -> (miss) -> coalesced origin fetch -> stream to client while writing chunks to NVMe/RAM. Latency hides in the origin round trip and in un-coalesced duplicate fetches; the Shield's cache and coalescer exist to remove both.*

5. **Why is the purge a tree and not a flat broadcast?**
   - *Direction: One global publisher fanning out to 10,000 nodes serializes on connections and cross-region links. The multi-level tree (global -> regional -> PoP -> node daemon) makes latency a function of tree depth, not node count, which is how < 150 ms is reachable.*

6. **What does the edge node do the moment a purge arrives?**
   - *Direction: A logical soft-delete (tombstone) in RAM immediately - new reads miss and revalidate - followed by asynchronous cleanup of SSD chunks. The SLA binds visibility (stop serving), not physical deletion.*

## Senior Level

7. **A partitioned PoP misses a purge. What does the system do?**
   - *Direction: Two backstops, both in the DESIGN: queued/synced purge messages on reconnect (transaction log or config polling fallback), and short TTLs as the bounding mechanism. The honest answer includes the residual: between partition and repair, the PoP can serve stale content within TTL.*

8. **A global purge of a viral asset lands. Walk the next 500 ms.**
   - *Direction: Tombstones spread down the tree in < 150 ms; the next request for the asset misses everywhere; ~10,000 nodes converge on the Shield; the coalescer holds all but one origin fetch per Shield region; the response refills the tiers. The Origin sees O(regions) fetches, not O(nodes).*

9. **How do you keep a hot PoP from melting when Anycast cannot shed load?**
   - *Direction: The hybrid exists for exactly this: withdraw or de-prioritize the PoP's Anycast advertisement via BGP for coarse control, and use GeoDNS answers to steer specific geographies away for granular shedding. Also state what you do NOT do: nothing per-request at the routing layer.*

10. **Origin returns 5xx for a purge-refilled asset. What do clients see?**
    - *Direction: If the asset allows `Stale-While-Revalidate`, serve the stale copy while revalidating in the background; otherwise surface the 502/504. Never let the Shield amplify retries into the struggling origin - retry with backoff, bounded.*

## Optional Staff Follow-ups
*These represent L6+ complexity and are only introduced if the candidate breezes through the baseline.*

1. **Adaptive Bitrate Streaming (ABR):** How would you modify the CDN to handle dynamic video quality switching based on client network conditions?
2. **Edge Compute Integration:** If we allow customers to run WebAssembly (Wasm) functions at the edge to modify requests/responses, how does this impact the cache key lifecycle and request coalescing?
3. **Thundering Herd on Purge:** Even with coalescing, a massive global purge of thousands of keys can spike CPU on the Origin Shield. How do you implement rate-limiting or priority queues for cache fills?

## Signals of a Strong Answer

- Distinguishes serving-stale semantics (`Stale-While-Revalidate`) from hard failures.
- Reasons about the purge path as a distribution problem with a depth-not-width latency model.
- Treats the coalescer as the origin's only real protection and says what bounds it.

## Beginner vs Staff

### Beginner
- Answers each probe with a product name or "add more cache."
### Staff
- Answers from the invariants: tombstone-before-cleanup, one-fetch-per-asset-per-region, TTL as the universal backstop.
