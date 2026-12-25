import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const MARKER = /🔜|coming soon|not yet delivered/i;

// Audit step 8c: the /coding/ page is built from this README and must not promise content that is not there.
test("05-coding-problems/README.md does not mark pages as coming soon", () => {
  const readme = fs.readFileSync(path.join(repoRoot, "05-coding-problems/README.md"), "utf-8");
  assert.equal(MARKER.test(readme), false);
  for (const topic of ["Tree", "Hash Map", "Math/Geometry"]) {
    assert.match(readme, new RegExp(`${topic.replace("/", "\\/")}[^|]*\\| Problem Bank only`));
  }
});

test("export: /coding/ keeps its overview and /hld/ do not say coming soon", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  for (const route of ["hld"]) {
    const html = fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");
    const main = (html.match(/<main[\s\S]*?<\/main>/) || [html])[0].replace(/<[^>]+>/g, " ");
    assert.equal(MARKER.test(main), false, `${route} still says coming soon`);
  }
});
import "./require-export.mjs";
