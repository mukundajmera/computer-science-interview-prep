import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");

// Audit step 9b (P2 P1-HLDCONCEPTS-01-F10): an escaped "\n## Conclusion\n\n" sat in one line of THEORY.md.
// Rule: outside code fences and inline code, no Markdown line may contain a literal backslash-n before a heading marker or blank line.
export function literalNewlineLines(text) {
  const out = [];
  let fence = false;
  text.split("\n").forEach((line, i) => {
    if (/^\s*```/.test(line)) { fence = !fence; return; }
    if (fence) return;
    const t = line.replace(/`[^`]*`/g, "").replace(/\$[^$]*\$/g, "");
    if (/\\n\s*#/.test(t) || /\\n\\n/.test(t) || /^\s*\\n/.test(t)) out.push(i + 1);
  });
  return out;
}

test("rule function flags escaped newlines and ignores code", () => {
  assert.deepEqual(literalNewlineLines("a\n\\n## Conclusion\\n\\nText"), [2]);
  assert.deepEqual(literalNewlineLines("Use `\\n\\n` here\n```\nx\\n\\ny\n```\n$a\\n\\nb$"), []);
});

test("no tracked Markdown page carries an escaped newline before a heading or blank line", () => {
  const files = execFileSync("git", ["ls-files", "*.md"], { cwd: repoRoot, encoding: "utf-8" }).split("\n").filter((f) => f && !f.startsWith("docs/audit/"));
  assert.ok(files.length > 1000);
  const bad = [];
  for (const f of files) {
    const hits = literalNewlineLines(fs.readFileSync(path.join(repoRoot, f), "utf-8"));
    if (hits.length) bad.push(`${f}:${hits.join(",")}`);
  }
  assert.deepEqual(bad, []);
});

test("export: /hld-concepts/api-gateway has a Conclusion heading and no literal \\n", (t) => {
  const file = path.join(portalRoot, "out", "hld-concepts", "api-gateway", "index.html");
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.match(html, /<h[2-6][^>]*id="conclusion"/);
  assert.equal(/\\n## Conclusion/.test(html), false);
});
import "./require-export.mjs";
