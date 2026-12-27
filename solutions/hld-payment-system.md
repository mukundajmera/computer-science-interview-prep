# Payment System — HLD

## The problem in one minute
A payment intent platform orchestrates authorization, capture, refunds, gateway webhooks, and settlement reconciliation while keeping card vaulting behind token services. At 15K payment intents/sec peak and 1.5x callback volume (22.5K webhooks/sec peak, ~1.3B daily transactions), external payment gateways are slow and unreliable. The system must guarantee zero double-charges and full auditability by making local state and events durable before any gateway call, then treating gateways as asynchronous systems.

## Requirements to confirm
- **Functional:** Create payment intents, confirm authorization/capture, issue refunds, ingest signed gateway webhooks, query intent status, and reconcile against provider settlement reports.
- **Non-functional:** 99.99% availability; p95 authorization latency under 800 ms; zero double-charge rate via `Idempotency-Key`; reconciliation lag under 24 hours; immutable audit history.

## Core design
Every mutating endpoint (`POST /payment-intents`, `/confirm`, `/refund`) requires an `Idempotency-Key`. The API stores `idempotency_record` with a payload hash, `state`, `lock_owner`, and `lease_expires_at`: matching completed requests replay the stored response, mismatched payloads return `409`, and only the active lease owner can dispatch a gateway call. Before calling any gateway, the service atomically persists `payment_intent`, `payment_transaction`, an append-only `payment_event`, and an `outbox_message`.

Outbox workers dispatch requests through idempotent gateway adapters. Asynchronous callbacks hit `POST /gateway/webhook`, where signatures are verified and events are deduplicated via `provider_event_dedupe` before applying legal state-machine transitions (`created -> processing -> authorized -> captured -> refund_pending -> refunded/partially_refunded`, or terminal `failed`). Status reads (`GET /payment-intents/{id}`) hit a projection rebuilt from `payment_event`.

## Key trade-offs
- **Durable local state + async outbox/reconciliation vs. a thin synchronous gateway wrapper:** Persisting intent and outbox records first adds operational complexity, but prevents lost attempts and double-charges when gateways time out.
- **Lease-backed idempotency locking vs. stateless retries:** Locking `in_progress` keys with a lease owner ensures concurrent client retries never trigger duplicate charges.
- **Append-only `payment_event` ledger + projections vs. mutable status rows:** Keeping an immutable event log makes auditability and projection rebuilds straightforward.

## Failure modes and follow-ups
- **Gateway timeout with unknown outcome:** Keep `payment_intent.state` as `processing` (exposed as `processing_unknown` in projections), mark `payment_transaction.status` as `unknown`, return `202`, and resolve via status polling and reconciliation.
- **Duplicate webhooks or concurrent retries:** Deduplicate by `(gateway_id, provider_event_id)` in `provider_event_dedupe` and validate every state transition before updating projections.
- **Settlement mismatch with provider files:** Daily `reconciliation_record` jobs compare internal state against provider settlements and alert operators within the 24-hour SLA.

## Go deeper
To view the complete coach answer, see the [Strong Answer](../04-hld-projects/payment-system/STRONG-ANSWER.md).
