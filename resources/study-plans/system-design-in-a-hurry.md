# System Design in a Hurry

A high-yield, 48-to-72-hour crash-course checklist for system design interviews when you are short on time. Every item links directly to the corresponding guide or case study in the portal.

---

## How to Use This Checklist

- **Goal:** Cover the core distributed-systems building blocks, 6 high-frequency HLD architectures, and 2–3 foundational LLD problems in 2–3 days.
- **Format:** Check off each item as you finish it. Focus on trade-offs, bottlenecks, and failure modes rather than memorizing specific product names.
- **Quick Reference:** Keep the [Technology Selection Guide](../../03-hld-concepts/TECHNOLOGY-SELECTION.md) and [Pattern Selection Guide](../../03-hld-concepts/pattern-selection/) open while practicing.

---

## Phase 1: Core HLD Building Blocks (Day 1 Morning)

### Networking, Routing & Traffic Control

- [ ] **DNS & CDN** — Understand request routing, edge caching, and cache invalidation.
  - Read: [DNS](../../03-hld-concepts/dns/) and [CDN](../../03-hld-concepts/cdn/)
- [ ] **Load Balancing & API Gateway** — L4 vs L7 routing, health checks, rate limiting, and auth termination.
  - Read: [Load Balancing](../../03-hld-concepts/load-balancing/), [API Gateway](../../03-hld-concepts/api-gateway/), and [Rate Limiting](../../03-hld-concepts/rate-limiting/)

### Caching & Data Scaling

- [ ] **Caching Strategies** — Cache-aside, write-through, write-back, eviction, and stampede mitigation.
  - Read: [Caching](../../03-hld-concepts/caching/), [Cache Invalidation Patterns](../../03-hld-concepts/cache-invalidation-patterns/), and [Redis](../../03-hld-concepts/redis/)
- [ ] **Databases, Replication & Sharding** — SQL vs NoSQL trade-offs, read replicas, partitioning keys, and consistent hashing.
  - Read: [SQL vs NoSQL](../../03-hld-concepts/sql-vs-nosql/), [Database Replication](../../03-hld-concepts/database-replication/), [Database Sharding](../../03-hld-concepts/database-sharding/), and [Consistent Hashing](../../03-hld-concepts/consistent-hashing/)

### Asynchronous Processing & Reliability

- [ ] **Message Queues & Event Streaming** — Decoupling spikes, consumer groups, backpressure, and dead-letter queues.
  - Read: [Message Queues](../../03-hld-concepts/message-queues/), [Kafka](../../03-hld-concepts/kafka/), and [Idempotency](../../03-hld-concepts/idempotency/)
- [ ] **Consistency, Transactions & Resilience** — CAP/PACELC, outbox/saga patterns, retries, and circuit breakers.
  - Read: [CAP Theorem](../../03-hld-concepts/cap-theorem/), [Distributed Transactions (Saga & Outbox)](../../03-hld-concepts/distributed-transactions-saga-outbox/), and [Resilience Patterns](../../03-hld-concepts/resilience-patterns/)

---

## Phase 2: High-Frequency HLD Case Studies (Day 1 Afternoon – Day 2)

Pick at least 4–6 of these classic interview prompts and practice sketching the API, data model, read/write path, and scaling bottlenecks in 35 minutes each:

- [ ] **URL Shortener** — Base62 encoding, key generation, read-heavy caching, and analytics.
  - Study: [URL Shortener](../../04-hld-projects/url-shortener/) and [Unique ID Generator](../../04-hld-projects/unique-id-generator/)
- [ ] **Distributed Cache** — Consistent hashing, LRU eviction, replication, and hot-key handling.
  - Study: [Distributed Cache](../../04-hld-projects/distributed-cache/)
- [ ] **News Feed / Timeline** — Fan-out on write vs fan-out on read, celebrity problem, and cursor pagination.
  - Study: [News Feed](../../04-hld-projects/news-feed/)
- [ ] **Chat Service** — WebSockets, presence, message ordering, and offline delivery.
  - Study: [Chat Service](../../04-hld-projects/chat-service/) and [WebSockets](../../03-hld-concepts/websockets/)
- [ ] **Notification Service** — Multi-channel dispatch, priority queues, rate limits, and idempotent retries.
  - Study: [Notification Service](../../04-hld-projects/notification-service/)
- [ ] **Payment System** — Idempotency keys, double-entry ledger, transactional outbox, and reconciliation.
  - Study: [Payment System HLD](../../04-hld-projects/payment-system/)
- [ ] **Distributed Job Scheduler** — Delayed execution, leases, heartbeats, sharding, and recovery.
  - Study: [Job Scheduler HLD](../../04-hld-projects/job-scheduler/)

---

## Phase 3: Essential LLD & Patterns Refresh (Day 3 Morning)

If your interview includes a Low-Level Design or machine-coding round, review these core patterns and implementations:

- [ ] **Core Design Patterns** — Strategy, Observer, Factory, and Singleton thread safety.
  - Study: [Strategy](../../01-design-patterns/behavioral/strategy/), [Observer](../../01-design-patterns/behavioral/observer/), and [Design Patterns Overview](../../01-design-patterns/)
- [ ] **Foundational LLD Projects** — Practice clean interfaces, state transitions, and concurrency.
  - Study: [Parking Lot](../../02-lld-projects/parking-lot/), [LRU Cache](../../02-lld-projects/lru-cache/), [Job Scheduler LLD](../../02-lld-projects/job-scheduler/), and [Payment System LLD](../../02-lld-projects/payment-system/)

---

## Phase 4: Final 2-Hour Mock & Sanity Check (Day 3 Afternoon)

- [ ] **Run a Timed 45-Minute Mock** — Use [HLD Design Template](../../04-hld-projects/DESIGN-TEMPLATE.md) to structure requirements, capacity math, deep dives, and failure modes.
- [ ] **Review Bottlenecks & Numbers** — Revisit [Technology Selection Guide](../../03-hld-concepts/TECHNOLOGY-SELECTION.md) and [Observability](../../03-hld-concepts/observability/).
- [ ] **Quick Knowledge Check** — Test yourself with [HLD Quizzes](../../quizzes/) and [Flashcards](../../flashcards/).
