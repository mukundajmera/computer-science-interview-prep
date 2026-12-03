# Restaurant Management - Follow-Up Questions

## Follow-up questions
1. How would you prevent two hosts from reserving the same table for the same time slot?
2. What order modifications are allowed after an order reaches the kitchen?
3. How would the kitchen queue prioritize orders during peak hours?
4. How would you split a bill by equal shares versus selected order items?
5. How would ingredient availability affect menu item availability and order submission?

### Strong-answer outlines

**1. Preventing double reservation of a table for one time slot.** Outline: split the answer by language. Java v2/v3's `Table.isAvailableAt(time)` in Restaurant.java ignores its time argument and checks only `status != OCCUPIED`, so a RESERVED table passes and `assignTable` reassigns it - Java can double-book even sequentially. Python v3's `make_reservation` only picks AVAILABLE tables and marks them RESERVED, so sequential double-booking cannot happen, but a 7 PM reservation blocks the table at 9 PM too, and the unlocked check-then-set still races under concurrency. The fix is a per-table time-overlap predicate plus a lock around the scan-and-assign. Trade-off: a single restaurant-wide lock is simple but serializes all bookings; per-table locks scale but make multi-table scans trickier.

**2. Order modifications after the kitchen has the order.** Outline: the service path is already gated - Java v2/v3's `modifyOrderItem` returns false unless the order is still PLACED, and `cancelOrderItem` routes through it - but the raw `OrderItem` setters (`cancel`, `setQuantity`, `setNotes`) are public and bypass the gate, and Python has no modification path in any version. A strong answer keeps edits behind the gated service method. Trade-off: exposing the item setters is convenient for tests but lets callers skip the status check and edit items the kitchen is already cooking.

**3. Kitchen queue prioritization at peak.** Outline: Python v3's `KitchenDisplay` is a FIFO queue with `take_next_order(timeout)`; Java has no kitchen queue code at all. Prioritizing means replacing FIFO with a wait-time- or size-aware policy. Trade-off: priority speeds small or late orders but can starve large ones, so pair it with aging.

**4. Equal split versus per-item split.** Outline: Python v3's `Bill.split_evenly(n)` divides the total into n rounded shares ($64.00 over 3 gives 3 x $21.33 = $63.99, a cent short); Java v2 keeps a `splits` map on `Bill`. Per-item split needs each `OrderItem` assigned to a diner before billing. Trade-off: equal split is one division but unfair for uneven orders; per-item is exact but needs assignment tracking and its own rounding rule.

**5. Ingredient availability affecting orders.** Outline: no ingredient or inventory code exists in either language today; the only lever is `MenuItem.available` (checked when adding items in Python v3's `add_item_to_order`). A strong answer proposes decrementing ingredient counts on order submit and flipping `available` at zero. Trade-off: checking at submit rejects late (the table already chose) versus checking at menu display, which needs real-time stock.

## Variants and extensions
1. Walk-in waitlist with table-size matching.
2. No-show and cancellation handling for reservations.
3. Kitchen display notifications when orders become ready.
4. Staff assignment by section and table load.

## Interviewer probes to prepare
- "What is the source of truth for table availability?"
- "Which order transition commits work to the kitchen?"
- "Where do tax, tip, split, and payment status live?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
