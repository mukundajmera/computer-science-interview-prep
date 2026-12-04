# URL Shortener System Design

Complete high-level design for a URL shortening service.

---

## Requirements and Constraints

The full requirements are in [PROBLEM.md](./PROBLEM.md). The targets that shape this design:

| Requirement | Design target |
|---|---|
| Redirect latency | `< 100 ms` P99 |
| Create latency | `< 200 ms` P99 |
| Availability | `99.99%` |
| Durability | No link lost after it is acknowledged |
| Read/write ratio | About `100:1` |
| Scale | `10 billion` redirects and `100 million` new links per month |

### Derived Rates
- Average redirects: `10B / (30 x 86,400 s) ~ 3,860/s`. With a `3x` peak factor that is about `11,600/s`, which the Back-of-Envelope Estimation table rounds to `12,000/s`.
- Average creations: `100M / 2.592M s ~ 39/s`, about `116/s` at `3x`, rounded to `120/s`.
- Retention: `5` years of links is `100M x 12 x 5 = 6 billion` URLs, about `1 TB` raw at `160 B` each before indexes and replication.

Out of scope: the abuse detection pipeline, billing, and campaign attribution.

---

## High-Level Architecture

This document describes the architecture for a highly available, low-latency URL shortening service capable of handling 10 billion redirects per month.

### Architecture Diagram

```mermaid
flowchart TB
    subgraph Clients
        Web[Web Browser]
        Mobile[Mobile App]
        API[API Client]
    end
    
    subgraph Edge["Edge Layer"]
        CDN[CDN - CloudFlare]
        DNS[DNS]
    end
    
    subgraph Gateway["API Gateway Layer"]
        LB[Load Balancer]
        RL[Rate Limiter]
    end
    
    subgraph App["Application Layer"]
        API1[API Server 1]
        API2[API Server 2]
        APIN[API Server N]
        KGS[Key Generation Service]
    end
    
    subgraph Cache["Caching Layer"]
        Redis1[(Redis Primary)]
        Redis2[(Redis Replica)]
    end
    
    subgraph Storage["Storage Layer"]
        DB1[(DB Shard 1)]
        DB2[(DB Shard 2)]
        DBN[(DB Shard N)]
    end
    
    subgraph Analytics["Analytics Pipeline"]
        Kafka[Kafka]
        Spark[Spark Processor]
        AnalyticsDB[(Analytics DB)]
    end
    
    Web --> CDN
    Mobile --> CDN
    API --> CDN
    CDN --> DNS
    DNS --> LB
    LB --> RL
    RL --> API1
    RL --> API2
    RL --> APIN
    API1 --> Redis1
    API2 --> Redis1
    APIN --> Redis1
    Redis1 --> Redis2
    API1 --> DB1
    API2 --> DB2
    APIN --> DBN
    API1 --> KGS
    API1 --> Kafka
    Kafka --> Spark
    Spark --> AnalyticsDB
```

---

## Detailed Architecture Sections

### 1. Client Layer

**Supported Clients:**
- Web browsers (redirect flow)
- Mobile applications (SDK integration)
- Third-party API consumers (programmatic access)

**Client Responsibilities:**
- Make HTTP requests to shorten URLs
- Handle 3xx redirects automatically
- Implement retry logic with exponential backoff

### 2. Edge Layer (CDN + DNS)

**CDN (CloudFlare/CloudFront):**
- Cache redirect responses at edge locations
- Reduce latency for global users
- DDoS protection
- SSL termination

**DNS Configuration:**
- Low TTL for flexibility
- Multiple A records for redundancy
- GeoDNS for multi-region routing

**Caching Strategy at Edge:**
```text
Cache-Control: public, max-age=86400
Vary: Accept-Encoding

Cache key: short_code only
Cache duration: 24 hours for 301 redirects
No cache: 302 redirects, errors
```

### 3. API Gateway Layer

**Load Balancer (ALB/NLB):**
- L7 load balancing for HTTP traffic
- Health checks every 10 seconds
- Sticky sessions NOT needed (stateless)
- Algorithms: Round-robin or least-connections

**Rate Limiter:**
- Token bucket algorithm
- Limits per IP: 100 requests/minute for creation
- Limits per IP: 1000 requests/minute for redirects
- Return 429 when exceeded

### 4. Application Layer

**API Servers (Stateless):**
- Handle URL shortening requests
- Handle redirect requests
- Validate input URLs
- Coordinate with cache and database

**Key Generation Service (KGS):**
```text
Responsibilities:
- Pre-generate unique 7-character codes
- Maintain pool of unused codes
- Distribute codes to API servers in batches

Implementation:
- Separate service/database for key management
- API servers request batch of 1000 keys
- Mark keys as "in-use" atomically
- Replenish pool in background
```

### 5. Caching Layer

**Redis Cluster Configuration:**
```text
Topology:
- 3 master nodes + 3 replica nodes
- Hash slot distribution: 0-5460, 5461-10922, 10923-16383

Data Structure:
- Key: short_code
- Value: long_url
- TTL: 86400 seconds (24 hours)

Commands:
GET abc1234              → "https://example.com/..."
SET abc1234 "..." EX 86400
```

**Cache Patterns:**
- **Read-through**: Populate cache on miss
- **Write-behind**: Async cache update on create
- **LRU eviction**: When memory limit reached

### 6. Storage Layer

**Database Choice: DynamoDB/Cassandra**

**Table Schema:**
```text
Table: urls
├── short_code      (Partition Key)  String
├── long_url                         String
├── created_at                       Timestamp
├── expires_at                       Timestamp (nullable)
├── user_id                          String (nullable)
├── click_count                      Number
├── is_custom                        Boolean
└── metadata                         Map
```

### Entity-Relationship Diagram

```mermaid
erDiagram
    URL ||--o{ CLICK_EVENT : generates
    URL }o--o| USER : created_by
    USER ||--o{ API_KEY : has

    URL {
        string short_code PK "7-char unique key"
        string long_url "Original URL"
        string user_id FK "Optional creator"
        timestamp created_at "Creation time"
        timestamp expires_at "Optional expiry"
        boolean is_custom "Custom alias flag"
        bigint click_count "Total clicks"
        string metadata "JSON metadata"
    }

    CLICK_EVENT {
        uuid event_id PK
        string short_code FK "URL reference"
        timestamp clicked_at "Event timestamp"
        string user_agent "Browser info"
        string referrer "Traffic source"
        string ip_hash "Hashed IP"
        string country "Geo location"
        string device_type "mobile/desktop"
    }

    USER {
        uuid user_id PK
        string email UK "User email"
        string password_hash "Encrypted password"
        string tier "free/pro/enterprise"
        int monthly_quota "URL limit"
        int urls_created "Current month count"
        timestamp created_at
    }

    API_KEY {
        uuid key_id PK
        uuid user_id FK
        string api_key UK "Hashed key"
        string name "Key description"
        timestamp created_at
        timestamp last_used_at
        boolean is_active
    }

    KEY_POOL {
        string short_code PK "Pre-generated key"
        boolean is_used "Allocation status"
        timestamp allocated_at "When assigned"
    }
```

**Schema Notes:**
- **Partitioning**: URLs table sharded by `short_code` hash for even distribution
- **Hot Keys**: Popular URLs cached in Redis, not queried from DB
- **Click Events**: Stored in time-series optimized table (Cassandra/ClickHouse)
- **Key Pool**: Separate table for pre-generated keys, managed by KGS
- **Indexes**: 
  - `URL(user_id)` for user's URL listing
  - `CLICK_EVENT(short_code, clicked_at)` for analytics
  - `KEY_POOL(is_used)` for key allocation

**Sharding Strategy:**
```text
Partition Key: short_code
Number of Shards: 10 (scales with traffic)
Shard Selection: hash(short_code) % num_shards

Benefits:
- Even data distribution
- No hot partitions (random codes)
- Simple single-key lookups
```

**Replication:**
```text
Replication Factor: 3
Consistency Level: 
  - Writes: Quorum (2/3)
  - Reads: One (fast, eventually consistent)
```

### 7. Analytics Pipeline

**Click Tracking Flow:**
```text
1. Redirect request arrives
2. API server sends event to Kafka
3. Spark streaming aggregates clicks
4. Write aggregates to Analytics DB
5. API reads from Analytics DB for stats
```

**Event Schema:**
```json
{
    "event_type": "redirect",
    "short_code": "abc1234",
    "timestamp": "2024-01-15T10:30:00Z",
    "user_agent": "Mozilla/5.0...",
    "referrer": "https://twitter.com",
    "ip_hash": "a1b2c3...",
    "country": "US"
}
```

### 8. Observability

**Metrics (Prometheus/CloudWatch):**
```text
- url_creations_total (counter)
- redirects_total (counter)
- redirect_latency_ms (histogram)
- cache_hit_ratio (gauge)
- database_query_latency_ms (histogram)
- error_rate_5xx (counter)
```

**Logging (ELK/CloudWatch Logs):**
```text
- Request/response logs (sampled 10%)
- Error logs (100%)
- Audit logs for URL creation
```

**Tracing (Jaeger/X-Ray):**
```text
- Trace ID propagation
- Span for: API → Cache → Database
- Latency breakdown analysis
```

---

## Sequence Diagrams

### Core Write Flow: Create Short URL

```mermaid
sequenceDiagram
    participant Client
    participant LB as Load Balancer
    participant API as API Server
    participant KGS as Key Gen Service
    participant Cache as Redis
    participant DB as Database
    
    Client->>LB: POST /api/v1/urls
    LB->>API: Forward request
    API->>API: Validate URL format
    
    alt Custom Alias Requested
        API->>DB: Check if alias exists
        DB-->>API: Exists/Not exists
        alt Alias exists
            API-->>Client: 409 Conflict
        end
    end
    
    API->>KGS: Get unique short code
    KGS-->>API: Return "abc1234"
    
    API->>DB: Insert (abc1234 → long_url)
    DB-->>API: Success
    
    API->>Cache: SET abc1234 long_url
    Cache-->>API: OK
    
    API-->>LB: 201 Created
    LB-->>Client: {shortUrl: "https://short.ly/abc1234"}
```

### Core Read Flow: Redirect

```mermaid
sequenceDiagram
    participant Client
    participant CDN
    participant LB as Load Balancer
    participant API as API Server
    participant Cache as Redis
    participant DB as Database
    participant Kafka
    
    Client->>CDN: GET /abc1234
    
    alt CDN Cache Hit
        CDN-->>Client: 301 Redirect to long_url
    else CDN Cache Miss
        CDN->>LB: Forward request
        LB->>API: GET /abc1234
        
        API->>Cache: GET abc1234
        
        alt Cache Hit
            Cache-->>API: long_url
        else Cache Miss
            API->>DB: Query short_code=abc1234
            DB-->>API: long_url
            API->>Cache: SET abc1234 long_url
        end
        
        API->>Kafka: Emit click event (async)
        
        API-->>LB: 301 Redirect
        LB-->>CDN: 301 Redirect
        CDN->>CDN: Cache response
        CDN-->>Client: 301 Redirect to long_url
    end
    
    Client->>Client: Follow redirect to long_url
```

---

## Trade-offs

### Consistency vs Availability

| Choice | Implication |
|--------|-------------|
| **Chose: Availability** | System stays up even if some nodes fail |
| Trade-off | Newly created URLs might not be immediately accessible everywhere |
| Mitigation | Cache-aside pattern ensures eventual consistency |
| When it matters | Multi-region deployments with replication lag |

### Latency vs Cost

| Choice | Implication |
|--------|-------------|
| **Chose: Low Latency** | Redis caching, CDN at edge |
| Trade-off | Higher infrastructure costs |
| Numbers | Cache costs ~$500/month, saves 80% DB load |
| Alternative | Accept higher latency, reduce cache size |

### Simplicity vs Flexibility

| Choice | Implication |
|--------|-------------|
| **Chose: Simplicity** | Single key lookup, no complex queries |
| Trade-off | Limited analytics, no complex URL management |
| Benefit | Easy to scale, maintain, debug |
| When to reconsider | Advanced features like A/B testing on URLs |

### 301 vs 302 Redirects

| Choice | Implication |
|--------|-------------|
| **Chose: 301 (Permanent)** | Better for SEO, browser caches |
| Trade-off | Analytics might miss repeat visits |
| Alternative | 302 for marketing campaigns needing accurate counts |
| Recommendation | Make configurable per URL |

### Pre-generated vs On-demand Keys

| Choice | Implication |
|--------|-------------|
| **Chose: Pre-generated (KGS)** | Fast, no collision handling |
| Trade-off | Need to manage key pool, slightly complex |
| Benefit | Eliminates coordination overhead |
| Alternative | Counter-based (simpler but SPOF) |

---

## Deep Dives

### Deep Dive A: Where Short Codes Come From
- **Problem:** Two API servers must never hand out the same 7-character code, and creation must stay fast at about `120/s` peak.
- **Options considered:** generate on demand and handle collisions, a counter (simpler but a single point of failure), or pre-generated keys from a Key Generation Service (KGS).
- **Choice:** KGS. API servers request batches of `1000` keys, the KGS marks them in-use atomically and refills its pool in the background.
- **Trade-off accepted:** a key pool to manage and a service to run. If the KGS is down, API servers keep creating URLs from the batches they already hold, and multiple KGS instances are the mitigation (Failure Scenarios).

### Deep Dive B: Keeping Redirects Fast
- **Problem:** Redirects are about `100:1` over creations and peak near `12,000/s`, so the database must not serve most of them.
- **Options considered:** go to the database every time, or add a CDN edge and a Redis cache in front of it.
- **Choice:** CDN plus a Redis cluster keyed by `short_code` with a 24 hour TTL and LRU eviction, so the cached `10M` URLs (top `0.2%`) absorb the hot set. The scaling trigger is a cache hit rate below `80%`.
- **Trade-off accepted:** extra infrastructure cost, and a newly created URL may not be visible everywhere at once (Consistency vs Availability).

### Deep Dive C: 301 or 302
- **Problem:** The redirect status code decides whether browsers cache the redirect.
- **Options considered:** `301` (permanent) or `302`.
- **Choice:** `301` by default for SEO and browser caching, configurable per URL.
- **Trade-off accepted:** repeat visits served from the browser cache are missed by analytics, so campaigns that need accurate counts should use `302`.

---

## Component Summary

| Component | Technology | Purpose | Scaling |
|-----------|------------|---------|---------|
| CDN | Cloudflare | Edge caching | Global PoPs |
| Load Balancer | AWS ALB | Traffic distribution | Auto-scaling |
| API Servers | Java/Python | Business logic | Horizontal (10-100) |
| Cache | Redis Cluster | Hot data | 6 nodes |
| Database | DynamoDB | Persistent storage | Auto-sharding |
| Key Generator | Custom service | Unique IDs | 3 instances |
| Analytics | Kafka + Spark | Click tracking | Partitioned topics |

---

## Back-of-Envelope Estimation

### Current Design Handles

| Metric | Capacity | Headroom |
|--------|----------|----------|
| Redirects/sec | 12,000 peak | 3x design |
| URL creations/sec | 120 peak | 3x design |
| Storage | 5 TB | 5 years |
| Cache | 10M URLs | Top 0.2% |

### Storage Calculation Breakdown

- **Raw Payload Data**: ~1 TB for 5 years (6 billion URLs * 160 bytes)
- **Indexing Overhead**: 1.5x B-Tree secondary indexing overhead on `(user_id, created_at, domain)` = ~1.5 TB
- **Replication**: 3x database replication across availability zones (1.5 TB * 3 = 4.5 TB)
- **Cache Headroom**: Redis hot-key cache headroom
- **Total**: ~5 TB total cluster disk footprint

### Scaling Triggers

| Metric | Threshold | Action |
|--------|-----------|--------|
| CPU > 70% | API servers | Add more instances |
| Cache hit < 80% | Redis | Increase cache size |
| DB latency > 20ms | Database | Add read replicas |
| Error rate > 0.1% | All | Investigate, scale affected component |

---

## Security Considerations

1. **Input Validation**: Sanitize and validate all URLs
2. **Rate Limiting**: Prevent abuse and DDoS
3. **HTTPS Only**: All traffic encrypted
4. **URL Scanning**: Integrate with safe browsing APIs
5. **No PII in URLs**: Avoid logging sensitive data
6. **Short Code Unpredictability**: Random codes prevent enumeration

---

## Failure Scenarios

| Failure | Impact | Mitigation |
|---------|--------|------------|
| Cache down | DB overload | Circuit breaker, cache redundancy |
| DB primary down | No writes | Automatic failover to replica |
| KGS down | No new URLs | Key pools on API servers, multiple KGS |
| CDN down | Higher latency | Fallback to origin, multi-CDN |
| Region down | Partial outage | Multi-region active-active |

---

*See [APPROACH.md](./APPROACH.md) for detailed thought process and [diagrams/](./diagrams/) for additional diagrams.*

---

## 🐍 Python Ecosystem Notes

### Possible Python Tech Stack

| Component | Technology | Notes |
|-----------|------------|-------|
| API Framework | **FastAPI** | Async, auto-docs (OpenAPI), high throughput for redirect handling |
| Cache | **redis-py** (async) | `aioredis` or `redis[hiredis]` for fast URL lookups |
| Database | **asyncpg** (PostgreSQL) or **motor** (MongoDB) | Async drivers for non-blocking DB access |
| Key Generation | `secrets.token_urlsafe()` or `uuid.uuid4()` + Base62 encoding | Standard library; use `secrets` for unpredictable codes, `hashlib` (SHA-256) + collision handling as an alternative |
| Rate Limiting | **FastAPI middleware** or **slowapi** | Token bucket / sliding window at the API gateway |
| Task Queue | **Celery** + Redis/RabbitMQ | For analytics aggregation and URL expiration cleanup |
| Deployment | **uvicorn** + **gunicorn** (workers) | Process-based scaling to bypass the GIL |

### Key Python Constraints

- **GIL & Concurrency**: Redirect lookups are I/O-bound (cache/DB reads), so `async/await` with FastAPI + uvicorn handles high concurrency well. CPU-bound hashing is negligible.
- **Base62 Encoding**: Easily implemented with `string.ascii_letters + string.digits` and modular arithmetic — no external library needed.
- **Connection Pooling**: Use `asyncpg.create_pool()` or SQLAlchemy async sessions to manage DB connections efficiently under load.
- **Deployment**: Run multiple uvicorn workers behind gunicorn (`gunicorn -k uvicorn.workers.UvicornWorker`) for multi-core utilization.

### See Also

- **LLD**: [`02-lld-projects/lru-cache`](../../02-lld-projects/lru-cache/) — Cache eviction mechanics used in URL caching
- **HLD Concept**: [`03-hld-concepts/caching`](../../03-hld-concepts/caching/) — Write-through and TTL-based caching patterns
- **HLD Concept**: [`03-hld-concepts/rate-limiting`](../../03-hld-concepts/rate-limiting/) — Rate limiter implementations

---

## 🤖 GenAI Extension

> How could this system be augmented with LLMs? Below are interview-ready ideas that connect this classical HLD to GenAI patterns. For full GenAI system designs, see [06-genai-systems/](../../06-genai-systems/).

### Potential LLM-Powered Features

| Feature | Description | GenAI Components |
|---------|-------------|-----------------|
| **Link Summarization** | When a short URL is created, generate a one-line summary of the destination page to display in analytics dashboards or preview cards | Chunker, prompt builder, LLM service |
| **Smart Analytics Descriptions** | Use an LLM to generate natural-language summaries of click analytics (e.g., "Traffic spiked 3× on Tuesday, mostly from Twitter") | Prompt builder, LLM service |
| **URL Safety Classification** | Classify destination URLs for phishing, malware, or inappropriate content using an LLM alongside traditional safe-browsing APIs | Safety filter, LLM classifier |

### Integration Points

```text
Existing URL Shortener Pipeline:
  Create URL → KGS → Store → Cache → Redirect

With GenAI Extension:
  Create URL → KGS → Store → Cache → Redirect
                 │
                 └→ Async: Fetch page → Chunk → Summarize (LLM) → Store summary
                 └→ Async: Classify safety (LLM) → Flag if suspicious
```

### Trade-offs

- **Cost**: LLM calls add ~$0.002–0.01 per URL for summarization — use async processing and cache results
- **Latency**: Run summarization asynchronously via message queue; never block URL creation
- **Accuracy**: LLM summaries may be imperfect — use as supplementary info, not primary data

### Learn More

- [GenAI Concepts: RAG Architecture](../../06-genai-systems/00-concepts/rag-architecture/) — Retrieval patterns applicable to page summarization
- [GenAI Concepts: Safety & Governance](../../06-genai-systems/00-concepts/safety-governance/) — Content classification with LLMs
- [GenAI Study Plans](../../resources/study-plans/genai-crash-track.md) — Prepare for GenAI interview questions
