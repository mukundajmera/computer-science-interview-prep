import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");

async function importModule(name) {
  const outDir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-prereq-"));
  const source = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  const out = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  });
  fs.writeFileSync(path.join(outDir, `${name}.mjs`), out.outputText);
  return import(pathToFileURL(path.join(outDir, `${name}.mjs`)).href);
}

const { orderExplicit } = await importModule("unit-order");
const { CASE_STUDY_ORDER, GENAI_CONCEPT_ORDER } = await importModule("prereq-order");

const key = (x) => x.id;
const mk = (...ids) => ids.map((id) => ({ id }));
const ids = (l) => l.map((x) => x.id);

test("orderExplicit puts named keys first in the given order, others after in incoming order", () => {
  const out = orderExplicit(mk("a", "b", "c", "d"), key, ["c", "a"]);
  assert.deepEqual(ids(out), ["c", "a", "b", "d"]);
});

test("orderExplicit does not mutate its input and handles empty input", () => {
  const input = mk("a", "b");
  orderExplicit(input, key, ["b"]);
  assert.deepEqual(ids(input), ["a", "b"]);
  assert.deepEqual(orderExplicit([], key, []), []);
});

test("orderExplicit rejects a named key that is missing and a duplicate key", () => {
  assert.throws(() => orderExplicit(mk("a"), key, ["a", "gone"]), /gone/);
  assert.throws(() => orderExplicit(mk("a", "b"), key, ["a", "a"]), /duplicate/);
});

function folders(rel) {
  return fs
    .readdirSync(path.join(repoRoot, rel), { withFileTypes: true })
    .filter((e) => e.isDirectory())
    .map((e) => e.name);
}

test("the case-study order names every lesson folder once (diagrams is not a lesson)", () => {
  const lessons = folders("case-studies").filter((n) => n !== "diagrams");
  assert.deepEqual([...CASE_STUDY_ORDER].sort(), lessons.sort());
});

test("the case-study order keeps the audit tracks together", () => {
  const at = (n) => CASE_STUDY_ORDER.indexOf(n);
  const tracks = [
    ["twitter-timeline", "instagram-feed", "linkedin-feed", "meta-memcache-tao"],
    ["netflix-streaming", "youtube-video", "spotify-streaming"],
    ["whatsapp-messaging", "discord-messaging-storage", "uber-realtime", "airbnb-search"],
    [
      "amazon-orders",
      "shopify-flash-sale",
      "stripe-ledger-engine",
      "google-spanner-truetime",
      "snowflake-data-warehouse",
    ],
    ["chatgpt-inference", "github-copilot"],
  ];
  let expected = 0;
  for (const track of tracks) {
    for (const n of track) assert.equal(at(n), expected++, n);
  }
  assert.equal(expected, CASE_STUDY_ORDER.length);
});

test("the GenAI concept order names every concept folder once", () => {
  assert.deepEqual(
    [...GENAI_CONCEPT_ORDER].sort(),
    folders("06-genai-systems/00-concepts").sort()
  );
});

// P1-GENAI-02 "Ordering Recommendations": [page, must come after, must come before]
const GENAI_RULES = [
  ["prompting-tools-agents", ["token-cost-latency"], ["rag-architecture", "model-routing-orchestration", "agents-mcp-memory", "llm-system-design"]],
  ["ml-generalization", ["prompting-tools-agents", "rag-architecture"], ["llm-evaluation", "safety-eval", "llmops-observability"]],
  ["model-routing-orchestration", ["prompting-tools-agents", "token-cost-latency"], ["llm-system-design", "llmops-observability"]],
  ["rag-architecture", ["prompting-tools-agents", "vector-databases"], ["llm-system-design", "llmops-observability"]],
  ["llm-system-design", ["prompting-tools-agents", "rag-architecture", "model-routing-orchestration", "streaming-kv-cache", "token-cost-latency"], ["llmops-observability", "safety-governance"]],
  ["llmops-observability", ["llm-system-design", "llm-evaluation", "ml-generalization", "model-routing-orchestration", "token-cost-latency"], []],
  ["rope-positional-embedding", [], ["attention-variants-gqa-mqa", "streaming-kv-cache", "inference-serving"]],
  ["model-adaptation-lora", ["fine-tuning-and-adaptation"], ["dpo-preference-optimization"]],
];

test("the GenAI concept order satisfies every neighbour rule in P1-GENAI-02", () => {
  const at = (n) => GENAI_CONCEPT_ORDER.indexOf(n);
  for (const [page, after, before] of GENAI_RULES) {
    for (const n of after) assert.ok(at(n) < at(page), `${n} before ${page}`);
    for (const n of before) assert.ok(at(page) < at(n), `${page} before ${n}`);
  }
  // llmops-observability is the capstone: last, paired with safety-governance and inference-serving.
  assert.equal(at("llmops-observability"), GENAI_CONCEPT_ORDER.length - 1);
  assert.ok(at("inference-serving") > GENAI_CONCEPT_ORDER.length - 5);
  assert.ok(at("safety-governance") > GENAI_CONCEPT_ORDER.length - 5);
});

test("exported prev/next chains follow the explicit orders", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; chain check skipped.");
  const BASE = "/computer-science-interview-prep";
  const nextOf = (route) => {
    const html = fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");
    const m = html.match(/<a [^>]*aria-label="Next article: [^"]*"[^>]*>/);
    const href = m && (m[0].match(/href="([^"]+)"/) || [])[1];
    return href ? href.slice(BASE.length) : null;
  };
  const check = (prefix, order, after) => {
    for (let i = 0; i < order.length - 1; i += 1) {
      assert.equal(nextOf(`${prefix}/${order[i]}/`), `${prefix}/${order[i + 1]}/`, order[i]);
    }
    assert.equal(nextOf(`${prefix}/${order[order.length - 1]}/`), after);
  };
  check("/case-studies", CASE_STUDY_ORDER, "/case-studies/diagrams/");
  const gl = GENAI_CONCEPT_ORDER;
  for (let i = 0; i < gl.length - 1; i += 1) {
    assert.equal(nextOf(`/genai/concepts/${gl[i]}/`), `/genai/concepts/${gl[i + 1]}/`, gl[i]);
  }
});
