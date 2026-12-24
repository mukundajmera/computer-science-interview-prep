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
const { CODING_TOPIC_ORDER: ORDER } = await load("prereq-order");
const { CODING_TOPIC_LEVELS: LEVELS } = await load("unit-levels");
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const at = (n) => ORDER.indexOf(n);

// [before, after, source]: every order finding in P1-CODING-01..04 that names topics, applied to
// the numbered pack and its un-numbered twin. Not modelled because they contradict another
// finding or name no topic: see the PR body (02 F15 "after intervals", 02 F16 "greedy after dp",
// 03 F20 "dp before graphs", 03 F22 "heap before bfs-dfs", 04 F17 "or before DP",
// "alongside" and "immediately after" wording, and 01 F06 grouping/merging).
const RULES = [
  ["01-two-pointers", "02-sliding-window", "04-F16/04-F14"],
  ["01-two-pointers", "sliding-window", "04-F16/04-F14"],
  ["two-pointers", "02-sliding-window", "04-F16/04-F14"],
  ["two-pointers", "sliding-window", "04-F16/04-F14"],
  ["01-two-pointers", "03-intervals", "04-F16"],
  ["two-pointers", "03-intervals", "04-F16"],
  ["01-two-pointers", "04-stacks", "04-F16"],
  ["two-pointers", "04-stacks", "04-F16"],
  ["01-two-pointers", "05-linked-list", "04-F16"],
  ["two-pointers", "05-linked-list", "04-F16"],
  ["01-two-pointers", "06-binary-search", "04-F16/01-F28/03-F19"],
  ["01-two-pointers", "binary-search", "04-F16/01-F28/03-F19"],
  ["two-pointers", "06-binary-search", "04-F16/01-F28/03-F19"],
  ["two-pointers", "binary-search", "04-F16/01-F28/03-F19"],
  ["01-two-pointers", "07-heap", "04-F16"],
  ["01-two-pointers", "heap-priority-queue", "04-F16"],
  ["two-pointers", "07-heap", "04-F16"],
  ["two-pointers", "heap-priority-queue", "04-F16"],
  ["01-two-pointers", "08-dfs", "04-F16"],
  ["two-pointers", "08-dfs", "04-F16"],
  ["01-two-pointers", "09-bfs", "04-F16"],
  ["two-pointers", "09-bfs", "04-F16"],
  ["01-two-pointers", "bfs-dfs", "04-F16"],
  ["two-pointers", "bfs-dfs", "04-F16"],
  ["01-two-pointers", "10-backtracking", "04-F16"],
  ["01-two-pointers", "backtracking", "04-F16"],
  ["two-pointers", "10-backtracking", "04-F16"],
  ["two-pointers", "backtracking", "04-F16"],
  ["01-two-pointers", "11-graphs", "04-F16"],
  ["two-pointers", "11-graphs", "04-F16"],
  ["01-two-pointers", "12-dynamic-programming", "04-F16"],
  ["01-two-pointers", "dynamic-programming", "04-F16"],
  ["two-pointers", "12-dynamic-programming", "04-F16"],
  ["two-pointers", "dynamic-programming", "04-F16"],
  ["01-two-pointers", "13-greedy", "04-F16"],
  ["01-two-pointers", "greedy", "04-F16"],
  ["two-pointers", "13-greedy", "04-F16"],
  ["two-pointers", "greedy", "04-F16"],
  ["01-two-pointers", "14-trie", "04-F16"],
  ["01-two-pointers", "trie", "04-F16"],
  ["two-pointers", "14-trie", "04-F16"],
  ["two-pointers", "trie", "04-F16"],
  ["01-two-pointers", "15-prefix-sum", "04-F16"],
  ["two-pointers", "15-prefix-sum", "04-F16"],
  ["01-two-pointers", "16-matrices", "04-F16/03-F15"],
  ["two-pointers", "16-matrices", "04-F16/03-F15"],
  ["01-two-pointers", "17-union-find", "04-F16"],
  ["01-two-pointers", "union-find", "04-F16"],
  ["two-pointers", "17-union-find", "04-F16"],
  ["two-pointers", "union-find", "04-F16"],
  ["02-sliding-window", "06-binary-search", "04-F14/01-F28/03-F19"],
  ["02-sliding-window", "binary-search", "04-F14/01-F28/03-F19"],
  ["sliding-window", "06-binary-search", "04-F14/01-F28/03-F19"],
  ["sliding-window", "binary-search", "04-F14/01-F28/03-F19"],
  ["02-sliding-window", "15-prefix-sum", "02-F15"],
  ["sliding-window", "15-prefix-sum", "02-F15"],
  ["15-prefix-sum", "06-binary-search", "02-F15/03-F19"],
  ["15-prefix-sum", "binary-search", "02-F15/03-F19"],
  ["15-prefix-sum", "07-heap", "02-F15/01-F32"],
  ["15-prefix-sum", "heap-priority-queue", "02-F15/01-F32"],
  ["15-prefix-sum", "08-dfs", "02-F15"],
  ["08-dfs", "07-heap", "02-F16"],
  ["08-dfs", "heap-priority-queue", "02-F16"],
  ["09-bfs", "07-heap", "02-F16"],
  ["09-bfs", "heap-priority-queue", "02-F16"],
  ["07-heap", "11-graphs", "02-F16"],
  ["heap-priority-queue", "11-graphs", "02-F16"],
  ["11-graphs", "10-backtracking", "02-F16"],
  ["11-graphs", "backtracking", "02-F16"],
  ["10-backtracking", "12-dynamic-programming", "02-F16/03-F17/03-F20"],
  ["10-backtracking", "dynamic-programming", "02-F16/03-F17/03-F20"],
  ["backtracking", "12-dynamic-programming", "02-F16/03-F17/03-F20"],
  ["backtracking", "dynamic-programming", "02-F16/03-F17/03-F20"],
  ["12-dynamic-programming", "14-trie", "02-F16/03-F20"],
  ["12-dynamic-programming", "trie", "02-F16/03-F20"],
  ["dynamic-programming", "14-trie", "02-F16/03-F20"],
  ["dynamic-programming", "trie", "02-F16/03-F20"],
  ["13-greedy", "14-trie", "02-F16"],
  ["13-greedy", "trie", "02-F16"],
  ["greedy", "14-trie", "02-F16"],
  ["greedy", "trie", "02-F16"],
  ["08-dfs", "11-graphs", "02-F16"],
  ["09-bfs", "11-graphs", "02-F16"],
  ["04-stacks", "03-intervals", "01-F16"],
  ["05-linked-list", "03-intervals", "01-F16/01-F24"],
  ["06-binary-search", "03-intervals", "01-F16/01-F28"],
  ["binary-search", "03-intervals", "01-F16/01-F28"],
  ["15-prefix-sum", "03-intervals", "01-F16"],
  ["05-linked-list", "07-heap", "01-F24/01-F32"],
  ["05-linked-list", "heap-priority-queue", "01-F24/01-F32"],
  ["16-matrices", "07-heap", "01-F32"],
  ["16-matrices", "heap-priority-queue", "01-F32"],
  ["06-binary-search", "07-heap", "01-F32/03-F19/03-F22"],
  ["06-binary-search", "heap-priority-queue", "01-F32/03-F19/03-F22"],
  ["binary-search", "07-heap", "01-F32/03-F19/03-F22"],
  ["binary-search", "heap-priority-queue", "01-F32/03-F19/03-F22"],
  ["02-sliding-window", "16-matrices", "03-F15"],
  ["sliding-window", "16-matrices", "03-F15"],
  ["15-prefix-sum", "16-matrices", "03-F15"],
  ["16-matrices", "bfs-dfs", "03-F15/03-F18"],
  ["16-matrices", "10-backtracking", "03-F15"],
  ["16-matrices", "backtracking", "03-F15"],
  ["16-matrices", "12-dynamic-programming", "03-F15"],
  ["16-matrices", "dynamic-programming", "03-F15"],
  ["bfs-dfs", "17-union-find", "03-F16/03-F18/04-F17"],
  ["bfs-dfs", "union-find", "03-F16/03-F18/04-F17"],
  ["11-graphs", "17-union-find", "03-F16"],
  ["11-graphs", "union-find", "03-F16"],
  ["06-binary-search", "10-backtracking", "03-F17/03-F19"],
  ["06-binary-search", "backtracking", "03-F17/03-F19"],
  ["binary-search", "10-backtracking", "03-F17/03-F19"],
  ["binary-search", "backtracking", "03-F17/03-F19"],
  ["bfs-dfs", "10-backtracking", "03-F17/03-F18"],
  ["bfs-dfs", "backtracking", "03-F17/03-F18"],
  ["06-binary-search", "bfs-dfs", "03-F18/03-F19"],
  ["binary-search", "bfs-dfs", "03-F18/03-F19"],
  ["04-stacks", "bfs-dfs", "03-F18"],
  ["05-linked-list", "bfs-dfs", "03-F18"],
  ["bfs-dfs", "12-dynamic-programming", "03-F18/03-F20"],
  ["bfs-dfs", "dynamic-programming", "03-F18/03-F20"],
  ["08-dfs", "10-backtracking", "03-F18"],
  ["08-dfs", "backtracking", "03-F18"],
  ["08-dfs", "17-union-find", "03-F18"],
  ["08-dfs", "union-find", "03-F18"],
  ["08-dfs", "12-dynamic-programming", "03-F18"],
  ["08-dfs", "dynamic-programming", "03-F18"],
  ["09-bfs", "10-backtracking", "03-F18"],
  ["09-bfs", "backtracking", "03-F18"],
  ["09-bfs", "17-union-find", "03-F18"],
  ["09-bfs", "union-find", "03-F18"],
  ["09-bfs", "12-dynamic-programming", "03-F18"],
  ["09-bfs", "dynamic-programming", "03-F18"],
  ["06-binary-search", "08-dfs", "03-F18"],
  ["binary-search", "08-dfs", "03-F18"],
  ["04-stacks", "08-dfs", "03-F18"],
  ["05-linked-list", "08-dfs", "03-F18"],
  ["16-matrices", "08-dfs", "03-F18"],
  ["06-binary-search", "09-bfs", "03-F18"],
  ["binary-search", "09-bfs", "03-F18"],
  ["04-stacks", "09-bfs", "03-F18"],
  ["05-linked-list", "09-bfs", "03-F18"],
  ["16-matrices", "09-bfs", "03-F18"],
  ["06-binary-search", "12-dynamic-programming", "03-F19"],
  ["06-binary-search", "dynamic-programming", "03-F19"],
  ["binary-search", "12-dynamic-programming", "03-F19"],
  ["binary-search", "dynamic-programming", "03-F19"],
  ["13-greedy", "12-dynamic-programming", "03-F20/03-F21"],
  ["13-greedy", "dynamic-programming", "03-F20/03-F21"],
  ["greedy", "12-dynamic-programming", "03-F20/03-F21"],
  ["greedy", "dynamic-programming", "03-F20/03-F21"],
  ["12-dynamic-programming", "17-union-find", "03-F20"],
  ["12-dynamic-programming", "union-find", "03-F20"],
  ["dynamic-programming", "17-union-find", "03-F20"],
  ["dynamic-programming", "union-find", "03-F20"],
  ["03-intervals", "13-greedy", "03-F21"],
  ["03-intervals", "greedy", "03-F21"],
  ["06-binary-search", "13-greedy", "03-F21"],
  ["06-binary-search", "greedy", "03-F21"],
  ["binary-search", "13-greedy", "03-F21"],
  ["binary-search", "greedy", "03-F21"],
  ["07-heap", "13-greedy", "03-F21/03-F22"],
  ["07-heap", "greedy", "03-F21/03-F22"],
  ["heap-priority-queue", "13-greedy", "03-F21/03-F22"],
  ["heap-priority-queue", "greedy", "03-F21/03-F22"],
  ["02-sliding-window", "07-heap", "03-F22"],
  ["02-sliding-window", "heap-priority-queue", "03-F22"],
  ["sliding-window", "07-heap", "03-F22"],
  ["sliding-window", "heap-priority-queue", "03-F22"],
  ["07-heap", "12-dynamic-programming", "03-F22"],
  ["07-heap", "dynamic-programming", "03-F22"],
  ["heap-priority-queue", "12-dynamic-programming", "03-F22"],
  ["heap-priority-queue", "dynamic-programming", "03-F22"],
  ["bfs-dfs", "14-trie", "04-F15"],
  ["bfs-dfs", "trie", "04-F15"],
  ["07-heap", "14-trie", "04-F15"],
  ["07-heap", "trie", "04-F15"],
  ["heap-priority-queue", "14-trie", "04-F15"],
  ["heap-priority-queue", "trie", "04-F15"],
  ["14-trie", "17-union-find", "04-F15/04-F17"],
  ["14-trie", "union-find", "04-F15/04-F17"],
  ["trie", "17-union-find", "04-F15/04-F17"],
  ["trie", "union-find", "04-F15/04-F17"],
];

const LEVEL_OVERRIDDEN = new Set(
  RULES.filter(([a, b]) => RANK[LEVELS[a]] > RANK[LEVELS[b]]).map(([a, b]) => `${a}<${b}`)
);

test("the coding order names every coding topic folder once", () => {
  const base = path.join(repoRoot, "05-coding-problems");
  const all = fs
    .readdirSync(base, { withFileTypes: true })
    .filter((e) => e.isDirectory() && !["problem-bank", "collections"].includes(e.name))
    .map((e) => e.name);
  assert.equal(all.length, 27);
  assert.deepEqual([...ORDER].sort(), all.sort());
});

test("every rule between two topics of one level holds in the order", () => {
  const broken = [];
  let same = 0;
  for (const [a, b, src] of RULES) {
    if (LEVELS[a] !== LEVELS[b]) continue;
    same += 1;
    if (!(at(a) < at(b))) broken.push(`${a}<${b} (${src})`);
  }
  assert.ok(same >= 90, `only ${same} same-level rules checked`);
  assert.deepEqual(broken, []);
});

test("rules across levels are overridden by level order, and the list is exactly the known one", () => {
  assert.deepEqual(
    [...LEVEL_OVERRIDDEN].sort(),
    [
      "02-sliding-window<06-binary-search",
      "02-sliding-window<07-heap",
      "02-sliding-window<15-prefix-sum",
      "02-sliding-window<16-matrices",
      "09-bfs<07-heap",
      "binary-search<03-intervals",
      "binary-search<07-heap",
      "binary-search<08-dfs",
      "sliding-window<06-binary-search",
      "sliding-window<07-heap",
      "sliding-window<15-prefix-sum",
      "sliding-window<16-matrices",
    ].sort()
  );
});

// The order the site shows (level first, then the editorial rank), pinned in full.
const PINNED_SITE_ORDER = [
  "01-two-pointers",
  "two-pointers",
  "15-prefix-sum",
  "06-binary-search",
  "05-linked-list",
  "04-stacks",
  "03-intervals",
  "16-matrices",
  "08-dfs",
  "07-heap",
  "02-sliding-window",
  "sliding-window",
  "binary-search",
  "09-bfs",
  "bfs-dfs",
  "heap-priority-queue",
  "11-graphs",
  "10-backtracking",
  "backtracking",
  "13-greedy",
  "greedy",
  "12-dynamic-programming",
  "dynamic-programming",
  "14-trie",
  "trie",
  "17-union-find",
  "union-find",
];

test("the order the site shows is pinned topic by topic", () => {
  const shown = [...ORDER].sort((a, b) => RANK[LEVELS[a]] - RANK[LEVELS[b]] || at(a) - at(b));
  assert.deepEqual(shown, PINNED_SITE_ORDER);
});

test("exported coding chain follows the pinned order", (t) => {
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
    assert.equal(
      nextOf(`/coding/${PINNED_SITE_ORDER[i]}/`),
      `/coding/${PINNED_SITE_ORDER[i + 1]}/`,
      PINNED_SITE_ORDER[i]
    );
  }
});
import "./require-export.mjs";
