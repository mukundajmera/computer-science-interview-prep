# Pitfalls

Common mistakes candidates make when designing a distributed lock service, why each breaks safety or availability, and the stronger alternative interviewers expect.

> **Related docs:** [PROBLEM](./PROBLEM.md) · [DESIGN](./DESIGN.md) · [APPROACH](./APPROACH.md) · [RUBRIC](./RUBRIC.md) · [STRONG-ANSWER](./STRONG-ANSWER.md) · [FOLLOW-UPS](./FOLLOW-UPS.md) · [COMPARISON](./COMPARISON.md)

---

## 1. Ignoring Client Pauses After Lock Acquisition (GC / CPU / Network Stalls)

- **Pitfall**: Assuming that once a client receives a `200 OK` from `acquire`, its subsequent writes to downstream storage are guaranteed to happen while it still holds the lock.
- **Why it hurts**: A stop-the-world GC pause, kernel scheduling stall, or network delay longer than the `30 s` TTL lets the lease expire and pass to Client B. When Client A resumes, both clients mutate the shared resource concurrently, causing silent data corruption.
- **Better**: Issue a strictly monotonic `fencing_token` on every acquisition and require downstream storage to reject any write where `request.fencing_token < resource.last_fencing_token`. Pair this with a local monotonic deadline guard in the client SDK.

## 2. Issuing Fencing Tokens Without Validating Them at the Storage Layer

- **Pitfall**: Returning a monotonically increasing `fencing_token` from the Lock Service while leaving downstream storage unchanged (never checking or persisting `last_fencing_token`).
- **Why it hurts**: A fencing token that storage ignores provides zero safety—a paused holder's delayed write still overwrites the newer holder's update.
- **Better**: Persist `last_fencing_token` alongside the protected resource and enforce the atomic invariant: reject with `409`/`412` if `request.fencing_token < resource.last_fencing_token`, and accept + update if `request.fencing_token >= resource.last_fencing_token`. If a legacy store cannot be modified, place a fencing proxy in front of it.

## 3. Trusting the Lock Holder's Own Clock for Lease Validity

- **Pitfall**: Having the client check `now() < expires_at_ms` right before writing to storage and treating that check as proof that the lock is still valid.
- **Why it hurts**: Two failure modes remain: (1) a GC pause or network delay can occur *between* the local clock check and the packet reaching storage, and (2) wall-clock drift or NTP steps between client and lock server invalidate `expires_at_ms` comparisons.
- **Better**: Treat `expires_at_ms` as informational only, use a client-side monotonic clock merely as a best-effort early abort (`acquired_at + ttl_ms - safety_margin`), and rely on storage-side fencing tokens for hard correctness.

## 4. Granting Locks Without a Bounded Lease TTL

- **Pitfall**: Implementing indefinite locks that stay held until the owner explicitly calls `release` (as in naive v1 lock designs).
- **Why it hurts**: If the lock holder crashes, OOM-kills, or loses network connectivity, the lock is never released, permanently deadlocking every waiter and violating deadlock freedom.
- **Better**: Grant every lock as a bounded lease (`30 s` default, clamped to `1 s–300 s`), expire it automatically on the shard leader via a committed `ExpireLease` entry, and require active holders to renew via heartbeats every `TTL / 3` (`10 s`).

## 5. Performing Non-Atomic Check-and-Delete on Lock Release

- **Pitfall**: Having Client A call `GET` to verify ownership and then issue a separate plain `DELETE` to release the lock.
- **Why it hurts**: If Client A pauses between the check and the delete, its lease can expire and be acquired by Client B; Client A's delayed `DELETE` then silently unlocks Client B's active lease, allowing Client C to enter the critical section concurrently.
- **Better**: Require `lease_id`, `owner_id`, and `fencing_token` on `POST /api/v1/locks/{lock_key}/release` and perform an atomic compare-and-delete inside the Raft state machine (or an atomic Lua script for Redis efficiency locks).

## 6. Relying on Wall-Clock Timestamps for Lease Expiration Across Nodes

- **Pitfall**: Using `CLOCK_REALTIME` (wall-clock epoch time) to compute and enforce lease expiration across lock-service nodes.
- **Why it hurts**: NTP steps or clock skew can jump wall clocks forward (expiring a healthy lease early and granting a second lock) or backward (extending a dead holder's lease far beyond its TTL).
- **Better**: Drive authoritative expiry strictly from the Raft shard leader's `CLOCK_MONOTONIC` timer, replicate expiry as a committed `ExpireLease` Raft entry, and reset remaining `ttl_ms` timers conservatively on leader failover so cross-node clock skew never expires an active lease prematurely.

## 7. Deploying a Single-Node Lock Service or Async Primary-Replica Failover for Correctness Locks

- **Pitfall**: Running a single un-replicated lock server (or a Redis primary with asynchronous replication) for correctness-critical mutual exclusion.
- **Why it hurts**: A single node is a single point of failure that stalls all callers on restart. With asynchronous primary-replica failover, a primary can acknowledge a lock acquisition and crash before replicating it; the promoted replica then grants the same lock to a second client.
- **Better**: Run the lock service on 5-node Raft consensus groups across 3 AZs (quorum = 3) so every lease grant and fencing counter increment is durably replicated to a majority before acknowledgment.

## 8. Allowing Split Brain Under Network Partitions

- **Pitfall**: Failing to specify what happens when a network partition isolates the old shard leader from a majority of replicas, or letting the isolated leader keep serving linearizable reads or granting leases.
- **Why it hurts**: If an isolated leader continues operating while the majority side elects a new leader, clients see conflicting lock owners and stale fencing state.
- **Better**: Require quorum commits (3/5) for every mutation so a minority partition (2/5) cannot commit leases, enable Raft `CheckQuorum` so an isolated leader steps down automatically within one election timeout (`300–500 ms`), and backstop everything with downstream fencing tokens.

## 9. Triggering Thundering Herds on Contended Lock Release

- **Pitfall**: Having dozens or hundreds of waiting clients poll `acquire` in a tight loop—or waking every watcher simultaneously—when a hot `lock_key` is released.
- **Why it hurts**: All waiters slam the same Raft shard leader simultaneously, spiking `409 Conflict` rates, saturating shard CPU, and degrading `p99` latency for unrelated keys on the same shard.
- **Better**: Use bounded exponential backoff with jitter for non-blocking retries, and for contended keys offer gRPC watch streams or ZooKeeper-style ephemeral sequential nodes where each waiter watches only its immediate predecessor (`n - 1`) so only one client wakes per release.

## 10. Ignoring Client Lease-Renewal Failures During Partitions

- **Pitfall**: Running the heartbeat renewal loop in a detached background thread that logs errors on timeout or `404`/`409` while the worker thread keeps executing its critical section.
- **Why it hurts**: Once the lease expires during a partition, another worker acquires the lock; letting the partitioned worker keep running wastes resources, triggers side effects on non-fenced systems, and causes avoidable conflict storms.
- **Better**: Couple the heartbeat loop to a cancellable context or lease-validity token in the client SDK. Abort local work immediately on non-retryable `404`/`409` or if transient renewal retries fail past `local_monotonic_deadline - safety_margin`.

## 11. Reaching for a Distributed Lock When a Simpler Primitive Suffices

- **Pitfall**: Proposing a sharded consensus lock service for every concurrency problem without first asking whether the workload actually needs a lock.
- **Why it hurts**: Adds `6–15 ms` quorum latency, heartbeat complexity, and a critical infrastructure dependency where none is needed.
- **Better**: First check whether idempotent writes, single-row compare-and-set (`WHERE version = v`), single-partition queue ownership (Kafka key partitioning), or a local database row lock solves the problem with less complexity.

## 12. Skipping Sharding Math and Sizing Only for Memory

- **Pitfall**: Noting that `100,000` active locks take only `25.6 MB` of RAM and concluding that one consensus cluster can handle the entire workload without checking write QPS.
- **Why it hurts**: A single 5-node Raft group serializes all writes through one leader and tops out around `10,000–15,000` committed write ops/s; at `80,000` peak write QPS (`30k` acquire + `30k` release + `20k` renew), a single group collapses under queueing delay.
- **Better**: Show the write-QPS math explicitly and hash-partition `lock_key` across `8` independent Raft shards (`10,000` peak write QPS per shard) to scale throughput linearly while preserving per-key linearizability.

---

## Quick checklist

- Verify whether the lock is for efficiency or correctness, and state when idempotency, CAS, or single-partition queues eliminate the need for a lock.
- Enforce bounded lease TTLs (`30 s` default, `1 s–300 s` bounds) with heartbeat renewal at `TTL / 3` (`10 s`) so crashed holders cannot cause deadlocks.
- Issue a strictly monotonic 64-bit `fencing_token` per acquisition and validate `request.fencing_token >= resource.last_fencing_token` atomically at downstream storage.
- Never trust wall-clock timestamps across nodes; use `CLOCK_MONOTONIC` on the Raft leader and reset timers conservatively on failover.
- Make `release` and `renew` atomic compare-and-modify operations keyed by `(lock_key, lease_id, owner_id, fencing_token)`.
- Supply an `Idempotency-Key` on `acquire` so client retries after transient timeouts return the same lease instead of `409 Conflict`.
- Run 5-node consensus shards across 3 AZs with Raft `CheckQuorum` so minority partitions refuse writes and isolated leaders step down cleanly.
- Abort the client's critical section in the SDK when lease renewal fails with `404`/`409` or crosses the local monotonic safety margin.
- Prevent thundering herds on hot keys via exponential backoff with jitter, server-side watch streams, or predecessor-only sequential watches.
- Instrument lock wait time, hold time, lease expiry rate, renewal failure rate, `409` contention rate, and Raft commit latency.
