# Restaurant Management System

## Problem Statement

Design a restaurant management system that handles table reservations, order management, kitchen workflow, and billing operations.

---

## Functional Requirements

1. **Table Management**: Track tables with capacity and status
2. **Reservations**: Book tables for specific time slots
3. **Menu Management**: Maintain menu items with prices
4. **Order Taking**: Create and manage customer orders
5. **Kitchen Workflow**: Track order states through preparation
6. **Billing**: Calculate bills with taxes, tips, split options
7. **Inventory**: Track ingredient availability
8. **Waitlist**: Handle walk-in customers when full

---

## Non-Functional Requirements

1. **Concurrency**: Handle multiple simultaneous reservations
2. **Real-time**: Kitchen display updates immediately
3. **Availability**: Critical during peak hours
4. **Performance**: Fast table availability checks

---

## Order States

```text
Placed → Preparing → Ready → Served → Billed → Completed
```

---

## Sample Interactions

```text
1. Customer reserves table for 4 at 7 PM
2. Host confirms reservation and assigns table
3. Server takes order (2 appetizers, 4 mains)
4. Order sent to kitchen display
5. Kitchen prepares dishes, marks ready
6. Server delivers food, marks served
7. Customer requests bill, pays with tip
8. Table cleared and marked available
```

---

### Worked example scenarios

1. **Bill with tax and tip (both languages, every version).** An order's items sum to a $50.00 subtotal. The bill is created with tax rate 0.08 (the Java demo passes 0.08 explicitly), so tax is 50.00 x 0.08 = $4.00. A 20% tip on the subtotal (the Java demo computes tip this way) adds 50.00 x 0.20 = $10.00. Total = 50.00 + 4.00 + 10.00 = $64.00.
2. **Reservation first-fit, per language.** A party of 3 reserves with a 4-seat and a 6-seat table free: the scan takes the first table whose capacity fits - Python v3 iterates its dict in insertion order, Java v2/v3 iterate a `HashMap` whose order is unspecified - so the 6-seat table can be taken while a 4-seat sits free (first fit, not best fit). Failure handling differs: Python v3's `make_reservation` returns None when nothing fits, while Java's `makeReservation` still stores the reservation with no table assigned. Time handling also splits by language: Python v3 marks the table RESERVED, blocking later slots too, while Java's `Table.isAvailableAt` in Restaurant.java (a different class from `models/Table.java`) checks only `status != OCCUPIED`, so an already-RESERVED table can be assigned again.
3. **Waitlist skip-ahead (Python v3 only; Java has no waitlist code).** The waitlist holds a party of 6, then a party of 2. A 2-seat table frees: `get_next_from_waitlist` scans in arrival order and returns the first entry that fits the freed capacity, so the party of 2 is seated while the party of 6 keeps waiting.

## Entities to Identify

| Entity | Responsibility |
|--------|---------------|
| Table | Capacity, status, current order |
| Reservation | Time slot, party size, table |
| MenuItem | Name, price, category, availability |
| Order | Items, status, table, timestamps |
| OrderItem | MenuItem, quantity, modifications |
| Bill | Order total, tax, tip, payment |
| RestaurantService | Main facade |

---

## Version Roadmap

| Version | Features |
|---------|----------|
| v1-basic | Tables, menu, orders, simple billing |
| v2-extended | Reservations, order modifications, split bills |
| v3-optimized | Concurrent reservations, kitchen queue, waitlist |
