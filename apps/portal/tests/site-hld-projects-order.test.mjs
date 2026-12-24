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
const { HLD_PROJECT_ORDER: ORDER } = await load("prereq-order");
const { projectLevel } = await load("unit-levels");
const LEVELS = new Proxy({}, { get: (_t, name) => projectLevel("hld", String(name)) });
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const at = (n) => ORDER.indexOf(n);

// [before, after, source]: every order finding in P1-HLD-01..07 that names pages. 03 F17 "after foundational
// storage" is read as file-storage before google-maps; 04 F09 "foundational storage/messaging/observability"
// is read as key-value-store, kafka-distributed-broker and metrics-monitoring, "scheduler and realtime
// applications" as job-scheduler, live-comments and nearby-friends, "later" as live-video and multi-region.
// Not modelled, no page named: 02 F08 cache/CDN and consensus foundations before wallet and lock, 03 F13
// snowflake before "systems that use IDs", 03 F14 "baseline transaction projects", 03 F15 "before the
// specialized projects", 03 F17 routing/geospatial prerequisites. Findings that only ask for level order
// (01 F09, 05 F02, 06 F10, 07 F13) are met by the level order. 03 F11 asks for tracing directly before
// tracing-system; only the order is modelled, not adjacency.
const RULES = [
  ["ecommerce-backend", "file-storage", "03-F10/F16"],
  ["ecommerce-backend", "distributed-object-storage", "03-F10/F16"],
  ["file-storage", "distributed-object-storage", "03-F10/F16"],
  ["distributed-object-storage", "distributed-tracing", "03-F10"],
  ["distributed-tracing", "distributed-tracing-system", "03-F11/F12"],
  ["distributed-tracing-system", "distributed-workflow-orchestrator", "03-F12"],
  ["ecommerce-backend", "distributed-workflow-orchestrator", "03-F14/F15"],
  ["file-storage", "google-maps", "03-F17"],
  ["key-value-store", "job-scheduler", "04-F09"],
  ["key-value-store", "live-comments", "04-F09"],
  ["key-value-store", "nearby-friends", "04-F09"],
  ["key-value-store", "live-video-streaming-pipeline", "04-F09"],
  ["key-value-store", "multi-region-active-active", "04-F09"],
  ["kafka-distributed-broker", "job-scheduler", "04-F09"],
  ["kafka-distributed-broker", "live-comments", "04-F09"],
  ["kafka-distributed-broker", "nearby-friends", "04-F09"],
  ["kafka-distributed-broker", "live-video-streaming-pipeline", "04-F09"],
  ["kafka-distributed-broker", "multi-region-active-active", "04-F09"],
  ["metrics-monitoring", "job-scheduler", "04-F09"],
  ["metrics-monitoring", "live-comments", "04-F09"],
  ["metrics-monitoring", "nearby-friends", "04-F09"],
  ["metrics-monitoring", "live-video-streaming-pipeline", "04-F09"],
  ["metrics-monitoring", "multi-region-active-active", "04-F09"],
  ["job-scheduler", "live-video-streaming-pipeline", "04-F09"],
  ["job-scheduler", "multi-region-active-active", "04-F09"],
  ["live-comments", "live-video-streaming-pipeline", "04-F09"],
  ["live-comments", "multi-region-active-active", "04-F09"],
  ["nearby-friends", "live-video-streaming-pipeline", "04-F09"],
  ["nearby-friends", "multi-region-active-active", "04-F09"],
];

test("the HLD order names every HLD project folder once", () => {
  const base = path.join(repoRoot, "04-hld-projects");
  const all = fs
    .readdirSync(base, { withFileTypes: true })
    .filter((e) => e.isDirectory() && !e.name.startsWith("__"))
    .map((e) => e.name)
    .filter((n) => n !== "tools"); // helper scripts, not a lesson: the registry skips it
  assert.equal(all.length, 53);
  assert.deepEqual([...ORDER].sort(), all.sort());
});

test("every rule holds in the order, and no rule asks for a higher level first", () => {
  const broken = [];
  for (const [a, b, src] of RULES) {
    assert.ok(RANK[LEVELS[a]] <= RANK[LEVELS[b]], `${a}<${b} is a cross-level rule that level order overrides`);
    if (LEVELS[a] === LEVELS[b] && !(at(a) < at(b))) broken.push(`${a}<${b} (${src})`);
  }
  assert.ok(RULES.length >= 25);
  assert.deepEqual(broken, []);
});

// The order the site shows (level first, then the editorial rank), pinned in full.
const PINNED_SITE_ORDER = [
  "pastebin",
  "search-autocomplete",
  "url-shortener",
  "ad-click-aggregator",
  "api-gateway",
  "bot-detection",
  "bot-detection-platform",
  "brokerage-platform",
  "chat-service",
  "collaborative-doc-editor",
  "content-delivery-network",
  "content-moderation",
  "content-moderation-platform",
  "digital-wallet",
  "distributed-cache",
  "distributed-cloud-storage-s3",
  "distributed-email-service",
  "distributed-lock",
  "ecommerce-backend",
  "file-storage",
  "distributed-object-storage",
  "distributed-tracing",
  "distributed-tracing-system",
  "distributed-unique-id-snowflake",
  "distributed-workflow-orchestrator",
  "google-maps",
  "kafka-distributed-broker",
  "key-value-store",
  "metrics-monitoring",
  "job-scheduler",
  "live-comments",
  "nearby-friends",
  "live-video-streaming-pipeline",
  "multi-region-active-active",
  "news-feed",
  "notification-service",
  "online-auction",
  "payment-system",
  "price-tracking-service",
  "proximity-service-yelp",
  "quick-commerce-delivery",
  "realtime-gaming-leaderboard",
  "realtime-metrics-platform",
  "ride-sharing",
  "social-graph-engine-tao",
  "social-post-search",
  "stock-exchange-matching-engine",
  "ticketing-platform",
  "typeahead-autocomplete",
  "unique-id-generator",
  "video-recommendations",
  "video-streaming",
  "web-crawler",
];

test("the order the site shows is pinned project by project", () => {
  const shown = [...ORDER].sort((a, b) => RANK[LEVELS[a]] - RANK[LEVELS[b]] || at(a) - at(b));
  assert.deepEqual(shown, PINNED_SITE_ORDER);
});

test("exported HLD chain follows the pinned order", (t) => {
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
      nextOf(`/hld/${PINNED_SITE_ORDER[i]}/`),
      `/hld/${PINNED_SITE_ORDER[i + 1]}/`,
      PINNED_SITE_ORDER[i]
    );
  }
});
import "./require-export.mjs";
