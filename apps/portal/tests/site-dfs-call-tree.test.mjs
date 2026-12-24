import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const readme = fs.readFileSync(path.join(repoRoot, "05-coding-problems", "08-dfs", "README.md"), "utf-8");

// Audit step 8h (P1-CODING-02-F17): the heading named the diagram tool and the leaf nodes were labelled "Done".
test("dfs README heading describes the concept, not the diagram tool", () => {
  assert.match(readme, /^### Recursive Call Tree$/m);
  assert.equal(/^#+ .*mermaid/im.test(readme), false);
});

test("dfs README diagram leaves are labelled Leaf, not Done", () => {
  const block = readme.match(/```mermaid\n([\s\S]*?)```/);
  assert.ok(block, "mermaid block kept");
  assert.equal(/\(\(Done\)\)/.test(block[1]), false);
  assert.equal((block[1].match(/\(\(Leaf\)\)/g) || []).length, 3);
  // "Done" is not referenced by prose elsewhere in the README
  assert.equal(/\bDone\b/.test(readme), false);
});

test("export: /coding/08-dfs shows the new heading and no Done label", (t) => {
  const file = path.join(portalRoot, "out", "coding", "08-dfs", "index.html");
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.match(html, /Recursive Call Tree/);
  assert.equal(/Recursion-Tree Mermaid/.test(html), false);
  assert.equal(/\(\(Done\)\)/.test(html), false);
});
import "./require-export.mjs";
