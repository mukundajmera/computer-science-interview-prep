import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const MARKER = /^\*End of Case Study\*\s*$/m;

// Audit step 9f (P1-CASESTUDIES-02-F14): "*End of Case Study*" sat in the middle of the stripe-ledger-engine article.
test("an End of Case Study marker, where present, is the last line of its case study", () => {
  const root = path.join(repoRoot, "case-studies");
  let withMarker = 0;
  let checked = 0;
  for (const slug of fs.readdirSync(root)) {
    const file = path.join(root, slug, "README.md");
    if (!fs.existsSync(file)) continue;
    checked++;
    const lines = fs.readFileSync(file, "utf-8").split("\n").map((l) => l.trimEnd());
    const idx = lines.findIndex((l) => MARKER.test(l));
    if (idx === -1) continue;
    withMarker++;
    assert.equal(lines[idx - 1], "", `${slug}: needs a blank line before the marker so it is not part of the last list item`);
    const rest = lines.slice(idx + 1).filter((l) => l.trim() !== "" && l.trim() !== "---");
    assert.deepEqual(rest, [], `${slug}: content follows the End of Case Study marker`);
  }
  assert.ok(checked >= 15, `expected the case studies, saw ${checked}`);
  assert.ok(withMarker >= 3, `the end-of-file markers are kept, saw ${withMarker}`);
});

test("export: stripe-ledger-engine page shows no End of Case Study marker mid-article", (t) => {
  const file = path.join(portalRoot, "out", "case-studies", "stripe-ledger-engine", "index.html");
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.equal(/End of Case Study/.test(html), false);
  assert.match(html, /Additional Context: Handling Distributed Transactions/);
});

test("export: the snowflake End of Case Study marker is its own paragraph, not inside a list item", (t) => {
  const file = path.join(portalRoot, "out", "case-studies", "snowflake-data-warehouse", "index.html");
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.match(html, /<p><em>End of Case Study<\/em><\/p>/);
  assert.equal(/<em>End of Case Study<\/em><\/li>/.test(html), false);
});
import "./require-export.mjs";
