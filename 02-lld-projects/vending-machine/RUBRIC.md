# Vending Machine - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies payment methods, denominations, exact-change behavior, refunds, and admin scope |
| State modeling | 25% | Uses explicit states to prevent invalid dispense, selection, and cancellation flows |
| Transaction correctness | 25% | Preserves money/product consistency across payment, selection, dispense, change, and refund |
| Inventory and change handling | 20% | Checks stock and change availability before committing irreversible steps |
| Extensibility and communication | 15% | Explains payment strategy, admin operations, and v3 concurrency without overbuilding v1 |

### What weak, solid and strong look like per criterion
- **Requirements clarity.** Weak: assumes coins only and always-exact change. Solid: asks about denominations, refunds, restock and out-of-stock handling. Strong: also pins one transaction per machine, what happens on a dispense failure, and who may restock mid-transaction.
- **State modeling.** Weak: one method with boolean flags. Solid: explicit `IDLE -> HAS_MONEY -> PRODUCT_SELECTED -> IDLE` transitions with per-state behavior, as both languages implement. Strong: can say which operations each state rejects (insert in `PRODUCT_SELECTED` just adds to the balance; dispense is only valid after selection) and why cancel is a refund only before commit.
- **Transaction correctness.** Weak: debits the balance when the product is selected. Solid: inserted funds stay refundable until dispense commits; change is computed from a stock copy and deducted only when exact change is possible. Strong: also covers the out-of-stock race at dispense (return to `HAS_MONEY`, balance intact) and cancel returning the exact inserted coins.
- **Inventory and change handling.** Weak: one `stock` integer. Solid: separate slot inventory and coin inventory; greedy highest-first change limited by available coins, computed in integer cents. Strong: explains `canMakeChange` at selection time and that greedy-with-limited-stock can fail where a different combination would succeed, so the empty result must be handled.
- **Extensibility and communication.** Weak: "add a switch for card payments". Solid: proposes a payment strategy behind `insertMoney` and notes v2/v3's extra contracts. Strong: is precise that Java v2's `PaymentStrategy` and v3's `DispenseWorkflowPolicy` are unwired sketches, and that only Python v3 implements locking.

## Performance bands
- `1/5`: procedural flow with scattered conditionals and unclear rollback behavior.
- `3/5`: working state machine with basic inventory and change handling.
- `5/5`: transaction-safe state design with explicit failure paths, refund handling, and extensible payment/change policies.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Parking Lot rubric](../parking-lot/RUBRIC.md)
