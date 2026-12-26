/**
 * Title case for a hyphenated slug, with the casing technical names need.
 * "sql-vs-nosql" -> "SQL vs NoSQL", "linkedin-feed" -> "LinkedIn Feed".
 * Pure, so tests can pin every entry.
 */

/** Words that are written in a fixed form, keyed by their lowercase slug word. */
export const WORD_CASING: Readonly<Record<string, string>> = {
  // Acronyms
  abac: "ABAC",
  acl: "ACL",
  ann: "ANN",
  cdc: "CDC",
  fsm: "FSM",
  gpu: "GPU",
  hnsw: "HNSW",
  mtls: "mTLS",
  mvcc: "MVCC",
  pkce: "PKCE",
  quic: "QUIC",
  sse: "SSE",
  tpot: "TPOT",
  ttft: "TTFT",
  vdb: "VDB",
  aba: "ABA",
  acid: "ACID",
  ai: "AI",
  api: "API",
  aries: "ARIES",
  atm: "ATM",
  bfs: "BFS",
  cap: "CAP",
  cdn: "CDN",
  crdt: "CRDT",
  db: "DB",
  dfs: "DFS",
  dns: "DNS",
  dpo: "DPO",
  dry: "DRY",
  flp: "FLP",
  gqa: "GQA",
  hld: "HLD",
  http: "HTTP",
  https: "HTTPS",
  id: "ID",
  io: "I/O",
  jwts: "JWTs",
  kiss: "KISS",
  kv: "KV",
  lld: "LLD",
  llm: "LLM",
  lru: "LRU",
  lsm: "LSM",
  mcp: "MCP",
  ml: "ML",
  mqa: "MQA",
  oidc: "OIDC",
  oop: "OOP",
  os: "OS",
  pacelc: "PACELC",
  qa: "Q&A",
  rag: "RAG",
  rbac: "RBAC",
  rest: "REST",
  rum: "RUM",
  sql: "SQL",
  swim: "SWIM",
  tao: "TAO",
  tcp: "TCP",
  tls: "TLS",
  udp: "UDP",
  url: "URL",
  vfs: "VFS",
  wal: "WAL",
  yagni: "YAGNI",
  genai: "GenAI",
  grpc: "gRPC",
  "2pc": "2PC",
  "3pc": "3PC",
  // Product and proper names
  chatgpt: "ChatGPT",
  oauth: "OAuth",
  rabbitmq: "RabbitMQ",
  hyde: "HyDE",
  dynamodb: "DynamoDB",
  github: "GitHub",
  linkedin: "LinkedIn",
  llmops: "LLMOps",
  lora: "LoRA",
  rope: "RoPE",
  mlops: "MLOps",
  mongodb: "MongoDB",
  mysql: "MySQL",
  nosql: "NoSQL",
  oauth2: "OAuth2",
  postgresql: "PostgreSQL",
  pubsub: "Pub/Sub",
  rebac: "ReBAC",
  truetime: "TrueTime",
  websockets: "WebSockets",
  whatsapp: "WhatsApp",
  youtube: "YouTube",
  zookeeper: "ZooKeeper",
};

/** Joining words stay lowercase unless they open the title. */
export const SMALL_WORDS: ReadonlySet<string> = new Set(["vs", "and", "or", "of", "to", "in", "for", "the", "a", "an", "on"]);

/** Whole slugs whose title is not word-by-word casing ("http-https" is one pair of protocols). */
export const SLUG_TITLES: Readonly<Record<string, string>> = {
  "http-https": "HTTP/HTTPS",
};

export function slugToTitle(slug: string): string {
  if (SLUG_TITLES[slug]) return SLUG_TITLES[slug];
  return slug
    .split("-")
    .map((word, index) => {
      const key = word.toLowerCase();
      if (WORD_CASING[key]) return WORD_CASING[key];
      if (index > 0 && SMALL_WORDS.has(key)) return key;
      return word.charAt(0).toUpperCase() + word.slice(1);
    })
    .join(" ");
}
