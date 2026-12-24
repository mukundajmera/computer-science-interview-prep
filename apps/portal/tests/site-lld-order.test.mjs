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
const { LLD_PROJECT_ORDER: ORDER } = await load("prereq-order");
const { LLD_PROJECT_LEVELS: LEVELS } = await load("unit-levels");
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const at = (n) => ORDER.indexOf(n);

// [before, after, source]: every order finding in P1-LLD-01..08 that names pages. 01 F26 "board-game
// fundamentals" and 05 F14 "simpler queue/pub-sub material" are my reading of vague wording. Not
// modelled: 01 F16 "resilience concepts" (no page named), 01 F22 and 05 F14 "keep related pages together",
// 05 F18 "concurrency and payment modeling" (no page named). Findings that only ask for level order are met
// by the level order.
const RULES = [
  ["api-gateway-middleware", "api-gateway", "01-F12/F16"],
  ["tic-tac-toe", "chess-game", "01-F26"],
  ["connect-four", "chess-game", "01-F26"],
  ["snake-and-ladder", "chess-game", "01-F26"],
  ["in-memory-event-bus", "event-bus-pubsub-broker", "03-F02"],
  ["finite-state-machine", "food-delivery-platform", "03-F02"],
  ["finite-state-machine", "food-delivery-system", "03-F02"],
  ["lru-cache", "multi-policy-cache", "05-F11/F16"],
  ["in-memory-event-bus", "message-queue", "05-F14"],
  ["event-bus-pubsub-broker", "message-queue", "05-F14"],
  ["finite-state-machine", "online-auction", "05-F18"],
  ["rideshare-matching-engine", "ride-sharing-system", "07-F02"],
];

test("the LLD order names every LLD project once", () => {
  const base = path.join(repoRoot, "02-lld-projects");
  const all = fs
    .readdirSync(base, { withFileTypes: true })
    .filter((e) => e.isDirectory() && fs.existsSync(path.join(base, e.name, "PROBLEM.md")))
    .map((e) => e.name);
  assert.equal(all.length, 61);
  assert.deepEqual([...ORDER].sort(), all.sort());
});

test("every rule holds in the order, and no rule asks for a higher level first", () => {
  const broken = [];
  for (const [a, b, src] of RULES) {
    assert.ok(RANK[LEVELS[a]] <= RANK[LEVELS[b]], `${a}<${b} is a cross-level rule that level order overrides`);
    if (LEVELS[a] === LEVELS[b] && !(at(a) < at(b))) broken.push(`${a}<${b} (${src})`);
  }
  assert.ok(RULES.length >= 12);
  assert.deepEqual(broken, []);
});

// The order the site shows (level first, then the editorial rank), pinned in full.
const PINNED_SITE_ORDER = [
  "connect-four",
  "deck-of-cards",
  "snake-and-ladder",
  "amazon-locker",
  "api-gateway-middleware",
  "atm-system",
  "car-rental",
  "tic-tac-toe",
  "chess-game",
  "circuit-breaker-engine",
  "distributed-counter",
  "dynamic-config-feature-flag",
  "elevator-system",
  "finite-state-machine",
  "food-delivery-platform",
  "food-delivery-system",
  "hotel-management-system",
  "hotel-reservation",
  "in-memory-event-bus",
  "inventory-management",
  "library-management",
  "logging-framework",
  "meeting-room-scheduler",
  "movie-ticket-booking",
  "online-code-judge",
  "online-shopping-cart",
  "parking-lot",
  "restaurant-management",
  "task-planner",
  "text-editor",
  "unix-vfs",
  "vending-machine",
  "ad-click-aggregator",
  "api-gateway",
  "circuit-breaker",
  "dynamic-config-service",
  "event-bus-pubsub-broker",
  "file-system",
  "instagram-core",
  "job-scheduler",
  "key-value-store-lsm",
  "linkedin-connection",
  "live-comments",
  "lru-cache",
  "market-alert-engine",
  "message-queue",
  "multi-policy-cache",
  "notification-service",
  "online-auction",
  "payment-gateway-router",
  "payment-system",
  "price-tracking-service",
  "rate-limiter",
  "rideshare-matching-engine",
  "ride-sharing-system",
  "social-post-search",
  "splitwise",
  "stack-overflow",
  "web-crawler",
  "webhook-dispatcher",
  "youtube-top-k",
];

test("the order the site shows is pinned project by project", () => {
  const shown = [...ORDER].sort((a, b) => RANK[LEVELS[a]] - RANK[LEVELS[b]] || at(a) - at(b));
  assert.deepEqual(shown, PINNED_SITE_ORDER);
});

test("exported LLD chain follows the pinned order", (t) => {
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
      nextOf(`/lld/${PINNED_SITE_ORDER[i]}/`),
      `/lld/${PINNED_SITE_ORDER[i + 1]}/`,
      PINNED_SITE_ORDER[i]
    );
  }
});
import "./require-export.mjs";
