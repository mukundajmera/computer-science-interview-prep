import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";
import ts from "typescript";

// Audit step 9k (FLASHCARDS-01-F03, 03-F09): database-internals / networking-and-protocols fell through to "Coding",
// applied-ml-system-design was filed under HLD apart from GenAI.
const src = fs.readFileSync(new URL("../src/content/flashcards.ts", import.meta.url), "utf-8");
const fn = src.match(/export function getFlashcardsCategory[\s\S]*?\n}\n/)[0].replace("export ", "");
const getFlashcardsCategory = new Function(`${ts.transpileModule(fn, { compilerOptions: { target: ts.ScriptTarget.ES2022 } }).outputText}; return getFlashcardsCategory;`)();

const EXPECTED = {
  "applied-ml-system-design": "GenAI",
  "database-internals": "HLD",
  "networking-and-protocols": "HLD",
  "distributed-storage-consensus": "HLD",
  "distributed-systems-core": "HLD",
  "hld-concepts": "HLD",
  "hld-projects": "HLD",
  "infra-technologies": "HLD",
  "design-patterns": "LLD",
  "lld-concepts": "LLD",
  "lld-projects": "LLD",
  "ai-coding-interview": "GenAI",
  "ai-coding-interviews": "GenAI",
  "genai-inference-serving": "GenAI",
  "genai-rag-and-vectors": "GenAI",
  "genai-system-design": "GenAI",
  "behavioral-interviews": "Behavioral",
  "salary-negotiation": "Behavioral",
  backtracking: "Coding",
  "bfs-dfs": "Coding",
  "binary-search": "Coding",
  "dynamic-programming": "Coding",
  greedy: "Coding",
  "heap-priority-queue": "Coding",
  "sliding-window": "Coding",
  trie: "Coding",
  "two-pointers": "Coding",
  "union-find": "Coding",
};

test("every flashcard deck id maps to its expected catalog category", () => {
  for (const [id, cat] of Object.entries(EXPECTED)) assert.equal(getFlashcardsCategory(id), cat, id);
});

test("the expectation table covers every deck file in /flashcards", () => {
  const dir = new URL("../../../flashcards/", import.meta.url);
  const ids = fs.readdirSync(dir).filter((f) => f.endsWith(".md") && !["README.md", "AGENTS.md"].includes(f)).map((f) => f.replace(/\.md$/, ""));
  assert.deepEqual(ids.sort(), Object.keys(EXPECTED).sort());
});

const OUT = new URL("../out/", import.meta.url);
test("exported sitemap lists every flashcard deck and deck pages show the corrected category", { skip: !fs.existsSync(new URL("sitemap.xml", OUT)) }, () => {
  const sitemap = fs.readFileSync(new URL("sitemap.xml", OUT), "utf-8");
  for (const id of Object.keys(EXPECTED)) assert.ok(sitemap.includes(`/flashcards/${id}`), `sitemap lists ${id}`);
  for (const id of ["database-internals", "networking-and-protocols"]) {
    const html = fs.readFileSync(new URL(`flashcards/${id}/index.html`, OUT), "utf-8").replace(/<!-- -->/g, "");
    assert.match(html, /cards • HLD/, id);
  }
  const ml = fs.readFileSync(new URL("flashcards/applied-ml-system-design/index.html", OUT), "utf-8").replace(/<!-- -->/g, "");
  assert.match(ml, /cards • GenAI/);
});
