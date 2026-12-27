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

// [before, after, source]: README "Recommended Learning Order" (consecutive pairs, incl. 15.5 Object Storage) and every
// order finding in P1-HLDCONCEPTS-02..09. Not modelled: vague ones with no named page (03 F04 DNS and
// storage foundations, 04 F14 "consistency", 05/06 "fundamentals first").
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
  // README lists large-blob-handling before object-storage; audit 04-F12 asks for the reverse (object-storage is the prerequisite), and the audit wins.
  ["object-storage", "long-running-tasks", "README"],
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
  ["message-queue-evolution", "kafka", "04-F11"],
  ["kafka", "flink", "04-F11"],
  ["kafka", "stream-processing", "04-F11"],
  ["object-storage", "large-blob-handling", "04-F12"],
  ["cdn", "large-blob-handling", "04-F12"],
  ["dns", "load-balancing", "04-F13"],
  ["database-replication", "logical-clocks-truetime", "04-F14"],
  ["message-queues", "long-running-tasks", "04-F15"],
  ["idempotency", "long-running-tasks", "04-F15"],
  ["message-queues", "message-queue-evolution", "04-F16"],
  ["message-queue-evolution", "long-running-tasks", "04-F16"],
  ["message-queues", "real-time-updates", "07-F03"],
  ["real-time-updates", "websockets", "07-F03"],
  ["relational-databases", "sql-fundamentals", "07-F05"],
  ["relational-databases", "postgresql", "07-F05"],
  ["load-balancing", "service-discovery", "07-F07"],
  ["service-discovery", "distributed-coordination", "07-F07"],
  ["service-discovery", "zookeeper", "07-F07"],
  ["relational-databases", "storage-engine-internals", "08-F09"],
  ["sql-fundamentals", "storage-engine-internals", "08-F09"],
  ["nosql-databases", "storage-engine-internals", "08-F09"],
  ["relational-databases", "sql-vs-nosql", "08-F09"],
  ["nosql-databases", "sql-vs-nosql", "08-F09"],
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
  assert.ok(same >= 30, `only ${same} same-level rules checked`);
  assert.deepEqual(broken, []);
});

test("rules across levels now hold too, because the editorial order comes before level", () => {
  const brokenAcross = RULES.filter(([a, b]) => LEVELS[a] !== LEVELS[b] && !(at(a) < at(b)) && a !== "pattern-selection" && b !== "pattern-selection").map(([a, b]) => `${a}<${b}`);
  assert.deepEqual(brokenAcross, []);
});

test("the cross-level rules are exactly the known list", () => {
  assert.deepEqual(
    [...LEVEL_OVERRIDDEN].sort(),
    [
      "cdn<large-blob-handling",
      "database-replication<database-sharding",
      "database-replication<mongodb",
      "database-replication<mysql",
      "distributed-coordination<zookeeper",
      "distributed-transactions<pattern-selection",
      "kafka<stream-processing",
      "message-queue-evolution<long-running-tasks",
      "nosql-databases<sql-vs-nosql",
      "nosql-databases<storage-engine-internals",
      "object-storage<large-blob-handling",
      "object-storage<long-running-tasks",
      "rate-limiting<idempotency",
      "read-scaling<write-scaling",
      "relational-databases<sql-fundamentals",
      "relational-databases<sql-vs-nosql",
      "relational-databases<storage-engine-internals",
    ].sort()
  );
});

// The page order the site shows (the editorial prerequisite rank, which comes before level), pinned in full.
const PINNED_SITE_ORDER = [
  "cap-theorem",
  "dns",
  "data-partitioning",
  "cdn",
  "object-storage",
  "api-design",
  "api-gateway",
  "cache-invalidation-patterns",
  "cassandra",
  "database-isolation-levels",
  "contention-control",
  "dynamodb",
  "search-systems",
  "elasticsearch",
  "microservices-communication",
  "microservice-security",
  "monitoring-observability",
  "network-protocol-evolution",
  "nosql-databases",
  "observability",
  "mlops",
  "pacelc-theorem",
  "relational-databases",
  "sql-vs-nosql",
  "caching",
  "load-balancing",
  "database-replication",
  "database-sharding",
  "message-queues",
  "consistent-hashing",
  "rate-limiting",
  "idempotency",
  "distributed-transactions",
  "read-scaling",
  "write-scaling",
  "large-blob-handling",
  "database-live-resharding",
  "distributed-consensus-raft",
  "distributed-rate-limiting-scale",
  "distributed-transactions-saga-outbox",
  "message-queue-evolution",
  "long-running-tasks",
  "kafka",
  "logical-clocks-truetime",
  "mongodb",
  "multi-region-active-active",
  "mysql",
  "postgresql",
  "real-time-updates",
  "redis",
  "resilience",
  "resilience-patterns",
  "service-discovery",
  "distributed-coordination",
  "distributed-unique-id",
  "sql-fundamentals",
  "storage-engine-internals",
  "stream-processing",
  "flink",
  "time-series-databases",
  "websockets",
  "workflow-orchestration",
  "zookeeper",
  "pattern-selection",
];

test("the order the site shows is pinned page by page", () => {
  const shown = [...ORDER].sort((a, b) => at(a) - at(b));
  assert.deepEqual(shown, PINNED_SITE_ORDER);
});

test("pattern-selection is the last page of its level", () => {
  const sameLevel = ORDER.filter((n) => LEVELS[n] === LEVELS["pattern-selection"]);
  assert.equal(sameLevel[sameLevel.length - 1], "pattern-selection");
});

test("exported HLD concept chain follows the editorial prerequisite order", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; chain check skipped.");
  const BASE = "/computer-science-interview-prep";
  const nextOf = (route) => {
    const html = fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");
    const m = html.match(/<a [^>]*aria-label="Next article: [^"]*"[^>]*>/);
    const href = m && (m[0].match(/href="([^"]+)"/) || [])[1];
    return href ? href.slice(BASE.length) : null;
  };
  const expected = [...ORDER].sort((a, b) => at(a) - at(b));
  for (let i = 0; i < expected.length - 1; i += 1) {
    assert.equal(
      nextOf(`/hld-concepts/${expected[i]}/`),
      `/hld-concepts/${expected[i + 1]}/`,
      expected[i]
    );
  }
});
import "./require-export.mjs";
