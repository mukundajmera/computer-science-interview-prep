# Online Shopping Cart - Common Pitfalls

## Common pitfalls
1. Treating cart totals as stored truth instead of deriving them from cart items and pricing rules.
2. Ignoring price changes between add-to-cart and checkout despite the price snapshot design.
3. Deducting inventory when an item is added to cart instead of reserving during checkout.
4. Applying coupons without validity periods, usage limits, minimums, or stacking rules.
5. Losing reserved stock when payment fails, checkout times out, or a cart is abandoned.

6. **Assuming both languages implement the same features.** What goes wrong: coupon and hold behavior gets stated generically, but `python/v2-extended/shopping.py` and `python/v3-optimized/shopping.py` are byte-identical copies of the v1 model file; the real v2/v3 Python code lives in `shopping_entities.py`. Why it happens: the Java roadmap gets generalized. How to notice: diff same-named files across versions and languages. Fix: name the language and file for every behavior claim.
7. **Trusting `addToCart`'s return value.** In Java v3, when reservation fails the service still adds the item and returns `true` (a fallback marked "For tests"), so the cart can promise stock no hold covers. Notice it by reading the `else` branch, not the happy path. Fix: return false, or add the item as unreserved and say which.
8. **Applying tax and shipping in the wrong order.** What goes wrong: taxing the pre-discount subtotal, or charging shipping on a cart that qualifies for free shipping. In Java v2 `PricingEngine`, the discount comes off first, tax is 8% of the discounted amount, and shipping is $5 per kg waived at $100 or more after discount. Notice it by recomputing one worked example by hand.
9. **Counting coupon usage without an atomic step.** Java v3 calls `coupon.use()` during checkout after the price is computed; two concurrent checkouts can both pass validation before either increments the counter. Why it happens: usage looks like bookkeeping, not a race. Fix: treat the usage counter like inventory - validate and increment in one locked step.

## Why these fail interviews
- They make totals, discounts, and order amounts hard to audit.
- They either oversell inventory or hold stock while users browse.
- They under-specify rollback behavior across cart, inventory, payment, and order creation.

## Mitigations
- Keep `CartItem` responsible for quantity and price-at-add, and use a pricing engine for totals.
- Define when current product price overrides or compares against the cart snapshot.
- Reserve inventory during checkout with timeout and release paths.
- Validate coupons through explicit strategy/factory rules before applying discounts.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Design patterns](../../01-design-patterns/README.md)
