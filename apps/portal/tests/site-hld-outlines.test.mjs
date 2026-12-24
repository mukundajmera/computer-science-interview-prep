import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const SLUGS = ["ad-click-aggregator", "job-scheduler", "live-comments", "metrics-monitoring", "online-auction", "payment-system", "price-tracking-service", "social-post-search", "web-crawler"];

// Audit step 8d (P1-REVEAL-07-F01): the nine template outlines now reveal the project's STRONG-ANSWER.
test("export: the nine HLD reveal pages show the strong answer, not the generic outline", (t) => {
  const outDir = path.join(portalRoot, "out", "reveal", "solution", "hld");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  for (const slug of SLUGS) {
    const html = fs.readFileSync(path.join(outDir, slug, "index.html"), "utf-8");
    const main = (html.match(/<article[\s\S]*?<\/article>/) || [html])[0].replace(/<[^>]+>/g, " ");
    assert.match(main, /Strong Answer/, slug);
    assert.equal(/Clarify FR\/NFR and hard constraints|Clarify core functional requirements and strict out-of-scope/.test(main), false, slug);
    assert.ok(main.split(/\s+/).filter(Boolean).length >= 250, `${slug}: reveal text is too short`);
  }
});
import "./require-export.mjs";
