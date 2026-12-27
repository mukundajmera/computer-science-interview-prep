# 🏆 Coach Answer: Online Shopping Cart — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute
Design an in-memory online shopping cart system covering product browsing, cart item management, inventory reservation across warehouses, coupon validation, and checkout price calculation (subtotal, discounts, regional tax, and weight/destination shipping). In the reference interaction, adding a $999.99 laptop and two $29.99 mice, applying a 10% `SAVE10` coupon, and checking out with 8% tax and $9.99 shipping yields a $1,040.29 total. Multi-currency and external payment gateways are out of scope.

## Requirements to confirm
- **Functional:** Create carts (`createCart`), add/remove/update items (`addToCart`) with stock validation, apply promotional coupons (`applyCoupon`) with configurable stacking rules, and convert a cart to an order (`checkout` returning `PriceSummary`).
- **Non-functional:** Thread-safe concurrent cart updates, accurate inventory consistency so overselling cannot happen at checkout, fast O(W) add and O(N) checkout operations, and automatic cleanup of expired inventory holds (e.g., 15-minute TTL).

## Core design
Active carts are stored in a `ConcurrentHashMap` keyed by `CartID`, and each `Cart` holds its `CartItem`s in a `ConcurrentHashMap` for fast updates alongside a `CopyOnWriteArrayList` for applied `Coupon`s and `InventoryHold` IDs (since reads outnumber writes). `InventoryManager` tracks stock across `Warehouse`s in a `ConcurrentHashMap` and creates temporary `InventoryHold`s with a 15-minute TTL when `addToCart` validates availability—scanning up to W warehouses in O(W) time. At `checkout`, `PricingEngine` iterates over the N unique `CartItem`s in O(N) time, commits the holds, applies coupon discounts, adds tax and shipping, and returns a `PriceSummary`.

## Key trade-offs
- **In-memory `ConcurrentHashMap` vs. RDBMS or Redis:** In-memory maps minimize `addToCart` latency compared to writing every cart mutation to an RDBMS, while a production system would choose Redis for low-latency persistence across app server restarts.
- **Eager `InventoryHold` on `addToCart` vs. check-only-at-checkout:** Reserving stock with a 15-minute TTL when items enter the cart prevents two users from both believing they secured the last unit, at the cost of needing TTL cleanup for abandoned carts.
- **`CopyOnWriteArrayList` vs. synchronized lists for coupons/holds:** Optimizes read-heavy price previews with lock-free iteration, trading higher write-copy cost when coupons or holds change.

## Failure modes and follow-ups
- **Partial multi-warehouse hold failure:** If a user requests 5 units and only 3 exist across all warehouses, `addToCart` rolls back all newly created `InventoryHold`s for that request so partial stock is not stranded.
- **Stock runs out between add and checkout:** If `v1` checks stock only at add time or a hold expires before payment, checkout must fail explicitly with an out-of-stock error and never silently charge the order.
- **Zombie reservations from abandoned carts:** Expiring holds dynamically after their 15-minute TTL ensures abandoned carts do not permanently lock inventory from other shoppers.

## Go deeper
[View Canonical Strong Answer](../02-lld-projects/online-shopping-cart/STRONG-ANSWER.md)
