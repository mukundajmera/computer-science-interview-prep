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
const { THEORY_PAGE_ORDER: ORDER } = await load("prereq-order");
const { THEORY_LEVELS: LEVELS } = await load("unit-levels");
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const at = (n) => ORDER.indexOf(n);
const areaOf = (n) => n.split("/")[0];

// [before, after, source]: every order finding in P1-THEORY-01..12 that names pages. Chains the
// audit lists in sequence (05 F02 database, 06 F10, 09 F02, 03 F10-F12, 01 F13) are modelled as all
// pairs. Not modelled, because no page is named: 10 F08 "distributed snapshots and Byzantine after
// distributed-systems foundations", 11 F11 "Lambda/Kappa after stream-processing basics" and
// "FLP after asynchronous-consensus foundations", 04 F15 "ring buffer after concurrency and
// time-series basics" (other areas), 07 F03/08 F03 "transport/application lessons by prerequisite".
const RULES = [
  ["big-data-structures/README", "big-data-structures/trie", "01-F13"],
  ["big-data-structures/README", "big-data-structures/merkle-tree", "01-F13"],
  ["big-data-structures/trie", "big-data-structures/merkle-tree", "01-F13"],
  ["concurrency/synchronization-primitives-and-barriers", "concurrency/lock-free-data-structures-and-aba", "03-F10/F11/F12"],
  ["concurrency/synchronization-primitives-and-barriers", "concurrency/ring-buffers", "03-F10/F11/F12"],
  ["concurrency/lock-free-data-structures-and-aba", "concurrency/ring-buffers", "03-F10/F11/F12"],
  ["data-structures/spatial-and-multidimensional-indexing", "data-structures/ring-buffers-and-gorilla-compression", "04-F15"],
  ["database-concepts/data-modeling", "database-concepts/database-normalization-theory", "05-F02"],
  ["database-concepts/data-modeling", "database-concepts/sql-vs-nosql", "05-F02"],
  ["database-concepts/data-modeling", "database-concepts/indexing", "05-F02"],
  ["database-concepts/data-modeling", "database-concepts/rum-conjecture", "05-F02"],
  ["database-concepts/data-modeling", "database-concepts/replication", "05-F02"],
  ["database-concepts/data-modeling", "database-concepts/sharding", "05-F02"],
  ["database-concepts/database-normalization-theory", "database-concepts/sql-vs-nosql", "05-F02"],
  ["database-concepts/database-normalization-theory", "database-concepts/indexing", "05-F02"],
  ["database-concepts/database-normalization-theory", "database-concepts/rum-conjecture", "05-F02"],
  ["database-concepts/database-normalization-theory", "database-concepts/replication", "05-F02"],
  ["database-concepts/database-normalization-theory", "database-concepts/sharding", "05-F02"],
  ["database-concepts/sql-vs-nosql", "database-concepts/indexing", "05-F02"],
  ["database-concepts/sql-vs-nosql", "database-concepts/rum-conjecture", "05-F02"],
  ["database-concepts/sql-vs-nosql", "database-concepts/replication", "05-F02"],
  ["database-concepts/sql-vs-nosql", "database-concepts/sharding", "05-F02"],
  ["database-concepts/indexing", "database-concepts/rum-conjecture", "05-F02"],
  ["database-concepts/indexing", "database-concepts/replication", "05-F02"],
  ["database-concepts/indexing", "database-concepts/sharding", "05-F02"],
  ["database-concepts/rum-conjecture", "database-concepts/replication", "05-F02"],
  ["database-concepts/rum-conjecture", "database-concepts/sharding", "05-F02"],
  ["database-concepts/replication", "database-concepts/sharding", "05-F02"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/logical-time-and-vector-clocks", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/crdt-foundations", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/crdt-conflict-free-replicated-data-types", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/kafka-storage-internals", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/paxos-consensus-family", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/paxos-consensus-variants", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/crdt-foundations", "06-F10"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/crdt-conflict-free-replicated-data-types", "06-F10"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/kafka-storage-internals", "06-F10"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/paxos-consensus-family", "06-F10"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/paxos-consensus-variants", "06-F10"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/crdt-foundations", "distributed-systems/crdt-conflict-free-replicated-data-types", "06-F10"],
  ["distributed-systems/crdt-foundations", "distributed-systems/kafka-storage-internals", "06-F10"],
  ["distributed-systems/crdt-foundations", "distributed-systems/paxos-consensus-family", "06-F10"],
  ["distributed-systems/crdt-foundations", "distributed-systems/paxos-consensus-variants", "06-F10"],
  ["distributed-systems/crdt-foundations", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/crdt-conflict-free-replicated-data-types", "distributed-systems/kafka-storage-internals", "06-F10"],
  ["distributed-systems/crdt-conflict-free-replicated-data-types", "distributed-systems/paxos-consensus-family", "06-F10"],
  ["distributed-systems/crdt-conflict-free-replicated-data-types", "distributed-systems/paxos-consensus-variants", "06-F10"],
  ["distributed-systems/crdt-conflict-free-replicated-data-types", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/kafka-storage-internals", "distributed-systems/paxos-consensus-family", "06-F10"],
  ["distributed-systems/kafka-storage-internals", "distributed-systems/paxos-consensus-variants", "06-F10"],
  ["distributed-systems/kafka-storage-internals", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/paxos-consensus-family", "distributed-systems/paxos-consensus-variants", "06-F10"],
  ["distributed-systems/paxos-consensus-family", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/paxos-consensus-variants", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/wal-and-lsm-trees", "distributed-systems/atomic-commit-2pc-3pc", "06-F10"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/quorum-consistency-and-anti-entropy", "05-F02"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/swim-gossip-protocol", "05-F02"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/raft-consensus-protocol", "05-F02"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/paxos-consensus-family", "05-F02"],
  ["distributed-systems/fallacies-of-distributed-computing", "distributed-systems/paxos-consensus-variants", "05-F02"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/quorum-consistency-and-anti-entropy", "05-F02"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/swim-gossip-protocol", "05-F02"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/raft-consensus-protocol", "05-F02"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/paxos-consensus-family", "05-F02"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/paxos-consensus-variants", "05-F02"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/quorum-consistency-and-anti-entropy", "05-F02"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/swim-gossip-protocol", "05-F02"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/raft-consensus-protocol", "05-F02"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/paxos-consensus-family", "05-F02"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/paxos-consensus-variants", "05-F02"],
  ["distributed-systems/wal-and-lsm-trees", "distributed-systems/quorum-consistency-and-anti-entropy", "05-F02"],
  ["distributed-systems/wal-and-lsm-trees", "distributed-systems/swim-gossip-protocol", "05-F02"],
  ["distributed-systems/wal-and-lsm-trees", "distributed-systems/raft-consensus-protocol", "05-F02"],
  ["distributed-systems/wal-and-lsm-trees", "distributed-systems/paxos-consensus-family", "05-F02"],
  ["distributed-systems/wal-and-lsm-trees", "distributed-systems/paxos-consensus-variants", "05-F02"],
  ["distributed-systems/quorum-consistency-and-anti-entropy", "distributed-systems/atomic-commit-2pc-3pc", "05-F02"],
  ["distributed-systems/raft-consensus-protocol", "distributed-systems/atomic-commit-2pc-3pc", "05-F02"],
  ["distributed-systems/paxos-consensus-family", "distributed-systems/atomic-commit-2pc-3pc", "05-F02"],
  ["distributed-systems/paxos-consensus-variants", "distributed-systems/atomic-commit-2pc-3pc", "05-F02"],
  ["distributed-systems/quorum-consistency-and-anti-entropy", "distributed-systems/two-phase-and-three-phase-commit", "05-F02"],
  ["distributed-systems/raft-consensus-protocol", "distributed-systems/two-phase-and-three-phase-commit", "05-F02"],
  ["distributed-systems/paxos-consensus-family", "distributed-systems/two-phase-and-three-phase-commit", "05-F02"],
  ["distributed-systems/paxos-consensus-variants", "distributed-systems/two-phase-and-three-phase-commit", "05-F02"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/raft-consensus-protocol", "07-F03"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/swim-gossip-protocol", "07-F03"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/quorum-consistency-and-anti-entropy", "07-F03"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/atomic-commit-2pc-3pc", "07-F03"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/two-phase-and-three-phase-commit", "07-F03"],
  ["distributed-systems/logical-time-and-vector-clocks", "distributed-systems/wal-and-lsm-trees", "07-F03"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/raft-consensus-protocol", "07-F03"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/swim-gossip-protocol", "07-F03"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/quorum-consistency-and-anti-entropy", "07-F03"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/atomic-commit-2pc-3pc", "07-F03"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/two-phase-and-three-phase-commit", "07-F03"],
  ["distributed-systems/time-clocks-and-ordering", "distributed-systems/wal-and-lsm-trees", "07-F03"],
  ["networking-basics/networking-essentials", "networking-basics/grpc", "07-F03/08-F03"],
  ["networking-basics/networking-essentials", "networking-basics/http-https", "07-F03/08-F03"],
  ["networking-basics/networking-essentials", "networking-basics/rest-api-design", "07-F03/08-F03"],
  ["networking-basics/networking-essentials", "networking-basics/tcp-udp-and-congestion-control", "07-F03/08-F03"],
  ["networking-basics/networking-essentials", "networking-basics/websockets", "07-F03/08-F03"],
  ["oop-principles/encapsulation-abstraction", "oop-principles/composition-vs-inheritance", "08-F04"],
  ["security-and-auth/application-security-and-threat-modeling", "security-and-auth/cryptography-tls-and-password-hashing", "09-F02"],
  ["security-and-auth/application-security-and-threat-modeling", "security-and-auth/authentication-sessions-and-jwts", "09-F02"],
  ["security-and-auth/application-security-and-threat-modeling", "security-and-auth/authorization-rbac-abac-rebac", "09-F02"],
  ["security-and-auth/application-security-and-threat-modeling", "security-and-auth/oauth2-and-oidc-protocols", "09-F02"],
  ["security-and-auth/cryptography-tls-and-password-hashing", "security-and-auth/authentication-sessions-and-jwts", "09-F02"],
  ["security-and-auth/cryptography-tls-and-password-hashing", "security-and-auth/authorization-rbac-abac-rebac", "09-F02"],
  ["security-and-auth/cryptography-tls-and-password-hashing", "security-and-auth/oauth2-and-oidc-protocols", "09-F02"],
  ["security-and-auth/authentication-sessions-and-jwts", "security-and-auth/authorization-rbac-abac-rebac", "09-F02"],
  ["security-and-auth/authentication-sessions-and-jwts", "security-and-auth/oauth2-and-oidc-protocols", "09-F02"],
  ["security-and-auth/authorization-rbac-abac-rebac", "security-and-auth/oauth2-and-oidc-protocols", "09-F02"],
  ["system-design-fundamentals/back-of-envelope", "system-design-fundamentals/concurrency-in-lld", "10-F08"],
  ["system-design-fundamentals/client-server-architecture", "system-design-fundamentals/concurrency-in-lld", "10-F08"],
  ["system-design-fundamentals/back-of-envelope", "system-design-fundamentals/concurrency-paradigms", "10-F08"],
  ["system-design-fundamentals/client-server-architecture", "system-design-fundamentals/concurrency-paradigms", "10-F08"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/flp-impossibility", "11-F11"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/lambda-vs-kappa-architecture", "11-F11"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/memory-models-and-cache-coherence", "11-F11"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/monolith-vs-microservices", "11-F11"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/pacelc-theorem", "11-F11"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/stateless-vs-stateful", "11-F11"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/sync-vs-async", "11-F11"],
  ["system-design-fundamentals/sync-vs-async", "system-design-fundamentals/monolith-vs-microservices", "11-F11"],
  ["system-design-fundamentals/sync-vs-async", "system-design-fundamentals/lambda-vs-kappa-architecture", "11-F11"],
  ["system-design-fundamentals/cap-theorem", "system-design-fundamentals/pacelc-theorem", "11-F11"],
  ["system-design-fundamentals/concurrency-in-lld", "system-design-fundamentals/memory-models-and-cache-coherence", "11-F11"],
  ["system-design-fundamentals/concurrency-paradigms", "system-design-fundamentals/memory-models-and-cache-coherence", "11-F11"],
  ["system-design-fundamentals/back-of-envelope", "system-design-fundamentals/system-design-interview-delivery-framework", "12-F03"],
  ["system-design-fundamentals/horizontal-vs-vertical-scaling", "system-design-fundamentals/system-design-interview-delivery-framework", "12-F03"],
  ["system-design-fundamentals/system-design-interview-delivery-framework", "system-design-fundamentals/byzantine-fault-tolerance", "12-F03"],
  ["system-design-fundamentals/system-design-interview-delivery-framework", "system-design-fundamentals/distributed-snapshots-chandy-lamport", "12-F03"],
  ["system-design-fundamentals/system-design-interview-delivery-framework", "system-design-fundamentals/flp-impossibility", "12-F03"],
  ["system-design-fundamentals/system-design-interview-delivery-framework", "system-design-fundamentals/memory-models-and-cache-coherence", "12-F03"],
];

const LEVEL_OVERRIDDEN = new Set(
  RULES.filter(([a, b]) => RANK[LEVELS[a]] > RANK[LEVELS[b]]).map(([a, b]) => `${a}<${b}`)
);

test("the theory order names every theory page once", () => {
  const all = [];
  const base = path.join(repoRoot, "00-theory");
  for (const area of fs.readdirSync(base, { withFileTypes: true }).filter((e) => e.isDirectory())) {
    for (const f of fs.readdirSync(path.join(base, area.name)).filter((f) => f.endsWith(".md"))) {
      all.push(`${area.name}/${f.replace(/\.md$/, "")}`);
    }
  }
  assert.equal(all.length, 77);
  assert.deepEqual([...ORDER].sort(), all.sort());
});

test("every rule between two pages of one level holds in the order", () => {
  const broken = [];
  let same = 0;
  for (const [a, b, src] of RULES) {
    if (LEVELS[a] !== LEVELS[b]) continue;
    same += 1;
    if (!(at(a) < at(b))) broken.push(`${a}<${b} (${src})`);
  }
  assert.ok(same >= 60, `only ${same} same-level rules checked`);
  assert.deepEqual(broken, []);
});

test("rules across levels now hold too, because the editorial order comes before level", () => {
  const brokenAcross = RULES.filter(([a, b]) => LEVELS[a] !== LEVELS[b] && !(at(a) < at(b))).map(([a, b]) => `${a}<${b}`);
  assert.deepEqual(brokenAcross, []);
});

test("the cross-level rules are exactly the known list", () => {
  assert.deepEqual(
    [...LEVEL_OVERRIDDEN].sort(),
    [
      "database-concepts/database-normalization-theory<database-concepts/indexing",
      "database-concepts/database-normalization-theory<database-concepts/rum-conjecture",
      "database-concepts/sql-vs-nosql<database-concepts/indexing",
      "database-concepts/sql-vs-nosql<database-concepts/rum-conjecture",
      "distributed-systems/time-clocks-and-ordering<distributed-systems/paxos-consensus-family",
      "distributed-systems/time-clocks-and-ordering<distributed-systems/swim-gossip-protocol",
      "distributed-systems/wal-and-lsm-trees<distributed-systems/paxos-consensus-family",
      "distributed-systems/wal-and-lsm-trees<distributed-systems/swim-gossip-protocol",
      "security-and-auth/application-security-and-threat-modeling<security-and-auth/cryptography-tls-and-password-hashing",
      "security-and-auth/application-security-and-threat-modeling<security-and-auth/oauth2-and-oidc-protocols",
      "security-and-auth/authentication-sessions-and-jwts<security-and-auth/oauth2-and-oidc-protocols",
      "security-and-auth/authorization-rbac-abac-rebac<security-and-auth/oauth2-and-oidc-protocols",
    ].sort()
  );
});

// The order the site shows (topic areas A to Z, then the editorial prerequisite rank, which comes before level), pinned in full.
const PINNED_SITE_ORDER = [
  "big-data-structures/README",
  "big-data-structures/trie",
  "big-data-structures/merkle-tree",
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
  "data-structures/spatial-and-multidimensional-indexing",
  "data-structures/ring-buffers-and-gorilla-compression",
  "data-structures/advanced-hash-tables",
  "data-structures/big-data-structures",
  "database-concepts/b-plus-tree-indexing-and-latch-crabbing",
  "database-concepts/aries-recovery-algorithm",
  "database-concepts/acid-properties",
  "database-concepts/data-modeling",
  "database-concepts/database-normalization-theory",
  "database-concepts/sql-vs-nosql",
  "database-concepts/indexing",
  "database-concepts/rum-conjecture",
  "database-concepts/replication",
  "database-concepts/sharding",
  "database-concepts/change-data-capture",
  "database-concepts/columnar-storage",
  "distributed-systems/time-clocks-and-ordering",
  "distributed-systems/fallacies-of-distributed-computing",
  "distributed-systems/logical-time-and-vector-clocks",
  "distributed-systems/wal-and-lsm-trees",
  "distributed-systems/quorum-consistency-and-anti-entropy",
  "distributed-systems/raft-consensus-protocol",
  "distributed-systems/crdt-foundations",
  "distributed-systems/crdt-conflict-free-replicated-data-types",
  "distributed-systems/kafka-storage-internals",
  "distributed-systems/swim-gossip-protocol",
  "distributed-systems/paxos-consensus-family",
  "distributed-systems/paxos-consensus-variants",
  "distributed-systems/two-phase-and-three-phase-commit",
  "distributed-systems/atomic-commit-2pc-3pc",
  "networking-basics/networking-essentials",
  "networking-basics/http-https",
  "networking-basics/rest-api-design",
  "networking-basics/websockets",
  "networking-basics/grpc",
  "networking-basics/tcp-udp-and-congestion-control",
  "oop-principles/solid-principles",
  "oop-principles/encapsulation-abstraction",
  "oop-principles/composition-vs-inheritance",
  "oop-principles/dry-kiss-yagni",
  "security-and-auth/application-security-and-threat-modeling",
  "security-and-auth/cryptography-tls-and-password-hashing",
  "security-and-auth/authentication-sessions-and-jwts",
  "security-and-auth/authorization-rbac-abac-rebac",
  "security-and-auth/oauth2-and-oidc-protocols",
  "system-design-fundamentals/client-server-architecture",
  "system-design-fundamentals/horizontal-vs-vertical-scaling",
  "system-design-fundamentals/sync-vs-async",
  "system-design-fundamentals/monolith-vs-microservices",
  "system-design-fundamentals/stateless-vs-stateful",
  "system-design-fundamentals/cap-theorem",
  "system-design-fundamentals/pacelc-theorem",
  "system-design-fundamentals/back-of-envelope",
  "system-design-fundamentals/concurrency-in-lld",
  "system-design-fundamentals/concurrency-paradigms",
  "system-design-fundamentals/system-design-interview-delivery-framework",
  "system-design-fundamentals/memory-models-and-cache-coherence",
  "system-design-fundamentals/flp-impossibility",
  "system-design-fundamentals/distributed-snapshots-chandy-lamport",
  "system-design-fundamentals/byzantine-fault-tolerance",
  "system-design-fundamentals/lambda-vs-kappa-architecture",
];

test("the order the site shows is pinned page by page", () => {
  const areas = [...new Set(ORDER.map(areaOf))].sort();
  const shown = [...ORDER].sort(
    (a, b) =>
      areas.indexOf(areaOf(a)) - areas.indexOf(areaOf(b)) ||
      at(a) - at(b)
  );
  assert.deepEqual(shown, PINNED_SITE_ORDER);
});

test("exported theory chain follows the pinned order inside each topic area", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; chain check skipped.");
  const BASE = "/computer-science-interview-prep";
  const nextOf = (route) => {
    const html = fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");
    const m = html.match(/<a [^>]*aria-label="Next article: [^"]*"[^>]*>/);
    const href = m && (m[0].match(/href="([^"]+)"/) || [])[1];
    return href ? href.slice(BASE.length) : null;
  };
  for (let i = 0; i < PINNED_SITE_ORDER.length - 1; i += 1) {
    const here = PINNED_SITE_ORDER[i];
    const next = PINNED_SITE_ORDER[i + 1];
    if (areaOf(here) !== areaOf(next)) continue;
    assert.equal(nextOf(`/theory/${here}/`), `/theory/${next}/`, here);
  }
});
import "./require-export.mjs";
