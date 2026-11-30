# Follow-Ups (Optional Staff Extensions)

1. **How would you support JSON payloads in your variants?**
   - We would use an object or dictionary representation (like `Map<String, Object>` in Java) and rely on the client to cast or deserialize.
   - *Expected direction:* the engine stays schema-free; typed parsing is the client's job, which keeps the engine's evaluation path simple and fast.

2. **How would you synchronize state across multiple server instances without restarting?**
   - We could use a distributed key-value store (like Redis or etcd) and have each instance subscribe to Pub/Sub events to update their in-memory caches dynamically.
   - *Expected direction:* each node keeps its own immutable snapshots and swaps on notification, so the local concurrency story is unchanged; only the source of updates moves.

3. **How do you handle schema changes to the flag rules safely?**
   - Implement versioning on the flag objects. The evaluation engine can check the version to parse rules appropriately.
   - *Expected direction:* the version gates both parsing and update acceptance; an old engine must refuse a config it cannot understand rather than mis-evaluate it.

4. **How would you handle Reverse Indexing for targeted invalidations?**
   - If we need a "which flags affect this user?" reverse lookup, we would introduce an inverted index mapping attributes to flags. This introduces a heavy write/memory penalty. The engine is intentionally forward-only to optimize for reads.
   - *Expected direction:* name the trade explicitly: reverse lookups buy targeted invalidation at the cost of maintaining the index on every write.

5. **How do you roll back a bad flag change quickly?**
   - Keep prior config versions and re-publish the previous version with a new, higher version number. Because updates are version-checked, a rollback is just another update whose content is old but whose version is newest.
   - *Expected direction:* rollback reuses the normal update path; no special machinery, and the version comparison still protects against races.

6. **What happens when a rollout percentage changes while traffic is flowing?**
   - Buckets are deterministic per user and flag, so shrinking a percentage only moves users at the boundary; everyone else's bucket is unchanged. Widening from 20% to 40% keeps the original 20% cohort in place.
   - *Expected direction:* this monotonicity property is why deterministic hashing beats random assignment: percentage changes are minimally disruptive.

7. **How do you test determinism across languages?**
   - Pin a fixture: a fixed set of user IDs, flag keys, and expected buckets, checked into the repo and run by both the Java and Python suites. Any drift in encoding or hash construction fails the fixture immediately.
   - *Expected direction:* determinism is a tested property, not a hope; the fixture is the contract between the two implementations.

8. **How do you keep evaluations fast when flags have many rules?**
   - Compile rules once at update time into an executable form (the v3 scope's compiled rule engine) instead of re-interpreting rule JSON on every evaluation.
   - *Expected direction:* pay parsing cost on the rare write path so the hot read path is a tight loop over precompiled predicates.

9. **How would you audit who changed a flag and why?**
   - Attach an audit record (author, timestamp, reason, previous version) to every update and store it alongside the config history. Rollbacks reference the same trail.
   - *Expected direction:* auditability is metadata on the existing version mechanism, not a separate system.

## Mid vs Senior vs Staff
- **Mid** probes data shapes: JSON variants, multi-variant values, listener APIs.
- **Senior** probes distribution: cross-instance sync, version-checked rollback, schema evolution.
- **Staff** probes the index trade-off: forward-only evaluation versus reverse invalidation, and when each is worth its memory.

## Probes Worth Volunteering
- Cross-language determinism: the same user must land in the same bucket from Java and Python, which is why the hash is an explicit digest over UTF-8 bytes, not a language built-in.
- Listener isolation: a slow or throwing listener must never block or break flag updates.

## Questions to Ask Back
- "Is eventual consistency across nodes acceptable?" For flags it almost always is; saying so unlocks the simple Pub/Sub design.
- "Who can publish a flag change?" The answer decides whether audit and approval gates belong in scope.
- "What is the blast radius of a bad flag?" A kill switch for the engine itself (all defaults) is the cheap insurance.

## Beginner vs Staff
A beginner adds features to the engine. A Staff candidate protects the two invariants that make it trustworthy, deterministic bucketing and version-checked updates, and prices every extension against them.
