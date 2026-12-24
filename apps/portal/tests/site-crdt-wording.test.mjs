import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const page = path.join(repoRoot, "00-theory", "distributed-systems", "crdt-conflict-free-replicated-data-types.md");

// Audit step 9g (P2 P1-THEORY-06-F11): the page called its mathematical foundation "magic".
test("crdt theory page states the join-semilattice foundation without calling it magic", () => {
  const s = fs.readFileSync(page, "utf-8");
  assert.equal(/\bmagic(al|ally)?\b/i.test(s), false);
  assert.match(s, /^State-based CRDTs depend on a mathematical concept called a join-semilattice\. A join-semilattice defines a framework/m);
});

test("no theory prose paragraph outside code calls something magic", () => {
  const root = path.join(repoRoot, "00-theory");
  const bad = [];
  const walk = (dir) => {
    for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
      const p = path.join(dir, e.name);
      if (e.isDirectory()) { walk(p); continue; }
      if (!e.name.endsWith(".md")) continue;
      let fence = false;
      fs.readFileSync(p, "utf-8").split("\n").forEach((line, i) => {
        if (/^\s*```/.test(line)) { fence = !fence; return; }
        if (fence) return;
        if (/\bmagic(al|ally)?\b/i.test(line.replace(/`[^`]*`/g, ""))) bad.push(`${path.relative(repoRoot, p)}:${i + 1}`);
      });
    }
  };
  walk(root);
  assert.deepEqual(bad, []);
});

test("export: the crdt page shows the new sentence and no 'magic'", (t) => {
  const file = path.join(portalRoot, "out", "theory", "distributed-systems", "crdt-conflict-free-replicated-data-types", "index.html");
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.match(html, /State-based CRDTs depend on a mathematical concept called a join-semilattice/);
  assert.equal(/magic of state-based/i.test(html), false);
});
import "./require-export.mjs";
