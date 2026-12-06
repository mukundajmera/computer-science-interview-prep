import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-hldc-"));
async function load(name) {
  const src = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  fs.writeFileSync(
    path.join(dir, `${name}.mjs`),
    ts.transpileModule(src, {
      compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
    }).outputText
  );
  return import(pathToFileURL(path.join(dir, `${name}.mjs`)).href);
}
const { HLD_CONCEPT_ORDER: ORDER } = await load("prereq-order");
const { HLD_CONCEPT_LEVELS: LEVELS } = await load("unit-levels");
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const at = (n) => ORDER.indexOf(n);

// [before, after, source]: README "Recommended Learning Order" (consecutive pairs) and the
// P1-HLDCONCEPTS-02..09 findings quoted in the PR body.
const RULES = [
  ["cap-theorem", "sql-vs-nosql", "README"],
  ["sql-vs-nosql", "caching", "README"],
  ["caching", "load-balancing", "README"],
  ["load-balancing", "database-replication", "README"],
  ["database-replication", "database-sharding", "README"],
  ["database-sharding", "message-queues", "README"],
  ["message-queues", "consistent-hashing", "README"],
  ["consistent-hashing", "rate-limiting", "README"],
  ["rate-limiting", "idempotency", "README"],
  ["idempotency", "distributed-transactions", "README"],
  ["distributed-transactions", "pattern-selection", "README"],
  ["pattern-selection", "read-scaling", "README"],
  ["read-scaling", "write-scaling", "README"],
  ["write-scaling", "large-blob-handling", "README"],
  ["large-blob-handling", "long-running-tasks", "README"],
  ["data-partitioning", "consistent-hashing", "02-F03"],
  ["data-partitioning", "database-sharding", "02-F03"],
  ["database-isolation-levels", "contention-control", "02-F03"],
  ["database-replication", "database-live-resharding", "02-F03"],
  ["database-sharding", "database-live-resharding", "02-F03"],
  ["data-partitioning", "distributed-consensus-raft", "02-F03"],
  ["database-replication", "distributed-consensus-raft", "02-F03"],
  ["database-sharding", "distributed-consensus-raft", "02-F03"],
  ["distributed-transactions", "distributed-transactions-saga-outbox", "03-F04"],
  ["distributed-coordination", "distributed-unique-id", "03-F04"],
  ["stream-processing", "flink", "04-F09"],
  ["kafka", "flink", "04-F09"],
  ["idempotency", "flink", "04-F09"],
  ["message-queues", "idempotency", "04-F10"],
  ["idempotency", "long-running-tasks", "04-F10"],
  ["idempotency", "kafka", "04-F10"],
  ["idempotency", "flink", "04-F10"],
  ["microservices-communication", "microservice-security", "05-F02"],
  ["database-replication", "mysql", "05-F02"],
  ["database-replication", "mongodb", "05-F02"],
  ["database-replication", "multi-region-active-active", "05-F02"],
  ["observability", "mlops", "05-F02"],
  ["monitoring-observability", "mlops", "05-F02"],
  ["rate-limiting", "distributed-rate-limiting-scale", "06-F05"],
  ["caching", "read-scaling", "07-F02"],
  ["database-replication", "read-scaling", "07-F02"],
  ["cdn", "read-scaling", "07-F02"],
  ["caching", "redis", "07-F04"],
  ["search-systems", "elasticsearch", "07-F06"],
  ["distributed-coordination", "zookeeper", "09-F03"],
];

// pattern-selection is last in its level (P1-HLDCONCEPTS-06 F05), so the README pair that puts it
// before read-scaling is not a same-level rule here. Pairs across levels cannot hold inside a level.
const LEVEL_OVERRIDDEN = new Set(
  RULES.filter(([a, b]) => RANK[LEVELS[a]] > RANK[LEVELS[b]]).map(([a, b]) => `${a}<${b}`)
);

test("the HLD concept order names every concept folder once", () => {
  const all = fs
    .readdirSync(path.join(repoRoot, "03-hld-concepts"), { withFileTypes: true })
    .filter((e) => e.isDirectory())
    .map((e) => e.name);
  assert.equal(all.length, 64);
  assert.deepEqual([...ORDER].sort(), all.sort());
});

test("every rule between two pages of one level holds in the order", () => {
  const broken = [];
  let same = 0;
  for (const [a, b, src] of RULES) {
    if (LEVELS[a] !== LEVELS[b]) continue;
    if (a === "pattern-selection" || b === "pattern-selection") continue;
    same += 1;
    if (!(at(a) < at(b))) broken.push(`${a}<${b} (${src})`);
  }
  assert.ok(same >= 20, `only ${same} same-level rules checked`);
  assert.deepEqual(broken, []);
});

test("rules across levels are overridden by level order, and the list is exactly the known one", () => {
  assert.deepEqual(
    [...LEVEL_OVERRIDDEN].sort(),
    [
      "database-replication<database-sharding",
      "database-replication<mongodb",
      "database-replication<mysql",
      "distributed-coordination<zookeeper",
      "distributed-transactions<pattern-selection",
      "rate-limiting<idempotency",
      "read-scaling<write-scaling",
    ].sort()
  );
});

// The page order the site shows (level first, then the editorial rank), pinned in full.
const PINNED_SITE_ORDER = [
  "cap-theorem",
  "sql-vs-nosql",
  "caching",
  "load-balancing",
  "data-partitioning",
  "database-sharding",
  "message-queues",
  "consistent-hashing",
  "idempotency",
  "write-scaling",
  "large-blob-handling",
  "long-running-tasks",
  "api-design",
  "database-isolation-levels",
  "dns",
  "microservices-communication",
  "mongodb",
  "mysql",
  "observability",
  "real-time-updates",
  "resilience",
  "service-discovery",
  "sql-fundamentals",
  "storage-engine-internals",
  "stream-processing",
  "time-series-databases",
  "websockets",
  "workflow-orchestration",
  "zookeeper",
  "pattern-selection",
  "database-replication",
  "rate-limiting",
  "distributed-transactions",
  "cdn",
  "read-scaling",
  "api-gateway",
  "cache-invalidation-patterns",
  "cassandra",
  "contention-control",
  "database-live-resharding",
  "distributed-consensus-raft",
  "distributed-coordination",
  "distributed-rate-limiting-scale",
  "distributed-transactions-saga-outbox",
  "distributed-unique-id",
  "dynamodb",
  "search-systems",
  "elasticsearch",
  "kafka",
  "flink",
  "logical-clocks-truetime",
  "message-queue-evolution",
  "microservice-security",
  "monitoring-observability",
  "mlops",
  "multi-region-active-active",
  "network-protocol-evolution",
  "nosql-databases",
  "object-storage",
  "pacelc-theorem",
  "postgresql",
  "redis",
  "relational-databases",
  "resilience-patterns",
];

test("the order the site shows is pinned page by page", () => {
  const shown = [...ORDER].sort((a, b) => RANK[LEVELS[a]] - RANK[LEVELS[b]] || at(a) - at(b));
  assert.deepEqual(shown, PINNED_SITE_ORDER);
});

test("pattern-selection is the last page of its level", () => {
  const sameLevel = ORDER.filter((n) => LEVELS[n] === LEVELS["pattern-selection"]);
  assert.equal(sameLevel[sameLevel.length - 1], "pattern-selection");
});

test("exported HLD concept chain is level first, then the editorial order", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; chain check skipped.");
  const BASE = "/computer-science-interview-prep";
  const nextOf = (route) => {
    const html = fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");
    const m = html.match(/<a [^>]*aria-label="Next article: [^"]*"[^>]*>/);
    const href = m && (m[0].match(/href="([^"]+)"/) || [])[1];
    return href ? href.slice(BASE.length) : null;
  };
  const expected = [...ORDER].sort((a, b) => RANK[LEVELS[a]] - RANK[LEVELS[b]] || at(a) - at(b));
  for (let i = 0; i < expected.length - 1; i += 1) {
    assert.equal(
      nextOf(`/hld-concepts/${expected[i]}/`),
      `/hld-concepts/${expected[i + 1]}/`,
      expected[i]
    );
  }
});
