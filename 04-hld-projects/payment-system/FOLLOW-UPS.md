# Payment System — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 15K TPS peak payment intents, 1.5x callback volume, p95 < 800ms authorization, zero double-charges.)

## Mid level

1. **Why is a gateway timeout NOT a failure?**
   - **Expected direction:** A timeout means the local system lacks evidence - the gateway may have authorized. Mark the transaction `unknown`, keep the intent in `processing` (never invent a `processing_unknown` authoritative state), enqueue a status poll, and let reconciliation against provider records resolve it. Declaring failure and retrying risks the exact double-charge the system exists to prevent.
   - **Probe:** "When can the intent finally move to `failed`?" (Only on provider evidence: a hard decline, or a reconciliation record confirming no charge.)

2. **How do client retries stay safe?**
   - **Expected direction:** `Idempotency-Key` on every mutating API. Same key + same payload hash replays the stored response; same key + different payload is a `409 duplicate_idempotency_key`. The record outlives the request (retry window plus dispute window), and only the lock owner may dispatch the external side effect.

3. **Which controls enforce PCI scope minimization in this architecture?**
   - **Expected direction:** Use gateway-hosted fields or tokenized payment methods, never store PAN/CVV in core services, isolate gateway adapters, redact logs, and keep audit trails around token use rather than raw card data.

## Senior level

1. **How do you support partial capture and multiple captures per authorization?**
   - **Expected direction:** Model `authorization_amount`, `captured_amount`, and one or more `capture` transactions under the same payment intent. The state remains `authorized` or `partially_captured` until captured amount reaches the authorization limit or the authorization expires. Each capture is its own transaction with its own idempotency boundary.

2. **What architecture changes are needed for multi-currency and FX conversion?**
   - **Expected direction:** Add an FX quote service that records quote id, rate, source currency, target currency, expiry, and rounding rule. Store the original amount, settlement amount, and accounting amount separately so refunds and disputes can replay the same conversion basis.

3. **How would you model chargeback/dispute workflows and evidence retention?**
   - **Expected direction:** Create a `dispute` aggregate linked to payment intent, transaction, merchant, evidence bundle, deadline, and provider case id. Retain signed evidence and webhook history for the required dispute window, and keep dispute state separate from payment capture state.

4. **Why must the local records commit BEFORE the gateway call?**
   - **Expected direction:** The persistence invariant: no external gateway call is dispatched unless the intent, transaction, event, idempotency, and outbox records explaining the attempt are already durable. A crash after the provider call but before a local commit would create money movement the system cannot explain - the one unforgivable state.

## Staff level

1. **Out-of-order webhooks: a `refund_succeeded` callback arrives before the original `authorized` callback. What does the handler do?**
   - **Expected direction:** Dedupe by `(gateway_id, provider_event_id)`, verify signatures, and apply only legal transitions from the CURRENT persisted state. An event that does not map to a legal transition is parked (not applied, not dropped) and re-evaluated when the missing earlier events arrive - provider event order is a delivery property, not a business truth.

2. **How do you roll out a new payment gateway with safe traffic shifting?**
   - **Expected direction:** Use a gateway router with merchant/region/card-bin rules, shadow authorization where legally safe, percentage rollout, per-gateway circuit breakers, and instant rollback to the previous adapter. Compare approval rate, timeout rate, hard-decline mix, and reconciliation mismatches before increasing traffic.

2. **Design the reconciliation pipeline against provider settlement data.**
   - **Expected direction:** Settlement files are the highest-authority evidence. Match by `gateway_ref` into `reconciliation_record` rows with `difference_type` (missing locally, missing at provider, amount/status mismatch); auto-resolve clean matches, queue mismatches for operators, and let provider evidence drive terminal transitions for `unknown` transactions. Reconciliation runs continuously, not as a nightly afterthought - at 15K TPS peak, a 0.1% mismatch rate is a stream of real money.

3. **Where can consistency relax in this system, and where can it never relax?**
   - **Expected direction:** Never relax: idempotency, the persistence invariant, legal state transitions, terminal-state finality. Safe to relax: read projections (a `processing_unknown` label is a read-model convenience, not a state), analytics, notification fanout, and settlement-file freshness within the provider's delivery window.

## Interviewer probes to prepare

- "Walk me through the exact state transitions when the gateway times out, then the webhook for that authorization arrives 40 seconds later." (Transaction was `unknown`; the signed, deduped webhook is legal evidence for `processing -> authorized`; intent transitions normally.)
- "A client retries a refund with the same idempotency key but a different amount. What happens?" (`409 duplicate_idempotency_key` - payload hash mismatch; no refund is issued.)
- "Your risk/fraud service is down. Do you fail open or closed?" (Decide explicitly: fail closed, fail open for low-risk merchants with post-hoc review, or route to manual review - but "it depends" without a policy is the weak answer.)

## Follow-up scoring signals

Strong answers preserve the core state machine and idempotency rules while adding the extension. Weak answers bolt on side services without explaining how they affect settlement, reconciliation, rollback, or audit evidence.

## Beginner vs Staff

### Beginner
- Answers by adding features.
### Staff
- Answers by extending the state machine and evidence model - and states what happens to audit and reconciliation before writing any code.
- Volunteers the timeout-means-unknown rule and the persist-before-dispatch invariant without being asked.
