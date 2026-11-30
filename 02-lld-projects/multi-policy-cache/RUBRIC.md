# In-Memory Multi-Policy Cache - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
| :--- | :--- | :--- |
| Core Requirements | 25% | Candidate correctly implements cache core logic with generic types, bounds, and strategy delegation. Handles TTL edge cases appropriately. |
| O(1) LFU Design | 25% | Implements LFU optimally using a Frequency Node map with doubly linked lists, avoiding O(N) or O(log N) tree/heap sorts. |
| Runtime Strategy Swap | 20% | Candidate handles strategy swapping smoothly by re-ordering metadata attributes to preserve valid eviction tracking state during transition. |
| Concurrency Model | 20% | Safely implements `ReentrantReadWriteLock` / `RLock`. Active TTL worker thread gracefully halts on shutdown and handles lock acquisition safely. |
| Code Organization | 10% | Clean object-oriented design using Strategy patterns. Methods are small, testable, and adhere to SRP. |

## Performance bands

- **Strong Hire:** Implements LFU correctly in O(1) time. Policy swapping reconstructs state logically based on historical timestamps. Lock granularity avoids deadlocks and race conditions. Clean separation of concerns via Strategy pattern.
- **Hire:** Functional multi-policy cache. May use O(log N) structures for LFU (e.g., Min-Heap or TreeMap). Swapping works but might rebuild state inefficiently. Basic thread safety with coarse locks.
- **No Hire:** Struggles with O(1) linked list pointer manipulation. Fails to provide thread safety. Background threads cause concurrent modification exceptions. Hardcodes strategies without patterns.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Design](DESIGN.md)

## Weak vs Strong by Dimension
- **Core requirements:** weak answers hardcode one policy and one type; strong answers delegate eviction to a strategy interface and handle TTL lazily on access plus actively via the sweeper.
- **O(1) LFU:** weak answers reach for a heap; strong answers describe map-to-node plus frequency buckets before coding, and reap empty buckets during migration.
- **Strategy swap:** weak answers re-insert in hash-map order; strong answers map `lastAccessedAt`/`createdAt` into the target policy's ordering first.
- **Concurrency:** weak answers write-lock `get`; strong answers use a read-write lock and can describe the async-metadata-queue optimization even if they do not build it.
- **Organization:** weak answers put eviction logic in the cache class; strong answers keep policies behind the strategy seam so new ones are new classes.

## Red Flags
- A `PriorityQueue` or `TreeMap` as the LFU backbone with an O(1) claim.
- Policy swap that ignores iteration order.
- A TTL sweep that mutates the map mid-iteration.
- Sentinel-less linked list code riddled with null checks.
- A background thread with no shutdown path.

## Mid-Interview Probes
- "Increment a key's frequency: exactly what moves?" Strong answer: node out of its bucket, old bucket reaped if empty, node into the next bucket, min-frequency pointer updated.
- "Swap LRU to FIFO live. What breaks?" Strong answer: ordering; `createdAt` must drive the new policy's insertion order.
- "Reads are 99% of traffic. Where is your bottleneck?" Strong answer: the metadata write on `get`, and the fix is batching it off the read path.

## Anchoring a Score
The LFU dimension is the technical gate: the jump from Hire to Strong Hire is the O(1) bucket structure, and the bands say so explicitly. Swap correctness is the judgment gate: it separates candidates who have thought about policies as data from those who have only implemented them as code.

## Evidence to Ask For
- The frequency-increment sequence, narrated as pointer moves and map updates.
- The swap path's ordering rule: which timestamp feeds which policy.
- The sweep's two-phase protocol and the thread's shutdown signal.

## Common Borderline Calls
- O(log N) LFU that is correct and well-encapsulated: the bands place this at Hire; do not relitigate it, but ask for the O(1) sketch to see if it is known.
- Coarse locks with a correct shutdown story: thread-safe but not concurrent; concurrency dimension sits mid-band.

Rubric weights and bands are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner implements a cache with a policy. A Staff candidate implements a cache where the policy is a citizen: swappable, measurable, and correct about its own history across the swap.
