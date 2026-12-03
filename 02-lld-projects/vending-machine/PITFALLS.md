# Vending Machine - Common Pitfalls

## Common pitfalls
1. Modeling the flow as one large method instead of explicit machine states.
2. Dispensing before proving stock, sufficient payment, and change availability.
3. Losing inserted money on cancel, invalid slot selection, or dispense failure.
4. Mixing product inventory and coin inventory into one unclear abstraction.
5. Ignoring the one-transaction-per-machine constraint when discussing concurrency.
6. Checking change availability at dispense instead of at selection. The implementations check `canMakeChange` inside `selectProduct` (Java `HasMoneyState`, Python v1's equivalent) before accepting the selection; checking after payment strands the customer with money in the machine.
7. Making change with money you do not have. `getChange` computes greedily on a copy of the coin stock, returns empty if the exact amount cannot be made, and only then deducts real stock (Java `Inventory`, Python `inventory.py`). Forgetting stock limits hands out IOUs.
8. Using floating point for money. Both languages convert to integer cents (`Math.round(amount * 100)` / `round(...)`) before comparing; `0.1 + 0.2 != 0.3` in doubles, and a price comparison written on raw doubles eventually drops a valid purchase.
9. Claiming thread safety from the version label. Java's machine and state files are byte-identical across v1, v2 and v3 with no synchronization; only Python v3 has a transaction lock. Java v2's `PaymentStrategy` and v3's `DispenseWorkflowPolicy` exist but are never called by the machine.
10. Ignoring the out-of-stock race after selection. `slot.dispenseOne()` can still return null at dispense time; the code returns to `HasMoneyState` with the balance intact. A design that debits first and checks later double-spends the customer's balance.

## Why these fail interviews
- They make invalid transitions possible and hard to test.
- They risk money loss or double dispense in partial-failure paths.
- They blur where payment, inventory, and state responsibilities belong.

## Mitigations
- Name the allowed transitions from `IDLE` to `HAS_MONEY` to selection/dispense and back.
- Validate stock, balance, and change before reducing inventory.
- Keep inserted funds refundable until dispense is committed.
- Separate slot inventory from coin/change inventory.
- Check `canMakeChange` when the product is selected, not at dispense.
- Convert money to integer cents at the boundary; never compare raw doubles.
- Name the exact language and version before claiming a concurrency feature.
- Keep inserted funds on the transaction until dispense commits, so cancel is a simple refund of that list.
- Trace the failure paths - out of stock at dispense, change impossible, cancel with zero balance - before naming the design done.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Design patterns](../../01-design-patterns/README.md)
