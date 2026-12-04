# Distributed Unique ID Generator (Snowflake) - Common Pitfalls

## Common pitfalls

1. **Ignoring Clock Drift and NTP Syncs**
   - Assuming system time is strictly monotonic.
   - Failing to block or throw an error when the clock moves backward, resulting in duplicate IDs.

2. **Poor Worker ID Management**
   - Hardcoding worker IDs in config files without a scalable way to replace dead nodes or scale up.
   - Allowing nodes to pick random worker IDs, causing potential collisions.

3. **Sequence Exhaustion Mishandling**
   - Failing to realize that if a worker generates > 4096 IDs in a single millisecond, it will overflow into the worker ID bits or reset to 0, causing collisions.
   - Not implementing a thread block/wait until the next millisecond tick.

4. **JavaScript Precision Loss**
   - Returning the 64-bit integer as a raw JSON number, causing JS clients to silently truncate the value due to the 53-bit safe integer limit.

5. **Treating the Custom Epoch as a Footnote**
   - Picking an epoch far in the past and silently burning years off the 41-bit timestamp field, which only spans about 69.7 years (2^41 milliseconds).
   - Not recomputing the exhaustion date when the epoch changes.

6. **Sharing One Worker ID Across Threads or Processes**
   - Running several generator threads on one worker ID without synchronization, so two threads draw the same timestamp and sequence.
   - Assuming "one node, one worker ID" covers threads; the collision-free requirement applies per generator instance.

7. **Blocking Indefinitely on a Backward Clock**
   - Treating every backward shift the same and sleeping until time catches up, which stalls the critical path after a large NTP correction.
   - Not distinguishing a sub-5ms jitter (sleep and retry) from a large shift (fail fast or borrow from the sequence).

## Why these fail interviews

- **Violation of Requirements:** Returning duplicate IDs directly violates the core "collision-free" requirement.
- **Fragility:** If a single NTP sync can corrupt the primary keys for the entire database cluster, the system is fundamentally unsafe.
- **Operational Complexity:** Manual worker ID management prevents autoscaling in modern cloud environments.

## Mitigations

1. **Explicit Clock Drift Check:** Always store `lastTimestamp` and verify `currentTimestamp >= lastTimestamp`.
2. **Dynamic Leases:** Use ZooKeeper or etcd ephemeral nodes to dynamically lease a worker ID at startup.
3. **Sequence Blocking:** Explicitly loop/sleep until `currentTimestamp > lastTimestamp` if the sequence hits 4095.
4. **String Casting:** Serialize the 64-bit ID as a string at the API boundary.
5. **Epoch Budget Check:** Compute the exhaustion date (custom epoch + 2^41 ms) and monitor the timestamp's high bits.
6. **Instance-Scoped State:** Keep `lastTimestamp` and `sequence` per generator instance behind a lock; never share them across threads.
7. **Tiered Clock Handling:** Sleep-and-retry for shifts under ~5ms; throw or borrow from the sequence for larger shifts.

## Cross-links

- [Problem Statement](./PROBLEM.md)
- [System Design Approach](./APPROACH.md)
- [Detailed Design](./DESIGN.md)
