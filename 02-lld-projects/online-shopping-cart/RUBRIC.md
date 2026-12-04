# Online Shopping Cart - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies catalog, cart operations, coupons, tax, shipping, inventory reservation, checkout, and abandonment |
| Cart and pricing model | 25% | Separates cart items, price snapshots, coupons, pricing engine, tax, shipping, and order totals |
| Inventory and checkout correctness | 25% | Checks stock, reserves during checkout, releases on failure/timeout, and deducts only after payment success |
| Extensibility boundaries | 20% | Uses strategy/factory/decorator-style seams for discounts, coupons, product bundles, and price modifiers |
| Concurrency and communication | 15% | Explains cart locking, atomic inventory operations, coupon usage limits, and order creation tradeoffs |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: starts coding from the first paragraph of the prompt. Solid: asks the clarifying questions listed in PROBLEM.md. Strong: also pins down the answers this unit encodes - one coupon per cart in Java v2, up to three coupons under validator rules in Java v3, and inventory reserved at add-to-cart with a 15-minute hold TTL in Java v3.
- **Cart and pricing model.** Weak: a product list with a running total field. Solid: a separate `CartItem` with quantity and a price snapshot, as both languages do (`priceAtAdd` / `price_at_add`). Strong: a stateless pricing engine that orders subtotal, discount, tax, then shipping and can explain why, matching Java v2's `PricingEngine` (8% tax on the discounted amount, free shipping at $100 or more).
- **Inventory and checkout correctness.** Weak: deducts stock at add-to-cart (no version here does this; it is the classic failure the design avoids). Solid: checks stock before add and deducts at checkout, as Java v1 does (`checkStock` on add, `deductStock` at checkout). Strong: reserves with expiry and releases on failure - Java v3's cross-warehouse holds with a 15-minute TTL - and names the payment-failure rollback. Python v3's `Inventory` also has per-user `reserve`/`release` methods, but they carry no expiry and only the unit tests call them, so cite them as an unused API, not as wired behavior.
- **Extensibility boundaries.** Weak: discount if/else chains inside the cart. Solid: a `DiscountStrategy` seam. Strong: shows where a new coupon type plugs in without touching checkout, for example extending the Java v3 `CouponValidator` rules.
- **Concurrency and communication.** Weak: "make it synchronized." Solid: names the shared structures (Java v3's `ConcurrentHashMap` cart registry plus each `Cart`'s own concurrent collections, Python v3's per-cart `RLock`). Strong: picks lock granularity deliberately and says which language each mechanism belongs to.

## Performance bands
- `1/5`: cart as a product list with totals recalculated by scattered conditionals.
- `3/5`: working cart, coupon, and checkout flow with basic inventory validation.
- `5/5`: transaction-aware checkout with price snapshot, pricing engine boundaries, inventory reservation, rollback paths, and concurrency tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Inventory Management rubric](../inventory-management/RUBRIC.md)
