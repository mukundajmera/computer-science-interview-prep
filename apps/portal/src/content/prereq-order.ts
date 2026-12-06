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
