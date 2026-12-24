import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const outDir = path.join(portalRoot, "out");
const registry = fs.readFileSync(path.join(portalRoot, "src/content/registry.ts"), "utf-8");

// Audit step 8a: asset and tooling folders are not lessons and must not become routes.
test("registry skips a case-study folder with no README and an HLD folder with no problem or design", () => {
  assert.match(registry, /if \(!fileExists\(readme\)\) continue;/);
  assert.match(registry, /if \(!problem && !design\) continue;/);
});

test("the folders that triggered the audit findings still have no lesson file", () => {
  assert.ok(!fs.existsSync(path.join(repoRoot, "case-studies/diagrams/README.md")));
  assert.ok(!fs.existsSync(path.join(repoRoot, "04-hld-projects/tools/PROBLEM.md")));
  assert.ok(!fs.existsSync(path.join(repoRoot, "04-hld-projects/tools/DESIGN.md")));
});

test("export: no page, link or search entry for case-studies/diagrams or hld/tools", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  for (const route of ["case-studies/diagrams", "hld/tools"]) {
    assert.ok(!fs.existsSync(path.join(outDir, route)), `${route} must not be exported`);
  }
  const stack = [outDir];
  const bad = [];
  while (stack.length) {
    const dir = stack.pop();
    for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
      const p = path.join(dir, e.name);
      if (e.isDirectory()) stack.push(p);
      else if (/\.(html|xml|json|txt)$/.test(e.name)) {
        const text = fs.readFileSync(p, "utf-8");
        if (/\/(case-studies\/diagrams|hld\/tools)\//.test(text)) bad.push(path.relative(outDir, p));
      }
    }
  }
  assert.deepEqual(bad.slice(0, 10), []);
});
import "./require-export.mjs";
