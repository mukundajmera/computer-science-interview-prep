# Payment System - Common Pitfalls

## Common pitfalls
1. Treating gateway timeout as a terminal payment failure.
2. Updating payment status before validating the idempotency key and legal transition.
3. Relying on mutable current state without immutable transaction records for reconciliation.
4. Trusting callback order from gateway providers.
5. Mixing API, orchestration, gateway routing, risk policy, and persistence in one class.

6. **Quoting state names from the docs instead of the code.** What goes wrong: the candidate designs around AUTHORIZED/CAPTURED/REFUNDED, which exist in no version; v1 (both languages) has CREATED/RUNNING/SUCCEEDED/FAILED, and v2/v3 have INITIATED/GATEWAY_PENDING/COMPLETED/DECLINED/FAILED. How to notice: read the enum before naming transitions. Fix: name the version when naming a state.
7. **Presenting v1 as a working payment flow.** In both languages, v1's `PaymentService` is an id/`describe` baseline with no intent, gateway, or transition logic; the orchestration starts in v2's `PaymentOrchestrator`. Why it happens: the version roadmap reads like a feature list. Fix: anchor the walkthrough in v2 and say so.
8. **Assuming every named class is implemented.** Java v3's `LedgerService`, `OutboxPublisher`, `TokenVault`, `DisputeManager`, and `LedgerEntry`, and their Python v3 counterparts, are id/`describe` stubs; the v3 logic lives in `PaymentService` and a `ReconciliationService` that delegates to `handleWebhook`, while `CircuitBreakerGatewayClient` is a fake gateway client - an amount switch (2000 decline, 3000 timeout, 4000 crash) with no breaker inside. Fix: open the file before claiming the behavior.
11. **Letting a duplicate in-flight key double-charge (v2).** In v2 (both languages), `checkOrAcquire`/`check_or_acquire` returns the entry's null response for a key still being processed, and the orchestrator treats null as new, so a concurrent duplicate hits the gateway again. Why it happens: the store records the key but has no in-progress state. Notice it by tracing a duplicate that arrives before `saveResponse`. Fix: v3's answer - return IN_PROGRESS instead of null.
9. **Failing a payment on an ambiguous timeout.** What goes wrong: a timeout is treated as a decline, and a retry double-charges. In v2/v3 (both languages) the code answers PENDING and leaves the state GATEWAY_PENDING; only a non-timeout exception sets FAILED. Notice it by reading the catch path, not the happy path.
10. **Replaying idempotent responses without checking the payload.** Both languages hash `amount-currency-token` on every repeated key and throw on mismatch (Java `IllegalArgumentException`, Python `ValueError`). Skipping that check lets a reused key silently return someone else's result. Fix: compare the payload before replaying, and answer IN_PROGRESS while the first attempt is still running, as v3 does.

## Why these fail interviews
- They lose money-state accuracy during duplicate requests or uncertain gateway outcomes.
- They make audit and reconciliation impossible to explain.
- They hide retry and callback behavior inside untestable integration code.

## Mitigations
- Centralize transition guards for `CREATED`, `AUTHORIZED`, `CAPTURED`, `FAILED`, and `REFUNDED`.
- Record every external interaction before using it to drive reconciliation.
- Route gateway behavior through deterministic adapters and policy interfaces.
- Treat callback handling as deduplication plus ordering validation, not a simple status overwrite.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Workflow orchestration](../../03-hld-concepts/workflow-orchestration/THEORY.md)
