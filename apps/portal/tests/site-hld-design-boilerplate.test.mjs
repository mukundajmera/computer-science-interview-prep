import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const PLACEHOLDERS = [/^- Core user flow for .+\.$/m, /^- High availability, low latency, fault tolerance\.$/m];
const SLUGS = ["chat-service", "ecommerce-backend", "file-storage", "news-feed", "notification-service"];

// Audit step 8g (P1-HLD-03-F22/F23): five DESIGN.md files carried a Requirements section that was only
// two boilerplate bullets (the real requirements are in PROBLEM.md). The bullets are replaced by a one-line pointer to PROBLEM.md, because check_doc_headings.py requires the heading.
test("no HLD project DESIGN.md carries the placeholder requirements bullets", () => {
  const dir = path.join(repoRoot, "04-hld-projects");
  let checked = 0;
  for (const slug of fs.readdirSync(dir)) {
    const file = path.join(dir, slug, "DESIGN.md");
    if (!fs.existsSync(file)) continue;
    checked++;
    const raw = fs.readFileSync(file, "utf-8");
    for (const re of PLACEHOLDERS) assert.equal(re.test(raw), false, `${slug}/DESIGN.md: ${re}`);
  }
  assert.ok(checked >= 20, `expected the HLD project designs, saw ${checked}`);
});

test("the five cleaned designs keep their other sections and their PROBLEM.md", () => {
  for (const slug of SLUGS) {
    const design = fs.readFileSync(path.join(repoRoot, "04-hld-projects", slug, "DESIGN.md"), "utf-8");
    assert.match(design, /^## Back-of-envelope Estimation$/m, slug);
    // check_doc_headings.py requires the heading; with no real requirements text it points at PROBLEM.md
    assert.match(design, /^## Requirements and Constraints\n\nThe functional and non-functional requirements for this design are in \[PROBLEM\.md\]\(PROBLEM\.md\)\.\n\n## Back-of-envelope Estimation$/m, slug);
    const problem = fs.readFileSync(path.join(repoRoot, "04-hld-projects", slug, "PROBLEM.md"), "utf-8");
    assert.ok(problem.split(/\s+/).length > 300, `${slug}: PROBLEM.md should hold the real scenarios`);
  }
});

test("export: the five /hld pages show no placeholder bullets and no empty section", (t) => {
  const outDir = path.join(portalRoot, "out", "hld");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  for (const slug of SLUGS) {
    const html = fs.readFileSync(path.join(outDir, slug, "index.html"), "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
    assert.equal(/Core user flow for/.test(html), false, slug);
    assert.equal(/fault tolerance\.<\/li>/.test(html), false, slug);
    assert.equal(/Functional Requirements<\/h3>\s*<h3/.test(html), false, slug);
    // no heading is directly followed by a heading of the same or a higher level (an empty section)
    const empty = [...html.matchAll(/<h([2-6])[^>]*>([\s\S]*?)<\/h\1>\s*<h([1-6])[\s>]/g)]
      .filter((m) => Number(m[3]) <= Number(m[1]))
      .map((m) => m[2].replace(/<[^>]+>/g, "").trim());
    assert.deepEqual(empty, [], `${slug}: empty section`);
  }
});
import "./require-export.mjs";
