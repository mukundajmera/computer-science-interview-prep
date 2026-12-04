# P1-X07 Sort order inside every section index

- Task ID: P1-X07
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page or unit | Severity | Evidence | Recommended fix |
|---|---|---|---|---|
| P1-X07-F01 | `/theory/` (77 units) | P1 | `P1-X07.extra.md` lines 3-81; `apps/portal/src/content/registry.ts` lines 169-187. Sorted alphabetically by folder then file (`big-data-structures` before `complexity-analysis` and `oop-principles`). All 77 units hard-coded to `beginner` in `registry.ts` line 179. | Order by prerequisites and level (Complexity and OOP basics first, then Networking/DB/Security, then Concurrency and Distributed Systems). Read per-unit level from frontmatter or metadata map. |
| P1-X07-F02 | `/theory/big-data-structures/README/` (position 1) | P1 | `P1-X07.extra.md` line 5; `00-theory/big-data-structures/README.md` lines 1-20. Rendered as title `README` at position 1 of `/theory/` because `listMarkdownFiles` includes `README.md`. | Exclude `README.md` hub files from unit lists or render them as section overview cards with a proper title. |
| P1-X07-F03 | `/patterns/` (23 units) | P1 | `P1-X07.extra.md` lines 83-107; `apps/portal/src/content/registry.ts` lines 190-212. Sorted alphabetically inside creational, structural, behavioral (`Abstract Factory` at 1 before `Singleton` and `Factory Method`). All 23 hard-coded to `intermediate` in `registry.ts` line 202. | Order by beginner-to-advanced utility and frequency (`Singleton`, `Factory Method`, `Strategy`, `Observer`, `Decorator`, `Adapter` first; `Visitor`, `Interpreter`, `Bridge`, `Flyweight` last). Assign per-pattern levels. |
| P1-X07-F04 | `/lld/` (61 units) | P1 | `P1-X07.extra.md` lines 109-171; `apps/portal/src/content/registry.ts` lines 29-89, 215-238. Grouped into beginner (1-7), intermediate (8-37), advanced (38-61), but sorted alphabetically inside each bucket (`Connect Four` before `Tic Tac Toe`; `Ad Click Aggregator` before `Rate Limiter`). Near-duplicate pairs (`api-gateway` / `api-gateway-middleware`, `circuit-breaker` / `circuit-breaker-engine`, `dynamic-config-feature-flag` / `dynamic-config-service`, `food-delivery-platform` / `food-delivery-system`, `hotel-management-system` / `hotel-reservation`). | Sort each difficulty group by prerequisites and interview frequency rather than A-Z. Re-level `Chess Game` and `Splitwise` from advanced to intermediate, and `Api Gateway` / `Distributed Counter` / `Event Bus Pubsub Broker` to advanced where concurrency/distributed trade-offs apply. Consolidate or clearly differentiate duplicate pairs. |
| P1-X07-F05 | `/hld/` (53 units) | P1 | `P1-X07.extra.md` lines 173-227; `apps/portal/src/content/registry.ts` lines 90-115, 262-292. Entire list is A-Z (`Ad Click Aggregator` at 1, `Url Shortener` at 50, `Pastebin` at 35). Registry difficulty map uses mismatched slugs (`web-crawler-hld`, `news-feed-system`, `rate-limiter-hld`, `leaderboard-system`) that fall back to `intermediate` (`registry.ts` line 135). | Fix slug keys in `DIFFICULTY` or move to per-unit metadata. Sort Beginner (`Url Shortener`, `Pastebin`) first, then Intermediate core systems, then Advanced multi-region/streaming/financial systems. |
| P1-X07-F06 | `/hld-concepts/` (64 units) | P1 | `P1-X07.extra.md` lines 229-294; `apps/portal/src/content/registry.ts` lines 241-259. Sorted A-Z (`Api Design` at 1, `Sql Fundamentals` at 56, `Zookeeper` at 64). All 64 hard-coded to `intermediate` in `registry.ts` line 250. | Order from foundational concepts (`Dns`, `Api Design`, `Sql Fundamentals`, `Caching`, `Load Balancing`) through intermediate scaling/storage to advanced consensus and transactions (`Distributed Consensus Raft`, `Logical Clocks Truetime`, `Distributed Transactions Saga Outbox`). |
| P1-X07-F07 | `/genai/` (53 units) | P1 | `P1-X07.extra.md` lines 296-350; `apps/portal/src/content/registry.ts` lines 295-350. Subsections (`concepts` 1-20, `lld` 21-37, `hld` 38-53) are each sorted A-Z (`Agents Mcp Memory` at 1 before `Ml Generalization` at 10 and `Prompting Tools Agents` at 13). All 53 hard-coded to `advanced` in `registry.ts` lines 304, 320, 340. | Order `concepts` from foundations (`Ml Generalization`, `Prompting Tools Agents`, `Rag Architecture`) to advanced serving/alignment (`Attention Variants Gqa Mqa`, `Dpo Preference Optimization`, `Streaming Kv Cache`). Order `lld` and `hld` from single-component building blocks to multi-tenant/agentic platforms. |
| P1-X07-F08 | `/coding/` (81 links for 27 units) | P0 | `P1-X07.extra.md` lines 352-434; `apps/portal/src/content/registry.ts` lines 353-370. The index renders 81 links for 27 topics (each topic appears up to 3 times across curated cards 1-27, numbered slugs 28-44, unnumbered slugs 45-54, and leveled cards 55-81). All 27 in `registry.ts` line 363 are hard-coded to `intermediate`. | Deduplicate the `/coding/` index so each pattern appears once, using a single canonical URL per pattern. Order from foundational (`Two Pointers`, `Sliding Window`, `Binary Search`, `Prefix Sum`, `Stack`, `Linked List`) to advanced (`Dynamic Programming`, `Trie`, `Union-Find`, `Backtracking`, `Graph`). |
| P1-X07-F09 | `/case-studies/` (19 units) | P1 | `P1-X07.extra.md` lines 436-456; `apps/portal/src/content/registry.ts` lines 373-388. Sorted A-Z (`Airbnb Search` at 1 to `Youtube Video` at 19). All 19 hard-coded to `advanced` in `registry.ts` line 382. | Order by complexity and prerequisites: read-heavy/feed systems (`Instagram Feed`, `Twitter Timeline`, `Whatsapp Messaging`) before storage/consensus/ML-heavy architectures (`Google Spanner Truetime`, `Stripe Ledger Engine`, `Snowflake Data Warehouse`, `Chatgpt Inference`). |
| P1-X07-F10 | `/case-studies/diagrams/` (position 4) | P0 | `P1-X07.extra.md` line 441; `case-studies/diagrams/README.md` does not exist; `apps/portal/src/content/registry.ts` lines 374-385. The `diagrams` asset directory is auto-discovered as a `coming-soon` case study page. | Exclude `diagrams` from `listDirs("case-studies")` in `registry.ts` (same pattern as `CODING_SUPPORT_DIRS`). |
| P1-X07-F11 | `/resources/` (53 units) | P1 | `P1-X07.extra.md` lines 458-512. Study plans 1-8 are sorted A-Z (`1 Month Plan` at 1 before `1 Week Plan` at 2, `60 Day Plan` at 3, `90 Day Plan` at 4). Cheatsheets 9-14, interview tips 15-34, and templates 35-53 are also A-Z. | Order study plans by duration/scope (`1 Week Plan`, `1 Month Plan`, `60 Day Plan`, `90 Day Plan`, `System Design In A Hurry`, `Topic Based Plan`, `Genai Crash Track`, `Genai Deep Dive`). Order tips from general framework to staff/negotiation, and templates from learner practice to contributor rubrics. |
| P1-X07-F12 | `/quizzes/` (41 units) | P1 | `P1-X07.extra.md` lines 514-556. Sorted A-Z (`Ai Coding Interview` at 1 before `Two Pointers` at 40 and `Binary Search` at 8). Contains near-duplicate pair `Ai Coding Interview` (1) and `Ai Coding Interviews` (2). | Order by curriculum progression: Coding fundamentals -> Core Theory/OOP/Networking -> LLD -> HLD Concepts -> HLD Projects -> GenAI -> Behavioral/Negotiation. Merge or clarify the two AI coding quizzes. |
| P1-X07-F13 | `/flashcards/` (28 units) | P1 | `P1-X07.extra.md` lines 558-587. Sorted A-Z (`AI Coding Interview` at 1 before `Two Pointers` at 27). All 28 decks display `intermediate` regardless of topic. Contains near-duplicate pair `AI Coding Interview` (1) and `AI Coding Interviews` (2). | Order by curriculum progression (Coding basics -> Core Theory/DB/Networking -> LLD -> HLD -> GenAI -> Behavioral). Assign per-deck levels and merge or clarify the two AI coding decks. |
| P1-X07-F14 | `/interview/` (104 units) | P1 | `P1-X07.extra.md` lines 589-694. Mixed ordering: 4 featured HLD items (1-4), 3 behavioral (5-7), 52 LLD items A-Z (8-59, with `Parking Lot` beginner buried at 40), 10 coding packs (60-69), 11 HLD items (70-80), 14 GenAI HLD items (81-94), and 10 more HLD items A-Z (95-104). | Group cleanly by track (Coding -> LLD -> HLD -> GenAI HLD -> Behavioral) and sort beginner-to-advanced within each track instead of splitting HLD across positions 1-4, 70-80, and 95-104. |

## Section ordering proposals

### `/theory/` (77 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 9 | Big O Notation (`/theory/complexity-analysis/big-o-notation/`) | 1 | Beginner | No site prerequisites; defines asymptotic notation needed by all later topics. |
| 10 | Common Complexities (`/theory/complexity-analysis/common-complexities/`) | 2 | Beginner | Builds directly on Big O notation with standard complexity classes. |
| 55 | Encapsulation Abstraction (`/theory/oop-principles/encapsulation-abstraction/`) | 3 | Beginner | Foundational OOP concept with small language-level examples. |
| 54 | Dry Kiss Yagni (`/theory/oop-principles/dry-kiss-yagni/`) | 4 | Beginner | Simple code-hygiene principles; no system prerequisites. |
| 53 | Composition Vs Inheritance (`/theory/oop-principles/composition-vs-inheritance/`) | 5 | Beginner | Builds on encapsulation; prerequisite for design patterns and LLD. |
| 56 | Solid Principles (`/theory/oop-principles/solid-principles/`) | 6 | Intermediate | Combines OOP principles into five design rules used in LLD interviews. |
| 4 | Complexity Reference (`/theory/cheat-sheets/complexity-reference/`) | 7 | Beginner | Quick reference summarizing complexity analysis and data structures. |
| 7 | Lld Patterns Guide (`/theory/cheat-sheets/lld-patterns-guide/`) | 8 | Intermediate | Bridges OOP/SOLID into LLD pattern selection. |
| 3 | Trie (`/theory/big-data-structures/trie/`) | 9 | Beginner | Single data structure with clear prefix-search examples. |
| 49 | Networking Essentials (`/theory/networking-basics/networking-essentials/`) | 10 | Beginner | Introduces IP, DNS, ports, and sockets with no prior site prerequisites. |
| 65 | Client Server Architecture (`/theory/system-design-fundamentals/client-server-architecture/`) | 11 | Beginner | Core request-response model needed before web protocols and HLD. |
| 48 | Http Https (`/theory/networking-basics/http-https/`) | 12 | Beginner | Builds on networking essentials and client-server model. |
| 50 | Rest Api Design (`/theory/networking-basics/rest-api-design/`) | 13 | Intermediate | Applies HTTP semantics to API resource modeling and trade-offs. |
| 51 | Tcp Udp And Congestion Control (`/theory/networking-basics/tcp-udp-and-congestion-control/`) | 14 | Intermediate | Transport-layer trade-offs, flow control, and congestion avoidance. |
| 52 | Websockets (`/theory/networking-basics/websockets/`) | 15 | Intermediate | Builds on HTTP/TCP to explain persistent bidirectional connections. |
| 47 | Grpc (`/theory/networking-basics/grpc/`) | 16 | Intermediate | Builds on HTTP/2 and RPC trade-offs vs REST. |
| 26 | Data Modeling (`/theory/database-concepts/data-modeling/`) | 17 | Beginner | Introduces entities, relations, and schema basics. |
| 27 | Database Normalization Theory (`/theory/database-concepts/database-normalization-theory/`) | 18 | Beginner | Normal forms (1NF-BCNF) building on basic data modeling. |
| 28 | Indexing (`/theory/database-concepts/indexing/`) | 19 | Intermediate | Explains index structures and read/write trade-offs. |
| 21 | Acid Properties (`/theory/database-concepts/acid-properties/`) | 20 | Beginner | Core transaction guarantees; prerequisite for isolation and distributed commit. |
| 32 | Sql Vs Nosql (`/theory/database-concepts/sql-vs-nosql/`) | 21 | Intermediate | Compares relational and non-relational trade-offs for interviews. |
| 25 | Columnar Storage (`/theory/database-concepts/columnar-storage/`) | 22 | Intermediate | Compares row vs column layouts for OLAP workloads. |
| 58 | Authentication Sessions And Jwts (`/theory/security-and-auth/authentication-sessions-and-jwts/`) | 23 | Intermediate | Builds on HTTP and stateless/stateful trade-offs. |
| 60 | Cryptography Tls And Password Hashing (`/theory/security-and-auth/cryptography-tls-and-password-hashing/`) | 24 | Intermediate | Covers TLS handshake, hashing, and symmetric/asymmetric primitives. |
| 59 | Authorization Rbac Abac Rebac (`/theory/security-and-auth/authorization-rbac-abac-rebac/`) | 25 | Intermediate | Access-control models building on authentication concepts. |
| 61 | Oauth2 And Oidc Protocols (`/theory/security-and-auth/oauth2-and-oidc-protocols/`) | 26 | Intermediate | Multi-party token flows building on authn, HTTP, and TLS. |
| 57 | Application Security And Threat Modeling (`/theory/security-and-auth/application-security-and-threat-modeling/`) | 27 | Advanced | Cross-cutting threat modeling, OWASP risks, and defense in depth. |
| 75 | Stateless Vs Stateful (`/theory/system-design-fundamentals/stateless-vs-stateful/`) | 28 | Beginner | Core scaling prerequisite before horizontal scaling. |
| 70 | Horizontal Vs Vertical Scaling (`/theory/system-design-fundamentals/horizontal-vs-vertical-scaling/`) | 29 | Beginner | Introduces scale-out vs scale-up basics. |
| 76 | Sync Vs Async (`/theory/system-design-fundamentals/sync-vs-async/`) | 30 | Beginner | Request-reply vs queue/event decoupling basics. |
| 62 | Back Of Envelope (`/theory/system-design-fundamentals/back-of-envelope/`) | 31 | Beginner | Estimation math using latency/throughput numbers. |
| 8 | Performance Numbers (`/theory/cheat-sheets/performance-numbers/`) | 32 | Beginner | Latency/bandwidth reference supporting back-of-envelope math. |
| 77 | System Design Interview Delivery Framework (`/theory/system-design-fundamentals/system-design-interview-delivery-framework/`) | 33 | Intermediate | Structures requirements, estimation, and deep dives in interviews. |
| 73 | Monolith Vs Microservices (`/theory/system-design-fundamentals/monolith-vs-microservices/`) | 34 | Intermediate | Service-boundary trade-offs building on networking and scaling. |
| 5 | Design Tradeoffs (`/theory/cheat-sheets/design-tradeoffs/`) | 35 | Intermediate | Summarizes standard system design trade-offs. |
| 6 | Interview Followups (`/theory/cheat-sheets/interview-followups/`) | 36 | Intermediate | Prepares answers for common HLD/LLD follow-up probes. |
| 14 | Synchronization Primitives And Barriers (`/theory/concurrency/synchronization-primitives-and-barriers/`) | 37 | Intermediate | Mutexes, semaphores, condition variables, and barriers. |
| 11 | Deadlock Theory And Coffman Conditions (`/theory/concurrency/deadlock-theory-and-coffman-conditions/`) | 38 | Intermediate | Builds on locks to explain deadlock conditions and prevention. |
| 66 | Concurrency In Lld (`/theory/system-design-fundamentals/concurrency-in-lld/`) | 39 | Intermediate | Applies locks and thread safety to LLD problems. |
| 67 | Concurrency Paradigms (`/theory/system-design-fundamentals/concurrency-paradigms/`) | 40 | Intermediate | Compares threads, actors, CSP, and event loops. |
| 13 | Ring Buffers (`/theory/concurrency/ring-buffers/`) | 41 | Intermediate | Bounded producer-consumer queue mechanics. |
| 12 | Lock Free Data Structures And Aba (`/theory/concurrency/lock-free-data-structures-and-aba/`) | 42 | Advanced | CAS, memory ordering, and ABA hazard details. |
| 72 | Memory Models And Cache Coherence (`/theory/system-design-fundamentals/memory-models-and-cache-coherence/`) | 43 | Advanced | Hardware memory barriers, MESI, and happens-before semantics. |
| 15 | Advanced Hash Tables (`/theory/data-structures/advanced-hash-tables/`) | 44 | Intermediate | Consistent, cuckoo, and hopscotch hashing beyond basic hash maps. |
| 16 | B Trees And B Plus Trees (`/theory/data-structures/b-trees-and-b-plus-trees/`) | 45 | Intermediate | Disk-friendly balanced trees underlying DB indexing. |
| 20 | Spatial And Multidimensional Indexing (`/theory/data-structures/spatial-and-multidimensional-indexing/`) | 46 | Intermediate | Quadtrees, R-trees, and geohashes for location queries. |
| 18 | Inverted Indexes And Roaring Bitmaps (`/theory/data-structures/inverted-indexes-and-roaring-bitmaps/`) | 47 | Advanced | Search indexing and compressed posting-list intersections. |
| 17 | Big Data Structures (`/theory/data-structures/big-data-structures/`) | 48 | Intermediate | Probabilistic sketches (Bloom, HyperLogLog, Count-Min). |
| 19 | Ring Buffers And Gorilla Compression (`/theory/data-structures/ring-buffers-and-gorilla-compression/`) | 49 | Advanced | Time-series delta-of-delta and XOR compression internals. |
| 2 | Merkle Tree (`/theory/big-data-structures/merkle-tree/`) | 50 | Advanced | Cryptographic hash trees for anti-entropy and verification. |
| 29 | Replication (`/theory/database-concepts/replication/`) | 51 | Intermediate | Leader-follower, multi-leader, and leaderless replication trade-offs. |
| 31 | Sharding (`/theory/database-concepts/sharding/`) | 52 | Intermediate | Horizontal partitioning strategies, hotspots, and resharding. |
| 24 | Change Data Capture (`/theory/database-concepts/change-data-capture/`) | 53 | Intermediate | Log-based event streaming from operational databases. |
| 23 | B Plus Tree Indexing And Latch Crabbing (`/theory/database-concepts/b-plus-tree-indexing-and-latch-crabbing/`) | 54 | Advanced | Combines B+ trees with concurrent page latching. |
| 22 | Aries Recovery Algorithm (`/theory/database-concepts/aries-recovery-algorithm/`) | 55 | Advanced | Write-ahead logging, analysis, redo, and undo crash recovery. |
| 30 | Rum Conjecture (`/theory/database-concepts/rum-conjecture/`) | 56 | Advanced | Read, update, and memory overhead trade-off framework for storage engines. |
| 64 | Cap Theorem (`/theory/system-design-fundamentals/cap-theorem/`) | 57 | Intermediate | Consistency, availability, and partition tolerance fundamentals. |
| 74 | Pacelc Theorem (`/theory/system-design-fundamentals/pacelc-theorem/`) | 58 | Intermediate | Extends CAP with latency vs consistency under normal operation. |
| 36 | Fallacies Of Distributed Computing (`/theory/distributed-systems/fallacies-of-distributed-computing/`) | 59 | Intermediate | Network failure assumptions every distributed design must handle. |
| 44 | Time Clocks And Ordering (`/theory/distributed-systems/time-clocks-and-ordering/`) | 60 | Advanced | Physical clock skew, NTP limits, and event ordering. |
| 38 | Logical Time And Vector Clocks (`/theory/distributed-systems/logical-time-and-vector-clocks/`) | 61 | Advanced | Lamport timestamps, vector clocks, and causality tracking. |
| 41 | Quorum Consistency And Anti Entropy (`/theory/distributed-systems/quorum-consistency-and-anti-entropy/`) | 62 | Advanced | Sloppy quorums, hinted handoff, and Merkle anti-entropy. |
| 46 | Wal And Lsm Trees (`/theory/distributed-systems/wal-and-lsm-trees/`) | 63 | Advanced | Memtables, SSTables, compaction, and write amplification. |
| 37 | Kafka Storage Internals (`/theory/distributed-systems/kafka-storage-internals/`) | 64 | Advanced | Partition logs, zero-copy I/O, and ISR replication mechanics. |
| 45 | Two Phase And Three Phase Commit (`/theory/distributed-systems/two-phase-and-three-phase-commit/`) | 65 | Advanced | Blocking vs non-blocking atomic commit protocols. |
| 33 | Atomic Commit 2pc 3pc (`/theory/distributed-systems/atomic-commit-2pc-3pc/`) | 66 | Advanced | Overlaps with 2PC/3PC commit; review for consolidation with position 65. |
| 68 | Distributed Snapshots Chandy Lamport (`/theory/system-design-fundamentals/distributed-snapshots-chandy-lamport/`) | 67 | Advanced | Marker-based consistent global state capture. |
| 69 | Flp Impossibility (`/theory/system-design-fundamentals/flp-impossibility/`) | 68 | Advanced | Theoretical impossibility of deterministic consensus with async failures. |
| 42 | Raft Consensus Protocol (`/theory/distributed-systems/raft-consensus-protocol/`) | 69 | Advanced | Leader election, log replication, and safety invariants. |
| 39 | Paxos Consensus Family (`/theory/distributed-systems/paxos-consensus-family/`) | 70 | Advanced | Single-decree and Multi-Paxos consensus mechanics. |
| 40 | Paxos Consensus Variants (`/theory/distributed-systems/paxos-consensus-variants/`) | 71 | Advanced | EPaxos, Fast Paxos, and Flexible Paxos trade-offs. |
| 63 | Byzantine Fault Tolerance (`/theory/system-design-fundamentals/byzantine-fault-tolerance/`) | 72 | Advanced | PBFT and arbitrary/malicious node failure tolerance. |
| 43 | Swim Gossip Protocol (`/theory/distributed-systems/swim-gossip-protocol/`) | 73 | Advanced | Failure detection and membership dissemination at scale. |
| 35 | Crdt Foundations (`/theory/distributed-systems/crdt-foundations/`) | 74 | Advanced | Join-semilattice math for conflict-free replication. |
| 34 | Crdt Conflict Free Replicated Data Types (`/theory/distributed-systems/crdt-conflict-free-replicated-data-types/`) | 75 | Advanced | State-based vs operation-based CRDT implementations. |
| 71 | Lambda Vs Kappa Architecture (`/theory/system-design-fundamentals/lambda-vs-kappa-architecture/`) | 76 | Advanced | Batch + stream vs unified stream processing architectures. |
| 1 | README (`/theory/big-data-structures/README/`) | 77 (or remove) | N/A (non-unit) | Section hub index file (`00-theory/big-data-structures/README.md`), not a standalone lesson. |

### `/patterns/` (23 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 5 | Singleton (`/patterns/creational/singleton/`) | 1 | Beginner | Simplest creational pattern; single-class scope and clear pros/cons. |
| 3 | Factory Method (`/patterns/creational/factory-method/`) | 2 | Beginner | Core object-creation decoupling used in almost every LLD interview. |
| 21 | Strategy (`/patterns/behavioral/strategy/`) | 3 | Beginner | Swappable algorithms via interface composition; high interview frequency. |
| 19 | Observer (`/patterns/behavioral/observer/`) | 4 | Beginner | Fundamental event-notification pattern with simple examples. |
| 6 | Adapter (`/patterns/structural/adapter/`) | 5 | Beginner | Straightforward interface translation wrapper. |
| 10 | Facade (`/patterns/structural/facade/`) | 6 | Beginner | Simple unified entry point over a subsystem. |
| 2 | Builder (`/patterns/creational/builder/`) | 7 | Intermediate | Fluent multi-step object construction with immutability trade-offs. |
| 9 | Decorator (`/patterns/structural/decorator/`) | 8 | Intermediate | Recursive wrapping for dynamic behavior composition. |
| 12 | Proxy (`/patterns/structural/proxy/`) | 9 | Intermediate | Access control, caching, and lazy-loading indirection. |
| 20 | State (`/patterns/behavioral/state/`) | 10 | Intermediate | Encapsulates state transitions; prerequisite for Vending Machine and ATM LLD. |
| 14 | Command (`/patterns/behavioral/command/`) | 11 | Intermediate | Request encapsulation for undo/redo, queuing, and logging. |
| 13 | Chain Of Responsibility (`/patterns/behavioral/chain-of-responsibility/`) | 12 | Intermediate | Sequential handler pipeline used in middleware and logging. |
| 22 | Template Method (`/patterns/behavioral/template-method/`) | 13 | Intermediate | Inheritance-based skeleton algorithm; contrasts with Strategy. |
| 16 | Iterator (`/patterns/behavioral/iterator/`) | 14 | Intermediate | Uniform collection traversal decoupled from internal representation. |
| 1 | Abstract Factory (`/patterns/creational/abstract-factory/`) | 15 | Intermediate | Families of related objects; builds on Factory Method. |
| 4 | Prototype (`/patterns/creational/prototype/`) | 16 | Intermediate | Deep vs shallow cloning trade-offs. |
| 8 | Composite (`/patterns/structural/composite/`) | 17 | Intermediate | Recursive tree structures treating leaves and nodes uniformly. |
| 7 | Bridge (`/patterns/structural/bridge/`) | 18 | Advanced | Decouples two independent orthogonal hierarchies (abstraction vs implementation). |
| 11 | Flyweight (`/patterns/structural/flyweight/`) | 19 | Advanced | Intrinsic vs extrinsic state sharing for memory optimization. |
| 17 | Mediator (`/patterns/behavioral/mediator/`) | 20 | Advanced | Centralizes complex many-to-many object interactions. |
| 18 | Memento (`/patterns/behavioral/memento/`) | 21 | Advanced | State snapshotting without breaking encapsulation; pairs with Command. |
| 23 | Visitor (`/patterns/behavioral/visitor/`) | 22 | Advanced | Double dispatch over fixed object structures. |
| 15 | Interpreter (`/patterns/behavioral/interpreter/`) | 23 | Advanced | Grammar AST evaluation; rare in interviews and high complexity. |

### `/lld/` (61 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 6 | Tic Tac Toe (`/lld/tic-tac-toe/`) | 1 | Beginner | Smallest board game; 2D grid, turn loop, and win check. |
| 1 | Connect Four (`/lld/connect-four/`) | 2 | Beginner | Extends grid game with gravity drop and 4-in-a-row check. |
| 5 | Snake And Ladder (`/lld/snake-and-ladder/`) | 3 | Beginner | Simple turn-based board, dice, and jump map. |
| 2 | Deck Of Cards (`/lld/deck-of-cards/`) | 4 | Beginner | Clean OOP modeling of enums, cards, decks, and shuffling. |
| 4 | Parking Lot (`/lld/parking-lot/`) | 5 | Beginner | Classic warm-up LLD combining spots, vehicles, and fee strategy. |
| 7 | Vending Machine (`/lld/vending-machine/`) | 6 | Beginner | Introduces State pattern in a small, self-contained domain. |
| 3 | Lru Cache (`/lld/lru-cache/`) | 7 | Beginner | Hash map + doubly linked list; foundational data-structure LLD. |
| 36 | Text Editor (`/lld/text-editor/`) | 8 | Intermediate | Undo/redo with Command/Memento and cursor state. |
| 26 | Library Management (`/lld/library-management/`) | 9 | Intermediate | Multi-entity catalog, borrowing, and fine calculation. |
| 8 | Amazon Locker (`/lld/amazon-locker/`) | 10 | Intermediate | Size-matching allocation strategy and pickup codes. |
| 27 | Logging Framework (`/lld/logging-framework/`) | 11 | Intermediate | Chain of Responsibility + Singleton + thread-safe appenders. |
| 11 | Atm System (`/lld/atm-system/`) | 12 | Intermediate | State machine + Chain of Responsibility for cash dispensing. |
| 18 | Elevator System (`/lld/elevator-system/`) | 13 | Intermediate | Scheduling algorithms (SCAN/LOOK) and concurrent requests. |
| 35 | Task Planner (`/lld/task-planner/`) | 14 | Intermediate | Task lifecycle, dependencies, and filtering. |
| 32 | Online Shopping Cart (`/lld/online-shopping-cart/`) | 15 | Intermediate | Cart, pricing/discount rules, and checkout flow. |
| 25 | Inventory Management (`/lld/inventory-management/`) | 16 | Intermediate | Stock reservation, concurrency guards, and SKU tracking. |
| 28 | Meeting Room Scheduler (`/lld/meeting-room-scheduler/`) | 17 | Intermediate | Interval conflict detection and room allocation. |
| 29 | Movie Ticket Booking (`/lld/movie-ticket-booking/`) | 18 | Intermediate | Seat locking with TTL and concurrent booking prevention. |
| 23 | Hotel Reservation (`/lld/hotel-reservation/`) | 19 | Intermediate | Date-range availability and booking state transitions. |
| 22 | Hotel Management System (`/lld/hotel-management-system/`) | 20 | Intermediate | Broader hotel domain; overlaps with Hotel Reservation (19). |
| 12 | Car Rental (`/lld/car-rental/`) | 21 | Intermediate | Fleet inventory, reservation windows, and billing. |
| 33 | Restaurant Management (`/lld/restaurant-management/`) | 22 | Intermediate | Table allocation, orders, and kitchen workflow. |
| 39 | Chess Game (`/lld/chess-game/`) | 23 | Intermediate | Complex move validation rules but single-machine OOP; fits Intermediate. |
| 57 | Splitwise (`/lld/splitwise/`) | 24 | Intermediate | Balance-sheet graph and debt simplification; fits Intermediate. |
| 16 | Dynamic Config Feature Flag (`/lld/dynamic-config-feature-flag/`) | 25 | Intermediate | Rule evaluation, percentage rollouts, and listener updates. |
| 17 | Dynamic Config Service (`/lld/dynamic-config-service/`) | 26 | Intermediate | Overlaps with position 25; consolidate or distinguish scope. |
| 13 | Circuit Breaker (`/lld/circuit-breaker/`) | 27 | Intermediate | Failure-window tracking and Closed/Open/Half-Open transitions. |
| 14 | Circuit Breaker Engine (`/lld/circuit-breaker-engine/`) | 28 | Intermediate | Overlaps with position 27; consolidate or distinguish scope. |
| 24 | In Memory Event Bus (`/lld/in-memory-event-bus/`) | 29 | Intermediate | Pub/sub topic routing and async dispatch in-process. |
| 30 | Notification Service (`/lld/notification-service/`) | 30 | Intermediate | Multi-channel adapters, templates, and retry queues. |
| 31 | Online Code Judge (`/lld/online-code-judge/`) | 31 | Intermediate | Submission queue, sandboxed runner interface, and verdicts. |
| 21 | Food Delivery System (`/lld/food-delivery-system/`) | 32 | Intermediate | Order lifecycle, restaurant/courier matching, and tracking. |
| 20 | Food Delivery Platform (`/lld/food-delivery-platform/`) | 33 | Intermediate | Overlaps with position 32; consolidate or distinguish scope. |
| 34 | Rideshare Matching Engine (`/lld/rideshare-matching-engine/`) | 34 | Intermediate | Geo-proximity matching and dispatch scoring. |
| 37 | Unix Vfs (`/lld/unix-vfs/`) | 35 | Intermediate | Composite/tree hierarchy for inodes, directories, and mounts. |
| 40 | File System (`/lld/file-system/`) | 36 | Advanced | Adds path resolution, permissions, and storage blocks beyond VFS. |
| 41 | Finite State Machine (`/lld/finite-state-machine/`) | 37 | Advanced | Generic transition-table engine with guards and actions. |
| 49 | Multi Policy Cache (`/lld/multi-policy-cache/`) | 38 | Advanced | Extends LRU Cache with LFU/FIFO/TTL strategies and concurrency. |
| 54 | Rate Limiter (`/lld/rate-limiter/`) | 39 | Advanced | Token bucket, leaky bucket, and sliding-window concurrency. |
| 15 | Distributed Counter (`/lld/distributed-counter/`) | 40 | Advanced | Sharded counters, contention reduction, and eventual merge. |
| 9 | Api Gateway (`/lld/api-gateway/`) | 41 | Advanced | Combines routing, auth, rate limiting, and circuit breaking. |
| 10 | Api Gateway Middleware (`/lld/api-gateway-middleware/`) | 42 | Advanced | Overlaps with position 41; middleware chain implementation detail. |
| 19 | Event Bus Pubsub Broker (`/lld/event-bus-pubsub-broker/`) | 43 | Advanced | Partitioned broker with consumer groups, offsets, and DLQ. |
| 48 | Message Queue (`/lld/message-queue/`) | 44 | Advanced | Persistent queue, acks, visibility timeout, and backpressure. |
| 60 | Webhook Dispatcher (`/lld/webhook-dispatcher/`) | 45 | Advanced | Exponential backoff retries, HMAC signing, and circuit breaking. |
| 43 | Job Scheduler (`/lld/job-scheduler/`) | 46 | Advanced | Delayed priority queues, worker pools, and idempotent execution. |
| 44 | Key Value Store Lsm (`/lld/key-value-store-lsm/`) | 47 | Advanced | WAL, memtable, SSTables, bloom filters, and compaction. |
| 55 | Ride Sharing System (`/lld/ride-sharing-system/`) | 48 | Advanced | End-to-end matching, pricing, trip state, and concurrency. |
| 50 | Online Auction (`/lld/online-auction/`) | 49 | Advanced | Optimistic/pessimistic bidding locks and anti-sniping timers. |
| 51 | Payment Gateway Router (`/lld/payment-gateway-router/`) | 50 | Advanced | PSP failover routing, health scoring, and idempotency keys. |
| 52 | Payment System (`/lld/payment-system/`) | 51 | Advanced | Double-entry ledger, idempotency, and state reconciliation. |
| 47 | Market Alert Engine (`/lld/market-alert-engine/`) | 52 | Advanced | Streaming price ticks, rule indexing, and low-latency fanout. |
| 53 | Price Tracking Service (`/lld/price-tracking-service/`) | 53 | Advanced | Scheduled scraping, price-history storage, and alert triggers. |
| 58 | Stack Overflow (`/lld/stack-overflow/`) | 54 | Advanced | Full Q&A domain with voting, reputation, tags, and search. |
| 45 | Linkedin Connection (`/lld/linkedin-connection/`) | 55 | Advanced | Graph traversal, BFS degrees of separation, and edge storage. |
| 42 | Instagram Core (`/lld/instagram-core/`) | 56 | Advanced | Media metadata, follow graph, and feed generation at LLD scale. |
| 46 | Live Comments (`/lld/live-comments/`) | 57 | Advanced | High-throughput fanout, ordering, and SSE/WebSocket delivery. |
| 56 | Social Post Search (`/lld/social-post-search/`) | 58 | Advanced | Inverted index, tokenization, and ranked retrieval. |
| 38 | Ad Click Aggregator (`/lld/ad-click-aggregator/`) | 59 | Advanced | Tumbling-window aggregation, deduplication, and late events. |
| 59 | Web Crawler (`/lld/web-crawler/`) | 60 | Advanced | Politeness queues, DNS caching, dedup, and worker coordination. |
| 61 | Youtube Top K (`/lld/youtube-top-k/`) | 61 | Advanced | Heavy hitters (Count-Min Sketch + min-heap) over streaming views. |

### `/hld/` (53 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 50 | Url Shortener (`/hld/url-shortener/`) | 1 | Beginner | Classic entry-level HLD: hashing/base62, read-heavy cache, simple DB. |
| 35 | Pastebin (`/hld/pastebin/`) | 2 | Beginner | Extends URL shortener with text blob storage and TTL expiration. |
| 49 | Unique Id Generator (`/hld/unique-id-generator/`) | 3 | Intermediate | Distributed ID generation trade-offs (UUID, DB ticket, Snowflake). |
| 19 | Distributed Unique Id Snowflake (`/hld/distributed-unique-id-snowflake/`) | 4 | Intermediate | Deep dive into 64-bit Snowflake layout and clock-skew handling. |
| 12 | Distributed Cache (`/hld/distributed-cache/`) | 5 | Intermediate | Consistent hashing, eviction, replication, and hot-key mitigation. |
| 8 | Content Delivery Network (`/hld/content-delivery-network/`) | 6 | Intermediate | Edge caching, anycast routing, and cache invalidation. |
| 2 | Api Gateway (`/hld/api-gateway/`) | 7 | Intermediate | Routing, auth, rate limiting, and TLS termination at scale. |
| 15 | Distributed Lock (`/hld/distributed-lock/`) | 8 | Intermediate | Leases, fencing tokens, and consensus vs Redis Redlock trade-offs. |
| 33 | Notification Service (`/hld/notification-service/`) | 9 | Intermediate | Priority queues, provider failover, and rate limiting. |
| 14 | Distributed Email Service (`/hld/distributed-email-service/`) | 10 | Intermediate | SMTP relays, bounce handling, and delivery queues. |
| 40 | Realtime Gaming Leaderboard (`/hld/realtime-gaming-leaderboard/`) | 11 | Intermediate | Redis sorted sets, sharding, and tie-breaking. |
| 43 | Search Autocomplete (`/hld/search-autocomplete/`) | 12 | Intermediate | Trie serving, prefix caching, and offline aggregation. |
| 48 | Typeahead Autocomplete (`/hld/typeahead-autocomplete/`) | 13 | Intermediate | Overlaps with position 12; consolidate or differentiate scope. |
| 38 | Proximity Service Yelp (`/hld/proximity-service-yelp/`) | 14 | Intermediate | Geohash/quadtree spatial indexing for static POI search. |
| 31 | Nearby Friends (`/hld/nearby-friends/`) | 15 | Intermediate | Extends proximity with real-time WebSocket location updates. |
| 32 | News Feed (`/hld/news-feed/`) | 16 | Intermediate | Fan-out on write vs read hybrid for celebrity skew. |
| 6 | Chat Service (`/hld/chat-service/`) | 17 | Intermediate | Stateful WebSocket gateways, presence, and message ordering. |
| 22 | File Storage (`/hld/file-storage/`) | 18 | Intermediate | Chunking, deduplication, and metadata vs block sync. |
| 16 | Distributed Object Storage (`/hld/distributed-object-storage/`) | 19 | Intermediate | Erasure coding, placement groups, and metadata scaling. |
| 13 | Distributed Cloud Storage S3 (`/hld/distributed-cloud-storage-s3/`) | 20 | Advanced | Multi-AZ durability, multipart upload, and strong read-after-write consistency. |
| 21 | Ecommerce Backend (`/hld/ecommerce-backend/`) | 21 | Intermediate | Catalog search, cart, inventory locking, and checkout sagas. |
| 47 | Ticketing Platform (`/hld/ticketing-platform/`) | 22 | Intermediate | High-contention seat locking and virtual waiting rooms. |
| 39 | Quick Commerce Delivery (`/hld/quick-commerce-delivery/`) | 23 | Intermediate | Dark-store inventory, batching, and real-time courier dispatch. |
| 42 | Ride Sharing (`/hld/ride-sharing/`) | 24 | Intermediate | Spatial matching, ETA routing, and surge pricing. |
| 23 | Google Maps (`/hld/google-maps/`) | 25 | Advanced | Tile serving, hierarchical graph routing (contraction hierarchies), live traffic. |
| 26 | Key Value Store (`/hld/key-value-store/`) | 26 | Advanced | Dynamo-style consistent hashing, quorums, Merkle trees, and LSM storage. |
| 25 | Kafka Distributed Broker (`/hld/kafka-distributed-broker/`) | 27 | Advanced | Partition leadership, ISR, controller failover, and tiered storage. |
| 20 | Distributed Workflow Orchestrator (`/hld/distributed-workflow-orchestrator/`) | 28 | Advanced | Durable execution, event sourcing, and timer queues. |
| 24 | Job Scheduler (`/hld/job-scheduler/`) | 29 | Advanced | Distributed cron/DAG scheduling, leases, and idempotency. |
| 29 | Metrics Monitoring (`/hld/metrics-monitoring/`) | 30 | Intermediate | Time-series ingestion, downsampling, and alerting pipelines. |
| 41 | Realtime Metrics Platform (`/hld/realtime-metrics-platform/`) | 31 | Advanced | High-cardinality streaming aggregation and rollups. |
| 17 | Distributed Tracing (`/hld/distributed-tracing/`) | 32 | Intermediate | Trace context propagation, sampling, and span storage. |
| 18 | Distributed Tracing System (`/hld/distributed-tracing-system/`) | 33 | Advanced | Overlaps with position 32; tail-based sampling at scale. |
| 1 | Ad Click Aggregator (`/hld/ad-click-aggregator/`) | 34 | Advanced | Exactly-once stream aggregation, watermarking, and late data. |
| 53 | Web Crawler (`/hld/web-crawler/`) | 35 | Advanced | Distributed frontier, politeness, dedup, and trap avoidance. |
| 45 | Social Post Search (`/hld/social-post-search/`) | 36 | Advanced | Real-time inverted index updates, scatter-gather, and ranking. |
| 44 | Social Graph Engine Tao (`/hld/social-graph-engine-tao/`) | 37 | Advanced | Write-through graph cache, association lists, and follower reads. |
| 51 | Video Recommendations (`/hld/video-recommendations/`) | 38 | Intermediate | Two-stage candidate generation + ranking and feature stores. |
| 52 | Video Streaming (`/hld/video-streaming/`) | 39 | Advanced | Adaptive bitrate (HLS/DASH), transcoding DAGs, and CDN steering. |
| 28 | Live Video Streaming Pipeline (`/hld/live-video-streaming-pipeline/`) | 40 | Advanced | Low-latency ingest (RTMP/WebRTC), live transcoding, and edge fanout. |
| 27 | Live Comments (`/hld/live-comments/`) | 41 | Advanced | Millions of concurrent viewers, sharded fanout, and backpressure. |
| 34 | Online Auction (`/hld/online-auction/`) | 42 | Advanced | Strict bid ordering, anti-sniping, and regional failover. |
| 37 | Price Tracking Service (`/hld/price-tracking-service/`) | 43 | Advanced | Distributed crawling, change detection, and alert fanout. |
| 3 | Bot Detection (`/hld/bot-detection/`) | 44 | Intermediate | Fingerprinting, behavioral signals, and edge enforcement. |
| 4 | Bot Detection Platform (`/hld/bot-detection-platform/`) | 45 | Advanced | Real-time feature pipelines, ML scoring, and adversarial adaptation. |
| 9 | Content Moderation (`/hld/content-moderation/`) | 46 | Intermediate | Hashing/classifiers, human review queues, and policy actions. |
| 10 | Content Moderation Platform (`/hld/content-moderation-platform/`) | 47 | Advanced | Multi-modal pipelines, SLA routing, and auditability at scale. |
| 36 | Payment System (`/hld/payment-system/`) | 48 | Advanced | Idempotency, double-entry ledger, PSP routing, and reconciliation. |
| 11 | Digital Wallet (`/hld/digital-wallet/`) | 49 | Advanced | Distributed transactions, event-sourced balances, and consistency. |
| 5 | Brokerage Platform (`/hld/brokerage-platform/`) | 50 | Advanced | Order management, risk checks, settlement, and market data. |
| 46 | Stock Exchange Matching Engine (`/hld/stock-exchange-matching-engine/`) | 51 | Advanced | Ultra-low-latency deterministic order book and LMAX-style ring buffer. |
| 7 | Collaborative Doc Editor (`/hld/collaborative-doc-editor/`) | 52 | Advanced | OT vs CRDT conflict resolution and real-time presence. |
| 30 | Multi Region Active Active (`/hld/multi-region-active-active/`) | 53 | Advanced | Cross-region replication, conflict resolution, and split-brain failover. |

### `/hld-concepts/` (64 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 21 | Dns (`/hld-concepts/dns/`) | 1 | Beginner | Entry point of every web request; no prior HLD prerequisites. |
| 1 | Api Design (`/hld-concepts/api-design/`) | 2 | Beginner | REST/pagination/versioning basics before gateway or microservices. |
| 56 | Sql Fundamentals (`/hld-concepts/sql-fundamentals/`) | 3 | Beginner | Core relational queries, indexes, and schema basics. |
| 51 | Relational Databases (`/hld-concepts/relational-databases/`) | 4 | Beginner | Builds on SQL fundamentals; ACID and vertical scaling limits. |
| 41 | Nosql Databases (`/hld-concepts/nosql-databases/`) | 5 | Beginner | Introduces key-value, document, wide-column, and graph families. |
| 57 | Sql Vs Nosql (`/hld-concepts/sql-vs-nosql/`) | 6 | Intermediate | Decision framework comparing relational and NoSQL trade-offs. |
| 4 | Caching (`/hld-concepts/caching/`) | 7 | Beginner | Cache-aside, write-through, and eviction policies. |
| 3 | Cache Invalidation Patterns (`/hld-concepts/cache-invalidation-patterns/`) | 8 | Intermediate | Builds on Caching with TTL, write-behind, and stampede prevention. |
| 28 | Load Balancing (`/hld-concepts/load-balancing/`) | 9 | Beginner | L4 vs L7 load balancing, health checks, and routing algorithms. |
| 7 | Cdn (`/hld-concepts/cdn/`) | 10 | Beginner | Edge caching and static/dynamic acceleration building on DNS and Caching. |
| 2 | Api Gateway (`/hld-concepts/api-gateway/`) | 11 | Intermediate | Combines load balancing, auth, and rate limiting. |
| 47 | Rate Limiting (`/hld-concepts/rate-limiting/`) | 12 | Intermediate | Token bucket, sliding window, and single-node vs Redis limits. |
| 25 | Idempotency (`/hld-concepts/idempotency/`) | 13 | Intermediate | Retry safety with idempotency keys and deduplication stores. |
| 61 | Websockets (`/hld-concepts/websockets/`) | 14 | Intermediate | Persistent connections and scaling stateful gateways. |
| 49 | Real Time Updates (`/hld-concepts/real-time-updates/`) | 15 | Intermediate | Compares polling, long polling, SSE, and WebSockets. |
| 40 | Network Protocol Evolution (`/hld-concepts/network-protocol-evolution/`) | 16 | Intermediate | HTTP/1.1, HTTP/2, HTTP/3 (QUIC), and gRPC trade-offs. |
| 5 | Cap Theorem (`/hld-concepts/cap-theorem/`) | 17 | Intermediate | Prerequisite for replication, partitioning, and consensus. |
| 44 | Pacelc Theorem (`/hld-concepts/pacelc-theorem/`) | 18 | Intermediate | Extends CAP to latency vs consistency in non-partitioned operation. |
| 8 | Consistent Hashing (`/hld-concepts/consistent-hashing/`) | 19 | Intermediate | Virtual nodes and minimal key movement for caches and shards. |
| 10 | Data Partitioning (`/hld-concepts/data-partitioning/`) | 20 | Intermediate | Hash, range, and directory partitioning fundamentals. |
| 13 | Database Replication (`/hld-concepts/database-replication/`) | 21 | Intermediate | Sync vs async, replication lag, and failover trade-offs. |
| 14 | Database Sharding (`/hld-concepts/database-sharding/`) | 22 | Intermediate | Shard key selection, cross-shard joins, and rebalancing. |
| 48 | Read Scaling (`/hld-concepts/read-scaling/`) | 23 | Intermediate | Read replicas, caching, and CQRS read models. |
| 63 | Write Scaling (`/hld-concepts/write-scaling/`) | 24 | Intermediate | Sharding, async buffering, and LSM write paths. |
| 11 | Database Isolation Levels (`/hld-concepts/database-isolation-levels/`) | 25 | Intermediate | Read uncommitted through serializable and MVCC anomalies. |
| 9 | Contention Control (`/hld-concepts/contention-control/`) | 26 | Advanced | Optimistic/pessimistic locking, hot rows, and lock striping. |
| 12 | Database Live Resharding (`/hld-concepts/database-live-resharding/`) | 27 | Advanced | Zero-downtime dual-write, backfill, and cutover mechanics. |
| 58 | Storage Engine Internals (`/hld-concepts/storage-engine-internals/`) | 28 | Advanced | B-trees vs LSM trees, WAL, and compaction trade-offs. |
| 39 | Mysql (`/hld-concepts/mysql/`) | 29 | Intermediate | InnoDB B+ tree clustered index and replication internals. |
| 46 | Postgresql (`/hld-concepts/postgresql/`) | 30 | Intermediate | MVCC, vacuuming, and indexing features. |
| 36 | Mongodb (`/hld-concepts/mongodb/`) | 31 | Intermediate | Document model, replica sets, and sharded clusters. |
| 50 | Redis (`/hld-concepts/redis/`) | 32 | Intermediate | In-memory data structures, persistence (RDB/AOF), and clustering. |
| 6 | Cassandra (`/hld-concepts/cassandra/`) | 33 | Advanced | Ring topology, tunable consistency, and LSM compaction. |
| 22 | Dynamodb (`/hld-concepts/dynamodb/`) | 34 | Advanced | Partition-key design, Paxos replication, and DAX/streams. |
| 42 | Object Storage (`/hld-concepts/object-storage/`) | 35 | Intermediate | Flat namespace, metadata separation, and durability. |
| 27 | Large Blob Handling (`/hld-concepts/large-blob-handling/`) | 36 | Intermediate | Pre-signed URLs, multipart uploads, and chunking. |
| 23 | Elasticsearch (`/hld-concepts/elasticsearch/`) | 37 | Intermediate | Inverted indexes, shards, and near-real-time refresh. |
| 54 | Search Systems (`/hld-concepts/search-systems/`) | 38 | Intermediate | Indexing pipelines, query routing, and relevance ranking. |
| 60 | Time Series Databases (`/hld-concepts/time-series-databases/`) | 39 | Intermediate | Append-only ingestion, compression, and retention rollups. |
| 32 | Message Queues (`/hld-concepts/message-queues/`) | 40 | Intermediate | Point-to-point vs pub/sub, delivery guarantees, and DLQs. |
| 31 | Message Queue Evolution (`/hld-concepts/message-queue-evolution/`) | 41 | Intermediate | Brokered queues vs partitioned logs. |
| 26 | Kafka (`/hld-concepts/kafka/`) | 42 | Intermediate | Topics, partitions, consumer groups, and offset commits. |
| 59 | Stream Processing (`/hld-concepts/stream-processing/`) | 43 | Advanced | Windows, watermarks, stateful operators, and checkpointing. |
| 24 | Flink (`/hld-concepts/flink/`) | 44 | Advanced | Chandy-Lamport checkpoints, event-time processing, and RocksDB state. |
| 30 | Long Running Tasks (`/hld-concepts/long-running-tasks/`) | 45 | Intermediate | Async job queues, status polling, and worker heartbeats. |
| 62 | Workflow Orchestration (`/hld-concepts/workflow-orchestration/`) | 46 | Advanced | DAGs, durable state machines, and compensating actions. |
| 34 | Microservices Communication (`/hld-concepts/microservices-communication/`) | 47 | Intermediate | Sync REST/gRPC vs async events and service meshes. |
| 55 | Service Discovery (`/hld-concepts/service-discovery/`) | 48 | Intermediate | Client-side vs server-side discovery and health registries. |
| 52 | Resilience (`/hld-concepts/resilience/`) | 49 | Intermediate | Timeouts, retries with jitter, bulkheads, and load shedding. |
| 53 | Resilience Patterns (`/hld-concepts/resilience-patterns/`) | 50 | Intermediate | Overlaps with position 49; circuit breakers and fallback patterns. |
| 33 | Microservice Security (`/hld-concepts/microservice-security/`) | 51 | Advanced | mTLS, zero-trust service identity, and token propagation. |
| 43 | Observability (`/hld-concepts/observability/`) | 52 | Intermediate | Logs, metrics, and distributed traces pillars. |
| 37 | Monitoring Observability (`/hld-concepts/monitoring-observability/`) | 53 | Intermediate | Overlaps with position 52; SLIs, SLOs, and alerting. |
| 20 | Distributed Unique Id (`/hld-concepts/distributed-unique-id/`) | 54 | Intermediate | UUID, sequence allocation, and Snowflake trade-offs. |
| 17 | Distributed Rate Limiting Scale (`/hld-concepts/distributed-rate-limiting-scale/`) | 55 | Advanced | Global quota sync, Redis Lua scripts, and gossip approximations. |
| 16 | Distributed Coordination (`/hld-concepts/distributed-coordination/`) | 56 | Advanced | Leader election, leases, and split-brain prevention. |
| 64 | Zookeeper (`/hld-concepts/zookeeper/`) | 57 | Advanced | ZAB protocol, ephemeral znodes, and watches. |
| 15 | Distributed Consensus Raft (`/hld-concepts/distributed-consensus-raft/`) | 58 | Advanced | Raft leader election, log replication, and safety proofs. |
| 29 | Logical Clocks Truetime (`/hld-concepts/logical-clocks-truetime/`) | 59 | Advanced | Lamport/HLC clocks and bounded uncertainty in TrueTime. |
| 18 | Distributed Transactions (`/hld-concepts/distributed-transactions/`) | 60 | Advanced | 2PC blocking hazards vs eventual consistency. |
| 19 | Distributed Transactions Saga Outbox (`/hld-concepts/distributed-transactions-saga-outbox/`) | 61 | Advanced | Choreography/orchestration sagas and transactional outbox. |
| 38 | Multi Region Active Active (`/hld-concepts/multi-region-active-active/`) | 62 | Advanced | Geo-routing, conflict resolution, and RPO/RTO trade-offs. |
| 45 | Pattern Selection (`/hld-concepts/pattern-selection/`) | 63 | Advanced | Synthesis guide mapping requirements to HLD building blocks. |
| 35 | Mlops (`/hld-concepts/mlops/`) | 64 | Advanced | Feature stores, model registries, drift monitoring, and shadow deploys. |

### `/genai/` (53 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 10 | Ml Generalization (`/genai/concepts/ml-generalization/`) | 1 | Beginner | Foundational ML bias-variance and evaluation concepts. |
| 13 | Prompting Tools Agents (`/genai/concepts/prompting-tools-agents/`) | 2 | Beginner | Introduces prompting, structured outputs, and tool calling. |
| 19 | Token Cost Latency (`/genai/concepts/token-cost-latency/`) | 3 | Beginner | Core LLM economics: TTFT, TPOT, context size, and token budgets. |
| 14 | Rag Architecture (`/genai/concepts/rag-architecture/`) | 4 | Intermediate | Combines chunking, embeddings, retrieval, and grounded generation. |
| 20 | Vector Databases (`/genai/concepts/vector-databases/`) | 5 | Intermediate | HNSW, IVF, quantization, and hybrid search trade-offs. |
| 5 | Genai Design Patterns (`/genai/concepts/genai-design-patterns/`) | 6 | Intermediate | Reusable patterns across RAG, caching, routing, and guardrails. |
| 12 | Model Routing Orchestration (`/genai/concepts/model-routing-orchestration/`) | 7 | Intermediate | Tiered model cascading, fallback, and cost/quality routing. |
| 1 | Agents Mcp Memory (`/genai/concepts/agents-mcp-memory/`) | 8 | Intermediate | Agent loops, MCP tool contracts, and short/long-term memory. |
| 7 | Llm Evaluation (`/genai/concepts/llm-evaluation/`) | 9 | Intermediate | Offline datasets, LLM-as-judge, and RAGAS metrics. |
| 16 | Safety Eval (`/genai/concepts/safety-eval/`) | 10 | Intermediate | Red-teaming, jailbreak benchmarks, and toxicity scoring. |
| 17 | Safety Governance (`/genai/concepts/safety-governance/`) | 11 | Intermediate | Guardrails, PII redaction, and compliance controls. |
| 9 | Llmops Observability (`/genai/concepts/llmops-observability/`) | 12 | Intermediate | Prompt tracing, latency/cost telemetry, and regression gates. |
| 8 | Llm System Design (`/genai/concepts/llm-system-design/`) | 13 | Intermediate | End-to-end LLM architecture framework for interviews. |
| 4 | Fine Tuning And Adaptation (`/genai/concepts/fine-tuning-and-adaptation/`) | 14 | Advanced | SFT vs RAG trade-offs, data curation, and catastrophic forgetting. |
| 11 | Model Adaptation Lora (`/genai/concepts/model-adaptation-lora/`) | 15 | Advanced | Low-rank adapters, QLoRA memory math, and multi-adapter serving. |
| 3 | Dpo Preference Optimization (`/genai/concepts/dpo-preference-optimization/`) | 16 | Advanced | RLHF vs DPO alignment objectives and preference datasets. |
| 15 | Rope Positional Embedding (`/genai/concepts/rope-positional-embedding/`) | 17 | Advanced | Rotary embeddings and context-length extrapolation (YaRN/NTK). |
| 2 | Attention Variants Gqa Mqa (`/genai/concepts/attention-variants-gqa-mqa/`) | 18 | Advanced | MHA vs MQA vs GQA KV-cache memory bandwidth trade-offs. |
| 18 | Streaming Kv Cache (`/genai/concepts/streaming-kv-cache/`) | 19 | Advanced | PagedAttention, prefix caching, and KV eviction under load. |
| 6 | Inference Serving (`/genai/concepts/inference-serving/`) | 20 | Advanced | Continuous batching, prefill/decode disaggregation, and quantization. |
| 29 | Prompt Builder (`/genai/lld/prompt-builder/`) | 21 | Beginner | Template rendering, variable injection, and token budgeting. |
| 23 | Context Window Manager (`/genai/lld/context-window-manager/`) | 22 | Intermediate | Sliding window, summarization, and priority truncation. |
| 24 | Conversation Memory Store (`/genai/lld/conversation-memory-store/`) | 23 | Intermediate | Session history persistence and retrieval interfaces. |
| 22 | Chunker Metadata Indexer (`/genai/lld/chunker-metadata-indexer/`) | 24 | Intermediate | Recursive/semantic chunking and metadata tagging. |
| 25 | Embedding Service (`/genai/lld/embedding-service/`) | 25 | Intermediate | Batching, model versioning, and retry/rate-limit handling. |
| 32 | Semantic Embedding Cache (`/genai/lld/semantic-embedding-cache/`) | 26 | Intermediate | Similarity-threshold cache lookup and invalidation. |
| 37 | Vector Store Inverted Index (`/genai/lld/vector-store-inverted-index/`) | 27 | Intermediate | Hybrid dense + BM25 sparse retrieval and RRF fusion. |
| 30 | Retriever Ranker (`/genai/lld/retriever-ranker/`) | 28 | Intermediate | Two-stage bi-encoder retrieval and cross-encoder reranking. |
| 36 | Tool Router (`/genai/lld/tool-router/`) | 29 | Intermediate | Schema validation, tool dispatch, and error recovery. |
| 27 | Llm Request Orchestrator (`/genai/lld/llm-request-orchestrator/`) | 30 | Intermediate | Retries, fallback providers, timeouts, and budget enforcement. |
| 34 | Streaming Token Aggregator (`/genai/lld/streaming-token-aggregator/`) | 31 | Intermediate | SSE chunk assembly, tool-call buffering, and usage accounting. |
| 35 | Token Streaming Server (`/genai/lld/token-streaming-server/`) | 32 | Advanced | Backpressure, connection multiplexing, and cancellation propagation. |
| 21 | Ai Safety Guardrails (`/genai/lld/ai-safety-guardrails/`) | 33 | Intermediate | Input/output classifiers, PII filters, and policy hooks. |
| 31 | Safety Filter Policy Engine (`/genai/lld/safety-filter-policy-engine/`) | 34 | Advanced | Rule engine combining async/sync classifiers and audit logs. |
| 26 | Evaluation Harness (`/genai/lld/evaluation-harness/`) | 35 | Intermediate | Batch eval runner, metric collectors, and regression diffing. |
| 28 | Multi Agent Orchestrator (`/genai/lld/multi-agent-orchestrator/`) | 36 | Advanced | State-graph execution, handoffs, cycle guards, and checkpoints. |
| 33 | Speculative Decoding Cache (`/genai/lld/speculative-decoding-cache/`) | 37 | Advanced | Draft-model verification, KV rollback, and acceptance tracking. |
| 41 | Document Qa Rag (`/genai/hld/document-qa-rag/`) | 38 | Intermediate | Core RAG HLD: ingestion, vector search, reranking, and citations. |
| 48 | Multi Tenant Chat Assistant (`/genai/hld/multi-tenant-chat-assistant/`) | 39 | Intermediate | Tenant isolation, rate limits, streaming, and conversation state. |
| 52 | Text To Sql Assistant (`/genai/hld/text-to-sql-assistant/`) | 40 | Intermediate | Schema linking, SQL validation sandbox, and execution repair. |
| 51 | Semantic Retrieval Platform (`/genai/hld/semantic-retrieval-platform/`) | 41 | Advanced | High-QPS hybrid search, index freshness, and multi-region serving. |
| 40 | Ai Search Engine (`/genai/hld/ai-search-engine/`) | 42 | Advanced | Web/enterprise search + RAG synthesis with strict latency SLOs. |
| 49 | Multi Tenant Enterprise Rag (`/genai/hld/multi-tenant-enterprise-rag/`) | 43 | Advanced | Document-level ACL enforcement (ReBAC), connectors, and compliance. |
| 39 | Ai Coding Copilot (`/genai/hld/ai-coding-copilot/`) | 44 | Advanced | Repo-wide context indexing, FIM latency, and speculative edits. |
| 38 | Agentic Workflow Orchestrator (`/genai/hld/agentic-workflow-orchestrator/`) | 45 | Advanced | Durable multi-step agent execution, sandboxes, and human-in-the-loop. |
| 53 | Voice Assistant (`/genai/hld/voice-assistant/`) | 46 | Advanced | Streaming ASR -> LLM -> TTS pipeline under sub-500ms turn latency. |
| 44 | Llm Eval Benchmark Platform (`/genai/hld/llm-eval-benchmark-platform/`) | 47 | Intermediate | Dataset versioning, sandboxed evals, and leaderboard scoring. |
| 47 | Llm Safety Eval Platform (`/genai/hld/llm-safety-eval-platform/`) | 48 | Advanced | Automated red-teaming, policy gates, and safety telemetry. |
| 45 | Llm Evaluation Safety Platform (`/genai/hld/llm-evaluation-safety-platform/`) | 49 | Advanced | Overlaps with positions 47 and 48; consolidate or clarify scope. |
| 50 | Recommendation Feature Store (`/genai/hld/recommendation-feature-store/`) | 50 | Advanced | Online/offline feature parity, point-in-time joins, and low-latency serving. |
| 42 | Fine Tuning Pipeline (`/genai/hld/fine-tuning-pipeline/`) | 51 | Advanced | Distributed training jobs, checkpointing, and LoRA deployment. |
| 43 | Inference Serving Platform (`/genai/hld/inference-serving-platform/`) | 52 | Advanced | GPU autoscaling, continuous batching, and multi-model routing. |
| 46 | Llm Inference Serving Engine (`/genai/hld/llm-inference-serving-engine/`) | 53 | Advanced | Deep dive into PagedAttention, tensor parallelism, and prefill/decode split. |

### `/coding/` (81 links -> 27 unique units)

Note: The live `/coding/` page renders 81 links for 27 unique units (each unit appears 3 times across curated cards 1-27, numbered/unnumbered directory links 28-54, and leveled links 55-81). The table below maps the canonical 27 units and notes the duplicate positions.

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 1, 38, 80 (and 2, 28, 55) | Two Pointers (`/coding/two-pointers/` + `/coding/01-two-pointers/`) | 1 | Beginner | Foundational array/string traversal; no prerequisites. |
| 26, 30, 57 | Intervals (`/coding/03-intervals/`) | 2 | Beginner | Sorting + linear scan overlap checks. |
| 27, 42, 69 | Prefix Sum (`/coding/15-prefix-sum/`) | 3 | Beginner | Precomputed cumulative sums for O(1) range queries. |
| 3, 46, 78 (and 4, 29, 56) | Sliding Window (`/coding/sliding-window/` + `/coding/02-sliding-window/`) | 4 | Beginner | Builds on two pointers for contiguous subarray/substring problems. |
| 24, 31, 58 | Stack (`/coding/04-stacks/`) | 5 | Beginner | LIFO and monotonic stack fundamentals. |
| 22, 32, 59 | Linked List (`/coding/05-linked-list/`) | 6 | Beginner | Pointer manipulation, fast/slow pointers, and reversal. |
| 5, 47, 74 (and 6, 33, 60) | Binary Search (`/coding/binary-search/` + `/coding/06-binary-search/`) | 7 | Beginner | Sorted search and monotonic search-space predicates. |
| 25, 43, 70 | Matrix (`/coding/16-matrices/`) | 8 | Intermediate | 2D traversal, rotation, and spiral/prefix patterns. |
| 16, 52, 77 (and 17, 34, 61) | Heap / Priority Queue (`/coding/heap-priority-queue/` + `/coding/07-heap/`) | 9 | Intermediate | Top-K, two-heaps median, and k-way merge. |
| 7, 48, 73 (and 8, 35, 62; 9, 36, 63) | BFS/DFS (`/coding/bfs-dfs/` + `/coding/08-dfs/` + `/coding/09-bfs/`) | 10 | Intermediate | Tree and grid traversal prerequisite for graphs and backtracking. |
| 23, 38(11-graphs), 65 | Graph (`/coding/11-graphs/`) | 11 | Intermediate | Topological sort, shortest paths, and cycle detection building on BFS/DFS. |
| 12, 50, 76 (and 13, 40, 67) | Greedy (`/coding/greedy/` + `/coding/13-greedy/`) | 12 | Intermediate | Local-optimum proof patterns; contrasts with DP. |
| 14, 51, 72 (and 15, 37, 64) | Backtracking (`/coding/backtracking/` + `/coding/10-backtracking/`) | 13 | Intermediate | Recursive state-space search with pruning. |
| 18, 53, 79 (and 19, 41, 68) | Trie (`/coding/trie/` + `/coding/14-trie/`) | 14 | Intermediate | Prefix tree for dictionary and word-search problems. |
| 20, 54, 81 (and 21, 44, 71) | Union-Find (`/coding/union-find/` + `/coding/17-union-find/`) | 15 | Intermediate | Disjoint-set union with path compression and rank. |
| 10, 49, 75 (and 11, 39, 66) | Dynamic Programming (`/coding/dynamic-programming/` + `/coding/12-dynamic-programming/`) | 16 | Advanced | State definition, transitions, memoization, and tabulation. |

Note: Positions 2, 4, 6, 8, 9, 11, 13, 15, 17, 19, 21 (`Pattern Pack` / `DFS Pack` / `BFS Pack`) and positions 28-81 are duplicate/parallel paths to the same 17 numbered packs and 10 unnumbered topic guides. Consolidate into 17 unique topic pages (merging `/coding/<topic>/` and `/coding/<NN>-<topic>/`).

### `/case-studies/` (19 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 8 | Instagram Feed (`/case-studies/instagram-feed/`) | 1 | Intermediate | Classic fan-out on write/read case study; easiest entry into production architectures. |
| 16 | Twitter Timeline (`/case-studies/twitter-timeline/`) | 2 | Intermediate | Extends feed fan-out with celebrity hybrid and Redis timeline caches. |
| 18 | Whatsapp Messaging (`/case-studies/whatsapp-messaging/`) | 3 | Intermediate | Persistent connections, store-and-forward, and E2EE metadata. |
| 5 | Discord Messaging Storage (`/case-studies/discord-messaging-storage/`) | 4 | Advanced | Evolution from MongoDB to Cassandra to ScyllaDB with hot-partition mitigation. |
| 9 | Linkedin Feed (`/case-studies/linkedin-feed/`) | 5 | Intermediate | Follow/connection graph + ranking pipeline integration. |
| 10 | Meta Memcache Tao (`/case-studies/meta-memcache-tao/`) | 6 | Advanced | Lease tokens, regional cache invalidation, and graph-cache consistency. |
| 1 | Airbnb Search (`/case-studies/airbnb-search/`) | 7 | Intermediate | Geo-filtered availability search and multi-stage ranking. |
| 14 | Spotify Streaming (`/case-studies/spotify-streaming/`) | 8 | Intermediate | Audio CDN caching, playlists, and offline sync. |
| 11 | Netflix Streaming (`/case-studies/netflix-streaming/`) | 9 | Advanced | Open Connect CDN, adaptive encoding, and chaos/resilience engineering. |
| 19 | Youtube Video (`/case-studies/youtube-video/`) | 10 | Advanced | Exabyte ingest, parallel transcoding DAGs, and global CDN steering. |
| 17 | Uber Realtime (`/case-studies/uber-realtime/`) | 11 | Advanced | H3 spatial indexing, dispatch matching, and real-time ETA pipelines. |
| 2 | Amazon Orders (`/case-studies/amazon-orders/`) | 12 | Advanced | High-scale order state machine, inventory locks, and event-driven fulfillment. |
| 12 | Shopify Flash Sale (`/case-studies/shopify-flash-sale/`) | 13 | Advanced | Extreme burst traffic, checkout queues, and tenant isolation. |
| 15 | Stripe Ledger Engine (`/case-studies/stripe-ledger-engine/`) | 14 | Advanced | Immutable double-entry ledger, idempotency, and financial invariants. |
| 13 | Snowflake Data Warehouse (`/case-studies/snowflake-data-warehouse/`) | 15 | Advanced | Disaggregated storage/compute, micro-partitions, and elastic virtual warehouses. |
| 7 | Google Spanner Truetime (`/case-studies/google-spanner-truetime/`) | 16 | Advanced | GPS/atomic clocks, Paxos groups, and external consistency. |
| 3 | Chatgpt Inference (`/case-studies/chatgpt-inference/`) | 17 | Advanced | GPU cluster scheduling, KV-cache management, and streaming token serving. |
| 6 | Github Copilot (`/case-studies/github-copilot/`) | 18 | Advanced | Low-latency context gathering, FIM inference, and telemetry loops. |
| 4 | Diagrams (`/case-studies/diagrams/`) | 19 (remove) | N/A (non-unit) | Asset subfolder without `README.md`; auto-discovered in error as a coming-soon page. |

### `/resources/` (53 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 2 | 1 Week Plan (`/resources/study-plans/1-week-plan/`) | 1 | Beginner | Shortest study plan; should precede 1-month, 60-day, and 90-day plans. |
| 7 | System Design In A Hurry (`/resources/study-plans/system-design-in-a-hurry/`) | 2 | Beginner | Rapid crash-course plan for imminent interviews. |
| 1 | 1 Month Plan (`/resources/study-plans/1-month-plan/`) | 3 | Beginner | Standard 4-week structured roadmap. |
| 3 | 60 Day Plan (`/resources/study-plans/60-day-plan/`) | 4 | Intermediate | Medium-length full-stack interview plan. |
| 4 | 90 Day Plan (`/resources/study-plans/90-day-plan/`) | 5 | Intermediate | Comprehensive multi-month preparation roadmap. |
| 8 | Topic Based Plan (`/resources/study-plans/topic-based-plan/`) | 6 | Intermediate | Self-paced track organized by topic rather than calendar. |
| 5 | Genai Crash Track (`/resources/study-plans/genai-crash-track/`) | 7 | Intermediate | Focused GenAI prep plan; precedes the deep dive. |
| 6 | Genai Deep Dive (`/resources/study-plans/genai-deep-dive/`) | 8 | Advanced | Extended GenAI systems and inference mastery plan. |
| 9 | Complexity Reference (`/resources/cheatsheets/complexity-reference/`) | 9 | Beginner | Core Big O cheatsheet used from day one. |
| 12 | Pattern Decision Tree (`/resources/cheatsheets/pattern-decision-tree/`) | 10 | Intermediate | Maps problem signals to coding/design patterns. |
| 11 | Hld Components Map (`/resources/cheatsheets/hld-components-map/`) | 11 | Intermediate | Quick lookup of HLD building blocks. |
| 14 | Trade Offs Matrix (`/resources/cheatsheets/trade-offs-matrix/`) | 12 | Intermediate | Side-by-side comparison of architecture trade-offs. |
| 10 | Genai System Design One Pager (`/resources/cheatsheets/genai-system-design-one-pager/`) | 13 | Advanced | High-density GenAI architecture summary. |
| 13 | Rag Architecture Cheatsheet (`/resources/cheatsheets/rag-architecture-cheatsheet/`) | 14 | Advanced | Focused RAG pipeline and tuning reference. |
| 31 | Interview Framework (`/resources/interview-tips/interview-framework/`) | 15 | Beginner | General interview structure applicable to all rounds. |
| 28 | Communication Guide (`/resources/interview-tips/communication-guide/`) | 16 | Beginner | Core verbalization and clarification habits. |
| 27 | Common Pitfalls (`/resources/interview-tips/common-pitfalls/`) | 17 | Beginner | Early awareness of frequent interview mistakes. |
| 32 | Lld Checklist (`/resources/interview-tips/lld-checklist/`) | 18 | Intermediate | Pre-interview checklist for LLD rounds. |
| 30 | Hld Checklist (`/resources/interview-tips/hld-checklist/`) | 19 | Intermediate | Pre-interview checklist for HLD rounds. |
| 26 | Capacity Planning And Cost (`/resources/interview-tips/capacity-planning-and-cost/`) | 20 | Intermediate | Estimation and cost-modeling tips for HLD. |
| 25 | Build Vs Buy (`/resources/interview-tips/build-vs-buy/`) | 21 | Intermediate | Architectural decision framing in design rounds. |
| 15 | Ai Codebase Orientation (`/resources/interview-tips/ai-codebase-orientation/`) | 22 | Intermediate | Navigating unfamiliar repos in AI-assisted interviews. |
| 16 | Ai Coding Interview Playbook (`/resources/interview-tips/ai-coding-interview-playbook/`) | 23 | Intermediate | Strategy for AI-enabled coding rounds. |
| 17 | Ai Coding Practice Drills (`/resources/interview-tips/ai-coding-practice-drills/`) | 24 | Intermediate | Hands-on drills building on the AI coding playbook. |
| 21 | Behavioral Interview Framework (`/resources/interview-tips/behavioral-interview-framework/`) | 25 | Beginner | STAR/CAR story structure for behavioral rounds. |
| 20 | Behavioral Big Three (`/resources/interview-tips/behavioral-big-three/`) | 26 | Intermediate | Core conflict, failure, and impact stories. |
| 22 | Behavioral Pitfalls (`/resources/interview-tips/behavioral-pitfalls/`) | 27 | Intermediate | Common behavioral anti-patterns to avoid. |
| 23 | Behavioral Practice Roadmap (`/resources/interview-tips/behavioral-practice-roadmap/`) | 28 | Intermediate | Structured rehearsal schedule for behavioral stories. |
| 19 | Behavioral Big Tech Calibration (`/resources/interview-tips/behavioral-big-tech-calibration/`) | 29 | Advanced | Leveling signals across L4-L7 behavioral rubrics. |
| 24 | Behavioral Special Interview Types (`/resources/interview-tips/behavioral-special-interview-types/`) | 30 | Advanced | Bar-raiser, founder, and values-alignment rounds. |
| 18 | Architecture Review Defense (`/resources/interview-tips/architecture-review-defense/`) | 31 | Advanced | Defending past production designs under senior probing. |
| 29 | Engineering Strategy (`/resources/interview-tips/engineering-strategy/`) | 32 | Advanced | Org-wide technical strategy and multi-year roadmaps. |
| 34 | Staff Engineer Archetypes (`/resources/interview-tips/staff-engineer-archetypes/`) | 33 | Advanced | Staff+ scope, influence, and role calibration. |
| 33 | Salary Negotiation Playbook (`/resources/interview-tips/salary-negotiation-playbook/`) | 34 | Intermediate | Post-offer compensation negotiation guide. |
| 35 | Behavioral Story Template (`/resources/templates/behavioral-story-template/`) | 35 | Beginner | Learner worksheet for drafting STAR stories. |
| 50 | Practice Lld (`/resources/templates/practice-lld/`) | 36 | Intermediate | Learner practice worksheet for LLD problems. |
| 49 | Practice Hld (`/resources/templates/practice-hld/`) | 37 | Intermediate | Learner practice worksheet for HLD problems. |
| 48 | Practice Hld Core Concepts (`/resources/templates/practice-hld-core-concepts/`) | 38 | Intermediate | Practice drills for core distributed-systems concepts. |
| 47 | Practice Genai Hld (`/resources/templates/practice-genai-hld/`) | 39 | Advanced | Learner practice worksheet for GenAI HLD. |
| 51 | Practice Salary Negotiation (`/resources/templates/practice-salary-negotiation/`) | 40 | Intermediate | Role-play scenarios for offer negotiation. |
| 52 | Salary Negotiation Mock Scorecard (`/resources/templates/salary-negotiation-mock-scorecard/`) | 41 | Intermediate | Evaluation rubric pairing with negotiation practice. |
| 36 | Coding Pattern Pack Template (`/resources/templates/coding-pattern-pack-template/`) | 42 | Intermediate | Authoring template for coding packs. |
| 46 | Lld Template (`/resources/templates/lld-template/`) | 43 | Intermediate | Authoring template for standard LLD docs. |
| 45 | Lld Project Pack Template (`/resources/templates/lld-project-pack-template/`) | 44 | Intermediate | Authoring template for full LLD project packs. |
| 42 | Hld Concept Template (`/resources/templates/hld-concept-template/`) | 45 | Intermediate | Authoring template for HLD concept docs. |
| 44 | Hld Template (`/resources/templates/hld-template/`) | 46 | Intermediate | Authoring template for standard HLD docs. |
| 43 | Hld Project Pack Template (`/resources/templates/hld-project-pack-template/`) | 47 | Intermediate | Authoring template for full HLD project packs. |
| 39 | Genai Concept Template (`/resources/templates/genai-concept-template/`) | 48 | Advanced | Authoring template for GenAI concept docs. |
| 41 | Genai Lld Project Template (`/resources/templates/genai-lld-project-template/`) | 49 | Advanced | Authoring template for GenAI LLD projects. |
| 40 | Genai Hld Project Template (`/resources/templates/genai-hld-project-template/`) | 50 | Advanced | Authoring template for GenAI HLD projects. |
| 38 | Distributed Systems Architecture Rubric (`/resources/templates/distributed-systems-architecture-rubric/`) | 51 | Advanced | Reviewer rubric for distributed systems depth. |
| 53 | Topic Review Rubric (`/resources/templates/topic-review-rubric/`) | 52 | Advanced | Maintainer rubric for reviewing curriculum pages. |
| 37 | Curriculum Evidence Contract (`/resources/templates/curriculum-evidence-contract/`) | 53 | Advanced | Maintainer provenance and evidence contract. |

### `/quizzes/` (41 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 40 | Two Pointers Quiz (`/quizzes/two-pointers/`) | 1 | Beginner | Entry-level coding pattern quiz. |
| 38 | Sliding Window Quiz (`/quizzes/sliding-window/`) | 2 | Beginner | Builds on two pointers. |
| 8 | Binary Search Quiz (`/quizzes/binary-search/`) | 3 | Beginner | Foundational search quiz. |
| 31 | Monotonic Stack Quiz (`/quizzes/monotonic-stack/`) | 4 | Beginner | Stack-based linear scan quiz. |
| 9 | Bit Manipulation Quiz (`/quizzes/bit-manipulation/`) | 5 | Beginner | Low-level bitwise operations quiz. |
| 23 | Intervals Sweepline Quiz (`/quizzes/intervals-sweepline/`) | 6 | Intermediate | Interval merging and sweep-line events. |
| 19 | Heap Priority Queue Quiz (`/quizzes/heap-priority-queue/`) | 7 | Intermediate | Priority queue and Top-K patterns. |
| 7 | Bfs Dfs Quiz (`/quizzes/bfs-dfs/`) | 8 | Intermediate | Tree and grid traversal quiz. |
| 17 | Graph Algorithms Quiz (`/quizzes/graph-algorithms/`) | 9 | Intermediate | Shortest paths, topological sort, and SCCs. |
| 18 | Greedy Quiz (`/quizzes/greedy/`) | 10 | Intermediate | Greedy choice and interval scheduling. |
| 5 | Backtracking Quiz (`/quizzes/backtracking/`) | 11 | Intermediate | Combinatorial search and pruning. |
| 39 | Trie Quiz (`/quizzes/trie/`) | 12 | Intermediate | Prefix tree operations and applications. |
| 41 | Union Find Quiz (`/quizzes/union-find/`) | 13 | Intermediate | Disjoint-set connectivity quiz. |
| 15 | Dynamic Programming Quiz (`/quizzes/dynamic-programming/`) | 14 | Advanced | State transitions, knapsack, and DP optimization. |
| 32 | Networking Fundamentals Quiz (`/quizzes/networking-fundamentals/`) | 15 | Beginner | Core HTTP, TCP/UDP, and DNS concepts. |
| 33 | Os Concurrency Quiz (`/quizzes/os-concurrency/`) | 16 | Intermediate | Threads, locks, deadlocks, and synchronization. |
| 11 | Database Internals Quiz (`/quizzes/database-internals/`) | 17 | Intermediate | Indexing, ACID, isolation levels, and storage engines. |
| 36 | Security Auth Quiz (`/quizzes/security-auth/`) | 18 | Intermediate | AuthN/AuthZ, JWT, OAuth2, and TLS. |
| 24 | Lld Interview Framework Quiz (`/quizzes/lld-interview-framework/`) | 19 | Beginner | SOLID, OOP, and LLD interview structure. |
| 12 | Design Patterns Quiz (`/quizzes/design-patterns/`) | 20 | Intermediate | GoF pattern selection and trade-offs. |
| 25 | Lld Machine Coding Quiz (`/quizzes/lld-machine-coding/`) | 21 | Intermediate | Practical machine-coding constraints and extensibility. |
| 26 | Lld Projects Quiz (`/quizzes/lld-projects/`) | 22 | Intermediate | Applied LLD case-study questions. |
| 20 | Hld Concepts Quiz (`/quizzes/hld-concepts/`) | 23 | Intermediate | Core HLD building blocks. |
| 10 | Caching Strategies Quiz (`/quizzes/caching-strategies/`) | 24 | Intermediate | Cache-aside, write-through, and invalidation. |
| 3 | Api Gateway Rate Limiting Quiz (`/quizzes/api-gateway-rate-limiting/`) | 25 | Intermediate | Gateway routing and rate-limiting algorithms. |
| 37 | Sharding Partitioning Quiz (`/quizzes/sharding-partitioning/`) | 26 | Intermediate | Consistent hashing, shard keys, and hotspots. |
| 30 | Message Queues Streaming Quiz (`/quizzes/message-queues-streaming/`) | 27 | Intermediate | Pub/sub, Kafka partitions, and delivery semantics. |
| 22 | Infra Technologies Quiz (`/quizzes/infra-technologies/`) | 28 | Intermediate | Redis, Kafka, Postgres, Cassandra, and Elasticsearch choices. |
| 14 | Distributed Systems Core Quiz (`/quizzes/distributed-systems-core/`) | 29 | Advanced | CAP/PACELC, clocks, and replication trade-offs. |
| 13 | Distributed Storage Consensus Quiz (`/quizzes/distributed-storage-consensus/`) | 30 | Advanced | Raft, Paxos, quorums, and distributed commit. |
| 21 | Hld Projects Quiz (`/quizzes/hld-projects/`) | 31 | Advanced | End-to-end system design trade-offs. |
| 4 | Applied Ml System Design Quiz (`/quizzes/applied-ml-system-design/`) | 32 | Advanced | Feature stores, ranking, and online/offline ML serving. |
| 34 | Rag Vector Db Quiz (`/quizzes/rag-vector-db/`) | 33 | Intermediate | Chunking, embeddings, ANN indexes, and hybrid search. |
| 27 | Llm Agents Tool Use Quiz (`/quizzes/llm-agents-tool-use/`) | 34 | Intermediate | Tool calling, memory, and agent orchestration. |
| 28 | Llm Evaluation Safety Quiz (`/quizzes/llm-evaluation-safety/`) | 35 | Intermediate | Eval harnesses, guardrails, and safety benchmarks. |
| 16 | Genai System Design Quiz (`/quizzes/genai-system-design/`) | 36 | Advanced | End-to-end GenAI architecture trade-offs. |
| 29 | Llm Inference Optimization Quiz (`/quizzes/llm-inference-optimization/`) | 37 | Advanced | KV cache, PagedAttention, quantization, and batching. |
| 1 | Ai Coding Interview Quiz (`/quizzes/ai-coding-interview/`) | 38 | Intermediate | AI-assisted coding round practices. |
| 2 | Ai Coding Interviews Quiz (`/quizzes/ai-coding-interviews/`) | 39 | Intermediate | Overlaps with position 38; merge or differentiate. |
| 6 | Behavioral Interviews Quiz (`/quizzes/behavioral-interviews/`) | 40 | Beginner | STAR framing and leadership principles. |
| 35 | Salary Negotiation Quiz (`/quizzes/salary-negotiation/`) | 41 | Intermediate | Offer evaluation and negotiation tactics. |

### `/flashcards/` (28 units)

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 27 | Two Pointers (`/flashcards/two-pointers/`) | 1 | Beginner | Foundational coding pattern deck. |
| 25 | Sliding Window (`/flashcards/sliding-window/`) | 2 | Beginner | Builds on two pointers. |
| 7 | Binary Search (`/flashcards/binary-search/`) | 3 | Beginner | Core search invariants deck. |
| 17 | Heap / Priority Queue (`/flashcards/heap-priority-queue/`) | 4 | Intermediate | Heap operations and Top-K recall. |
| 6 | BFS / DFS (`/flashcards/bfs-dfs/`) | 5 | Intermediate | Tree and graph traversal recall. |
| 16 | Greedy (`/flashcards/greedy/`) | 6 | Intermediate | Greedy proof patterns. |
| 4 | Backtracking (`/flashcards/backtracking/`) | 7 | Intermediate | State-space search templates. |
| 26 | Trie (`/flashcards/trie/`) | 8 | Intermediate | Prefix-tree operations. |
| 28 | Union-Find (`/flashcards/union-find/`) | 9 | Intermediate | Disjoint-set recall. |
| 12 | Dynamic Programming (`/flashcards/dynamic-programming/`) | 10 | Advanced | DP state and recurrence recall. |
| 23 | Networking and Protocols (`/flashcards/networking-and-protocols/`) | 11 | Beginner | HTTP, TCP/UDP, DNS, and gRPC basics. |
| 8 | Database Internals (`/flashcards/database-internals/`) | 12 | Intermediate | B+ trees, LSM, ACID, and isolation levels. |
| 21 | LLD Concepts (`/flashcards/lld-concepts/`) | 13 | Beginner | OOP, SOLID, and class-design fundamentals. |
| 9 | Design Patterns (`/flashcards/design-patterns/`) | 14 | Intermediate | GoF pattern intent and trade-offs. |
| 22 | LLD Projects (`/flashcards/lld-projects/`) | 15 | Intermediate | Applied LLD design recall. |
| 18 | HLD Concepts (`/flashcards/hld-concepts/`) | 16 | Intermediate | Core HLD building blocks. |
| 20 | Infrastructure Technologies (`/flashcards/infra-technologies/`) | 17 | Intermediate | Redis, Kafka, Postgres, Cassandra, and Elasticsearch facts. |
| 11 | Distributed Systems Core (`/flashcards/distributed-systems-core/`) | 18 | Advanced | CAP/PACELC, clocks, and replication. |
| 10 | Distributed Storage Consensus (`/flashcards/distributed-storage-consensus/`) | 19 | Advanced | Raft, Paxos, quorums, and 2PC/Saga. |
| 19 | HLD Projects (`/flashcards/hld-projects/`) | 20 | Advanced | End-to-end architecture recall. |
| 3 | Applied ML System Design (`/flashcards/applied-ml-system-design/`) | 21 | Advanced | ML serving, ranking, and feature stores. |
| 14 | GenAI RAG and Vectors (`/flashcards/genai-rag-and-vectors/`) | 22 | Intermediate | Chunking, embeddings, and vector DBs. |
| 15 | GenAI System Design (`/flashcards/genai-system-design/`) | 23 | Advanced | End-to-end GenAI architecture recall. |
| 13 | GenAI Inference Serving (`/flashcards/genai-inference-serving/`) | 24 | Advanced | KV cache, continuous batching, and quantization. |
| 1 | AI Coding Interview (`/flashcards/ai-coding-interview/`) | 25 | Intermediate | AI-assisted coding workflow recall. |
| 2 | AI Coding Interviews (`/flashcards/ai-coding-interviews/`) | 26 | Intermediate | Overlaps with position 25; merge or differentiate. |
| 5 | Behavioral Interviews (`/flashcards/behavioral-interviews/`) | 27 | Beginner | STAR framing and behavioral prompts. |
| 24 | Salary Negotiation (`/flashcards/salary-negotiation/`) | 28 | Intermediate | Compensation negotiation recall. |

### `/interview/` (104 units)

Note: The live `/interview/` page mixes featured HLD items (1-4), behavioral (5-7), LLD A-Z (8-59), coding packs (60-69), HLD (70-80), GenAI HLD (81-94), and more HLD A-Z (95-104). The proposed order groups by track (Coding -> LLD -> HLD -> GenAI HLD -> Behavioral) and orders beginner-to-advanced within each track.

| Current position | Unit | Proposed position | Level | Reason |
|---|---|---|---|---|
| 60 | Two Pointers Pack (`/interview/coding/two-pointers-pack/`) | 1 | Beginner | First coding interview pack; no prerequisites. |
| 61 | Sliding Window Pack (`/interview/coding/sliding-window-pack/`) | 2 | Beginner | Builds on two pointers. |
| 62 | Binary Search Pack (`/interview/coding/binary-search-pack/`) | 3 | Beginner | Foundational search-space pack. |
| 67 | Heap / Priority Queue Pack (`/interview/coding/heap-priority-queue-pack/`) | 4 | Intermediate | Top-K and scheduling interview pack. |
| 63 | BFS/DFS Pack (`/interview/coding/bfs-dfs-pack/`) | 5 | Intermediate | Tree and graph traversal pack. |
| 65 | Greedy Pack (`/interview/coding/greedy-pack/`) | 6 | Intermediate | Greedy interval and optimization pack. |
| 66 | Backtracking Pack (`/interview/coding/backtracking-pack/`) | 7 | Intermediate | Combinatorial search pack. |
| 68 | Trie Pack (`/interview/coding/trie-pack/`) | 8 | Intermediate | Prefix-matching pack. |
| 69 | Union-Find Pack (`/interview/coding/union-find-pack/`) | 9 | Intermediate | Graph connectivity pack. |
| 64 | Dynamic Programming Pack (`/interview/coding/dynamic-programming-pack/`) | 10 | Advanced | Hardest coding interview pack. |
| 54 | Tic Tac Toe (`/interview/lld/tic-tac-toe/`) | 11 | Beginner | Simplest LLD interview prompt. |
| 13 | Connect Four (`/interview/lld/connect-four/`) | 12 | Beginner | Extends grid game logic. |
| 48 | Snake And Ladder (`/interview/lld/snake-and-ladder/`) | 13 | Beginner | Simple board-state LLD prompt. |
| 14 | Deck Of Cards (`/interview/lld/deck-of-cards/`) | 14 | Beginner | Clean OOP modeling prompt. |
| 40 | Parking Lot (`/interview/lld/parking-lot/`) | 15 | Beginner | Most common beginner LLD prompt; buried at 40 today. |
| 56 | Vending Machine (`/interview/lld/vending-machine/`) | 16 | Beginner | Introductory State-pattern LLD prompt. |
| 31 | Lru Cache (`/interview/lld/lru-cache/`) | 17 | Beginner | Core data-structure LLD prompt. |
| 53 | Text Editor (`/interview/lld/text-editor/`) | 18 | Intermediate | Command/Memento undo-redo prompt. |
| 27 | Library Management (`/interview/lld/library-management/`) | 19 | Intermediate | Multi-entity CRUD and borrowing rules. |
| 9 | Amazon Locker (`/interview/lld/amazon-locker/`) | 20 | Intermediate | Size-matching allocation prompt. |
| 30 | Logging Framework (`/interview/lld/logging-framework/`) | 21 | Intermediate | Chain of Responsibility + thread-safe sinks. |
| 10 | Atm System (`/interview/lld/atm-system/`) | 22 | Intermediate | State + cash-dispensing chain prompt. |
| 17 | Elevator System (`/interview/lld/elevator-system/`) | 23 | Intermediate | Scheduling and concurrency prompt. |
| 52 | Task Planner (`/interview/lld/task-planner/`) | 24 | Intermediate | Task dependencies and state transitions. |
| 39 | Online Shopping Cart (`/interview/lld/online-shopping-cart/`) | 25 | Intermediate | Cart, discounts, and checkout rules. |
| 24 | Inventory Management (`/interview/lld/inventory-management/`) | 26 | Intermediate | Stock reservation and concurrency. |
| 32 | Meeting Room Scheduler (`/interview/lld/meeting-room-scheduler/`) | 27 | Intermediate | Interval scheduling prompt. |
| 34 | Movie Ticket Booking (`/interview/lld/movie-ticket-booking/`) | 28 | Intermediate | Seat-hold locking prompt. |
| 22 | Hotel Reservation (`/interview/lld/hotel-reservation/`) | 29 | Intermediate | Date-range booking prompt. |
| 21 | Hotel Management System (`/interview/lld/hotel-management-system/`) | 30 | Intermediate | Broader hotel domain prompt. |
| 11 | Car Rental (`/interview/lld/car-rental/`) | 31 | Intermediate | Fleet reservation and billing. |
| 45 | Restaurant Management (`/interview/lld/restaurant-management/`) | 32 | Intermediate | Table and order workflow prompt. |
| 12 | Chess Game (`/interview/lld/chess-game/`) | 33 | Intermediate | Complex move rules in single-process OOP. |
| 50 | Splitwise (`/interview/lld/splitwise/`) | 34 | Intermediate | Balance graph and debt simplification. |
| 16 | Dynamic Config Service (`/interview/lld/dynamic-config-service/`) | 35 | Intermediate | Feature-flag rules and listeners. |
| 36 | Notification Service (`/interview/lld/notification-service/`) | 36 | Intermediate | Multi-channel dispatch and retries. |
| 38 | Online Code Judge (`/interview/lld/online-code-judge/`) | 37 | Intermediate | Queue, sandbox runner, and verdicts. |
| 20 | Food Delivery Platform (`/interview/lld/food-delivery-platform/`) | 38 | Intermediate | Order and courier matching lifecycle. |
| 47 | Rideshare Matching Engine (`/interview/lld/rideshare-matching-engine/`) | 39 | Intermediate | Proximity matching and dispatch. |
| 55 | Unix Vfs (`/interview/lld/unix-vfs/`) | 40 | Intermediate | Inode and directory hierarchy. |
| 18 | File System (`/interview/lld/file-system/`) | 41 | Advanced | Extends VFS with blocks and permissions. |
| 19 | Finite State Machine (`/interview/lld/finite-state-machine/`) | 42 | Advanced | Generic transition engine with guards. |
| 35 | Multi Policy Cache (`/interview/lld/multi-policy-cache/`) | 43 | Advanced | Pluggable eviction policies + concurrency. |
| 44 | Rate Limiter (`/interview/lld/rate-limiter/`) | 44 | Advanced | Token/sliding-window concurrency prompt. |
| 15 | Distributed Counter (`/interview/lld/distributed-counter/`) | 45 | Advanced | Sharded counter contention prompt. |
| 33 | Message Queue (`/interview/lld/message-queue/`) | 46 | Advanced | Persistent queue, acks, and DLQ. |
| 58 | Webhook Dispatcher (`/interview/lld/webhook-dispatcher/`) | 47 | Advanced | Retries, signing, and circuit breaking. |
| 25 | Job Scheduler (`/interview/lld/job-scheduler/`) | 48 | Advanced | Delayed queue and worker pool. |
| 26 | Key Value Store Lsm (`/interview/lld/key-value-store-lsm/`) | 49 | Advanced | WAL, memtable, and SSTable compaction. |
| 46 | Ride Sharing System (`/interview/lld/ride-sharing-system/`) | 50 | Advanced | End-to-end matching and trip state. |
| 37 | Online Auction (`/interview/lld/online-auction/`) | 51 | Advanced | Concurrent bidding and anti-sniping. |
| 41 | Payment Gateway Router (`/interview/lld/payment-gateway-router/`) | 52 | Advanced | PSP failover and idempotency. |
| 42 | Payment System (`/interview/lld/payment-system/`) | 53 | Advanced | Ledger and reconciliation LLD. |
| 43 | Price Tracking Service (`/interview/lld/price-tracking-service/`) | 54 | Advanced | Scheduled tracking and alert triggers. |
| 51 | Stack Overflow (`/interview/lld/stack-overflow/`) | 55 | Advanced | Q&A, voting, and search domain. |
| 28 | Linkedin Connection (`/interview/lld/linkedin-connection/`) | 56 | Advanced | Social graph BFS and degrees of separation. |
| 23 | Instagram Core (`/interview/lld/instagram-core/`) | 57 | Advanced | Media, follows, and feed LLD. |
| 29 | Live Comments (`/interview/lld/live-comments/`) | 58 | Advanced | High-throughput live comment fanout. |
| 49 | Social Post Search (`/interview/lld/social-post-search/`) | 59 | Advanced | Inverted index and ranked search. |
| 8 | Ad Click Aggregator (`/interview/lld/ad-click-aggregator/`) | 60 | Advanced | Windowed click aggregation. |
| 57 | Web Crawler (`/interview/lld/web-crawler/`) | 61 | Advanced | Politeness, dedup, and worker pool. |
| 59 | Youtube Top K (`/interview/lld/youtube-top-k/`) | 62 | Advanced | Streaming heavy-hitter Top-K. |
| 70 | URL Shortener (`/interview/hld/url-shortener/`) | 63 | Beginner | Entry-level HLD interview prompt. |
| 71 | Scaling Patterns (Reads/Writes/Blobs/Async) (`/interview/hld/scaling-patterns/`) | 64 | Intermediate | Foundational scaling patterns synthesis. |
| 76 | Distributed Cache (`/interview/hld/distributed-cache/`) | 65 | Intermediate | Core caching HLD prompt. |
| 100 | News Feed (`/interview/hld/news-feed/`) | 66 | Intermediate | Fan-out trade-offs HLD prompt. |
| 103 | Ticketing Platform (`/interview/hld/ticketing-platform/`) | 67 | Intermediate | High-contention seat booking HLD. |
| 101 | Quick Commerce Delivery (`/interview/hld/quick-commerce-delivery/`) | 68 | Intermediate | Dark-store and dispatch HLD. |
| 72 | Ride Sharing (`/interview/hld/ride-sharing/`) | 69 | Intermediate | Spatial matching and trip HLD. |
| 104 | Video Recommendations (`/interview/hld/video-recommendations/`) | 70 | Intermediate | Two-stage recommendation HLD. |
| 80 | Metrics Monitoring (`/interview/hld/metrics-monitoring/`) | 71 | Intermediate | Time-series ingestion and alerting HLD. |
| 102 | Realtime Metrics Platform (`/interview/hld/realtime-metrics-platform/`) | 72 | Advanced | High-cardinality streaming metrics HLD. |
| 79 | Job Scheduler (`/interview/hld/job-scheduler/`) | 73 | Advanced | Distributed scheduler HLD. |
| 78 | Web Crawler (`/interview/hld/web-crawler/`) | 74 | Advanced | Distributed web crawler HLD. |
| 95 | Ad Click Aggregator (`/interview/hld/ad-click-aggregator/`) | 75 | Advanced | Streaming ad-click aggregation HLD. |
| 3 | Social Post Search (`/interview/hld/social-post-search/`) | 76 | Advanced | Real-time search index HLD. |
| 4 | Price Tracking Service (`/interview/hld/price-tracking-service/`) | 77 | Advanced | Distributed price-tracking HLD. |
| 2 | Live Comments (`/interview/hld/live-comments/`) | 78 | Advanced | High-fanout live comments HLD. |
| 1 | Online Auction (`/interview/hld/online-auction/`) | 79 | Advanced | Strict-ordering auction HLD. |
| 73 | Video Streaming (`/interview/hld/video-streaming/`) | 80 | Advanced | Transcoding and CDN streaming HLD. |
| 97 | Bot Detection (`/interview/hld/bot-detection/`) | 81 | Intermediate | Edge bot-detection HLD. |
| 96 | Bot Detection Platform (`/interview/hld/bot-detection-platform/`) | 82 | Advanced | Real-time ML bot-detection platform HLD. |
| 99 | Content Moderation (`/interview/hld/content-moderation/`) | 83 | Intermediate | Moderation pipeline HLD. |
| 98 | Content Moderation Platform (`/interview/hld/content-moderation-platform/`) | 84 | Advanced | Multi-modal moderation platform HLD. |
| 77 | Payment System (`/interview/hld/payment-system/`) | 85 | Advanced | Ledger and payment reliability HLD. |
| 74 | Brokerage Platform (`/interview/hld/brokerage-platform/`) | 86 | Advanced | Order management and settlement HLD. |
| 75 | Collaborative Doc Editor (`/interview/hld/collaborative-doc-editor/`) | 87 | Advanced | OT/CRDT collaborative editing HLD. |
| 81 | Document Q&A (RAG) (`/interview/genai-hld/document-qa-rag/`) | 88 | Intermediate | Entry-level GenAI HLD prompt. |
| 82 | Multi-Tenant Chat Assistant (`/interview/genai-hld/multi-tenant-chat-assistant/`) | 89 | Intermediate | Multi-tenant streaming chat HLD. |
| 93 | Text-to-SQL Analytics Assistant (`/interview/genai-hld/text-to-sql-assistant/`) | 90 | Intermediate | Schema-grounded SQL generation HLD. |
| 86 | Semantic Retrieval Platform (`/interview/genai-hld/semantic-retrieval-platform/`) | 91 | Advanced | High-QPS hybrid retrieval HLD. |
| 89 | AI Search Engine (`/interview/genai-hld/ai-search-engine/`) | 92 | Advanced | Search + RAG synthesis HLD. |
| 88 | Multi-Tenant Enterprise RAG (`/interview/genai-hld/multi-tenant-enterprise-rag/`) | 93 | Advanced | ACL-aware enterprise RAG HLD. |
| 83 | AI Coding Copilot (`/interview/genai-hld/ai-coding-copilot/`) | 94 | Advanced | Low-latency code completion HLD. |
| 84 | Agentic Workflow Orchestrator (`/interview/genai-hld/agentic-workflow-orchestrator/`) | 95 | Advanced | Multi-step agent orchestration HLD. |
| 94 | Real-Time Voice Assistant (`/interview/genai-hld/voice-assistant/`) | 96 | Advanced | Streaming ASR/LLM/TTS voice HLD. |
| 85 | LLM Evaluation & Benchmark Platform (`/interview/genai-hld/llm-eval-benchmark-platform/`) | 97 | Intermediate | Offline/online LLM eval HLD. |
| 92 | Recommendation Feature Store (`/interview/genai-hld/recommendation-feature-store/`) | 98 | Advanced | Real-time feature store HLD. |
| 90 | LoRA Fine-Tuning Pipeline (`/interview/genai-hld/fine-tuning-pipeline/`) | 99 | Advanced | Distributed LoRA training HLD. |
| 91 | LLM Inference Serving Platform (`/interview/genai-hld/inference-serving-platform/`) | 100 | Advanced | Multi-model GPU serving HLD. |
| 87 | LLM Inference Serving Engine (`/interview/genai-hld/llm-inference-serving-engine/`) | 101 | Advanced | Engine-level KV cache and batching HLD. |
| 5 | Behavioral Big Three (`/interview/behavioral/behavioral-big-three/`) | 102 | Intermediate | Core behavioral interview stories. |
| 6 | Leadership Deep Dive (`/interview/behavioral/behavioral-leadership-deep-dive/`) | 103 | Advanced | Senior/staff leadership behavioral round. |
| 7 | Special Interview Rounds (`/interview/behavioral/behavioral-special-rounds/`) | 104 | Advanced | Bar-raiser and specialized behavioral rounds. |

## Not checked

- Client-side rendering, interactive filters, search modal ordering, and mobile layout on the live site (static HTML crawl only).
- Visual rendering of Mermaid diagrams on any page.
- Full-text reading of all 657 individual Markdown source files; level proposals rely on `LEVEL-RUBRIC.md`, `apps/portal/src/content/registry.ts`, `P1-X07.extra.md`, and spot-checked source files (`00-theory/big-data-structures/README.md`, `case-studies/diagrams/README.md`).
- Individual page checks (word count, h1 count, dead links, previous/next links) covered by page-chunk tasks.

## Round B

### Round A verification

| Round A ID | Verdict | Note |
|---|---|---|
| P1-X07-F01 | NOT REPRODUCIBLE | Step 1 checked the Markdown index and rubric, not the portal registry or rendered `/theory/` page. The supplied crawl pack contained no crawl records. |
| P1-X07-F02 | NOT REPRODUCIBLE | Step 1 did not inspect portal discovery or rendered unit cards; the supplied crawl pack contained no crawl records. |
| P1-X07-F03 | NOT REPRODUCIBLE | Step 1 checked the patterns Markdown index, not the portal registry or rendered `/patterns/` ordering and level metadata. |
| P1-X07-F04 | NOT REPRODUCIBLE | Step 1 checked the LLD Markdown catalog and Quick Start, not the portal registry or rendered group positions, duplicate pairs, or registry levels. |
| P1-X07-F05 | NOT REPRODUCIBLE | Step 1 checked the HLD Markdown catalog, not the portal registry or rendered `/hld/` list and slug fallbacks. |
| P1-X07-F06 | NOT REPRODUCIBLE | Step 1 checked the HLD-concepts Markdown index, not the portal registry or rendered `/hld-concepts/` order and difficulty metadata. |
| P1-X07-F07 | NOT REPRODUCIBLE | Step 1 checked the GenAI Markdown index, not the portal registry or rendered `/genai/` units and difficulty metadata. |
| P1-X07-F08 | NOT REPRODUCIBLE | Step 1 checked the coding Markdown index, not the portal's rendered link count, canonical URLs, or registry levels. |
| P1-X07-F09 | NOT REPRODUCIBLE | Step 1 checked the case-studies Markdown index, not the portal registry or rendered `/case-studies/` list and difficulty metadata. |
| P1-X07-F10 | NOT REPRODUCIBLE | Step 1 did not inspect portal directory discovery or the rendered `/case-studies/diagrams/` route; the crawl pack contained no crawl records. |
| P1-X07-F11 | NOT REPRODUCIBLE | Step 1 checked `resources/README.md`, not the portal registry or the 53 rendered `/resources/` units and their positions. |
| P1-X07-F12 | NOT REPRODUCIBLE | Step 1 checked `quizzes/README.md`, not the portal registry or rendered quiz order/duplicate routes. |
| P1-X07-F13 | NOT REPRODUCIBLE | Step 1 checked `flashcards/README.md`, not the portal registry or rendered deck order and difficulty metadata. |
| P1-X07-F14 | NOT REPRODUCIBLE | Step 1 did not inspect the portal interview index or its rendered units; the supplied crawl pack contained no crawl records. |

### Round A-missed findings

| ID | Page or unit | Severity | Evidence | Recommended fix |
|---|---|---|---|---|
| P1-X07-B01 | `00-theory/README.md` | P1 | The section table places Advanced Distributed Systems immediately after OOP, before Complexity Analysis and several intermediate foundations; “Distributed Systems” also appears twice. The Navigation Index puts Deadlock Theory before Client-Server Architecture, while the page's beginner path starts Complexity → OOP → Networking → Databases → System Design. | Align the primary index with the stated beginner path, move advanced material after its prerequisites, and remove or clarify the duplicate Distributed Systems entry. |
| P1-X07-B02 | `02-lld-projects/README.md` | P1 | The 61-project catalog gives every project ⭐⭐⭐ and lists them alphabetically. `QUICK-START.md` separately calls Parking Lot/Tic-Tac-Toe/Vending Machine beginner, Library/Elevator/Hotel Booking/Movie Ticket/Inventory intermediate, and Chess/Splitwise/Ride Sharing advanced. | Reconcile the LLD index difficulty labels with the study guide and order the catalog by prerequisite and design depth, not A–Z. |
| P1-X07-B03 | `03-hld-concepts/README.md` | P1 | The Learning Dependencies table says CAP Theorem requires Database Replication, but Recommended Learning Order puts CAP first. The concepts table itself has category grouping, not a consistent unit-level progression. | Reconcile the dependency map and learning sequence; place each concept only after its stated prerequisites and assign levels from unit content. |
| P1-X07-B04 | `case-studies/README.md` | P1 | The Available Case Studies table lists 18 studies, while Learning Path lists only 13. It omits Discord, Snowflake, Meta, and Shopify; its numbering also uses `10.5` between 10 and 11. | Add the omitted studies at positions justified by their prerequisites/depth and normalize the sequence numbering. |
| P1-X07-B05 | `05-coding-problems/README.md` | P2 | The “19 Algorithm Patterns” order puts Binary Search and BFS/DFS before DP/Greedy/Backtracking and places Linked List/Stack later; the separate 2-Week Plan puts Prefix Sum in Week 1 and BFS/DFS/Graph/DP in Week 2. | Publish one primary progression consistent with prerequisites and make the overview and study plan agree. |
| P1-X07-B06 | `04-hld-projects/README.md` | P2 | The project catalog shows difficulty stars but no learner path for its 53 systems; the accumulated catalog order alone does not explain prerequisites or why a system belongs earlier/later. | Add a beginner-to-advanced route with a short prerequisite-based reason per project, retaining the catalog as a lookup if useful. |

### Level-proposal disagreements

| Unit | Round A proposal | Round B evidence and proposal |
|---|---|---|
| Chess Game (`02-lld-projects/chess-game/`) | Re-level from Advanced to Intermediate (P1-X07-F04). | The inspected `QUICK-START.md` places Chess in its Advanced LLD examples. Retain Advanced unless the project content provides evidence to reclassify it. |
| Splitwise (`02-lld-projects/splitwise/`) | Re-level from Advanced to Intermediate (P1-X07-F04). | The inspected `QUICK-START.md` places Splitwise in its Advanced LLD examples. Retain Advanced unless the project content provides evidence to reclassify it. |

Round B did not independently verify portal routes, registry metadata, or the per-unit content behind the proposed levels; those remain not checked.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|

P0 rows re-checked: 2.
- P1-X07-F08: no URL in the row; claim rests on the evidence pack and source files, not re-fetched
- P1-X07-F10: no URL in the row; claim rests on the evidence pack and source files, not re-fetched
