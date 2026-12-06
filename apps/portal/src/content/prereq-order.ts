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
