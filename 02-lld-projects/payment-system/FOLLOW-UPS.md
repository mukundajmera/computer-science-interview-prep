# Payment System - Follow-Up Questions

## Follow-up questions
1. How would you add partial capture support while preserving state-machine invariants?
2. What recovery logic is needed when the gateway outcome is unknown after a timeout?
3. How would you process duplicate or out-of-order callbacks without corrupting the intent state?
4. Which interfaces should become remote services in a distributed payment architecture?
5. How would you evolve API versions without breaking idempotency contracts?

### Strong-answer outlines

**1. Partial capture with state-machine invariants.** Outline: add AUTHORIZED and PARTIALLY_CAPTURED states and record each capture as its own immutable transaction line, so the captured total never exceeds the authorized amount. Trade-off to name: more states and records to reconcile versus simpler full capture. Today no version has AUTHORIZED or CAPTURED states, so this is new design, not an extension of existing transitions.

**2. Recovery when the gateway outcome is unknown.** Outline: keep the transaction in GATEWAY_PENDING and answer PENDING, as v2/v3 do on an ambiguous timeout, then resolve asynchronously - v3's `ReconciliationService.resolveTimeout` pushes the final status through `handleWebhook`. Trade-off: polling the gateway resolves faster but adds calls; waiting for the callback is cheaper but can leave the intent pending for a long time.

**3. Duplicate or out-of-order callbacks.** Outline: treat terminal states as walls. Java v2/v3 synchronize on the transaction and ignore any transition once the state is COMPLETED, DECLINED, or FAILED; Python v3 does the same check under one service lock. Trade-off: this last-writer-wins rule is safe for terminal states but says nothing about ordering among non-terminal updates, which a fuller design would need.

**4. Interfaces that become remote services.** Outline: the idempotency store, the gateway adapter, and the ledger are the natural boundaries - each already has a narrow contract in v2/v3. Trade-off: remoteness buys isolation and independent scaling, but turns a synchronized method call into a network hop with its own failure modes.

**5. Evolving APIs without breaking idempotency.** Outline: keep the payload comparison strict. Both languages hash `amount-currency-token` and reject a repeated key with a changed payload (Java throws `IllegalArgumentException`, Python raises `ValueError`); both answer IN_PROGRESS for a key still being processed. Trade-off: strict hashing is honest but forces clients to mint a new key for any legitimate change.

## Variants and extensions
1. Tenant-specific gateway routing and risk policy hooks.
2. Authorization/capture separation with refund and dispute workflows.
3. Reconciliation batches that compare ledger records against gateway reports.
4. Outbox-backed event publication after payment state changes.

## Interviewer probes to prepare
- "What is the source of truth for payment state?"
- "How do you represent an uncertain gateway result?"
- "Where do idempotency and reconciliation intersect?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
