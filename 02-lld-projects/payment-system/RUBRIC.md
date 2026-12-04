# Payment System - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies intent creation, confirmation, refund, callback, and reconciliation scope |
| Domain model quality | 20% | Separates payment intent, immutable transaction records, gateway adapter, and reconciliation records |
| State and idempotency correctness | 25% | Enforces legal status transitions and idempotency keys centrally |
| Gateway reliability | 25% | Handles retries, duplicate/out-of-order callbacks, unknown outcomes, and recovery checkpoints explicitly |
| Extensibility and communication | 15% | Explains v1 to v3 evolution through policy hooks, concurrency, and reconciliation without adding live network dependencies |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: restates the prompt. Solid: asks about partial capture, refunds, callback ordering, and recovery. Strong: also pins down what the shipped code actually does - five states in v2/v3, no AUTHORIZED/CAPTURED/REFUNDED in any version - and designs from there.
- **Domain model quality.** Weak: one `PaymentManager` class does everything. Solid: separates request, transaction record, idempotency store, and gateway adapter, as v2 does. Strong: names which v3 pieces are real (`PaymentService`, gateway client, reconciliation delegate) and which are stubs awaiting design (ledger, outbox, token vault, disputes).
- **State and idempotency correctness.** Weak: overwrites status fields directly. Solid: centralizes transitions with guards, as the synchronized per-transaction blocks in Java v2/v3 do. Strong: adds the payload-hash check on repeated keys and the IN_PROGRESS answer for in-flight duplicates, and can show both in the Python v3 lock-based version too.
- **Gateway reliability.** Weak: retries immediately on timeout. Solid: distinguishes decline (amount 2000 in the fakes), ambiguous timeout (3000, answered PENDING), and crash (4000 in v3, set FAILED). Strong: designs the recovery path - `resolveTimeout`/`resolve_timeout` through `handleWebhook`/`handle_webhook` - and states the terminal-state wall for callbacks.
- **Extensibility and communication.** Weak: "add more gateways later." Solid: points to the strategy and policy seams (`GatewayRouterStrategy`, `RiskRule`, `RetryPolicy`) while noting the last two are stubs. Strong: narrates v1 to v3 as progressive hardening of one contract and names the language and version behind each claim.

## Performance bands
- `1/5`: direct gateway call wrapper with mutable status and no idempotency model.
- `3/5`: working payment flow with basic retries but weak callback ordering and reconciliation story.
- `5/5`: state-safe orchestration with immutable audit records, deterministic gateway boundaries, and clear recovery tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [HLD Payment System](../../04-hld-projects/payment-system/)
