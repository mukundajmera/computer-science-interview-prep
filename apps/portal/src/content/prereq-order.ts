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
 * GenAI concepts: the "before" and "after" neighbours in P1-GENAI-02 "Ordering
 * Recommendations", all satisfied. Pages the report names no neighbour for are
 * placed by us (see PR body): genai-design-patterns, fine-tuning-and-adaptation,
 * agents-mcp-memory (after prompting, as the report requires), safety-eval
 * (after ml-generalization, as the report requires).
 */
export const GENAI_CONCEPT_ORDER: readonly string[] = [
  "token-cost-latency",
  "prompting-tools-agents",
  "vector-databases",
  "rag-architecture",
  "ml-generalization",
  "llm-evaluation",
  "model-routing-orchestration",
  "agents-mcp-memory",
  "genai-design-patterns",
  "rope-positional-embedding",
  "attention-variants-gqa-mqa",
  "streaming-kv-cache",
  "fine-tuning-and-adaptation",
  "model-adaptation-lora",
  "dpo-preference-optimization",
  "safety-eval",
  "llm-system-design",
  "inference-serving",
  "safety-governance",
  "llmops-observability",
];
