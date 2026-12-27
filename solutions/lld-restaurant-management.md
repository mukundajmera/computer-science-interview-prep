---
id: lld-restaurant-management
title: "LLD: Restaurant Management System"
description: "Object-oriented design for a restaurant management system handling reservations, ordering, and state synchronization."
difficulty: medium
category: lld
tags: [lld, oo-design, concurrency, state-pattern]
---

# LLD: Restaurant Management System

## The problem in one minute

Design an object-oriented restaurant management backend covering table reservations, party seating, menu and order lifecycles, kitchen/waitstaff notifications, and billing. In the canonical design, a single regional cluster handles roughly 10,000 concurrent active orders before requiring database sharding by `Restaurant` ID. The interview focus is clean domain encapsulation, thread-safe table reservations, and idempotent payment handling.

## Requirements to confirm

- **Functional:** Expose `makeReservation`, `seatParty`, `createOrder`, and `payBill` on `RestaurantService`; track table states (`AVAILABLE`, `RESERVED`, `OCCUPIED`) and order progression; notify kitchen displays and waitstaff tablets on order updates.
- **Non-functional:** Prevent double-booking tables under concurrent reservation requests; keep `payBill` idempotent on client retries; support fast availability lookups via indexes on reservation timestamps and table status; keep kitchen and waiter views synchronized.

## Core design

`RestaurantService` acts as the public facade coordinating eight core entities: `Restaurant`, `Table`, `Order`, `Menu`, `MenuItem`, `Reservation`, `Staff`, and `Payment`. Each entity encapsulates its state and exposes synchronized or lock-protected mutators.

Three design patterns structure the behavior:
- **State Pattern:** Governs `Table` and `Order` lifecycles so invalid state transitions are rejected inside state objects.
- **Observer Pattern:** Decouples order mutations from kitchen displays and waitstaff tablets.
- **Factory Pattern:** Constructs different `MenuItem` variants without modifying core order logic.

For concurrency, `ConcurrentHashMap` and granular `ReentrantLock` with timeout policies (or optimistic concurrency control with versioning) serialize conflicting table reservations without blocking unrelated tables. Across distributed terminals, WebSockets paired with a CQRS split separate read models from command execution.

## Key trade-offs

- **Granular `ReentrantLock` / optimistic versioning vs. coarse `synchronized` blocks:** Coarse locking creates a bottleneck during peak booking; per-table locks or version checks preserve throughput at the cost of careful lock-ordering to prevent deadlocks.
- **Secondary indexes on reservation timestamps and table status vs. full table scans:** Compound indexes speed up availability lookups, trading extra storage and a write penalty during high-frequency booking periods.
- **Sharding by `Restaurant` ID vs. single-node vertical scaling:** Beyond 10,000 concurrent active orders per regional cluster, sharding keeps each restaurant's data local, though any cross-shard workflow requires sagas or two-phase commit.

## Failure modes and follow-ups

- **Mid-flight reservation rollback:** If a table is marked `RESERVED` but persisting the reservation ticket fails, the system must immediately release the table back to `AVAILABLE` so seating capacity is not leaked.
- **Duplicate `payBill()` retries:** Network timeouts cause clients to retry billing; `payBill()` must check bill status idempotently so an already-paid order is safely ignored without double-charging.
- **Capacity and invalid inputs:** Negative party sizes or unknown `menuItemId` values fail fast with validation errors, while zero available tables cleanly reject new reservations or walk-ins.

## Go deeper

Read the canonical walkthrough, including `v1-basic`, `v2-extended`, and `v3-optimized` deltas, in [STRONG-ANSWER.md](../02-lld-projects/restaurant-management/STRONG-ANSWER.md).
