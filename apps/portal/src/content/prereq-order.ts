/**
 * Prerequisite order taken from the 2026-12-05 site audit. Where a report gives an
 * order, it overrides the level order in unit-order.ts for that section.
 */

/**
 * Case studies: P1-CASESTUDIES-02-F13 (and the ordering notes in -02 and -03).
 * Track by track: Feeds and Caching, Streaming, Real-time and Marketplace,
 * Commerce, Consistency and OLAP, GenAI.
 */
export const CASE_STUDY_ORDER: readonly string[] = [
  "twitter-timeline",
  "instagram-feed",
  "linkedin-feed",
  "meta-memcache-tao",
  "netflix-streaming",
  "youtube-video",
  "spotify-streaming",
  "whatsapp-messaging",
  "discord-messaging-storage",
  "uber-realtime",
  "airbnb-search",
  "amazon-orders",
  "shopify-flash-sale",
  "stripe-ledger-engine",
  "google-spanner-truetime",
  "snowflake-data-warehouse",
  "chatgpt-inference",
  "github-copilot",
];

/** GenAI HLD projects in prerequisite order; retired safety pages stay out of this active list. */
export const GENAI_HLD_ORDER: readonly string[] = [
  "ai-search-engine",
  "semantic-retrieval-platform",
  "document-qa-rag",
  "fine-tuning-pipeline",
  "llm-inference-serving-engine",
  "inference-serving-platform",
  "llm-eval-benchmark-platform",
  "recommendation-feature-store",
  "multi-tenant-enterprise-rag",
  "multi-tenant-chat-assistant",
  "text-to-sql-assistant",
  "voice-assistant",
  "agentic-workflow-orchestrator",
  "ai-coding-copilot",
];

/**
 * GenAI concepts: every before/after rule for concept pages in P1-GENAI-01
 * (F10, F17, F21, F27, F33, F39, F45), P1-GENAI-02 ("Ordering Recommendations")
 * and P1-GENAI-03 (F10, F11, F12, F13). tests/site-prereq-order.test.mjs lists
 * the rules page by page and checks this order against all of them.
 * This is one order that satisfies them all; the reports do not fix it uniquely,
 * so pages with no rule between them sit in an arbitrary but stable place.
 */
export const GENAI_CONCEPT_ORDER: readonly string[] = [
  "token-cost-latency",
  "vector-databases",
  "rope-positional-embedding",
  "prompting-tools-agents",
  "streaming-kv-cache",
  "rag-architecture",
  "model-routing-orchestration",
  "attention-variants-gqa-mqa",
  "ml-generalization",
  "fine-tuning-and-adaptation",
  "llm-system-design",
  "model-adaptation-lora",
  "safety-governance",
  "inference-serving",
  "llm-evaluation",
  "safety-eval",
  "genai-design-patterns",
  "llmops-observability",
  "agents-mcp-memory",
  "dpo-preference-optimization",
];

/**
 * Flashcard decks: one order for P1-FLASHCARDS-01 (F02 and order notes), -02
 * ("Order proposals") and -03 ("Order proposals"), in the track order the reports
 * give: Coding, LLD, HLD foundations and core, HLD projects, GenAI, Behavioral.
 * The three reports contradict each other on five points; this order picks one
 * side of each and breaks seven report rules on purpose. The PR body and
 * tests/site-flashcard-order.test.mjs list them.
 */
export const FLASHCARD_DECK_ORDER: readonly string[] = [
  "two-pointers",
  "sliding-window",
  "binary-search",
  "heap-priority-queue",
  "greedy",
  "bfs-dfs",
  "backtracking",
  "trie",
  "union-find",
  "dynamic-programming",
  "lld-concepts",
  "design-patterns",
  "lld-projects",
  "networking-and-protocols",
  "database-internals",
  "hld-concepts",
  "infra-technologies",
  "distributed-systems-core",
  "distributed-storage-consensus",
  "hld-projects",
  "applied-ml-system-design",
  "genai-rag-and-vectors",
  "genai-system-design",
  "genai-inference-serving",
  "ai-coding-interview",
  "ai-coding-interviews",
  "behavioral-interviews",
  "salary-negotiation",
];

/**
 * Design patterns: learning order inside a level, per category. Levels still come
 * first (unit-levels.ts); this list only orders pages that share a level.
 * Creational and behavioral follow each category README's "Recommended Learning
 * Order" (P1-PATTERNS-02-F09 points at the creational one). The structural README
 * has none, so structural follows the Phase 1 to 4 sequence in
 * 01-design-patterns/README.md. This is an editorial application of the audit's
 * "use a deliberate learning sequence" findings (P1-PATTERNS-01-F03,
 * P1-PATTERNS-03-F04), not an order the audit spells out.
 */
export const PATTERN_ORDER: readonly string[] = [
  "creational/singleton",
  "creational/factory-method",
  "creational/builder",
  "creational/prototype",
  "creational/abstract-factory",
  "structural/decorator",
  "structural/adapter",
  "structural/facade",
  "structural/flyweight",
  "structural/proxy",
  "structural/bridge",
  "structural/composite",
  "behavioral/strategy",
  "behavioral/observer",
  "behavioral/command",
  "behavioral/template-method",
  "behavioral/state",
  "behavioral/iterator",
  "behavioral/chain-of-responsibility",
  "behavioral/mediator",
  "behavioral/memento",
  "behavioral/visitor",
  "behavioral/interpreter",
];

/**
 * HLD concepts: order inside a level (unit-levels.ts decides the level first).
 * Editorial application of the audit's findings, built from: the "Recommended
 * Learning Order" in 03-hld-concepts/README.md (16 pages plus 15.5 Object
 * Storage) and every order finding in P1-HLDCONCEPTS-02 to -09 (02 F03, 03 F04,
 * 04 F09 to F16, 05 F02, 06 F05, 07 F02 to F07, 08 F09, 09 F03). Pages with no
 * rule keep folder-name order after the listed ones. pattern-selection is last
 * (06 F05: "near the end as a synthesis"), which departs from README position
 * 12. A rule between two pages of different levels cannot hold inside a level,
 * so the level order wins; the test lists those pairs.
 */
export const HLD_CONCEPT_ORDER: readonly string[] = [
  "cap-theorem",
  "sql-vs-nosql",
  "caching",
  "dns",
  "load-balancing",
  "database-replication",
  "data-partitioning",
  "database-sharding",
  "message-queues",
  "consistent-hashing",
  "rate-limiting",
  "idempotency",
  "distributed-transactions",
  "cdn",
  "read-scaling",
  "write-scaling",
  "large-blob-handling",
  "object-storage",
  "long-running-tasks",
  "api-design",
  "api-gateway",
  "cache-invalidation-patterns",
  "cassandra",
  "contention-control",
  "database-isolation-levels",
  "database-live-resharding",
  "distributed-consensus-raft",
  "distributed-coordination",
  "distributed-rate-limiting-scale",
  "distributed-transactions-saga-outbox",
  "distributed-unique-id",
  "dynamodb",
  "search-systems",
  "elasticsearch",
  "message-queue-evolution",
  "kafka",
  "flink",
  "logical-clocks-truetime",
  "microservice-security",
  "microservices-communication",
  "monitoring-observability",
  "mlops",
  "mongodb",
  "multi-region-active-active",
  "mysql",
  "network-protocol-evolution",
  "nosql-databases",
  "observability",
  "pacelc-theorem",
  "relational-databases",
  "postgresql",
  "real-time-updates",
  "redis",
  "resilience",
  "resilience-patterns",
  "service-discovery",
  "sql-fundamentals",
  "storage-engine-internals",
  "stream-processing",
  "time-series-databases",
  "websockets",
  "workflow-orchestration",
  "zookeeper",
  "pattern-selection",
];

/**
 * Theory pages: order inside one topic area and level (unit-levels.ts decides the
 * level, orderByLevel keeps each topic area together). Built from every order
 * finding in P1-THEORY-01 to -12 (01 F13, 03 F10 to F12, 04 F15, 05 F02, 06 F10,
 * 07 F03, 08 F03 and F04, 09 F02, 10 F08, 11 F11, 12 F03). Areas with no finding
 * keep their folder-name order. A rule between two pages of different levels
 * cannot hold inside a level, so level wins; the test lists those pairs.
 * Keys are "area/slug".
 */
export const THEORY_PAGE_ORDER: readonly string[] = [
  "big-data-structures/merkle-tree",
  "big-data-structures/README",
  "big-data-structures/trie",
  "cheat-sheets/complexity-reference",
  "cheat-sheets/design-tradeoffs",
  "cheat-sheets/interview-followups",
  "cheat-sheets/lld-patterns-guide",
  "cheat-sheets/performance-numbers",
  "complexity-analysis/big-o-notation",
  "complexity-analysis/common-complexities",
  "concurrency/deadlock-theory-and-coffman-conditions",
  "concurrency/synchronization-primitives-and-barriers",
  "concurrency/lock-free-data-structures-and-aba",
  "concurrency/ring-buffers",
  "data-structures/inverted-indexes-and-roaring-bitmaps",
  "data-structures/b-trees-and-b-plus-trees",
  "data-structures/ring-buffers-and-gorilla-compression",
  "data-structures/spatial-and-multidimensional-indexing",
  "data-structures/advanced-hash-tables",
  "data-structures/big-data-structures",
  "database-concepts/database-normalization-theory",
  "database-concepts/b-plus-tree-indexing-and-latch-crabbing",
  "database-concepts/aries-recovery-algorithm",
  "database-concepts/sql-vs-nosql",
  "database-concepts/acid-properties",
  "database-concepts/data-modeling",
  "database-concepts/indexing",
  "database-concepts/replication",
  "database-concepts/sharding",
  "database-concepts/rum-conjecture",
  "database-concepts/change-data-capture",
  "database-concepts/columnar-storage",
  "distributed-systems/time-clocks-and-ordering",
  "distributed-systems/wal-and-lsm-trees",
  "distributed-systems/paxos-consensus-variants",
  "distributed-systems/quorum-consistency-and-anti-entropy",
  "distributed-systems/raft-consensus-protocol",
  "distributed-systems/two-phase-and-three-phase-commit",
  "distributed-systems/logical-time-and-vector-clocks",
  "distributed-systems/crdt-foundations",
  "distributed-systems/crdt-conflict-free-replicated-data-types",
  "distributed-systems/kafka-storage-internals",
  "distributed-systems/swim-gossip-protocol",
  "distributed-systems/atomic-commit-2pc-3pc",
  "distributed-systems/fallacies-of-distributed-computing",
  "distributed-systems/paxos-consensus-family",
  "networking-basics/networking-essentials",
  "networking-basics/http-https",
  "networking-basics/rest-api-design",
  "networking-basics/websockets",
  "networking-basics/grpc",
  "networking-basics/tcp-udp-and-congestion-control",
  "oop-principles/solid-principles",
  "oop-principles/composition-vs-inheritance",
  "oop-principles/encapsulation-abstraction",
  "oop-principles/dry-kiss-yagni",
  "security-and-auth/application-security-and-threat-modeling",
  "security-and-auth/authentication-sessions-and-jwts",
  "security-and-auth/cryptography-tls-and-password-hashing",
  "security-and-auth/oauth2-and-oidc-protocols",
  "security-and-auth/authorization-rbac-abac-rebac",
  "system-design-fundamentals/client-server-architecture",
  "system-design-fundamentals/horizontal-vs-vertical-scaling",
  "system-design-fundamentals/sync-vs-async",
  "system-design-fundamentals/monolith-vs-microservices",
  "system-design-fundamentals/stateless-vs-stateful",
  "system-design-fundamentals/cap-theorem",
  "system-design-fundamentals/pacelc-theorem",
  "system-design-fundamentals/back-of-envelope",
  "system-design-fundamentals/concurrency-in-lld",
  "system-design-fundamentals/memory-models-and-cache-coherence",
  "system-design-fundamentals/flp-impossibility",
  "system-design-fundamentals/distributed-snapshots-chandy-lamport",
  "system-design-fundamentals/byzantine-fault-tolerance",
  "system-design-fundamentals/concurrency-paradigms",
  "system-design-fundamentals/system-design-interview-delivery-framework",
  "system-design-fundamentals/lambda-vs-kappa-architecture",
];

/**
 * Coding topics: order inside a level (unit-levels.ts decides the level first).
 * Built from every order finding in P1-CODING-01 to -04 (01 F06 F16 F24 F28 F32,
 * 02 F15 F16, 03 F15 to F22, 04 F14 to F17) and the README 2-Week Plan. The 10
 * un-numbered reading-note folders have the same topic as a numbered pack and
 * take the same rules. Merging the duplicates is a separate fix. Rules between
 * pages of different levels cannot hold inside a level, so level wins; the test
 * lists those pairs. Conflicting findings are listed in the PR body.
 */
export const CODING_TOPIC_ORDER: readonly string[] = [
  "01-two-pointers",
  "two-pointers",
  "02-sliding-window",
  "sliding-window",
  "15-prefix-sum",
  "06-binary-search",
  "binary-search",
  "05-linked-list",
  "04-stacks",
  "03-intervals",
  "16-matrices",
  "08-dfs",
  "09-bfs",
  "bfs-dfs",
  "07-heap",
  "heap-priority-queue",
  "11-graphs",
  "10-backtracking",
  "backtracking",
  "13-greedy",
  "greedy",
  "12-dynamic-programming",
  "dynamic-programming",
  "14-trie",
  "trie",
  "17-union-find",
  "union-find",
];

/**
 * LLD projects: order inside a level (unit-levels.ts decides the level first).
 * Built from every order finding in P1-LLD-01 to -08 that names a page (01 F12
 * F16 F26, 03 F02, 05 F11 F14 F16 F18, 07 F02). The other findings (01 F03 F06
 * F09 F19 F22, 02 F05, 04 F03, 05 F12 F13 F15 F17, 06 F04, 08 F10) ask for
 * "level first, then prerequisites", which the level order already gives.
 * Everything without a rule keeps folder-name order.
 */
export const LLD_PROJECT_ORDER: readonly string[] = [
  "ad-click-aggregator",
  "amazon-locker",
  "api-gateway",
  "api-gateway-middleware",
  "atm-system",
  "car-rental",
  "tic-tac-toe",
  "chess-game",
  "circuit-breaker",
  "circuit-breaker-engine",
  "connect-four",
  "deck-of-cards",
  "distributed-counter",
  "dynamic-config-feature-flag",
  "dynamic-config-service",
  "elevator-system",
  "event-bus-pubsub-broker",
  "file-system",
  "finite-state-machine",
  "food-delivery-platform",
  "food-delivery-system",
  "hotel-management-system",
  "hotel-reservation",
  "in-memory-event-bus",
  "instagram-core",
  "inventory-management",
  "job-scheduler",
  "key-value-store-lsm",
  "library-management",
  "linkedin-connection",
  "live-comments",
  "logging-framework",
  "lru-cache",
  "market-alert-engine",
  "meeting-room-scheduler",
  "message-queue",
  "movie-ticket-booking",
  "multi-policy-cache",
  "notification-service",
  "online-auction",
  "online-code-judge",
  "online-shopping-cart",
  "parking-lot",
  "payment-gateway-router",
  "payment-system",
  "price-tracking-service",
  "rate-limiter",
  "restaurant-management",
  "rideshare-matching-engine",
  "ride-sharing-system",
  "snake-and-ladder",
  "social-post-search",
  "splitwise",
  "stack-overflow",
  "task-planner",
  "text-editor",
  "unix-vfs",
  "vending-machine",
  "web-crawler",
  "webhook-dispatcher",
  "youtube-top-k",
];

/**
 * HLD projects: order inside a level (unit-levels.ts decides the level first).
 * Built from every order finding in P1-HLD-01 to -07 that names a page (03 F10
 * to F12 F14 to F17, 04 F09). The other findings (01 F09, 02 F08, 03 F13, 05 F02,
 * 06 F10, 07 F13) ask for level and prerequisite order without naming pages, or
 * only for level order, which the level order already gives. Everything without
 * a rule keeps folder-name order. The non-project "tools" folder is
 * not in the registry (registry.ts skips folders with no problem or design).
 */
export const HLD_PROJECT_ORDER: readonly string[] = [
  "ad-click-aggregator",
  "api-gateway",
  "bot-detection",
  "bot-detection-platform",
  "brokerage-platform",
  "chat-service",
  "collaborative-doc-editor",
  "content-delivery-network",
  "content-moderation",
  "content-moderation-platform",
  "digital-wallet",
  "distributed-cache",
  "distributed-cloud-storage-s3",
  "distributed-email-service",
  "distributed-lock",
  "ecommerce-backend",
  "file-storage",
  "distributed-object-storage",
  "distributed-tracing",
  "distributed-tracing-system",
  "distributed-unique-id-snowflake",
  "distributed-workflow-orchestrator",
  "google-maps",
  "kafka-distributed-broker",
  "key-value-store",
  "metrics-monitoring",
  "job-scheduler",
  "live-comments",
  "nearby-friends",
  "live-video-streaming-pipeline",
  "multi-region-active-active",
  "news-feed",
  "notification-service",
  "online-auction",
  "pastebin",
  "payment-system",
  "price-tracking-service",
  "proximity-service-yelp",
  "quick-commerce-delivery",
  "realtime-gaming-leaderboard",
  "realtime-metrics-platform",
  "ride-sharing",
  "search-autocomplete",
  "social-graph-engine-tao",
  "social-post-search",
  "stock-exchange-matching-engine",
  "ticketing-platform",
  "typeahead-autocomplete",
  "unique-id-generator",
  "url-shortener",
  "video-recommendations",
  "video-streaming",
  "web-crawler",
];
