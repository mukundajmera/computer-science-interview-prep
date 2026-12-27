# 🏆 Coach Answer: LinkedIn Connection — LLD

> **Type:** Low-Level Design
> **Difficulty:** Intermediate
> **Time Target:** 45 minutes

## The problem in one minute
Design a social connection graph supporting user registration, bidirectional connection requests, mutual connection queries, shortest-path degree calculation (1st–3rd degree), and skill endorsements. Key constraints include a 30,000-connection cap per user, 30-day request expiry, and `< 100ms` mutual connection queries. The core challenge is keeping bidirectional edges symmetric and thread-safe under concurrent requests.

## Requirements to confirm
- **Functional:** `registerUser`, `sendConnectionRequest`, `acceptRequest`, `rejectRequest`, `getMutualConnections`, `getConnectionDegree`, and `endorseSkill` (restricted to 1st-degree connections).
- **Non-functional:** Symmetric bidirectional graph consistency, idempotent duplicate/retry handling, validation against empty user IDs and self-connections, and thread-safe concurrent operations.
- **Constraints:** Connections are bidirectional, capped at 30,000 per user, and requests expire after 30 days.

## Core design
- **`NetworkService`:** Singleton facade exposing graph operations backed by `ConcurrentHashMap<String, User>` for `O(1)` user lookups.
- **`User`:** Stores profile identity, `Skill` endorsements, pending requests, and an adjacency set (`HashSet` in `v2`, `ConcurrentSkipListSet` in `v3`).
- **`ConnectionRequest`:** Tracks sender, receiver, timestamp, and `RequestStatus` (`PENDING`, `ACCEPTED`, `REJECTED`).
- **`Skill`:** Endorsable competency tied to a user.

`NetworkService` uses the Observer pattern to decouple request transitions from notifications. Mutual connections are computed via set intersection in `O(min(N, M))` for user degrees `N` and `M`. Connection degree uses a depth-bounded BFS (`O(V + E)` in the bounded subgraph) with a `visited` set to prevent cycles.

## Key trade-offs
- **Explicit `RequestStatus` enum vs. GoF State Pattern:** Separate state classes add compile-time safety but increase heap allocations; an explicit enum keeps `ConnectionRequest` simple and lightweight.
- **Lock striping by user ID vs. global graph lock:** Fine-grained lock striping prevents concurrent `acceptRequest`/`rejectRequest` races without blocking unrelated users.
- **Singleton `NetworkService` vs. Dependency Injection:** A Singleton simplifies the interview codebase, whereas dependency injection is preferred in production to isolate test state and avoid hidden coupling.

## Failure modes and follow-ups
- **Asymmetric edge update or capacity breach:** In `acceptRequest`, if the receiver has reached 30,000 connections or the inverse `addConnection` fails, the transaction rolls back so neither user's adjacency set changes and the request stays pending.
- **Duplicate requests and network retries:** `sendConnectionRequest` rejects self-connections and returns early if a `PENDING` request already exists; `requestId` keys make retried `acceptRequest` calls idempotent.
- **Unbounded BFS memory growth:** Bounding BFS depth and tracking `visited` nodes prevents dense celebrity subgraphs from exhausting memory during degree queries.

## Go deeper
**[Canonical LinkedIn Connection Answer](../02-lld-projects/linkedin-connection/STRONG-ANSWER.md)**
