# Vending Machine - Follow-Up Questions

## Follow-up questions
1. How would you handle exact-change-only mode before accepting money?
2. How would you add card or mobile payment without rewriting the state machine?
3. What should happen if dispense fails after payment is accepted?
4. How would admin restock and money collection avoid interfering with a customer transaction?
5. How would you make one machine thread-safe while still supporting many machines?

### Strong-answer outlines
1. **Exact-change-only mode**: the hook already exists - `canMakeChange` is consulted at selection time, before the machine leaves `HAS_MONEY` (Java `HasMoneyState.selectProduct`, Python `vending_machine_state.py`). Exact-change-only mode moves the check earlier: refuse a note or coin whose value exceeds what the coin inventory can break, at insertion. Trade-off to name: early rejection is friendlier but needs the check on the insert path, not just the select path.
2. **Card or mobile payment**: keep the state machine and add a payment strategy behind `insertMoney` - the states only see a credited balance. Java v2 ships a `PaymentStrategy.java` sketch for exactly this, but note it is never referenced by the machine, the states or the demo; wiring it is the answer, not the file's existence. Trade-off: a strategy object keeps states untouched; new states multiply transitions.
3. **Dispense fails after payment**: the current code handles the out-of-stock race by returning to `HasMoneyState` with the balance intact (Java `ProductSelectedState.dispense`, `slot.dispenseOne()` null path). Inserted coins join the coin inventory only at dispense commit, so before commit a refund is just the inserted-coins list - the cancel path. Trade-off: refund-on-failure is safer; retry-with-balance keeps the sale alive.
4. **Admin restock during a transaction**: the one-transaction-per-machine constraint means admin operations must take the same exclusion as a purchase. Python v3's transaction lock serializes a full purchase (acquire on insert, release on dispense or cancel); Java's machine has no locking at all - its v1, v2 and v3 machines are byte-identical. Trade-off: one coarse lock is simple but blocks restocking for a whole purchase.
5. **One machine thread-safe, many machines**: make each `VendingMachine` instance self-synchronized (Python v3's owner-tracking lock) and keep machines independent - the design deliberately avoids a Singleton so many machines coexist. Trade-off: per-machine locks scale by machine count but serialize everything on one machine, including inventory reads.

## Variants and extensions
1. Product categories and dynamic pricing.
2. Transaction history for audits and reconciliation.
3. Low-stock and low-change alerts.
4. Timeout-driven cancellation with automatic refund.

## Interviewer probes to prepare
- "Which operation commits the transaction?"
- "Where do you calculate and reserve change?"
- "Why is State a better fit than nested conditionals here?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
