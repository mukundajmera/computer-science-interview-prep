import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");

const outDir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-fc-"));
const source = fs.readFileSync(path.join(portalRoot, "src/content/prereq-order.ts"), "utf-8");
fs.writeFileSync(
  path.join(outDir, "prereq-order.mjs"),
  ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText
);
const { FLASHCARD_DECK_ORDER: ORDER } = await import(
  pathToFileURL(path.join(outDir, "prereq-order.mjs")).href
);
const at = (n) => ORDER.indexOf(n);

// [report, page, must come after..., must come before...]  (P1-FLASHCARDS-01, -02, -03)
const RULES = [
  ["01-F02", "bfs-dfs", ["binary-search"], ["backtracking", "heap-priority-queue", "trie", "union-find", "dynamic-programming"]],
  ["01-F02", "backtracking", [], ["design-patterns"]],
  ["01-F02", "design-patterns", ["backtracking"], ["database-internals", "lld-projects", "hld-concepts"]],
  ["01-F02", "database-internals", ["hld-concepts", "infra-technologies"], ["applied-ml-system-design", "distributed-systems-core", "distributed-storage-consensus", "hld-projects"]],
  ["01-F02", "applied-ml-system-design", ["database-internals", "hld-concepts", "genai-system-design"], ["ai-coding-interview", "ai-coding-interviews", "genai-inference-serving", "genai-rag-and-vectors", "behavioral-interviews"]],
  ["01-F02", "ai-coding-interview", ["binary-search", "bfs-dfs", "backtracking", "lld-concepts"], ["behavioral-interviews"]],
  ["01-F02", "ai-coding-interviews", ["binary-search", "bfs-dfs", "backtracking", "lld-concepts"], ["behavioral-interviews"]],
  ["01-notes", "binary-search", ["two-pointers", "sliding-window"], []],
  ["01-notes", "backtracking", [], ["lld-concepts"]],
  ["01-notes", "design-patterns", ["lld-concepts", "two-pointers", "sliding-window", "binary-search", "bfs-dfs", "backtracking"], []],
  ["01-notes", "behavioral-interviews", [], ["salary-negotiation"]],
  ["02", "heap-priority-queue", ["two-pointers", "sliding-window", "binary-search"], ["greedy", "bfs-dfs", "backtracking", "dynamic-programming"]],
  ["02", "greedy", ["two-pointers", "sliding-window", "binary-search", "heap-priority-queue"], ["bfs-dfs", "backtracking", "dynamic-programming"]],
  ["02", "dynamic-programming", ["greedy", "bfs-dfs", "backtracking", "heap-priority-queue"], ["trie", "union-find"]],
  ["02", "hld-concepts", ["networking-and-protocols", "database-internals", "infra-technologies"], ["distributed-systems-core", "distributed-storage-consensus", "hld-projects"]],
  ["02", "distributed-systems-core", ["networking-and-protocols", "database-internals", "hld-concepts"], ["distributed-storage-consensus", "hld-projects"]],
  ["02", "distributed-storage-consensus", ["networking-and-protocols", "database-internals", "hld-concepts", "distributed-systems-core"], ["hld-projects"]],
  ["02", "hld-projects", ["hld-concepts", "distributed-systems-core", "distributed-storage-consensus"], ["applied-ml-system-design", "genai-rag-and-vectors", "genai-system-design"]],
  ["02", "genai-rag-and-vectors", ["database-internals", "hld-concepts", "applied-ml-system-design"], ["genai-system-design", "genai-inference-serving"]],
  ["02", "genai-system-design", ["hld-concepts", "lld-concepts", "genai-rag-and-vectors"], ["genai-inference-serving", "behavioral-interviews"]],
  ["02", "genai-inference-serving", ["hld-concepts", "genai-rag-and-vectors", "genai-system-design"], ["behavioral-interviews", "salary-negotiation"]],
  ["03", "two-pointers", [], ["sliding-window", "binary-search"]],
  ["03", "sliding-window", ["two-pointers"], ["binary-search", "heap-priority-queue"]],
  ["03", "trie", ["bfs-dfs"], ["union-find", "dynamic-programming"]],
  ["03", "union-find", ["bfs-dfs", "trie"], ["dynamic-programming", "lld-concepts"]],
  ["03", "lld-concepts", ["two-pointers", "sliding-window", "trie", "union-find"], ["design-patterns", "lld-projects"]],
  ["03", "lld-projects", ["lld-concepts", "design-patterns"], ["networking-and-protocols", "hld-concepts"]],
  ["03", "networking-and-protocols", ["lld-projects"], ["hld-concepts", "database-internals", "infra-technologies"]],
  ["03", "infra-technologies", ["networking-and-protocols", "hld-concepts", "database-internals"], ["distributed-systems-core", "distributed-storage-consensus", "hld-projects"]],
  ["03", "salary-negotiation", ["behavioral-interviews"], []],
];

// The seven report rules this order breaks on purpose, from five contradictions.
const BROKEN = [
  ["01 notes", "bfs-dfs", "heap-priority-queue"],
  ["01 notes", "hld-concepts", "database-internals"],
  ["01 notes", "infra-technologies", "database-internals"],
  ["01 notes", "genai-system-design", "applied-ml-system-design"],
  ["02", "dynamic-programming", "trie"],
  ["02", "dynamic-programming", "union-find"],
  ["02", "infra-technologies", "hld-concepts"],
];

test("the deck order names every flashcard deck exactly once", () => {
  const decks = fs
    .readdirSync(path.join(repoRoot, "flashcards"))
    .filter((f) => f.endsWith(".md") && f !== "README.md" && f !== "AGENTS.md")
    .map((f) => f.replace(/\.md$/, ""));
  assert.equal(decks.length, 28);
  assert.deepEqual([...ORDER].sort(), decks.sort());
});

test("the deck order follows the audit rules except the seven listed contradictions", () => {
  const brokenSet = new Set(BROKEN.map(([, a, b]) => `${a}<${b}`));
  const seen = new Set();
  const violated = [];
  let checks = 0;
  for (const [row, page, after, before] of RULES) {
    for (const n of after) {
      checks += 1;
      seen.add(`${n}<${page}`);
      if (!(at(n) < at(page))) violated.push(`${n}<${page}`);
    }
    for (const n of before) {
      checks += 1;
      seen.add(`${page}<${n}`);
      if (!(at(page) < at(n))) violated.push(`${page}<${n}`);
    }
  }
  assert.ok(checks >= 120, `only ${checks} rule checks ran`);
  // every contradiction is a rule that exists in the modelled reports, and is broken here
  for (const key of brokenSet) assert.ok(seen.has(key), `${key} is not a modelled rule`);
  assert.deepEqual([...new Set(violated)].sort(), [...brokenSet].sort());
});

test("the deck order keeps the tracks in the audit's sequence", () => {
  const first = (names) => Math.min(...names.map(at));
  const last = (names) => Math.max(...names.map(at));
  const coding = ["two-pointers", "sliding-window", "binary-search", "heap-priority-queue", "greedy", "bfs-dfs", "backtracking", "trie", "union-find", "dynamic-programming"];
  const lld = ["lld-concepts", "design-patterns", "lld-projects"];
  const hld = ["networking-and-protocols", "database-internals", "hld-concepts", "infra-technologies", "distributed-systems-core", "distributed-storage-consensus", "hld-projects"];
  const genai = ["applied-ml-system-design", "genai-rag-and-vectors", "genai-system-design", "genai-inference-serving"];
  assert.ok(last(coding) < first(lld));
  assert.ok(last(lld) < first(hld));
  assert.ok(last(hld) < first(genai));
  assert.equal(at("behavioral-interviews"), ORDER.length - 2);
  assert.equal(at("salary-negotiation"), ORDER.length - 1);
});

test("the flashcards loader applies the order", () => {
  const src = fs.readFileSync(path.join(portalRoot, "src/content/flashcards.ts"), "utf-8");
  assert.ok(
    src.includes("return orderExplicit(decks, (deck) => deck.id, FLASHCARD_DECK_ORDER);")
  );
});

test("the exported flashcards index lists decks in curriculum order", (t) => {
  const file = path.join(portalRoot, "out/flashcards/index.html");
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; list check skipped.");
  const html = fs.readFileSync(file, "utf-8");
  const seen = [];
  for (const m of html.matchAll(/href="\/computer-science-interview-prep\/flashcards\/([^"/]+)\/"/g)) {
    if (!seen.includes(m[1])) seen.push(m[1]);
  }
  assert.deepEqual(seen, [...ORDER]);
});
import "./require-export.mjs";
