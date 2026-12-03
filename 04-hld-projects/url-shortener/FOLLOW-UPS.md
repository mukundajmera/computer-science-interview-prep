# URL Shortener — Follow-Up Questions

## 1. How do you guarantee uniqueness for short codes?

Use monotonic ID range allocation (or region-partitioned ranges), then base62 encode. Keep random fallback only for vanity/custom flows.

## 2. What if redirects spike 20x for a viral link?

Apply cache replication for hot keys, local process cache, and circuit breakers to protect the primary store.

## 3. Should same long URL always map to same short URL?

Add optional deterministic mode using canonicalized URL hash + conditional write. Keep default non-deterministic for product flexibility.

## 4. How would you support multi-region active writes?

Partition key ranges by region and replicate mapping tables asynchronously. Resolve alias conflicts via regional ownership rules.

## 5. How do you add richer analytics without harming redirect latency?

Emit click events asynchronously, aggregate in streaming jobs, and expose read APIs over analytics store only.

## 6. How do you reduce abuse/phishing risk?

Rate-limit create APIs, integrate URL reputation checks, quarantine suspicious links, and provide report workflows.

## 7. How do you support short-link expiration and legal takedown?

Use status fields (`ACTIVE`, `EXPIRED`, `DISABLED`) and enforce redirect decision logic before cache response.

---

## Beginner vs Staff

### Beginner
- Answers uniqueness with "hash the URL and take 7 characters" and does not discuss collisions.
- Handles a viral link by "adding more servers", without naming the hot key.

### Staff
- Separates uniqueness (range allocation plus base62) from vanity aliases (conditional write), and says which path can collide.
- Protects the primary store from a hot key with replicated cache entries, a local cache and circuit breakers.
- Keeps analytics off the redirect path with asynchronous click events, and checks link status before serving a cached redirect.

---

## Pattern Integration Addendum

### 7. "How would you choose transport/channel strategy under changing realtime requirements?"

#### Why They Ask

Tests whether you can avoid defaulting to a single transport and instead choose based on interaction model, freshness target, and connection cost.

#### Approach

- **Channel matrix:** Redirects are plain HTTP 301/302 responses; the realtime surface is analytics, which streams click events through Kafka into Spark and the Analytics DB.
- **Fallback policy:** Edge caching of 301 responses for 24 hours keeps redirects working through a database or analytics outage; 302 responses are never cached.
- **Ordering + replay:** Click events are append-only Kafka records, so replay is re-consumption by offset rather than event-ID bookkeeping.
- **Connection management:** Redirect serving is stateless; the only connection-level control is the per-IP rate limit of 1000 requests/minute.

#### Key trade-off

A richer realtime channel improves UX but increases stateful infrastructure complexity and connection operating cost.

### 8. "How would you escalate contention strategy as load and conflict rates increase?"

#### Why They Ask

Probes whether you can pick the least-complex coordination model first, then escalate only when measured conflict pressure justifies it.

#### Approach

- **Start optimistic:** Creation is the only write path; pre-generated unique 7-character codes make collisions a check-and-retry, not a lock.
- **Escalate selectively:** Custom aliases are the contended resource; resolve them with the database existence check at creation time instead of a lock.
- **Distributed coordination:** Uniqueness of short_code in the database is the single arbiter; there are no locks on the redirect path at all.
- **Safety controls:** Bounded retries on creation, no user-facing writes during redirects, and click counts kept as asynchronous analytics events.

#### Key trade-off

Stronger coordination raises correctness confidence but can reduce throughput and availability under peak contention.

### 9. "How would you make multi-step flows durable and retry-safe?"

#### Why They Ask

Tests your ability to keep business consistency across partial failures in workflows that span services and time.

#### Approach

- **State machine first:** A link's lifecycle is small: active, expired once expires_at passes, or flagged is_custom for aliases; guard the redirect on it before issuing the 301/302.
- **Saga style:** Creation is a single database write, and the click event to Kafka is asynchronous, so analytics can never block a redirect.
- **Durability:** The link row is the source of truth; edge caches and analytics tables are rebuildable from it.
- **Idempotency:** Creation is idempotent on the long URL: re-creating the same long URL returns the existing short code. A colliding custom alias instead gets a 409 Conflict, never a silent overwrite.
- **Versioning:** Link records are not versioned; cache entries are disposable with a 24-hour TTL.

#### Key trade-off

Durable orchestration improves resilience and observability but adds runtime overhead and operational complexity.

