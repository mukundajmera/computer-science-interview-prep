# Site Audit Level Model and Ordering: P1-X01

- Task ID: P1-X01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Cross-Section Learning Path (From Zero)

1. **Stage 1 - Core Theory Foundations (Beginner):** `complexity-analysis/big-o-notation`, `complexity-analysis/common-complexities`, `oop-principles/encapsulation-abstraction`, `oop-principles/dry-kiss-yagni`, `oop-principles/composition-vs-inheritance`, `oop-principles/solid-principles`, `networking-basics/networking-essentials`, `networking-basics/http-https`, `networking-basics/rest-api-design`, `database-concepts/data-modeling`, `database-concepts/acid-properties`, `system-design-fundamentals/client-server-architecture`. *(Skip if already fluent in OOP, HTTP, and SQL basics.)*
2. **Stage 2 - Coding Foundations (Beginner):** `01-two-pointers`, `02-sliding-window`, `15-prefix-sum`, `06-binary-search`, `04-stacks`, `05-linked-list`. *(Skip if comfortable with basic array/pointer interviews.)*
3. **Stage 3 - Core Design Patterns & Beginner LLD:** `singleton`, `factory-method`, `strategy`, `observer`, `adapter` -> `tic-tac-toe`, `connect-four`, `deck-of-cards`, `vending-machine`, `snake-and-ladder`, `parking-lot`.
4. **Stage 4 - Intermediate Coding, Patterns & LLD:** `03-intervals`, `07-heap`, `08-dfs`, `09-bfs`, `11-graphs`, `13-greedy`, `16-matrices`; `builder`, `decorator`, `abstract-factory`, `facade`, `command`, `state`; `lru-cache`, `library-management`, `amazon-locker`, `elevator-system`, `atm-system`, `car-rental`, `hotel-reservation`, `movie-ticket-booking`, `online-shopping-cart`, `restaurant-management`, `notification-service`.
5. **Stage 5 - Entry HLD Concepts & Projects:** `system-design-fundamentals/horizontal-vs-vertical-scaling`, `system-design-fundamentals/stateless-vs-stateful`, `system-design-fundamentals/sync-vs-async`, `system-design-fundamentals/back-of-envelope`, `system-design-fundamentals/system-design-interview-delivery-framework`; `dns`, `load-balancing`, `caching`, `cdn`, `api-design`, `sql-fundamentals`, `relational-databases`, `object-storage` -> `url-shortener`, `pastebin`.
6. **Stage 6 - Intermediate HLD Concepts & Projects:** `cap-theorem`, `database-replication`, `database-sharding`, `data-partitioning`, `consistent-hashing`, `nosql-databases`, `sql-vs-nosql`, `redis`, `message-queues`, `kafka`, `rate-limiting`, `api-gateway`, `idempotency`, `read-scaling`, `write-scaling`, `search-systems`, `monitoring-observability` -> `news-feed`, `chat-service`, `distributed-cache`, `proximity-service-yelp`, `notification-service`, `ecommerce-backend`, `file-storage`, `search-autocomplete`, `unique-id-generator`, `realtime-gaming-leaderboard`.
7. **Stage 7 - Advanced Theory, Coding, LLD & HLD:** `10-backtracking`, `12-dynamic-programming`, `14-trie`, `17-union-find`; `bridge`, `visitor`, `flyweight`, `interpreter`; `rate-limiter`, `splitwise`, `job-scheduler`, `key-value-store-lsm`, `message-queue`, `payment-system`, `online-auction`; `distributed-consensus-raft`, `logical-clocks-truetime`, `distributed-transactions-saga-outbox`, `multi-region-active-active`, `database-isolation-levels`, `storage-engine-internals`, `resilience` -> `ride-sharing`, `payment-system`, `digital-wallet`, `collaborative-doc-editor`, `distributed-cloud-storage-s3`, `kafka-distributed-broker`, `multi-region-active-active`, `video-streaming`.
8. **Stage 8 - GenAI Systems (Beginner to Advanced):** `ml-generalization`, `vector-databases`, `prompting-tools-agents`, `token-cost-latency`, `llm-evaluation` -> `rag-architecture`, `llm-system-design`, `genai-design-patterns`, `prompt-builder`, `chunker-metadata-indexer`, `embedding-service`, `document-qa-rag` -> `streaming-kv-cache`, `dpo-preference-optimization`, `speculative-decoding-cache`, `llm-inference-serving-engine`, `agentic-workflow-orchestrator`. *(Skip classical HLD stages only if targeting GenAI-specific loops with strong HLD background.)*
9. **Stage 9 - Real-World Case Studies (Intermediate to Advanced):** `twitter-timeline`, `instagram-feed`, `linkedin-feed`, `netflix-streaming`, `spotify-streaming`, `youtube-video`, `airbnb-search` -> `whatsapp-messaging`, `uber-realtime`, `amazon-orders`, `discord-messaging-storage`, `stripe-ledger-engine`, `meta-memcache-tao`, `google-spanner-truetime`, `shopify-flash-sale`, `snowflake-data-warehouse`, `chatgpt-inference`, `github-copilot`.

## All Units: Current vs Proposed Levels and Section Order

Order is numbered `1 = first` within each section, ordered by prerequisites, then level, then interview frequency.

| Section | Order | Unit | Level now | Proposed level | Prerequisites | Reason |
|---|---:|---|---|---|---|---|
| `00-theory` | 1 | `complexity-analysis/big-o-notation` | beginner | beginner | None | Single core idea with worked trace |
| `00-theory` | 2 | `complexity-analysis/common-complexities` | beginner | beginner | `complexity-analysis/big-o-notation` | Compares standard complexity classes |
| `00-theory` | 3 | `oop-principles/encapsulation-abstraction` | beginner | beginner | None | Basic OOP building blocks |
| `00-theory` | 4 | `oop-principles/dry-kiss-yagni` | beginner | beginner | None | Entry software design heuristics |
| `00-theory` | 5 | `oop-principles/composition-vs-inheritance` | beginner | beginner | `oop-principles/encapsulation-abstraction` | Single OOP trade-off |
| `00-theory` | 6 | `oop-principles/solid-principles` | beginner | beginner | `oop-principles/composition-vs-inheritance` | Five core OOP rules for LLD |
| `00-theory` | 7 | `networking-basics/networking-essentials` | beginner | beginner | None | Basic latency and routing terms |
| `00-theory` | 8 | `networking-basics/http-https` | beginner | beginner | `networking-basics/networking-essentials` | Core web request/response protocol |
| `00-theory` | 9 | `networking-basics/rest-api-design` | beginner | beginner | `networking-basics/http-https` | Standard REST resource conventions |
| `00-theory` | 10 | `database-concepts/data-modeling` | beginner | beginner | None | Basic entity and schema modeling |
| `00-theory` | 11 | `database-concepts/acid-properties` | beginner | beginner | `database-concepts/data-modeling` | Core transaction guarantees |
| `00-theory` | 12 | `system-design-fundamentals/client-server-architecture` | beginner | beginner | `networking-basics/http-https` | Entry system topology |
| `00-theory` | 13 | `system-design-fundamentals/horizontal-vs-vertical-scaling` | beginner | beginner | `system-design-fundamentals/client-server-architecture` | Single scaling concept |
| `00-theory` | 14 | `system-design-fundamentals/stateless-vs-stateful` | beginner | beginner | `system-design-fundamentals/horizontal-vs-vertical-scaling` | Single state-placement concept |
| `00-theory` | 15 | `system-design-fundamentals/sync-vs-async` | beginner | beginner | `system-design-fundamentals/client-server-architecture` | Basic communication trade-off |
| `00-theory` | 16 | `cheat-sheets/complexity-reference` | beginner | beginner | `complexity-analysis/common-complexities` | Quick reference table |
| `00-theory` | 17 | `cheat-sheets/performance-numbers` | beginner | beginner | `networking-basics/networking-essentials` | Latency and throughput numbers |
| `00-theory` | 18 | `system-design-fundamentals/back-of-envelope` | beginner | intermediate | `cheat-sheets/performance-numbers` | Capacity math for interviews |
| `00-theory` | 19 | `system-design-fundamentals/system-design-interview-delivery-framework` | beginner | intermediate | `system-design-fundamentals/back-of-envelope` | Structured 45-min interview flow |
| `00-theory` | 20 | `cheat-sheets/lld-patterns-guide` | beginner | intermediate | `oop-principles/solid-principles` | Maps patterns to LLD problems |
| `00-theory` | 21 | `cheat-sheets/design-tradeoffs` | beginner | intermediate | `system-design-fundamentals/sync-vs-async` | Summarizes architectural trade-offs |
| `00-theory` | 22 | `cheat-sheets/interview-followups` | beginner | intermediate | `cheat-sheets/design-tradeoffs` | Probing interview follow-ups |
| `00-theory` | 23 | `database-concepts/indexing` | beginner | intermediate | `database-concepts/data-modeling` | B-tree and query lookup trade-offs |
| `00-theory` | 24 | `database-concepts/sql-vs-nosql` | beginner | intermediate | `database-concepts/acid-properties` | Storage selection trade-offs |
| `00-theory` | 25 | `database-concepts/database-normalization-theory` | beginner | intermediate | `database-concepts/data-modeling` | Normal forms and anomalies |
| `00-theory` | 26 | `database-concepts/replication` | beginner | intermediate | `database-concepts/acid-properties` | Leader-follower and lag trade-offs |
| `00-theory` | 27 | `database-concepts/sharding` | beginner | intermediate | `database-concepts/replication` | Horizontal partitioning trade-offs |
| `00-theory` | 28 | `database-concepts/columnar-storage` | beginner | intermediate | `database-concepts/indexing` | Row vs columnar analytics trade-offs |
| `00-theory` | 29 | `database-concepts/change-data-capture` | beginner | intermediate | `database-concepts/replication` | Log-based event streaming |
| `00-theory` | 30 | `networking-basics/tcp-udp-and-congestion-control` | beginner | intermediate | `networking-basics/networking-essentials` | Transport reliability and congestion |
| `00-theory` | 31 | `networking-basics/websockets` | beginner | intermediate | `networking-basics/http-https` | Bidirectional persistent connections |
| `00-theory` | 32 | `networking-basics/grpc` | beginner | intermediate | `networking-basics/http-https` | HTTP/2 binary RPC and protobuf |
| `00-theory` | 33 | `security-and-auth/cryptography-tls-and-password-hashing` | beginner | intermediate | `networking-basics/http-https` | TLS 1.3, hashing, and KDFs |
| `00-theory` | 34 | `security-and-auth/authentication-sessions-and-jwts` | beginner | intermediate | `security-and-auth/cryptography-tls-and-password-hashing` | Stateful sessions vs JWT trade-offs |
| `00-theory` | 35 | `security-and-auth/oauth2-and-oidc-protocols` | beginner | intermediate | `security-and-auth/authentication-sessions-and-jwts` | Delegated auth flows |
| `00-theory` | 36 | `security-and-auth/application-security-and-threat-modeling` | beginner | intermediate | `security-and-auth/authentication-sessions-and-jwts` | Threat modeling and OWASP defenses |
| `00-theory` | 37 | `security-and-auth/authorization-rbac-abac-rebac` | beginner | advanced | `security-and-auth/oauth2-and-oidc-protocols` | Zanzibar ReBAC and policy scale |
| `00-theory` | 38 | `system-design-fundamentals/monolith-vs-microservices` | beginner | intermediate | `system-design-fundamentals/stateless-vs-stateful` | Service boundary trade-offs |
| `00-theory` | 39 | `system-design-fundamentals/cap-theorem` | beginner | intermediate | `database-concepts/replication` | Partition consistency vs availability |
| `00-theory` | 40 | `system-design-fundamentals/pacelc-theorem` | beginner | intermediate | `system-design-fundamentals/cap-theorem` | Latency vs consistency in normal ops |
| `00-theory` | 41 | `system-design-fundamentals/concurrency-in-lld` | beginner | intermediate | `oop-principles/solid-principles` | Locks, races, and scarcity in LLD |
| `00-theory` | 42 | `system-design-fundamentals/concurrency-paradigms` | beginner | intermediate | `system-design-fundamentals/concurrency-in-lld` | Shared memory vs actors vs CSP |
| `00-theory` | 43 | `concurrency/synchronization-primitives-and-barriers` | beginner | intermediate | `system-design-fundamentals/concurrency-in-lld` | Mutexes, semaphores, memory barriers |
| `00-theory` | 44 | `concurrency/deadlock-theory-and-coffman-conditions` | beginner | intermediate | `concurrency/synchronization-primitives-and-barriers` | Deadlock conditions and prevention |
| `00-theory` | 45 | `concurrency/ring-buffers` | beginner | advanced | `concurrency/synchronization-primitives-and-barriers` | Lock-free SPSC/MPSC ring mechanics |
| `00-theory` | 46 | `concurrency/lock-free-data-structures-and-aba` | beginner | advanced | `concurrency/ring-buffers` | Herlihy hierarchy, CAS, ABA problem |
| `00-theory` | 47 | `system-design-fundamentals/memory-models-and-cache-coherence` | beginner | advanced | `concurrency/synchronization-primitives-and-barriers` | Hardware cache coherence and false sharing |
| `00-theory` | 48 | `big-data-structures/trie` | beginner | intermediate | `complexity-analysis/big-o-notation` | Prefix tree structure and trade-offs |
| `00-theory` | 49 | `big-data-structures/README` | beginner | intermediate | `complexity-analysis/big-o-notation` | Probabilistic DS overview (index overlap) |
| `00-theory` | 50 | `data-structures/big-data-structures` | beginner | intermediate | `big-data-structures/README` | Bloom, HyperLogLog, Count-Min Sketch |
| `00-theory` | 51 | `big-data-structures/merkle-tree` | beginner | advanced | `database-concepts/replication` | Hash trees for anti-entropy sync |
| `00-theory` | 52 | `data-structures/advanced-hash-tables` | beginner | advanced | `complexity-analysis/common-complexities` | Cuckoo, Robin Hood, hopscotch hashing |
| `00-theory` | 53 | `data-structures/b-trees-and-b-plus-trees` | beginner | intermediate | `database-concepts/indexing` | Disk-friendly balanced tree internals |
| `00-theory` | 54 | `data-structures/inverted-indexes-and-roaring-bitmaps` | beginner | advanced | `data-structures/b-trees-and-b-plus-trees` | Search posting lists and bitmaps |
| `00-theory` | 55 | `data-structures/spatial-and-multidimensional-indexing` | beginner | advanced | `data-structures/b-trees-and-b-plus-trees` | Quadtree, R-tree, Geohash, KD-tree |
| `00-theory` | 56 | `data-structures/ring-buffers-and-gorilla-compression` | beginner | advanced | `concurrency/ring-buffers` | Time-series XOR compression and rings |
| `00-theory` | 57 | `database-concepts/b-plus-tree-indexing-and-latch-crabbing` | beginner | advanced | `data-structures/b-trees-and-b-plus-trees`, `concurrency/synchronization-primitives-and-barriers` | Concurrent index latching internals |
| `00-theory` | 58 | `database-concepts/aries-recovery-algorithm` | beginner | advanced | `database-concepts/acid-properties` | Steal/No-Force WAL and 3-phase recovery |
| `00-theory` | 59 | `database-concepts/rum-conjecture` | beginner | advanced | `data-structures/b-trees-and-b-plus-trees` | Read, update, memory lower bounds |
| `00-theory` | 60 | `distributed-systems/fallacies-of-distributed-computing` | beginner | intermediate | `system-design-fundamentals/cap-theorem` | Core distributed failure assumptions |
| `00-theory` | 61 | `distributed-systems/wal-and-lsm-trees` | beginner | advanced | `database-concepts/aries-recovery-algorithm`, `database-concepts/rum-conjecture` | Storage engine compaction and WAL |
| `00-theory` | 62 | `distributed-systems/kafka-storage-internals` | beginner | advanced | `distributed-systems/wal-and-lsm-trees` | Zero-copy log segments and ISR |
| `00-theory` | 63 | `distributed-systems/time-clocks-and-ordering` | beginner | advanced | `distributed-systems/fallacies-of-distributed-computing` | Physical vs logical time ordering |
| `00-theory` | 64 | `distributed-systems/logical-time-and-vector-clocks` | beginner | advanced | `distributed-systems/time-clocks-and-ordering` | Lamport and vector clock causality |
| `00-theory` | 65 | `distributed-systems/quorum-consistency-and-anti-entropy` | beginner | advanced | `system-design-fundamentals/cap-theorem`, `big-data-structures/merkle-tree` | Sloppy quorums, hinted handoff, Merkle sync |
| `00-theory` | 66 | `distributed-systems/swim-gossip-protocol` | beginner | advanced | `distributed-systems/fallacies-of-distributed-computing` | Decentralized membership and failure detection |
| `00-theory` | 67 | `distributed-systems/crdt-foundations` | beginner | advanced | `distributed-systems/logical-time-and-vector-clocks` | Join-semilattices and state convergence |
| `00-theory` | 68 | `distributed-systems/crdt-conflict-free-replicated-data-types` | beginner | advanced | `distributed-systems/crdt-foundations` | CmRDT vs CvRDT production designs |
| `00-theory` | 69 | `distributed-systems/atomic-commit-2pc-3pc` | beginner | advanced | `database-concepts/acid-properties`, `distributed-systems/fallacies-of-distributed-computing` | Blocking commit protocols |
| `00-theory` | 70 | `distributed-systems/two-phase-and-three-phase-commit` | beginner | advanced | `distributed-systems/atomic-commit-2pc-3pc` | Coordinator failure and blocking proofs |
| `00-theory` | 71 | `system-design-fundamentals/flp-impossibility` | beginner | advanced | `distributed-systems/fallacies-of-distributed-computing` | Formal async consensus impossibility |
| `00-theory` | 72 | `system-design-fundamentals/distributed-snapshots-chandy-lamport` | beginner | advanced | `distributed-systems/logical-time-and-vector-clocks` | Global consistent cuts without stopping |
| `00-theory` | 73 | `system-design-fundamentals/byzantine-fault-tolerance` | beginner | advanced | `system-design-fundamentals/flp-impossibility` | PBFT and adversarial fault models |
| `00-theory` | 74 | `distributed-systems/paxos-consensus-family` | beginner | advanced | `system-design-fundamentals/flp-impossibility` | Single-decree and Multi-Paxos invariants |
| `00-theory` | 75 | `distributed-systems/paxos-consensus-variants` | beginner | advanced | `distributed-systems/paxos-consensus-family` | Fast Paxos, EPaxos, Flexible Paxos |
| `00-theory` | 76 | `distributed-systems/raft-consensus-protocol` | beginner | advanced | `system-design-fundamentals/flp-impossibility` | Leader election, log safety, joint consensus |
| `00-theory` | 77 | `system-design-fundamentals/lambda-vs-kappa-architecture` | beginner | advanced | `distributed-systems/kafka-storage-internals` | Batch + speed vs unified stream log |
| `01-design-patterns` | 1 | `creational/singleton` | intermediate | beginner | `00-theory/oop-principles/encapsulation-abstraction` | Single global instance; simple OOP |
| `01-design-patterns` | 2 | `creational/factory-method` | intermediate | beginner | `00-theory/oop-principles/solid-principles` | Subclass object creation; `difficulty: 1` |
| `01-design-patterns` | 3 | `behavioral/strategy` | intermediate | beginner | `00-theory/oop-principles/composition-vs-inheritance` | Swappable algorithms via interface |
| `01-design-patterns` | 4 | `behavioral/observer` | intermediate | beginner | `00-theory/oop-principles/solid-principles` | One-to-many event notification |
| `01-design-patterns` | 5 | `structural/adapter` | intermediate | beginner | `00-theory/oop-principles/composition-vs-inheritance` | Simple interface wrapper |
| `01-design-patterns` | 6 | `creational/builder` | intermediate | intermediate | `creational/factory-method` | Step-by-step complex construction |
| `01-design-patterns` | 7 | `structural/decorator` | intermediate | intermediate | `structural/adapter` | Dynamic recursive behavior wrapping |
| `01-design-patterns` | 8 | `structural/facade` | intermediate | intermediate | `00-theory/oop-principles/encapsulation-abstraction` | Subsystem simplification boundary |
| `01-design-patterns` | 9 | `creational/abstract-factory` | intermediate | intermediate | `creational/factory-method` | Families of related products |
| `01-design-patterns` | 10 | `behavioral/state` | intermediate | intermediate | `behavioral/strategy` | State-dependent behavior transitions |
| `01-design-patterns` | 11 | `behavioral/command` | intermediate | intermediate | `behavioral/strategy` | Action encapsulation and undo/queue |
| `01-design-patterns` | 12 | `behavioral/chain-of-responsibility` | intermediate | intermediate | `structural/decorator` | Sequential handler pipeline |
| `01-design-patterns` | 13 | `behavioral/template-method` | intermediate | intermediate | `00-theory/oop-principles/composition-vs-inheritance` | Inheritance-based algorithm skeleton |
| `01-design-patterns` | 14 | `structural/proxy` | intermediate | intermediate | `structural/decorator` | Access control, lazy loading, remote stub |
| `01-design-patterns` | 15 | `structural/composite` | intermediate | intermediate | `00-theory/oop-principles/composition-vs-inheritance` | Recursive tree object uniform API |
| `01-design-patterns` | 16 | `behavioral/iterator` | intermediate | intermediate | `00-theory/oop-principles/encapsulation-abstraction` | Collection traversal abstraction |
| `01-design-patterns` | 17 | `creational/prototype` | intermediate | intermediate | `creational/factory-method` | Deep vs shallow clone trade-offs |
| `01-design-patterns` | 18 | `behavioral/memento` | intermediate | advanced | `behavioral/command` | State snapshotting without breaking encapsulation |
| `01-design-patterns` | 19 | `behavioral/mediator` | intermediate | advanced | `behavioral/observer` | Central hub decoupling N-to-N graphs |
| `01-design-patterns` | 20 | `structural/flyweight` | intermediate | advanced | `creational/factory-method` | Intrinsic vs extrinsic memory sharing |
| `01-design-patterns` | 21 | `structural/bridge` | intermediate | advanced | `structural/adapter`, `00-theory/oop-principles/composition-vs-inheritance` | Two-dimension abstraction/impl decoupling |
| `01-design-patterns` | 22 | `behavioral/visitor` | intermediate | advanced | `structural/composite` | Double dispatch across object trees |
| `01-design-patterns` | 23 | `behavioral/interpreter` | intermediate | advanced | `structural/composite` | AST grammar and recursive evaluation |
| `02-lld-projects` | 1 | `tic-tac-toe` | beginner | beginner | `00-theory/oop-principles/solid-principles` | Small turn-based board game |
| `02-lld-projects` | 2 | `connect-four` | beginner | beginner | `tic-tac-toe` | Grid board game with gravity rule |
| `02-lld-projects` | 3 | `deck-of-cards` | beginner | beginner | `00-theory/oop-principles/solid-principles` | Classic OOP domain modeling |
| `02-lld-projects` | 4 | `snake-and-ladder` | beginner | beginner | `tic-tac-toe` | Board + dice + player state loop |
| `02-lld-projects` | 5 | `vending-machine` | beginner | beginner | `01-design-patterns/behavioral/state` | Canonical State pattern exercise |
| `02-lld-projects` | 6 | `parking-lot` | beginner | beginner | `01-design-patterns/behavioral/strategy` | Entry multi-entity OOP interview problem |
| `02-lld-projects` | 7 | `lru-cache` | beginner | intermediate | `00-theory/complexity-analysis/big-o-notation` | HashMap + DLL O(1) + v3 concurrency (`difficulty: 2`) |
| `02-lld-projects` | 8 | `library-management` | intermediate | intermediate | `parking-lot` | Catalog, borrowing, and reservation |
| `02-lld-projects` | 9 | `amazon-locker` | intermediate | intermediate | `parking-lot` | Size matching and pickup code lifecycle |
| `02-lld-projects` | 10 | `atm-system` | intermediate | intermediate | `vending-machine` | State machine + cash dispenser chain |
| `02-lld-projects` | 11 | `elevator-system` | intermediate | intermediate | `01-design-patterns/behavioral/strategy` | Dispatch algorithms and concurrency |
| `02-lld-projects` | 12 | `car-rental` | intermediate | intermediate | `library-management` | Inventory, date-range booking, pricing |
| `02-lld-projects` | 13 | `hotel-reservation` | intermediate | intermediate | `car-rental` | Room availability and booking conflicts |
| `02-lld-projects` | 14 | `hotel-management-system` | intermediate | intermediate | `hotel-reservation` | Broader hotel ops sibling |
| `02-lld-projects` | 15 | `movie-ticket-booking` | intermediate | intermediate | `hotel-reservation` | Seat locking and concurrent checkout |
| `02-lld-projects` | 16 | `online-shopping-cart` | intermediate | intermediate | `01-design-patterns/behavioral/strategy` | Cart, inventory check, discount rules |
| `02-lld-projects` | 17 | `restaurant-management` | intermediate | intermediate | `01-design-patterns/behavioral/state` | Tables, orders, kitchen workflow |
| `02-lld-projects` | 18 | `inventory-management` | intermediate | intermediate | `online-shopping-cart` | Stock reservation and concurrency |
| `02-lld-projects` | 19 | `meeting-room-scheduler` | intermediate | intermediate | `05-coding-problems/03-intervals` | Interval overlap and calendar lookup |
| `02-lld-projects` | 20 | `task-planner` | intermediate | intermediate | `01-design-patterns/behavioral/state` | Task states, sprints, assignments |
| `02-lld-projects` | 21 | `logging-framework` | intermediate | intermediate | `01-design-patterns/creational/singleton`, `01-design-patterns/behavioral/chain-of-responsibility` | Thread-safe appenders and log levels |
| `02-lld-projects` | 22 | `text-editor` | intermediate | intermediate | `01-design-patterns/behavioral/command`, `01-design-patterns/behavioral/memento` | Undo/redo and cursor buffer |
| `02-lld-projects` | 23 | `notification-service` | intermediate | intermediate | `01-design-patterns/behavioral/observer`, `01-design-patterns/behavioral/strategy` | Multi-channel routing and retries |
| `02-lld-projects` | 24 | `in-memory-event-bus` | intermediate | intermediate | `01-design-patterns/behavioral/observer` | Sync/async topic pub-sub |
| `02-lld-projects` | 25 | `event-bus-pubsub-broker` | intermediate | intermediate | `in-memory-event-bus` | Broker-style pub-sub sibling |
| `02-lld-projects` | 26 | `dynamic-config-service` | intermediate | intermediate | `01-design-patterns/behavioral/observer` | Config versioning and listeners |
| `02-lld-projects` | 27 | `dynamic-config-feature-flag` | intermediate | intermediate | `dynamic-config-service` | Rule evaluation and rollout flags |
| `02-lld-projects` | 28 | `circuit-breaker` | intermediate | intermediate | `01-design-patterns/behavioral/state` | 3-state failure trip/recovery |
| `02-lld-projects` | 29 | `circuit-breaker-engine` | intermediate | intermediate | `circuit-breaker` | Callable wrapper + fallback sibling |
| `02-lld-projects` | 30 | `api-gateway` | intermediate | intermediate | `01-design-patterns/behavioral/chain-of-responsibility` | Routing, auth, rate limit, breaker |
| `02-lld-projects` | 31 | `api-gateway-middleware` | intermediate | intermediate | `api-gateway` | Filter-chain unwind sibling |
| `02-lld-projects` | 32 | `distributed-counter` | intermediate | intermediate | `00-theory/system-design-fundamentals/concurrency-in-lld` | Sharded/atomic high-contention counter |
| `02-lld-projects` | 33 | `online-code-judge` | intermediate | intermediate | `01-design-patterns/behavioral/strategy` | Sandboxed execution and test runner |
| `02-lld-projects` | 34 | `food-delivery-system` | intermediate | intermediate | `restaurant-management` | Order, courier matching, tracking |
| `02-lld-projects` | 35 | `food-delivery-platform` | intermediate | intermediate | `food-delivery-system` | Extended delivery workflow sibling |
| `02-lld-projects` | 36 | `rideshare-matching-engine` | intermediate | intermediate | `01-design-patterns/behavioral/strategy` | Matching score and driver state |
| `02-lld-projects` | 37 | `unix-vfs` | intermediate | intermediate | `01-design-patterns/structural/composite` | Inodes, paths, permissions tree |
| `02-lld-projects` | 38 | `file-system` | advanced | advanced | `unix-vfs` | In-memory VFS + search/quota extensions |
| `02-lld-projects` | 39 | `chess-game` | advanced | advanced | `tic-tac-toe` | Complex piece rules, check/mate, history |
| `02-lld-projects` | 40 | `splitwise` | advanced | advanced | `00-theory/oop-principles/solid-principles` | Debt simplification graph + concurrency |
| `02-lld-projects` | 41 | `rate-limiter` | advanced | advanced | `00-theory/system-design-fundamentals/concurrency-in-lld` | Multiple algorithms + thread-safe permits |
| `02-lld-projects` | 42 | `multi-policy-cache` | advanced | advanced | `lru-cache` | Pluggable LRU/LFU/FIFO + thread safety |
| `02-lld-projects` | 43 | `finite-state-machine` | advanced | advanced | `01-design-patterns/behavioral/state` | Generic guard/action transition engine |
| `02-lld-projects` | 44 | `ride-sharing-system` | advanced | advanced | `rideshare-matching-engine` | Concurrent dispatch, pricing, trip state |
| `02-lld-projects` | 45 | `stack-overflow` | advanced | advanced | `00-theory/oop-principles/solid-principles` | Rich domain, voting, search, tags |
| `02-lld-projects` | 46 | `linkedin-connection` | advanced | advanced | `05-coding-problems/09-bfs` | Social graph, BFS distance, feeds |
| `02-lld-projects` | 47 | `instagram-core` | advanced | advanced | `01-design-patterns/behavioral/observer` | Timeline fan-out, media, interactions |
| `02-lld-projects` | 48 | `live-comments` | advanced | advanced | `in-memory-event-bus` | Real-time stream + concurrency |
| `02-lld-projects` | 49 | `social-post-search` | advanced | advanced | `00-theory/data-structures/inverted-indexes-and-roaring-bitmaps` | Inverted index, ranking, concurrency |
| `02-lld-projects` | 50 | `youtube-top-k` | advanced | advanced | `05-coding-problems/07-heap` | Streaming heavy hitters and windows |
| `02-lld-projects` | 51 | `ad-click-aggregator` | advanced | advanced | `youtube-top-k` | Windowed aggregation + dedup |
| `02-lld-projects` | 52 | `price-tracking-service` | advanced | advanced | `01-design-patterns/behavioral/observer` | Rules, thresholds, alert dispatch |
| `02-lld-projects` | 53 | `market-alert-engine` | advanced | advanced | `price-tracking-service` | Low-latency tick matching and rules |
| `02-lld-projects` | 54 | `job-scheduler` | advanced | advanced | `00-theory/concurrency/synchronization-primitives-and-barriers` | Worker pool, retries, DLQ, clock injection |
| `02-lld-projects` | 55 | `web-crawler` | advanced | advanced | `00-theory/concurrency/synchronization-primitives-and-barriers` | Politeness, frontier, dedup, workers |
| `02-lld-projects` | 56 | `message-queue` | advanced | advanced | `in-memory-event-bus`, `00-theory/concurrency/synchronization-primitives-and-barriers` | Partitions, offsets, consumer groups |
| `02-lld-projects` | 57 | `webhook-dispatcher` | advanced | advanced | `job-scheduler` | Signing, retries, backoff, DLQ |
| `02-lld-projects` | 58 | `payment-system` | advanced | advanced | `01-design-patterns/behavioral/state` | Idempotency, ledger invariants, state |
| `02-lld-projects` | 59 | `payment-gateway-router` | advanced | advanced | `payment-system`, `circuit-breaker` | Multi-PSP routing, failover, scoring |
| `02-lld-projects` | 60 | `online-auction` | advanced | advanced | `00-theory/system-design-fundamentals/concurrency-in-lld` | Atomic bidding, timers, concurrency |
| `02-lld-projects` | 61 | `key-value-store-lsm` | advanced | advanced | `00-theory/distributed-systems/wal-and-lsm-trees` | MemTable, WAL, SSTable, compaction, Bloom |
| `03-hld-concepts` | 1 | `dns` | intermediate | beginner | `00-theory/networking-basics/networking-essentials` | Single control-plane naming concept |
| `03-hld-concepts` | 2 | `load-balancing` | intermediate | beginner | `00-theory/system-design-fundamentals/horizontal-vs-vertical-scaling` | Traffic distribution basics |
| `03-hld-concepts` | 3 | `caching` | intermediate | beginner | `00-theory/system-design-fundamentals/client-server-architecture` | Single caching building block |
| `03-hld-concepts` | 4 | `cdn` | intermediate | beginner | `dns`, `caching` | Edge caching for static assets |
| `03-hld-concepts` | 5 | `api-design` | intermediate | beginner | `00-theory/networking-basics/rest-api-design` | API contracts and pagination |
| `03-hld-concepts` | 6 | `sql-fundamentals` | intermediate | beginner | `00-theory/database-concepts/acid-properties` | Relational queries and transactions |
| `03-hld-concepts` | 7 | `relational-databases` | intermediate | beginner | `sql-fundamentals` | OLTP schema and joins |
| `03-hld-concepts` | 8 | `object-storage` | intermediate | beginner | `00-theory/system-design-fundamentals/client-server-architecture` | Blob/S3 storage fundamentals |
| `03-hld-concepts` | 9 | `large-blob-handling` | intermediate | intermediate | `object-storage`, `cdn` | Chunked upload and media delivery |
| `03-hld-concepts` | 10 | `api-gateway` | intermediate | intermediate | `load-balancing`, `api-design` | Routing, auth, rate limiting edge |
| `03-hld-concepts` | 11 | `rate-limiting` | intermediate | intermediate | `caching`, `api-gateway` | Token bucket and sliding window |
| `03-hld-concepts` | 12 | `cache-invalidation-patterns` | intermediate | intermediate | `caching` | Stampede, penetration, avalanche |
| `03-hld-concepts` | 13 | `redis` | intermediate | intermediate | `caching` | In-memory structures and persistence |
| `03-hld-concepts` | 14 | `cap-theorem` | intermediate | intermediate | `00-theory/database-concepts/replication` | Partition consistency vs availability |
| `03-hld-concepts` | 15 | `pacelc-theorem` | intermediate | intermediate | `cap-theorem` | Normal-op latency vs consistency |
| `03-hld-concepts` | 16 | `database-replication` | intermediate | intermediate | `relational-databases`, `cap-theorem` | Sync/async replicas and failover |
| `03-hld-concepts` | 17 | `database-sharding` | intermediate | intermediate | `database-replication` | Horizontal shard keys and routing |
| `03-hld-concepts` | 18 | `data-partitioning` | intermediate | intermediate | `database-sharding` | Range vs hash partitioning and skew |
| `03-hld-concepts` | 19 | `consistent-hashing` | intermediate | intermediate | `data-partitioning` | Ring placement and virtual nodes |
| `03-hld-concepts` | 20 | `nosql-databases` | intermediate | intermediate | `sql-fundamentals`, `cap-theorem` | Document, KV, wide-column, graph |
| `03-hld-concepts` | 21 | `sql-vs-nosql` | intermediate | intermediate | `relational-databases`, `nosql-databases` | Storage selection trade-offs |
| `03-hld-concepts` | 22 | `postgresql` | intermediate | intermediate | `relational-databases`, `database-replication` | Postgres scaling and MVCC |
| `03-hld-concepts` | 23 | `mysql` | intermediate | intermediate | `relational-databases`, `database-replication` | InnoDB OLTP scaling path |
| `03-hld-concepts` | 24 | `mongodb` | intermediate | intermediate | `nosql-databases`, `database-sharding` | Replica sets and shard keys |
| `03-hld-concepts` | 25 | `dynamodb` | intermediate | intermediate | `nosql-databases`, `consistent-hashing` | Partition keys, GSIs, single-digit ms |
| `03-hld-concepts` | 26 | `cassandra` | intermediate | intermediate | `nosql-databases`, `consistent-hashing` | Ring, tunable consistency, LSM |
| `03-hld-concepts` | 27 | `time-series-databases` | intermediate | intermediate | `nosql-databases` | Time-bucketed metrics and retention |
| `03-hld-concepts` | 28 | `search-systems` | intermediate | intermediate | `00-theory/data-structures/inverted-indexes-and-roaring-bitmaps` | Inverted index, BM25, shard scatter |
| `03-hld-concepts` | 29 | `elasticsearch` | intermediate | intermediate | `search-systems` | Lucene segments and cluster routing |
| `03-hld-concepts` | 30 | `read-scaling` | intermediate | intermediate | `caching`, `database-replication`, `cdn` | Read-heavy fan-out and cache tiers |
| `03-hld-concepts` | 31 | `write-scaling` | intermediate | intermediate | `database-sharding`, `message-queues` | Batching, buffering, shard writes |
| `03-hld-concepts` | 32 | `distributed-unique-id` | intermediate | intermediate | `database-sharding` | Snowflake, UUID, ticket server |
| `03-hld-concepts` | 33 | `message-queues` | intermediate | intermediate | `00-theory/system-design-fundamentals/sync-vs-async` | Async decoupling and delivery semantics |
| `03-hld-concepts` | 34 | `message-queue-evolution` | intermediate | intermediate | `message-queues` | RabbitMQ vs Kafka vs Pulsar |
| `03-hld-concepts` | 35 | `kafka` | intermediate | intermediate | `message-queues`, `data-partitioning` | Partitioned commit log and consumer groups |
| `03-hld-concepts` | 36 | `stream-processing` | intermediate | intermediate | `kafka` | Windows, watermarks, stateful ops |
| `03-hld-concepts` | 37 | `flink` | intermediate | intermediate | `stream-processing` | Checkpoints and low-latency streams |
| `03-hld-concepts` | 38 | `microservices-communication` | intermediate | intermediate | `api-design`, `message-queues` | Sync RPC vs async events |
| `03-hld-concepts` | 39 | `real-time-updates` | intermediate | intermediate | `00-theory/networking-basics/http-https` | Polling, SSE, WebSockets comparison |
| `03-hld-concepts` | 40 | `websockets` | intermediate | intermediate | `real-time-updates`, `load-balancing` | Stateful connection scaling and fan-out |
| `03-hld-concepts` | 41 | `network-protocol-evolution` | intermediate | intermediate | `00-theory/networking-basics/tcp-udp-and-congestion-control` | HTTP/1.1, HTTP/2, HTTP/3 QUIC |
| `03-hld-concepts` | 42 | `microservice-security` | intermediate | intermediate | `api-gateway`, `00-theory/security-and-auth/oauth2-and-oidc-protocols` | mTLS, service identity, tokens |
| `03-hld-concepts` | 43 | `service-discovery` | intermediate | intermediate | `load-balancing`, `microservices-communication` | Client/server discovery and health checks |
| `03-hld-concepts` | 44 | `long-running-tasks` | intermediate | intermediate | `message-queues` | Async job queues, TTLs, retries |
| `03-hld-concepts` | 45 | `workflow-orchestration` | intermediate | intermediate | `long-running-tasks` | Durable multi-step state machines |
| `03-hld-concepts` | 46 | `idempotency` | intermediate | intermediate | `api-design`, `message-queues` | Retry-safe mutations and keys |
| `03-hld-concepts` | 47 | `monitoring-observability` | intermediate | intermediate | `microservices-communication` | Metrics, logs, traces, SLOs |
| `03-hld-concepts` | 48 | `observability` | intermediate | intermediate | `monitoring-observability` | OpenTelemetry and alerting sibling |
| `03-hld-concepts` | 49 | `pattern-selection` | intermediate | intermediate | `read-scaling`, `write-scaling`, `cap-theorem` | Bottleneck-to-pattern decision tree |
| `03-hld-concepts` | 50 | `resilience-patterns` | intermediate | intermediate | `microservices-communication`, `rate-limiting` | Circuit breaker, bulkhead, jitter |
| `03-hld-concepts` | 51 | `resilience` | intermediate | advanced | `resilience-patterns` | Little's Law, CoDel, load shedding |
| `03-hld-concepts` | 52 | `mlops` | intermediate | advanced | `kafka`, `monitoring-observability` | Feature stores, model serving, drift |
| `03-hld-concepts` | 53 | `storage-engine-internals` | intermediate | advanced | `00-theory/distributed-systems/wal-and-lsm-trees` | B-Tree vs LSM compaction and WAL |
| `03-hld-concepts` | 54 | `database-isolation-levels` | intermediate | advanced | `relational-databases` | MVCC, snapshot isolation, write skew |
| `03-hld-concepts` | 55 | `contention-control` | intermediate | advanced | `database-isolation-levels` | Optimistic/pessimistic locking at scale |
| `03-hld-concepts` | 56 | `database-live-resharding` | intermediate | advanced | `database-sharding`, `00-theory/database-concepts/change-data-capture` | Zero-downtime dual-write and cutover |
| `03-hld-concepts` | 57 | `distributed-rate-limiting-scale` | intermediate | advanced | `rate-limiting`, `redis` | Cross-node sync, local quota, races |
| `03-hld-concepts` | 58 | `distributed-transactions` | intermediate | advanced | `idempotency`, `00-theory/distributed-systems/two-phase-and-three-phase-commit` | 2PC vs Saga vs TCC trade-offs |
| `03-hld-concepts` | 59 | `distributed-transactions-saga-outbox` | intermediate | advanced | `distributed-transactions`, `00-theory/database-concepts/change-data-capture` | Outbox atomicity and semantic undo |
| `03-hld-concepts` | 60 | `distributed-coordination` | intermediate | advanced | `cap-theorem` | Leases, fencing tokens, leader locks |
| `03-hld-concepts` | 61 | `zookeeper` | intermediate | advanced | `distributed-coordination` | ZAB, ephemeral nodes, watches |
| `03-hld-concepts` | 62 | `distributed-consensus-raft` | intermediate | advanced | `00-theory/distributed-systems/raft-consensus-protocol` | Pre-vote, log repair, joint consensus |
| `03-hld-concepts` | 63 | `logical-clocks-truetime` | intermediate | advanced | `00-theory/distributed-systems/logical-time-and-vector-clocks` | NTP drift, Lamport, HLC, TrueTime |
| `03-hld-concepts` | 64 | `multi-region-active-active` | intermediate | advanced | `database-replication`, `logical-clocks-truetime` | GeoDNS/Anycast, LWW/CRDT, split-brain |
| `04-hld-projects` | 1 | `url-shortener` | beginner | beginner | `03-hld-concepts/caching`, `03-hld-concepts/consistent-hashing` | Canonical entry HLD project |
| `04-hld-projects` | 2 | `pastebin` | beginner | beginner | `url-shortener`, `03-hld-concepts/object-storage` | Entry read-heavy storage + TTL |
| `04-hld-projects` | 3 | `unique-id-generator` | intermediate | intermediate | `03-hld-concepts/distributed-unique-id` | Clock skew and shard-safe IDs |
| `04-hld-projects` | 4 | `distributed-unique-id-snowflake` | intermediate | intermediate | `unique-id-generator` | Snowflake bit layout and clock drift |
| `04-hld-projects` | 5 | `content-delivery-network` | intermediate | intermediate | `03-hld-concepts/cdn`, `03-hld-concepts/dns` | Anycast, origin shield, invalidation |
| `04-hld-projects` | 6 | `api-gateway` | intermediate | intermediate | `03-hld-concepts/api-gateway`, `03-hld-concepts/rate-limiting` | Edge routing, auth, throttling |
| `04-hld-projects` | 7 | `distributed-cache` | intermediate | intermediate | `03-hld-concepts/caching`, `03-hld-concepts/consistent-hashing` | Partitioned memory cache + eviction |
| `04-hld-projects` | 8 | `key-value-store` | intermediate | intermediate | `03-hld-concepts/consistent-hashing`, `03-hld-concepts/cap-theorem` | Quorum, hinted handoff, anti-entropy |
| `04-hld-projects` | 9 | `news-feed` | intermediate | intermediate | `03-hld-concepts/read-scaling`, `03-hld-concepts/write-scaling` | Fan-out on write vs read + celebrity skew |
| `04-hld-projects` | 10 | `notification-service` | intermediate | intermediate | `03-hld-concepts/message-queues`, `03-hld-concepts/idempotency` | Multi-channel priority queues and retries |
| `04-hld-projects` | 11 | `chat-service` | intermediate | intermediate | `03-hld-concepts/websockets`, `03-hld-concepts/message-queues` | 1:1/group delivery, presence, offline sync |
| `04-hld-projects` | 12 | `proximity-service-yelp` | intermediate | intermediate | `00-theory/data-structures/spatial-and-multidimensional-indexing` | Geohash/quadtree radius search |
| `04-hld-projects` | 13 | `nearby-friends` | intermediate | intermediate | `proximity-service-yelp`, `03-hld-concepts/websockets` | Real-time location pub-sub |
| `04-hld-projects` | 14 | `search-autocomplete` | intermediate | intermediate | `00-theory/big-data-structures/trie`, `03-hld-concepts/caching` | Top-K prefix trie + offline rebuild |
| `04-hld-projects` | 15 | `typeahead-autocomplete` | intermediate | intermediate | `search-autocomplete` | Distributed trie sharding sibling |
| `04-hld-projects` | 16 | `realtime-gaming-leaderboard` | intermediate | intermediate | `03-hld-concepts/redis`, `03-hld-concepts/database-sharding` | Redis sorted sets + shard merge |
| `04-hld-projects` | 17 | `file-storage` | intermediate | intermediate | `03-hld-concepts/large-blob-handling`, `03-hld-concepts/object-storage` | Chunking, dedup, sync metadata |
| `04-hld-projects` | 18 | `distributed-email-service` | intermediate | intermediate | `03-hld-concepts/message-queues`, `03-hld-concepts/object-storage` | SMTP/IMAP, attachment store, search |
| `04-hld-projects` | 19 | `ecommerce-backend` | intermediate | intermediate | `03-hld-concepts/relational-databases`, `03-hld-concepts/caching` | Catalog, cart, checkout reservations |
| `04-hld-projects` | 20 | `ticketing-platform` | intermediate | intermediate | `03-hld-concepts/contention-control` | Seat holds under flash demand |
| `04-hld-projects` | 21 | `quick-commerce-delivery` | intermediate | intermediate | `proximity-service-yelp`, `ecommerce-backend` | Dark-store inventory and dispatch |
| `04-hld-projects` | 22 | `price-tracking-service` | advanced | intermediate | `03-hld-concepts/message-queues`, `03-hld-concepts/time-series-databases` | Price ingestion + alert matching |
| `04-hld-projects` | 23 | `live-comments` | advanced | intermediate | `03-hld-concepts/websockets`, `03-hld-concepts/read-scaling` | High-fanout live stream comments |
| `04-hld-projects` | 24 | `metrics-monitoring` | intermediate | intermediate | `03-hld-concepts/time-series-databases`, `03-hld-concepts/monitoring-observability` | Collection, downsampling, alerting |
| `04-hld-projects` | 25 | `realtime-metrics-platform` | intermediate | advanced | `metrics-monitoring`, `03-hld-concepts/stream-processing` | Streaming rollups and high cardinality |
| `04-hld-projects` | 26 | `distributed-tracing` | intermediate | intermediate | `03-hld-concepts/monitoring-observability`, `03-hld-concepts/kafka` | Tail sampling and span storage |
| `04-hld-projects` | 27 | `distributed-tracing-system` | intermediate | advanced | `distributed-tracing` | Extended high-scale trace sibling |
| `04-hld-projects` | 28 | `bot-detection` | intermediate | intermediate | `03-hld-concepts/rate-limiting`, `03-hld-concepts/stream-processing` | Behavioral signals and rule engine |
| `04-hld-projects` | 29 | `bot-detection-platform` | advanced | advanced | `bot-detection`, `03-hld-concepts/flink` | Real-time ML scoring + mitigation |
| `04-hld-projects` | 30 | `content-moderation` | intermediate | intermediate | `03-hld-concepts/message-queues` | Async classification and human review |
| `04-hld-projects` | 31 | `content-moderation-platform` | advanced | advanced | `content-moderation`, `03-hld-concepts/mlops` | Multi-modal pipeline and appeals |
| `04-hld-projects` | 32 | `video-recommendations` | intermediate | advanced | `03-hld-concepts/mlops`, `03-hld-concepts/read-scaling` | Candidate gen, ranking, feature store |
| `04-hld-projects` | 33 | `video-streaming` | advanced | advanced | `03-hld-concepts/large-blob-handling`, `03-hld-concepts/cdn` | Transcoding DAG, ABR, CDN steering |
| `04-hld-projects` | 34 | `live-video-streaming-pipeline` | intermediate | advanced | `video-streaming`, `03-hld-concepts/stream-processing` | Low-latency ingest, HLS/LL-HLS, edge |
| `04-hld-projects` | 35 | `ride-sharing` | intermediate | advanced | `proximity-service-yelp`, `03-hld-concepts/contention-control` | High-rate GPS ingest + atomic matching |
| `04-hld-projects` | 36 | `google-maps` | intermediate | advanced | `proximity-service-yelp`, `03-hld-concepts/cdn` | Tile serving, routing graph, live ETA |
| `04-hld-projects` | 37 | `web-crawler` | advanced | advanced | `03-hld-concepts/distributed-coordination`, `00-theory/big-data-structures/README` | Politeness, URL frontier, Bloom dedup |
| `04-hld-projects` | 38 | `job-scheduler` | advanced | advanced | `03-hld-concepts/workflow-orchestration`, `03-hld-concepts/distributed-coordination` | Sharded timers, leases, at-least-once |
| `04-hld-projects` | 39 | `distributed-workflow-orchestrator` | intermediate | advanced | `job-scheduler`, `03-hld-concepts/distributed-transactions-saga-outbox` | Durable DAG execution and replay |
| `04-hld-projects` | 40 | `distributed-lock` | intermediate | advanced | `03-hld-concepts/distributed-consensus-raft`, `03-hld-concepts/distributed-coordination` | Fencing tokens, leases, split-brain |
| `04-hld-projects` | 41 | `distributed-object-storage` | intermediate | advanced | `03-hld-concepts/object-storage`, `03-hld-concepts/data-partitioning` | Metadata/data split and erasure coding |
| `04-hld-projects` | 42 | `distributed-cloud-storage-s3` | advanced | advanced | `distributed-object-storage` | Multi-AZ durability and consistency |
| `04-hld-projects` | 43 | `kafka-distributed-broker` | intermediate | advanced | `03-hld-concepts/kafka`, `00-theory/distributed-systems/kafka-storage-internals` | ISR, controller, zero-copy log |
| `04-hld-projects` | 44 | `ad-click-aggregator` | advanced | advanced | `03-hld-concepts/flink`, `03-hld-concepts/idempotency` | Exactly-once windowed aggregation |
| `04-hld-projects` | 45 | `social-post-search` | advanced | advanced | `03-hld-concepts/search-systems`, `03-hld-concepts/write-scaling` | Real-time index updates + scatter-gather |
| `04-hld-projects` | 46 | `social-graph-engine-tao` | intermediate | advanced | `03-hld-concepts/read-scaling`, `03-hld-concepts/caching` | Follower/leader cache tiers and consistency |
| `04-hld-projects` | 47 | `online-auction` | advanced | advanced | `03-hld-concepts/contention-control`, `03-hld-concepts/database-isolation-levels` | Serialized bids and anti-sniping |
| `04-hld-projects` | 48 | `payment-system` | advanced | advanced | `03-hld-concepts/idempotency`, `03-hld-concepts/distributed-transactions-saga-outbox` | Zero double-charge and reconciliation |
| `04-hld-projects` | 49 | `digital-wallet` | advanced | advanced | `payment-system`, `03-hld-concepts/database-isolation-levels` | Double-entry ledger and hot accounts |
| `04-hld-projects` | 50 | `brokerage-platform` | advanced | advanced | `digital-wallet`, `03-hld-concepts/contention-control` | Order routing, margin, settlement |
| `04-hld-projects` | 51 | `stock-exchange-matching-engine` | intermediate | advanced | `brokerage-platform`, `00-theory/concurrency/ring-buffers` | Ultra-low-latency deterministic order book |
| `04-hld-projects` | 52 | `collaborative-doc-editor` | advanced | advanced | `03-hld-concepts/websockets`, `00-theory/distributed-systems/crdt-conflict-free-replicated-data-types` | OT/CRDT convergence and presence |
| `04-hld-projects` | 53 | `multi-region-active-active` | intermediate | advanced | `03-hld-concepts/multi-region-active-active`, `03-hld-concepts/logical-clocks-truetime` | Global routing, HLC/CRDT, split-brain |
| `04-hld-projects` | 54 | `tools` | intermediate | exclude | N/A | Non-unit tooling folder; exclude from portal |
| `05-coding-problems` | 1 | `01-two-pointers` | intermediate | beginner | `00-theory/complexity-analysis/big-o-notation` | Linear two-index traversal (`difficulty: 1`) |
| `05-coding-problems` | 2 | `two-pointers` | intermediate | beginner | `00-theory/complexity-analysis/big-o-notation` | Reading notes sibling for `01-two-pointers` |
| `05-coding-problems` | 3 | `02-sliding-window` | intermediate | beginner | `01-two-pointers` | Contiguous range invariant (`difficulty: 1`) |
| `05-coding-problems` | 4 | `sliding-window` | intermediate | beginner | `two-pointers` | Reading notes sibling for `02-sliding-window` |
| `05-coding-problems` | 5 | `15-prefix-sum` | intermediate | beginner | `00-theory/complexity-analysis/big-o-notation` | Cumulative sum O(1) range query |
| `05-coding-problems` | 6 | `06-binary-search` | intermediate | beginner | `00-theory/complexity-analysis/big-o-notation` | Sorted search and monotonic predicates |
| `05-coding-problems` | 7 | `binary-search` | intermediate | beginner | `00-theory/complexity-analysis/big-o-notation` | Reading notes sibling for `06-binary-search` |
| `05-coding-problems` | 8 | `04-stacks` | intermediate | beginner | `00-theory/complexity-analysis/big-o-notation` | LIFO and monotonic stack basics |
| `05-coding-problems` | 9 | `05-linked-list` | intermediate | beginner | `01-two-pointers` | Pointer reversal and cycle detection |
| `05-coding-problems` | 10 | `03-intervals` | intermediate | intermediate | `01-two-pointers` | Sorting + sweep/merge reasoning |
| `05-coding-problems` | 11 | `16-matrices` | intermediate | intermediate | `01-two-pointers` | 2D grid traversal and in-place transforms |
| `05-coding-problems` | 12 | `07-heap` | intermediate | intermediate | `06-binary-search` | Priority queue, top-K, two-heaps |
| `05-coding-problems` | 13 | `heap-priority-queue` | intermediate | intermediate | `binary-search` | Reading notes sibling for `07-heap` |
| `05-coding-problems` | 14 | `08-dfs` | intermediate | intermediate | `04-stacks` | Recursive tree/graph traversal |
| `05-coding-problems` | 15 | `09-bfs` | intermediate | intermediate | `08-dfs` | Level-order and shortest-path queue |
| `05-coding-problems` | 16 | `bfs-dfs` | intermediate | intermediate | `04-stacks` | Reading notes sibling for `08-dfs` + `09-bfs` |
| `05-coding-problems` | 17 | `11-graphs` | intermediate | intermediate | `08-dfs`, `09-bfs` | Topological sort, cycles, shortest paths |
| `05-coding-problems` | 18 | `13-greedy` | intermediate | intermediate | `03-intervals` | Exchange arguments and local optimality |
| `05-coding-problems` | 19 | `greedy` | intermediate | intermediate | `03-intervals` | Reading notes sibling for `13-greedy` |
| `05-coding-problems` | 20 | `10-backtracking` | intermediate | advanced | `08-dfs` | Decision-tree search with pruning |
| `05-coding-problems` | 21 | `backtracking` | intermediate | advanced | `bfs-dfs` | Reading notes sibling for `10-backtracking` |
| `05-coding-problems` | 22 | `12-dynamic-programming` | intermediate | advanced | `10-backtracking` | State, transitions, memo/tabulation |
| `05-coding-problems` | 23 | `dynamic-programming` | intermediate | advanced | `backtracking` | Reading notes sibling for `12-dynamic-programming` |
| `05-coding-problems` | 24 | `14-trie` | intermediate | advanced | `08-dfs` | Prefix trees and radix compression |
| `05-coding-problems` | 25 | `trie` | intermediate | advanced | `bfs-dfs` | Reading notes sibling for `14-trie` |
| `05-coding-problems` | 26 | `17-union-find` | intermediate | advanced | `11-graphs` | Disjoint sets, path compression, rank |
| `05-coding-problems` | 27 | `union-find` | intermediate | advanced | `11-graphs` | Reading notes sibling for `17-union-find` |
| `06-genai-systems` | 1 | `concepts/ml-generalization` | advanced | beginner | `00-theory/complexity-analysis/big-o-notation` | Overfitting, bias-variance basics |
| `06-genai-systems` | 2 | `concepts/vector-databases` | advanced | beginner | `00-theory/database-concepts/indexing` | Embeddings and ANN index overview |
| `06-genai-systems` | 3 | `concepts/prompting-tools-agents` | advanced | beginner | `00-theory/networking-basics/rest-api-design` | Prompt roles, tool calls, agent loop |
| `06-genai-systems` | 4 | `concepts/token-cost-latency` | advanced | beginner | `concepts/prompting-tools-agents` | Token budgeting and latency basics |
| `06-genai-systems` | 5 | `concepts/llm-evaluation` | advanced | beginner | `concepts/prompting-tools-agents` | Offline/online eval metrics basics |
| `06-genai-systems` | 6 | `concepts/rag-architecture` | advanced | intermediate | `concepts/vector-databases`, `concepts/prompting-tools-agents` | Retriever-generator evidence pipeline |
| `06-genai-systems` | 7 | `concepts/llm-system-design` | advanced | intermediate | `concepts/rag-architecture`, `concepts/token-cost-latency` | End-to-end LLM system building blocks |
| `06-genai-systems` | 8 | `concepts/genai-design-patterns` | advanced | intermediate | `concepts/llm-system-design` | Reusable GenAI architecture patterns |
| `06-genai-systems` | 9 | `concepts/model-routing-orchestration` | advanced | intermediate | `concepts/token-cost-latency` | Cascade/router cost-quality trade-offs |
| `06-genai-systems` | 10 | `concepts/safety-eval` | advanced | intermediate | `concepts/llm-evaluation` | Guardrails, red-teaming, eval suites |
| `06-genai-systems` | 11 | `concepts/safety-governance` | advanced | intermediate | `concepts/safety-eval` | Policy, auditability, compliance controls |
| `06-genai-systems` | 12 | `concepts/llmops-observability` | advanced | intermediate | `concepts/llm-evaluation`, `03-hld-concepts/monitoring-observability` | Prompt tracing, drift, feedback loops |
| `06-genai-systems` | 13 | `lld/prompt-builder` | advanced | intermediate | `concepts/prompting-tools-agents` | Template interpolation and token budget |
| `06-genai-systems` | 14 | `lld/chunker-metadata-indexer` | advanced | intermediate | `concepts/vector-databases` | Chunking strategies and cosine index |
| `06-genai-systems` | 15 | `lld/embedding-service` | advanced | intermediate | `concepts/vector-databases` | Batching, caching, normalization |
| `06-genai-systems` | 16 | `lld/conversation-memory-store` | advanced | intermediate | `concepts/prompting-tools-agents` | Short/long-term turn storage |
| `06-genai-systems` | 17 | `lld/context-window-manager` | advanced | intermediate | `lld/prompt-builder` | Budget packing and eviction |
| `06-genai-systems` | 18 | `lld/retriever-ranker` | advanced | intermediate | `lld/chunker-metadata-indexer` | Hybrid search and reranking |
| `06-genai-systems` | 19 | `lld/tool-router` | advanced | intermediate | `concepts/prompting-tools-agents` | Schema validation and dispatch |
| `06-genai-systems` | 20 | `lld/evaluation-harness` | advanced | intermediate | `concepts/llm-evaluation` | Metric runners and regression gates |
| `06-genai-systems` | 21 | `lld/safety-filter-policy-engine` | advanced | intermediate | `concepts/safety-eval` | Rule/classifier policy evaluation |
| `06-genai-systems` | 22 | `lld/ai-safety-guardrails` | advanced | intermediate | `lld/safety-filter-policy-engine` | Input/output guardrail pipeline |
| `06-genai-systems` | 23 | `lld/semantic-embedding-cache` | advanced | intermediate | `lld/embedding-service` | Similarity-threshold cache lookup |
| `06-genai-systems` | 24 | `lld/token-streaming-server` | advanced | intermediate | `03-hld-concepts/real-time-updates` | SSE token stream and backpressure |
| `06-genai-systems` | 25 | `lld/streaming-token-aggregator` | advanced | intermediate | `lld/token-streaming-server` | Chunk assembly and partial JSON |
| `06-genai-systems` | 26 | `lld/llm-request-orchestrator` | advanced | advanced | `lld/context-window-manager`, `lld/tool-router` | Retries, fallbacks, concurrency limits |
| `06-genai-systems` | 27 | `lld/multi-agent-orchestrator` | advanced | advanced | `lld/llm-request-orchestrator` | Agent graph, handoffs, loop bounds |
| `06-genai-systems` | 28 | `lld/vector-store-inverted-index` | advanced | advanced | `lld/retriever-ranker` | Hybrid dense + sparse BM25 index |
| `06-genai-systems` | 29 | `hld/document-qa-rag` | advanced | intermediate | `concepts/rag-architecture`, `lld/retriever-ranker` | Standard RAG Q&A system design |
| `06-genai-systems` | 30 | `hld/multi-tenant-chat-assistant` | advanced | intermediate | `concepts/llm-system-design` | Stateful chat, isolation, streaming |
| `06-genai-systems` | 31 | `hld/text-to-sql-assistant` | advanced | intermediate | `concepts/rag-architecture` | Schema grounding and SQL verification |
| `06-genai-systems` | 32 | `hld/ai-search-engine` | advanced | intermediate | `hld/document-qa-rag`, `03-hld-concepts/search-systems` | Hybrid retrieval, synthesis, citations |
| `06-genai-systems` | 33 | `hld/ai-coding-copilot` | advanced | intermediate | `concepts/llm-system-design` | Repo context, FIM latency, streaming |
| `06-genai-systems` | 34 | `concepts/agents-mcp-memory` | advanced | advanced | `concepts/prompting-tools-agents` | MCP, tool state, memory architectures |
| `06-genai-systems` | 35 | `concepts/fine-tuning-and-adaptation` | advanced | advanced | `concepts/ml-generalization` | SFT, PEFT, data curation trade-offs |
| `06-genai-systems` | 36 | `concepts/model-adaptation-lora` | advanced | advanced | `concepts/fine-tuning-and-adaptation` | Low-rank matrices and multi-LoRA serving |
| `06-genai-systems` | 37 | `concepts/dpo-preference-optimization` | advanced | advanced | `concepts/fine-tuning-and-adaptation` | RLHF/PPO vs DPO math (`difficulty: 3`) |
| `06-genai-systems` | 38 | `concepts/rope-positional-embedding` | advanced | advanced | `concepts/ml-generalization` | Rotary embeddings and context extension |
| `06-genai-systems` | 39 | `concepts/attention-variants-gqa-mqa` | advanced | advanced | `concepts/rope-positional-embedding` | MHA/MQA/GQA KV-memory trade-offs |
| `06-genai-systems` | 40 | `concepts/streaming-kv-cache` | advanced | advanced | `concepts/attention-variants-gqa-mqa` | PagedAttention, prefix cache, memory math |
| `06-genai-systems` | 41 | `concepts/inference-serving` | advanced | advanced | `concepts/streaming-kv-cache` | Continuous batching, prefill/decode split |
| `06-genai-systems` | 42 | `lld/speculative-decoding-cache` | advanced | advanced | `concepts/inference-serving` | Draft/target verification and KV rollback |
| `06-genai-systems` | 43 | `hld/llm-inference-serving-engine` | advanced | advanced | `concepts/inference-serving` | vLLM-style VRAM, TTFT/ITL, tensor parallel |
| `06-genai-systems` | 44 | `hld/inference-serving-platform` | advanced | advanced | `hld/llm-inference-serving-engine` | Multi-model routing, autoscaling, GPUs |
| `06-genai-systems` | 45 | `hld/fine-tuning-pipeline` | advanced | advanced | `concepts/model-adaptation-lora` | Distributed training, checkpoints, eval |
| `06-genai-systems` | 46 | `hld/semantic-retrieval-platform` | advanced | advanced | `hld/document-qa-rag`, `03-hld-concepts/data-partitioning` | Billion-scale sharded vector + ACL retrieval |
| `06-genai-systems` | 47 | `hld/multi-tenant-enterprise-rag` | advanced | advanced | `hld/semantic-retrieval-platform` | Strict tenant ACLs, ingestion SLA, audit |
| `06-genai-systems` | 48 | `hld/agentic-workflow-orchestrator` | advanced | advanced | `concepts/agents-mcp-memory`, `03-hld-concepts/workflow-orchestration` | Durable tool execution, sandboxing, state |
| `06-genai-systems` | 49 | `hld/voice-assistant` | advanced | advanced | `concepts/streaming-kv-cache`, `03-hld-concepts/websockets` | Real-time ASR, barge-in, TTS streaming |
| `06-genai-systems` | 50 | `hld/recommendation-feature-store` | advanced | advanced | `03-hld-concepts/mlops`, `concepts/vector-databases` | Online/offline feature parity and embeddings |
| `06-genai-systems` | 51 | `hld/llm-eval-benchmark-platform` | advanced | advanced | `concepts/llm-evaluation` | Large-scale eval pipelines and judges |
| `06-genai-systems` | 52 | `hld/llm-evaluation-safety-platform` | advanced | advanced | `hld/llm-eval-benchmark-platform`, `concepts/safety-eval` | Combined eval + safety platform |
| `06-genai-systems` | 53 | `hld/llm-safety-eval-platform` | advanced | advanced | `hld/llm-evaluation-safety-platform` | Overlapping safety/eval sibling |
| `case-studies` | 1 | `twitter-timeline` | advanced | intermediate | `04-hld-projects/news-feed` | Classic fan-out trade-off study |
| `case-studies` | 2 | `instagram-feed` | advanced | intermediate | `twitter-timeline` | Photo storage + ranked feed |
| `case-studies` | 3 | `linkedin-feed` | advanced | intermediate | `twitter-timeline` | Social graph + feed ranking |
| `case-studies` | 4 | `spotify-streaming` | advanced | intermediate | `03-hld-concepts/cdn`, `03-hld-concepts/caching` | Audio delivery and playlists |
| `case-studies` | 5 | `netflix-streaming` | advanced | intermediate | `04-hld-projects/video-streaming` | Open Connect CDN and adaptive bitrate |
| `case-studies` | 6 | `youtube-video` | advanced | intermediate | `netflix-streaming` | Upload transcoding and global delivery |
| `case-studies` | 7 | `airbnb-search` | advanced | intermediate | `04-hld-projects/proximity-service-yelp` | Marketplace search and availability |
| `case-studies` | 8 | `whatsapp-messaging` | advanced | advanced | `04-hld-projects/chat-service` | Erlang scale, E2EE, store-and-forward |
| `case-studies` | 9 | `uber-realtime` | advanced | advanced | `04-hld-projects/ride-sharing` | Geospatial dispatch and 10M/s GPS |
| `case-studies` | 10 | `amazon-orders` | advanced | advanced | `04-hld-projects/ecommerce-backend`, `03-hld-concepts/distributed-transactions-saga-outbox` | Order state machine and fulfillment |
| `case-studies` | 11 | `discord-messaging-storage` | advanced | advanced | `whatsapp-messaging`, `03-hld-concepts/cassandra` | Trillions of messages, ScyllaDB migration |
| `case-studies` | 12 | `stripe-ledger-engine` | advanced | advanced | `04-hld-projects/digital-wallet` | Double-entry ledger and strict invariants |
| `case-studies` | 13 | `meta-memcache-tao` | advanced | advanced | `04-hld-projects/social-graph-engine-tao` | 1B+ reads/s cache leases and TAO |
| `case-studies` | 14 | `google-spanner-truetime` | advanced | advanced | `03-hld-concepts/logical-clocks-truetime`, `03-hld-concepts/distributed-consensus-raft` | TrueTime external consistency at global scale |
| `case-studies` | 15 | `shopify-flash-sale` | advanced | advanced | `04-hld-projects/ticketing-platform` | 284M req/min bursts and tenant isolation |
| `case-studies` | 16 | `snowflake-data-warehouse` | advanced | advanced | `00-theory/database-concepts/columnar-storage`, `03-hld-concepts/object-storage` | Storage/compute separation and micro-partitions |
| `case-studies` | 17 | `chatgpt-inference` | advanced | advanced | `06-genai-systems/hld/llm-inference-serving-engine`, `06-genai-systems/concepts/agents-mcp-memory` | Enterprise assistant and tool orchestration |
| `case-studies` | 18 | `github-copilot` | advanced | advanced | `06-genai-systems/hld/ai-coding-copilot` | Repo context and cloud agent sandboxes |
| `case-studies` | 19 | `diagrams` | advanced | exclude | N/A | Non-unit diagram directory; exclude from portal |
