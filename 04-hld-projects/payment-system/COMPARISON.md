# Payment System — Comparison Notes

## How this system differs from its neighbors

| System | Similarity | Key difference |
|---|---|---|
| Realtime Metrics Platform | stream ingestion, aggregation, replay, alerting | metrics tolerate approximate aggregates; payments require exact state transitions and audit evidence |
| Notification Service | async delivery, retries, provider adapters, DLQs | notifications can often retry until success; payments must prevent duplicate money movement |
| Workflow Orchestration | multi-step reliability, sagas, compensating actions | payment gateways are external authorities; reconciliation evidence can override local assumptions |
| Ledger/Wallet System | immutable money movement and balances | payment orchestration talks to external providers; wallet ledgers usually own internal balance truth |

## Design options the architecture weighs

| Decision | Chosen | Alternative | Why |
|:-------|:-------|:------------|:----|
| Timeout semantics | Mark transaction `unknown`, keep intent `processing`, poll + reconcile | Treat timeout as failure and refund/retry immediately | A timeout means no evidence; assuming failure can double-charge when the gateway actually authorized |
| Client path vs settlement path | Synchronous authorize (p95 < 800ms) split from async capture/settlement/reconciliation | One synchronous flow through settlement | Users need fast answers; settlement evidence arrives on provider time, not user time |
| Money-movement trigger | Local intent/transaction/idempotency/outbox records durable BEFORE any gateway call | Call the gateway first, persist after | The persistence invariant: every external attempt must be explainable from local durable records |
| Webhook handling | Signature verification + `provider_event_dedupe` + legal state transitions only | Trust and apply every callback | Provider callbacks are untrusted, retried, and can arrive out of order |
| Card data | Tokenized payment methods, gateway-hosted fields | PAN stored in core services | PCI scope minimization; core services never touch raw card data |

## Where each path lives

| Path | Latency budget | Owns |
|:-----|:---------------|:-----|
| Synchronous client path | p95 < 800ms authorization | Intent creation, idempotency check, risk screen, gateway authorize call, first response |
| Asynchronous settlement path | provider time (minutes to days) | Capture, settlement file ingestion, reconciliation, dispute evidence, payout |
| Webhook path | seconds, at-least-once | Provider event verification, dedupe, legal state transitions, outbox fanout |

Splitting these is the load-bearing boundary: the user gets a fast answer, the books get exact answers, and neither waits on the other.

## "Why not just use a gateway?" 

A gateway processes cards; it does not run your state machine, your idempotency boundary, your ledger, your refunds, or your reconciliation. This design is the layer that makes one or more gateways safe to use: provider adapters behind a router, local durable records before every external call, and settlement evidence that can override local assumptions.

## Migration and reuse
- Reuse queue + idempotency + DLQ patterns.
- Reuse alerting/monitoring controls for operations.
- Isolate control-plane and data-plane concerns early.

## What makes payment harder

Payment interviews punish vague distributed-systems answers because correctness is business-critical. The candidate must explain where money movement is authorized, where internal events are committed, how duplicate evidence is deduped, and how provider settlement records repair local unknown states.

The double-charge target is zero, and it is an invariant, not an SLA: `Idempotency-Key` with payload-hash replay on every mutating API, unique `(merchant_id, idem_key)`, and only the lock owner may dispatch the external side effect.

One more asymmetry worth naming: refunds and captures are separate transactions under one intent, each with its own idempotency boundary - reusing the intent-level key across them would either block legitimate partial captures or allow duplicate refunds.

## Evidence hierarchy

When records disagree, the resolution order is: provider settlement file > provider status poll > signed webhook > local transaction state. Local state is the system of record for intent and orchestration, but the provider is the authority on whether money moved - reconciliation exists precisely to repair the gap between the two.

## Beginner vs Staff

### Beginner
- Compares gateways and frameworks.
### Staff
- Compares evidence models: who is the authority for each state, and what repairs the system when authorities disagree.
