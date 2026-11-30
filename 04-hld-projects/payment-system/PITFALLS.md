# Payment System — Common Pitfalls

Concrete failure modes, with the signal that exposes each and the fix [DESIGN.md](./DESIGN.md) builds in. Scenario: 15K TPS peak intents, 1.5x callback volume, zero-tolerance double-charge invariant.

## Must-fix pitfalls

1. **No idempotency key enforcement for create/confirm/refund APIs.** Client retries are normal; without payload-hash replay semantics, the system can double-charge or return inconsistent responses.
   - *Signal:* two `captured` transactions for one user action; support tickets with duplicate charges.
   - *Fix:* unique `(merchant_id, idem_key)`; same key + same payload hash replays the stored response, different payload is a `409`; only the lock owner dispatches the external call.

2. **Treating gateway timeout as failure.** A timeout means the local system lacks evidence; mark the transaction unknown, poll the provider, and reconcile later.
   - *Signal:* "failed" payments that the provider shows as authorized - the worst reconciliation class.
   - *Fix:* intent stays `processing`, transaction becomes `unknown`; status polling and settlement reconciliation drive the terminal transition from provider evidence only.

3. **Updating balances without immutable ledger/event records.** Mutable rows are not enough for audit, dispute, replay, or settlement mismatch debugging.
   - *Signal:* a dispute arrives and no one can reconstruct the exact sequence of attempts, callbacks, and refunds.
   - *Fix:* append-only transaction/event records with request/response checksums; the persistence invariant - local records durable before any external call.

4. **Missing split between synchronous client path and asynchronous settlement/webhook path.** Financial systems need quick user feedback and slower evidence repair.
   - *Signal:* authorization p95 degrades whenever the settlement or notification pipeline backs up.
   - *Fix:* synchronous authorize (p95 < 800ms) commits intent + outbox; capture, settlement ingestion, and reconciliation run asynchronously on provider time.

5. **Ignoring duplicate/out-of-order webhook delivery.** Providers retry callbacks; the handler must verify signatures, dedupe event ids, and apply legal state transitions only.
   - *Signal:* one authorization producing two `authorized` transitions, or a refund applied before the authorization it belongs to.
   - *Fix:* `provider_event_dedupe` on `(gateway_id, provider_event_id)`; transition guard on the persisted state machine; park events that do not map to a legal transition yet.

6. **No fallback path when risk service is degraded.** Decide whether to fail closed, fail open for low-risk merchants, or route to manual review.
   - *Signal:* a risk-service outage turns into either a revenue outage (everything declined) or a fraud window (everything approved), with no record of which policy ran.
   - *Fix:* an explicit degradation policy per merchant risk tier, recorded on the transaction so reconciliation can audit decisions made under degraded screening.

## Interview traps

- Saying "use a third-party gateway" as the whole design.
- Omitting refunds, partial captures, disputes, or reconciliation until prompted.
- Using a distributed transaction across the gateway boundary.
- Forgetting that webhook payloads are untrusted external input.
- Mixing accounting ledger, payment orchestration, and provider adapters into one service.
- Inventing a `processing_unknown` authoritative state - it is a read-model label; the intent stays `processing` until evidence arrives.

## How to avoid them

- Design around payment state machine transitions and terminal states.
- Persist every external interaction with request/response checksum for audit.
- Add periodic reconciliation jobs against gateway settlement files.
- Keep PCI-sensitive card handling behind tokenization/gateway boundaries.
- Treat `unknown` as a first-class transaction status with an owning recovery process, never as a synonym for `failed`.

## Beginner vs Staff

### Beginner
- Learns these from chargeback tickets.
### Staff
- Names the timeout trap, the webhook trust boundary, and the persistence invariant in the first ten minutes - they are the design, not the edge cases.
- Frames each pitfall as an evidence failure (missing, duplicated, or out-of-order), which is why every fix routes back to durable records and dedupe keys.
