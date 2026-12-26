import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const repoRoot = path.resolve(portalRoot, "..", "..");

const CODING_PACKS = [
  "backtracking",
  "bfs-dfs",
  "binary-search",
  "dynamic-programming",
  "greedy",
  "heap-priority-queue",
  "sliding-window",
  "trie",
  "two-pointers",
  "union-find",
];

const MODULES = {
  "sections.mjs": "src/lib/sections.ts",
  "utils.mjs": "src/lib/utils.ts",
  "slug-title.mjs": "src/lib/slug-title.ts",
  "coding-policy.mjs": "src/content/coding-policy.ts",
  "safe-content.mjs": "src/content/safe-content.ts",
  "source-provenance.mjs": "src/content/source-provenance.ts",
  "resource-policy.mjs": "src/content/resource-policy.ts",
  "learning-metadata.mjs": "src/content/learning-metadata.ts",
  "draft-detection.mjs": "src/content/draft-detection.ts",
  "unit-levels.mjs": "src/content/unit-levels.ts",
  "unit-order.mjs": "src/content/unit-order.ts",
  "prereq-order.mjs": "src/content/prereq-order.ts",
  "heading-anchors.mjs": "src/content/heading-anchors.ts",
  "diagram-paths.mjs": "src/content/diagram-paths.ts",
  "loader.mjs": "src/content/loader.ts",
  "registry.mjs": "src/content/registry.ts",
  "route-manifest.mjs": "src/content/route-manifest.ts",
  "resource-links.mjs": "src/content/resource-links.ts",
};

const SPECIFIER_MAP = [
  [/@\/lib\/sections/g, "./sections.mjs"],
  [/@\/lib\/utils/g, "./utils.mjs"],
  [/@\/lib\/slug-title/g, "./slug-title.mjs"],
  [/@\/content\/coding-policy/g, "./coding-policy.mjs"],
  [/@\/content\/safe-content/g, "./safe-content.mjs"],
  [/@\/content\/source-provenance/g, "./source-provenance.mjs"],
  [/@\/content\/resource-policy/g, "./resource-policy.mjs"],
  [/@\/content\/heading-anchors/g, "./heading-anchors.mjs"],
  [/@\/content\/diagram-paths/g, "./diagram-paths.mjs"],
  [/@\/content\/loader/g, "./loader.mjs"],
  [/@\/content\/registry/g, "./registry.mjs"],
  ['from "./loader"', 'from "./loader.mjs"'],
  ['from "./safe-content"', 'from "./safe-content.mjs"'],
  ['from "./coding-policy"', 'from "./coding-policy.mjs"'],
  ['from "./source-provenance"', 'from "./source-provenance.mjs"'],
  ['from "./learning-metadata"', 'from "./learning-metadata.mjs"'],
  ['from "./draft-detection"', 'from "./draft-detection.mjs"'],
  ['from "./unit-levels"', 'from "./unit-levels.mjs"'],
  ['from "./unit-order"', 'from "./unit-order.mjs"'],
  ['from "./prereq-order"', 'from "./prereq-order.mjs"'],
];

function buildModules() {
  const dir = fs.mkdtempSync(path.join(portalRoot, "node_modules", ".tmp-coding-pack-"));
  for (const [outName, rel] of Object.entries(MODULES)) {
    const source = fs.readFileSync(path.join(portalRoot, rel), "utf-8");
    let output = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    }).outputText;
    for (const [pattern, replacement] of SPECIFIER_MAP) {
      output = output.replace(pattern, replacement);
    }
    fs.writeFileSync(path.join(dir, outName), output);
  }
  return dir;
}

let tmpDir;
let registryMod;
let manifestMod;
let linksMod;

test.before(async () => {
  process.env.REPO_ROOT = repoRoot;
  tmpDir = buildModules();
  registryMod = await import(pathToFileURL(path.join(tmpDir, "registry.mjs")).href);
  manifestMod = await import(pathToFileURL(path.join(tmpDir, "route-manifest.mjs")).href);
  linksMod = await import(pathToFileURL(path.join(tmpDir, "resource-links.mjs")).href);
});

test.after(() => {
  if (tmpDir) fs.rmSync(tmpDir, { recursive: true, force: true });
});

test("each of the 10 coding packs has 8 numbered pages (80 total)", () => {
  const registry = registryMod.buildRegistry();
  const byTopic = new Map(registry.codingTopics.map((t) => [t.topic, t]));

  let total = 0;
  for (const pack of CODING_PACKS) {
    const topic = byTopic.get(pack);
    assert.ok(topic, `${pack} is in registry.codingTopics`);
    const pages = registryMod.listCodingPackPages(topic);
    assert.equal(pages.length, 8, `${pack} has 8 numbered pages`);
    assert.equal(pages[0].slug, "01-overview", `${pack} starts with 01-overview`);
    total += pages.length;
  }

  assert.equal(total, 80);
  assert.equal(registryMod.listAllCodingPackPages().length, 80);
});

test("route manifest includes all 80 coding pack pages and keeps pack routes", () => {
  const registry = registryMod.buildRegistry();
  const manifest = manifestMod.createRouteManifest({
    registry,
    quizSlugs: [],
    interviewProblems: [],
  });
  const hrefs = new Set(manifest.routes.map((r) => r.href));

  for (const pack of CODING_PACKS) {
    assert.ok(hrefs.has(`/coding/${pack}`), `pack route /coding/${pack} present`);
  }

  const allPages = registryMod.listAllCodingPackPages();
  for (const page of allPages) {
    assert.ok(hrefs.has(page.href), `manifest includes ${page.href}`);
  }
});

test("resource-links maps coding pack numbered files to /coding/<pack>/<page>", () => {
  assert.equal(
    linksMod.repoPathToPortalRoute("05-coding-problems/backtracking/01-overview.md"),
    "/coding/backtracking/01-overview"
  );
  assert.equal(
    linksMod.rewritePortalHref(
      "./02-subsets.md",
      "05-coding-problems/backtracking/README.md",
      "/coding/backtracking"
    ),
    "02-subsets/"
  );
  assert.equal(
    linksMod.rewritePortalHref(
      "./03-permutations.md",
      "05-coding-problems/backtracking/02-subsets.md",
      "/coding/backtracking/02-subsets"
    ),
    "../03-permutations/"
  );
  assert.equal(
    linksMod.repoPathToPortalRoute("05-coding-problems/problem-bank/README.md"),
    "/coding/practice"
  );
});

test("coding/[topic]/[page]/page.tsx exports generateStaticParams, generateMetadata, and prev/next nav", () => {
  const routeSrc = fs.readFileSync(
    path.join(portalRoot, "src/app/coding/[topic]/[page]/page.tsx"),
    "utf-8"
  );
  assert.match(routeSrc, /export function generateStaticParams\(\)/);
  assert.match(routeSrc, /export async function generateMetadata\(/);
  assert.match(routeSrc, /listAllCodingPackPages/);
  assert.match(routeSrc, /loadCodingPackPageContent/);
  assert.match(routeSrc, /Pack page navigation/);
});

test("numbered coding tracks link to their companion pattern walkthroughs", () => {
  const topicSrc = fs.readFileSync(
    path.join(portalRoot, "src/app/coding/[topic]/page.tsx"),
    "utf-8"
  );
  assert.match(topicSrc, /COMPANION_WALKTHROUGHS/);
  assert.match(topicSrc, /"07-heap": "heap-priority-queue"/);
  assert.match(topicSrc, /Read the companion pattern walkthrough/);
});
