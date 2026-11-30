# Digital Wallet & Transactional Ledger - Strong Answer

A strong answer for a wallet leads with the invariant - no money is ever created, deleted, or lost - and derives every component from it. Numbers below are the [DESIGN.md](./DESIGN.md) planning scenario.

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---------|------|---------|
| Requirements + invariant | 0-6 min | Double-entry, holds, linearizable reads, replayability |
| Estimation | 6-12 min | 10K avg / 50K peak TPS; the 2PC math; ~1.7 TB/day ledger |
| Data model | 12-19 min | `ledger_entries` log as truth; `accounts` as materialized view |
| Architecture | 19-30 min | Event sourcing per shard, Raft groups, WAL + LSM |
| Cross-shard transfers | 30-38 min | Try-Confirm-Cancel with the symmetrical invariant |
| Edge cases + wrap-up | 38-45 min | Orchestrator crash, idempotent retries, hot accounts, archival |

## Introduction

> Say: "To support 50,000 peak TPS for a digital wallet, we cannot rely on a traditional monolithic RDBMS using 2-Phase Commit. The cross-node lock contention would crush our throughput to under 3,000 TPS. Instead, we must shard the accounts and use Event Sourcing backed by Raft consensus for high-throughput, lock-free writes."

Expand it: a single RDBMS node sustains roughly 1,000-3,000 transactional TPS, so a naive 2PC design needs 20-50 database nodes coordinating locks - brittle exactly at peak. Event sourcing (append-only WAL + LSM state, RocksDB-class) reaches 10K-50K TPS per node, so 5-10 Raft shard groups of 3-5 replicas carry the load with headroom.

## Handling Distributed Transactions

> Say: "For transactions crossing two different shards, we will use a Try-Confirm/Cancel pattern. To guarantee we never artificially create money during a partial failure or network timeout, we establish a strict symmetrical invariant: both the source and destination shards must successfully complete the TRY phase (reserving funds and validating state) before any CONFIRM is sent to either shard. This prevents money duplication if a destination credit succeeds but the network response drops."

Expand it: TRY on the source moves funds to `held_balance`; TRY on the destination validates it can accept. If both succeed, CONFIRM deducts from held and credits the destination. If either fails or times out, CANCEL returns held funds. An orchestrator crash mid-flow is recovered by scanning in-doubt transactions and issuing CANCEL - the invariant guarantees no partial commit exists to reconcile.

## Auditability and Recovery

> Say: "Because financial correctness is paramount, the materialized `accounts` table is not our source of truth. Our source of truth is the immutable Write-Ahead Log of ledger entries. If the account state is ever corrupted or lost, we can completely rebuild the exact financial state to the penny by replaying the event log."

Expand it: every transfer appends one debit and one credit in a single atomic WAL append, so sum(debits) == sum(credits) holds by construction. Same-shard transfers are one atomic append updating both balances. At ~20 MB/s peak (50K TPS x 2 entries x 200 bytes), the ledger grows ~1.7 TB/day, so sealed segments are archived to object storage with checksums while recent windows stay hot.

## Idempotency

> Say: "At this scale, network retries are guaranteed. We will mandate an `idempotency_key` on all mutation APIs, caching it in a fast key-value store like Redis to reject duplicate inflight requests immediately, while also persisting it in the ledger log to prevent long-term double-spending."

Expand it: the client contract is "same key for the same logical transfer, forever." A dropped connection is resumed by retrying with the original key - the orchestrator either replays the stored result or executes the transfer once. `409` on a key collision with a different payload.

## Handling Holds

> Say: "Balance holds are first-class: a hold moves funds from `balance` to `held_balance` on the account row, so a pending authorization can never be double-spent while capture is outstanding. Capture converts the hold into ledger entries; expiry or cancel releases it back."

This is the same state machine TC/C uses internally for cross-shard transfers, which means the wallet's two hardest features share one mechanism.

## Numbers to Have on Call

- 10K avg / 50K peak TPS; ~1-3K TPS per RDBMS node; 10K-50K TPS per event-sourced node.
- 5-10 Raft groups, 3-5 replicas each; balance reads on the Raft leader for linearizability.
- 50K TPS x 2 entries x 200 bytes = ~20 MB/s peak = ~1.7 TB/day of ledger.
- Reads < 50ms, writes < 100ms, 99.99% availability.
- DECIMAL(18,4) money columns; `held_balance` separate from `balance`.

## Hot Accounts

> Say: "One hot account - a charity during a telethon - caps at single-partition write speed because Raft serializes its mutations. We split it into per-shard sub-accounts that donations are load-balanced across, with a periodic rollup into the logical balance. Reads stay linearizable at the leader; the rollup never touches inflight holds."

## Beginner vs Staff

### Beginner
- Walks the happy-path transfer and stops.
### Staff
- Opens with the invariant, kills 2PC with arithmetic, and has the crash-recovery walk-through rehearsed - TRY-source-only resolves to CANCEL, and replay rebuilds state to the penny.
- Closes by naming what may relax (notifications, reporting) and what may never relax (double-entry, idempotency, linearizable balance reads).
