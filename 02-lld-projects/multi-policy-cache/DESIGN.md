# In-Memory Multi-Policy Cache - Design

## Architecture & Components

### `MultiPolicyCache` (Main Coordinator)
- **State:** `capacity`, `currentPolicy`, `map` (Key-Value Store), `strategy` (Eviction Strategy), `lock` (Read/Write Lock).
- **Responsibilities:** Manages entry insertion, retrieval, and deletion. Routes cache events to the active eviction strategy. Spawns the active TTL expiration background thread.

### `CacheEntry`
- Contains:
  - Payload: `key`, `value`
  - Metadata: `expireAt`, `frequency`, `createdAt`, `lastAccessedAt`
  - Structural links: `prev`, `next` (for LRU/FIFO lists), `freqNode` (for LFU).

### `EvictionStrategy` (Interface)
- **Methods:**
  - `onAccess(entry)`: Update position on read/update.
  - `onInsert(entry)`: Track newly added item.
  - `onRemove(entry)`: Remove item tracking.
  - `evict()`: Returns the entry to be evicted based on the policy.
  - `clear()`: Resets the strategy.

### Concrete Strategies
- **`LruStrategy`:** Maintains a `head` and `tail` sentinel nodes. `onAccess` and `onInsert` move entries to the front. `evict` removes the node preceding `tail`.
- **`FifoStrategy`:** Similar to LRU, but `onAccess` is a no-op. Only `onInsert` adds to the front.
- **`LfuStrategy`:** Uses `FreqNode` components. A map of integers to `FreqNode` ensures O(1) jump to the next frequency. Eviction drops the tail item from the lowest `FreqNode` linked list.

### How the v3 code is split (Python and Java)
Python v3 and Java v3 split the cache into 16 segments by default. Each segment has its own lock, map, strategy, statistics and a pool of reusable entries. A key goes to segment `hash(key) % 16` in Python and `Math.abs(hash % numSegments)` in Java. Python v1, v2 and Java v1, v2 have one map and one lock for the whole cache.

### Worked example: segment capacity
The numbers are illustrative. A cache with capacity 100 and 16 segments gives each segment `max(1, 100 // 16)` = 6 entries, so the whole cache holds at most 96. Capacity 10 gives each segment 1 entry, so up to 16 entries. Eviction is decided inside one segment, so the evicted entry is the oldest or least used of that segment, not of the whole cache.

### Policy swap
In Python v3, `change_policy` rebuilds the strategy from the entries in the map: it sorts them by `created_at` for FIFO and by `last_accessed_at` for LRU and LFU, drops entries already expired, and inserts the rest. `MultiPolicyCache.change_policy` calls this on each segment in turn, so during a swap some segments can still use the old policy. This section was checked against the Python code only.

### Expiry
A daemon thread wakes every second (1,000 ms in Java, `time.sleep(1.0)` in Python v3) and asks each segment to sweep. In v3 a sweep looks at up to 20 entries starting at a random position, so expired entries can stay for several sweeps. In Python v3, `get` also removes an expired entry it reads.

## Class Diagram

This diagram restates the classes in "Architecture & Components" above. Relationships are inferred from the component descriptions.

```mermaid
classDiagram
    class MultiPolicyCache {
        capacity
        currentPolicy
        map
        lock
    }
    class CacheEntry {
        key
        value
        expireAt
        frequency
        createdAt
        lastAccessedAt
        prev
        next
        freqNode
    }
    class EvictionStrategy {
        <<interface>>
        +onAccess(entry)
        +onInsert(entry)
        +onRemove(entry)
        +evict() CacheEntry
        +clear()
    }
    class LruStrategy
    class FifoStrategy
    class LfuStrategy

    MultiPolicyCache o--> CacheEntry : map holds
    MultiPolicyCache --> EvictionStrategy : active strategy
    EvictionStrategy <|.. LruStrategy
    EvictionStrategy <|.. FifoStrategy
    EvictionStrategy <|.. LfuStrategy
```

## Thread Safety Model
- `ReentrantReadWriteLock` ensures that `get` operations that do not mutate cache structure can proceed concurrently (if lock upgrade is not needed, but typically cache accesses update metadata and require a write lock).
- To preserve strict LRU/LFU order safely, `get` requests mutate metadata and therefore acquire the write lock. (Alternatively, access queues can be batched).
- The background TTL cleanup thread runs asynchronously but synchronizes against the same locks during eviction.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Approach](APPROACH.md)
- [Code Walkthrough](CODE-WALKTHROUGH.md)
- [Pitfalls](PITFALLS.md)
- [Interview Scoring Rubric](RUBRIC.md)
- [Follow-up Questions](FOLLOW-UPS.md)

## 📊 Diagrams

- [Cache and eviction strategies](./diagrams/cache-and-eviction-strategies.mmd) - shows MultiPolicyCache routing every access, insert, and removal to the active EvictionStrategy, with LRU, FIFO, and LFU as interchangeable implementations and a TTL cleanup thread sharing the lock.
