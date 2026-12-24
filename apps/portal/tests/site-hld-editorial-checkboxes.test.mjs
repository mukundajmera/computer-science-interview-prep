import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const read = (...p) => fs.readFileSync(path.join(repoRoot, ...p), "utf-8");

// Audit step 9a (P1-HLD-03-F20, P2 P1-HLD-03-F21).
test("distributed-object-storage APPROACH.md has no authoring-process note", () => {
  const s = read("04-hld-projects", "distributed-object-storage", "APPROACH.md");
  assert.equal(/Let's recalculate|\(Wait,/.test(s), false);
  assert.match(s, /Using these numbers:/);
});

test("distributed-object-storage states one object count: 0.68B objects, about 147 MB average, no 2.12B or 47 MB", () => {
  const dir = ["04-hld-projects", "distributed-object-storage"];
  const approach = read(...dir, "APPROACH.md");
  assert.equal(/2\.12\\text\{B\}|2\.12\s*B/.test(approach), false, "2.12B object count");
  assert.equal(/(?<![0-9])47\\text\{ MB\}|59\.3/.test(approach), false, "47 MB median / 59.3 MB mean");
  assert.match(approach, /fixes \$0\.68\\text\{B\}\$ objects for \$100\\text\{ PB\}\$, an average of about \$147\\text\{ MB\}\$/);
  assert.match(approach, /680\\text\{ GB\}/);
  for (const f of ["PROBLEM.md", "RUBRIC.md", "STRONG-ANSWER.md"]) {
    assert.match(read(...dir, f), /0\.68/, f);
    assert.equal(/2\.12/.test(read(...dir, f)), false, f);
  }
});

test("google-maps requirements are plain bullets, not unchecked task boxes", () => {
  for (const f of ["DESIGN.md", "PROBLEM.md"]) {
    const s = read("04-hld-projects", "google-maps", f);
    assert.equal(/^\s*- \[[ xX]\]/m.test(s), false, f);
    assert.equal((s.match(/^- (\*\*)?FR\d/gm) || []).length, 4, f);
  }
});

test("export: /hld/google-maps shows no checkbox inputs and no editorial note", (t) => {
  const out = path.join(portalRoot, "out", "hld");
  if (!fs.existsSync(out)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const strip = (h) => h.replace(/<script[\s\S]*?<\/script>/g, "");
  const maps = strip(fs.readFileSync(path.join(out, "google-maps", "index.html"), "utf-8"));
  assert.equal(/type="checkbox"/.test(maps), false);
  const dos = strip(fs.readFileSync(path.join(out, "distributed-object-storage", "index.html"), "utf-8"));
  assert.equal(/Let(&#x27;|')s recalculate/.test(dos), false);
});
import "./require-export.mjs";
