# Inventory Management — Interview Scoring Rubric

| # | Dimension | Weight | Key Signal |
|---|-----------|--------|------------|
| 1 | Requirements Clarity | 15% | Correct scope boundaries and assumptions |
| 2 | Entity Modeling | 25% | Clear `InventoryManager`/`Warehouse` split |
| 3 | Invariant Handling | 25% | No-negative-stock enforcement and transfer correctness |
| 4 | Extensibility | 20% | Pluggable alerting, clean API growth path |
| 5 | Concurrency & Communication | 15% | Thread-safe mutations and clear tradeoffs |

## Score Anchors

### 1 — Weak
- Missing invariants.
- Overloaded god-class design.
- No transfer correctness discussion.

### 3 — Acceptable
- Correct core entities and operations.
- Basic invariant checks.
- Mentions concurrency concerns.

### 5 — Strong
- Explicit invariants and failure contracts.
- Atomic transfer flow with deadlock-safe locking strategy.
- Alerting extension discussed without coupling core domain to transport.

### Dimension by dimension

**Requirements clarity.** Weak: assumes fractional units or a distributed store without asking. Strong: asks whether alerts fire on every mutation or on crossing, and whether reservations are needed.

**Entity modeling.** Weak: one class with nested maps. Strong: `InventoryManager` orchestrates, `Warehouse` owns its stock and alerts, `AlertListener` is an interface.

**Invariant handling.** Weak: removes stock without a check. Solid: rejects a removal that would go negative. Strong: also validates positive quantities and shows that a failed transfer leaves both warehouses unchanged.

**Extensibility.** Weak: prints from inside `Warehouse`. Strong: the listener is injected, and reservations (v2 `reserve_stock`, `commit_reservation`, `release_reservation`) show how stock holds are added without changing the core.

**Concurrency and communication.** Weak: says "add a lock". Solid: one lock per warehouse. Strong: sorts lock order by warehouse id to avoid deadlock and names the single-process limit.

### Signals worth rewarding

- The candidate states the alert rule from the code: the listener fires when the quantity is below the threshold after any add, remove or alert registration, so a listener can be called many times for one low level.
- The candidate notices that the Python v2 `check_availability` does not reject a zero or negative required quantity, while the Python v1 and v3 versions do.
- The candidate says a transfer is atomic only inside one process, and what would replace the locks across machines.

### Common deductions

Deduct for printing from inside the domain classes, for locking the whole manager on every call, and for claiming a reservation is the same as a removal when the v2 code also keeps a reservation record that can be released.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
