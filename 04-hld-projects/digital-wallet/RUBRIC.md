# Digital Wallet & Transactional Ledger - Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong); weight, sum, and map to the bands. Calibrated to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements | 10% | Critical correctness and scope boundaries are explicit |
| Estimation | 10% | Numbers influence architecture choices |
| API Design | 15% | Contracts include pagination/idempotency/error semantics |
| Data Model | 15% | Entities and access patterns are coherent |
| Architecture | 20% | Read/write/async paths are clear |
| Deep Dives | 20% | Addresses bottlenecks and failure modes precisely |
| Trade-offs | 10% | Choices tied to measurable goals |

## What Weak vs Strong Looks Like

1. **Requirements (10%)**
   - Weak: "users send money to each other."
   - Strong: states the invariant - no money created, deleted, or lost, ever - plus linearizable balance reads, double-entry bookkeeping, holds/pending authorizations, and full replayability from an immutable history; 99.99% availability with reads < 50ms and writes < 100ms.

2. **Estimation (10%)**
   - Weak: "it needs to be fast."
   - Strong: does the throughput math that kills 2PC - 50K peak TPS vs 1-3K TPS per RDBMS node means 20-50 lock-contended nodes - and the storage math: 50K TPS x 2 entries x 200 bytes = ~20 MB/s peak, ~1.7 TB/day of ledger. Both numbers steer the architecture.

3. **API Design (15%)**
   - Weak: `POST /transfer` with from/to/amount.
   - Strong: `idempotency_key` mandated on every mutation, a holds API (place/release) distinct from transfers, `409` semantics for idempotency collisions, and the client retry contract: same key, never a new one, for the same logical transfer.

4. **Data Model (15%)**
   - Weak: an `accounts` table updated in place.
   - Strong: `accounts` as a materialized view (DECIMAL(18,4) balance + held_balance) over an append-only `ledger_entries` log; the log is truth, the table is derived; idempotency records persisted alongside, not just cached.

5. **Architecture (20%)**
   - Weak: one big ACID database.
   - Strong: event sourcing per shard - Raft groups (5-10) of 3-5 replicas, mutations appended sequentially to a WAL backed by LSM (RocksDB-class) storage, balance reads routed to the Raft leader for linearizability, and the Transfer Orchestrator as a separate component that owns only cross-shard coordination.

6. **Deep Dives (20%)**
   - Weak: "use distributed transactions" with no protocol.
   - Strong: the Try-Confirm-Cancel flow with the symmetrical invariant - both shards' TRY must succeed before any CONFIRM is sent - plus crash recovery (in-doubt scan -> CANCEL), hot-account mitigation (sub-account splitting / micro-batching), and the orchestrator-crash walk-through from memory.

7. **Trade-offs (10%)**
   - Weak: "SQL vs NoSQL."
   - Strong: TC/C vs 2PC argued from the 50K TPS lock-contention math; strong vs eventual consistency argued from "ledgers cannot read stale balances - never relax"; knows exactly which parts (notifications, reporting) may be eventually consistent and which may not.

## Common Red Flags

- Updating balances in place with no immutable log.
- 2PC proposed without acknowledging its blocking/coordinator-failure cost at this scale.
- Retry safety left to the client ("just don't double-click").
- Eventual consistency proposed for balance reads.
- Money movement designed without holds or a negative-balance guard.

## Score Bands

- 30-35: Strong hire signal
- 22-29: Hire
- 15-21: Lean no hire
- <15: No hire

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [System Design](./DESIGN.md)

## Beginner vs Staff

### Beginner
- Scores on requirements and API, loses the cross-shard protocol and crash-recovery walk-through.
### Staff
- Scores throughout and states the symmetrical TC/C invariant, the 1.7 TB/day archival implication, and which guarantees are non-negotiable without prompting.
