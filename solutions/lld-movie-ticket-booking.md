# 🏆 Coach Answer: Movie Ticket Booking — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute
Design an in-memory movie ticket booking system that supports browsing movies and shows, holding selected seats for a short TTL (default 10 minutes), confirming bookings after payment, and releasing seats on timeout or cancellation. The core challenge is concurrency on hot shows: overlapping multi-seat requests must yield at most one owner per seat and guarantee all-or-none acquisition. Payment is modeled as a state transition rather than a full gateway integration.

## Requirements to confirm
- **Functional:** Browse `Movie`, `Show`, and `ShowSeat` availability (`AVAILABLE`, `LOCKED`, `BOOKED`); lock a set of seats atomically (`lockSeats`); confirm a `PENDING` booking (`confirmBooking`); and release or cancel bookings (`releaseSeats`).
- **Non-functional:** Strict mutual exclusion so no seat is double-booked, low-latency seat checks and lock acquisition, deterministic local testing via an injected monotonic `Clock`, and thread-safe mutation paths in `v3-optimized`.

## Core design
`BookingSystem` exposes the API surface (`lockSeats`, `confirmBooking`, `releaseSeats`, `getAvailableSeats`) and coordinates `Theater`, `Screen`, `Movie`, `Show`, `ShowSeat`, `Booking`, and `Payment`. Each `Show` owns a `ConcurrentHashMap` of its `ShowSeat` objects, where each `ShowSeat` tracks status, owner, and lock expiry timestamp. When `lockSeats(showId, seatIds, userId, clock)` is called, it rejects duplicate seat IDs, sorts the requested `seatIds` lexicographically, and acquires all seat locks in that deterministic order. If any seat is unavailable or already locked (and not expired), all acquired locks are rolled back so the operation is all-or-none. Locking seats takes O(K log K) to sort K requested seats and O(K) to acquire them.

## Key trade-offs
- **In-memory `ConcurrentHashMap` vs. RDBMS `SELECT FOR UPDATE`:** Mapping `ShowID` to in-memory concurrent seat maps avoids database row-lock contention and round-trip latency during hot-show spikes, whereas an RDBMS provides built-in durability across process restarts.
- **Lexicographical lock ordering vs. global show lock:** Sorting seat IDs before locking prevents AB-BA deadlocks across overlapping multi-seat requests while allowing disjoint seat groups in the same show to proceed concurrently.
- **Injected monotonic `Clock` vs. `System.currentTimeMillis()`:** Passing a `Clock` into lock and expiry checks makes 10-minute TTL expiration deterministic in tests without sleeping, and avoids wall-clock jump bugs.

## Failure modes and follow-ups
- **Stale payment callback after TTL expiry:** If payment confirmation arrives after the 10-minute hold expired and another user locked the seat, `confirmBooking` checks both `Booking` state and `ShowSeat` ownership and rejects or refunds the late payment.
- **Partial lock failure on multi-seat request:** If Seat 2 is already `LOCKED` after Seat 1 was acquired, the system must roll back Seat 1 immediately so seats are not stranded.
- **Duplicate seat IDs or lock expiry race:** Rejecting duplicate IDs in the request prevents self-deadlock, and expiry cleanup must verify seat state atomically so it never releases a seat that was just `CONFIRMED`.

## Go deeper
[View the Canonical Strong Answer](../02-lld-projects/movie-ticket-booking/STRONG-ANSWER.md)
