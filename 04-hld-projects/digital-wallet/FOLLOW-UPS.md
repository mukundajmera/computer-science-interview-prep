# Digital Wallet & Transactional Ledger - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 10K avg / 50K peak TPS, 5-10 Raft shard groups, ~1.7 TB/day of ledger.)

## Mid level

1. **Why can't a standard RDBMS with 2-Phase Commit handle this?**
   - **Expected direction:** A single RDBMS node sustains ~1,000-3,000 TPS under transactional locking; 50K peak TPS would need 20-50 nodes in cross-node 2PC, where lock contention and coordinator stalls crush throughput and make every partition a global pause. Event sourcing (append-only WAL + LSM state via RocksDB) reaches 10K-50K TPS per node, so a few Raft groups carry the whole load.
   - **Probe:** "What specifically fails at 50K TPS - the disk, the network, or the locks?" (The locks: cross-node contention and 2PC blocking on coordinator failure.)

2. **If a user initiates a transfer but their network drops before receiving the response, how do they safely resume without risking a double charge?**
   - **Expected direction:** The client retries with the SAME `idempotency_key`. The orchestrator checks the idempotency store (fast Redis layer for inflight dedupe, durable record in the ledger log for the long term): if the transfer committed, the stored result is replayed; if it never started, it executes now. The user never issues a fresh key for the same logical transfer.

3. **What is the sum-of-debits-equals-credits invariant actually enforced by?**
   - **Expected direction:** Every transfer appends exactly one debit and one credit entry in a single atomic WAL append on the shard (same-shard case), so the invariant holds by construction, not by periodic audit. Reconciliation jobs still verify it continuously as a corruption tripwire.

## Senior level

1. **Handling Hot Accounts:** How do you handle extreme write contention on a single "hot" account (e.g., a massive charity receiving thousands of small donations per second)?
   - **Expected direction:** A Raft group's throughput is per-partition, so one hot account caps at single-partition speed. Standard escapes: split the hot account into sub-accounts (per-shard "charity_1..N") that donors are load-balanced across, with a periodic rollup into the logical balance; or batch credits into micro-batches with a single ledger append. Reads stay linearizable via the Raft leader.

2. **Reconciliation:** Your internal system is highly consistent, but you must interface with external legacy banking networks that process batches overnight. How do you design the reconciliation pipeline?
   - **Expected direction:** Model external movements as pending ledger states: hold/authorize internally at initiation, then a settlement workflow matches the bank's batch file against pending entries by reference ID. Mismatches fall into a reconciliation queue with exact replay from the event log; the internal ledger never treats an unsettled external transfer as final.

3. **Walk me through the exact sequence of events if the orchestrator node crashes immediately after sending the 'TRY' command to the source shard.**
   - **Expected direction:** The source shard has moved funds to `held_balance`; nothing has committed. A new orchestrator (or recovery process) scans in-doubt transactions: the transaction record shows TRY-source-only, so it issues CANCEL to the source shard, moving `held_balance` back to `balance`. The symmetrical invariant - both TRYs complete before any CONFIRM - means a crash at this point can never have credited the destination, so no money is created or lost.

## Staff level

1. **Cross-Region Replication:** How do you adapt your Raft groups if the system must operate across three geographically dispersed data centers?
   - **Expected direction:** Keep Raft groups but place replicas across regions and accept WAN latency on the commit quorum for writes (~one cross-region RTT on the 100ms write budget); pin each shard group's leader to the region owning most of its traffic. Never run active-active writers on the same account across regions - that reintroduces the consistency problem Raft exists to solve. Reads can be served from local followers only if linearizability is relaxed for that read class, which balance reads usually cannot do.

2. **With 1.7 TB of ledger data generated daily, what is your archival strategy, and how do you serve historical audit queries for transactions from 5 years ago?**
   - **Expected direction:** The WAL is immutable, so archival is copy, not export: snapshot sealed segments to object storage with checksums, keep hot segments on RocksDB for recent windows. Audit queries run against archived segments (or a separate analytics replica rebuilt by replay), never against the live Raft leaders. Retention is driven by compliance, and the materialized `accounts` view can always be re-derived to the penny.

3. **Where can this design relax, and where can it never relax?**
   - **Expected direction:** Never: double-entry invariant, idempotency, fail-closed behavior, and leader-linearizable balance reads - financial correctness is the product. Relaxed candidates: notification/analytics fanout (async), reporting freshness, and - only in explicitly scoped variants like gaming micro-transactions - batched eventual-consistency writes where sub-cent economics justify it.

## Variants and extensions

- **Multi-Currency & Exchange:** Extending the system to support real-time currency exchange rates during transfers.
- **Crypto Wallet:** Modifying the ledger to support UTXO (Unspent Transaction Output) models for blockchain integration.
- **Micro-transactions / Gaming:** Optimizing the ledger for incredibly high volume, sub-cent transactions where eventual consistency (batched writes) might be permissible to save storage costs.

## Interviewer probes to prepare

- "Walk me through the exact sequence of events if the orchestrator node crashes immediately after sending the 'TRY' command to the source shard."
- "If a user initiates a transfer but their network drops before receiving the response, how do they safely resume without risking a double charge?"
- "With 1.7 TB of ledger data generated daily, what is your archival strategy, and how do you serve historical audit queries for transactions from 5 years ago?"

## Beginner vs Staff

### Beginner
- Answers each question with a new component.
### Staff
- Answers from the invariant first - no money created, deleted, or lost - and shows each mechanism as a consequence of it.
