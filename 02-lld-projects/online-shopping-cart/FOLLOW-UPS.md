# Online Shopping Cart - Follow-Up Questions

## Follow-up questions
1. What happens if product price changes after an item was added to the cart?
2. How would you reserve inventory during checkout without holding stock for abandoned carts?
3. How would you support multiple coupons while keeping discount rules understandable?
4. What should happen if payment succeeds but order creation or inventory deduction fails?
5. How would you make cart updates thread-safe for the same user session?

### Strong-answer outlines

**1. Price changes after add-to-cart.** Outline: the design keeps a snapshot (`priceAtAdd` on `CartItem` in Java v2/v3, `price_at_add` in Python v2/v3 `shopping_entities.py`), so the cart total stays stable during a session; at checkout, compare the snapshot with the current product price and either honor the snapshot, re-price with notice, or show the delta. Trade-off to name: a snapshot gives session stability but can charge a stale price; re-pricing at checkout stays fresh but surprises the user.

**2. Reserving inventory without stranding stock.** Outline: reserve late, or reserve early with an expiry. Java v3 reserves at add-to-cart across warehouses through `InventoryManager` holds with a 15-minute TTL and commits the holds at checkout; Python v3 keeps per-user reservations inside `Inventory` (`shopping_entities.py`) with `reserve`/`release` under an `RLock`. Trade-off: early reservation prevents checkout failures but ties up stock until expiry; late reservation keeps stock free but can fail at checkout.

**3. Multiple coupons with understandable rules.** Outline: Java v2 allows one coupon per cart (`Cart.getAppliedCoupon`); Java v3 adds a `CouponValidator` that rejects a duplicate code, allows at most one percentage coupon, and caps a cart at three coupons. Trade-off: a small ordered rule list stays explainable; arbitrary stacking needs an explicit conflict policy.

**4. Payment succeeds but order creation or deduction fails.** Outline: define a rollback order - release holds, refund or void the payment, keep the cart intact for retry. In Java v3, `checkout` collects a `success` flag while committing holds but never acts on it, so the rollback path is the gap to discuss. Trade-off: compensating actions are eventually consistent; one big transaction is simpler but couples cart, inventory, and payment.

**5. Thread-safe cart updates for one session.** Outline: Java v3 stores carts in a `ConcurrentHashMap`; Python v3 guards each `Cart` with an `RLock`. Trade-off: a per-cart lock serializes one user's own updates, which is usually fine, while a global lock would bottleneck unrelated users.

## Variants and extensions
1. Saved carts, wishlists, and guest checkout conversion.
2. Buy-X-get-Y, category-specific, and max-discount coupon strategies.
3. Shipping calculators based on weight and destination.
4. Event history for cart abandonment and order audit.

## Interviewer probes to prepare
- "When is inventory reserved versus deducted?"
- "What amount is charged if the product price changes?"
- "Where do coupon usage limits become atomic?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
