import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const repoRoot = path.resolve(portalRoot, "..", "..");
const problemBankDir = path.join(repoRoot, "05-coding-problems", "problem-bank");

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

function collectProblemBankMarkdownFiles(dir, rel = "") {
  const results = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name.startsWith(".")) continue;
    const abs = path.join(dir, entry.name);
    const nextRel = rel ? `${rel}/${entry.name}` : entry.name;
    if (entry.isDirectory()) {
      results.push(...collectProblemBankMarkdownFiles(abs, nextRel));
    } else if (entry.isFile() && entry.name.endsWith(".md")) {
      results.push(`05-coding-problems/problem-bank/${nextRel}`);
    }
  }
  return results.sort();
}

function buildModules() {
  const dir = fs.mkdtempSync(
    path.join(portalRoot, "node_modules", ".tmp-problem-bank-")
  );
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
  manifestMod = await import(
    pathToFileURL(path.join(tmpDir, "route-manifest.mjs")).href
  );
  linksMod = await import(
    pathToFileURL(path.join(tmpDir, "resource-links.mjs")).href
  );
});

test.after(() => {
  if (tmpDir) fs.rmSync(tmpDir, { recursive: true, force: true });
});

test("every Markdown file under problem-bank has a unique portal route and topic index entry", () => {
  const diskFiles = collectProblemBankMarkdownFiles(problemBankDir);
  assert.equal(diskFiles.length, 277, "277 Markdown files on disk under problem-bank");

  const problems = registryMod.listProblemBankProblems();
  const topics = registryMod.listProblemBankTopics();

  // README.md is rendered on /coding/practice; the remaining 276 files are problem/plan pages.
  assert.equal(problems.length, diskFiles.length - 1);

  const renderedFiles = new Set([
    "05-coding-problems/problem-bank/README.md",
    ...problems.map((p) => p.markdownFile),
  ]);
  assert.equal(renderedFiles.size, diskFiles.length, "each Markdown file is rendered once");

  for (const file of diskFiles) {
    assert.ok(renderedFiles.has(file), `${file} is mapped to a portal route`);
  }

  const uniqueHrefs = new Set(problems.map((p) => p.href));
  assert.equal(uniqueHrefs.size, problems.length, "no duplicate problem hrefs");

  const topicCountSum = topics.reduce((sum, topic) => sum + topic.count, 0);
  assert.equal(topicCountSum, problems.length, "topic counts sum to all problem pages");
});

test("route manifest includes /coding/practice, every topic index, and every problem route", () => {
  const registry = registryMod.buildRegistry();
  const manifest = manifestMod.createRouteManifest({
    registry,
    quizSlugs: [],
    interviewProblems: [],
  });
  const hrefs = new Set(manifest.routes.map((r) => r.href));

  assert.ok(hrefs.has("/coding/practice"), "manifest includes /coding/practice");

  const topics = registryMod.listProblemBankTopics();
  for (const topic of topics) {
    assert.ok(hrefs.has(topic.href), `manifest includes topic ${topic.href}`);
  }

  const problems = registryMod.listProblemBankProblems();
  for (const problem of problems) {
    assert.ok(hrefs.has(problem.href), `manifest includes problem ${problem.href}`);
  }
});

test("resource-links maps every problem-bank Markdown file to its portal route", () => {
  assert.equal(
    linksMod.repoPathToPortalRoute("05-coding-problems/problem-bank/README.md"),
    "/coding/practice"
  );
  assert.equal(
    linksMod.repoPathToPortalRoute(
      "05-coding-problems/problem-bank/IMPLEMENTATION-PLAN.md"
    ),
    "/coding/practice/overview/implementation-plan"
  );

  for (const problem of registryMod.listProblemBankProblems()) {
    assert.equal(
      linksMod.repoPathToPortalRoute(problem.markdownFile),
      problem.href,
      `repoPathToPortalRoute(${problem.markdownFile})`
    );
  }

  assert.equal(
    linksMod.repoPathToPortalRoute(
      "05-coding-problems/problem-bank/lc-0001-two-sum/solutions.json"
    ),
    null
  );
});

test("coding/practice routes export static params, metadata, and prev/next navigation", () => {
  const indexSrc = fs.readFileSync(
    path.join(portalRoot, "src/app/coding/practice/page.tsx"),
    "utf-8"
  );
  assert.match(indexSrc, /listProblemBankTopics/);
  assert.match(indexSrc, /05-coding-problems\/problem-bank\/README\.md/);

  const topicSrc = fs.readFileSync(
    path.join(portalRoot, "src/app/coding/practice/[topic]/page.tsx"),
    "utf-8"
  );
  assert.match(topicSrc, /export function generateStaticParams\(\)/);
  assert.match(topicSrc, /export function generateMetadata\(/);
  assert.match(topicSrc, /listProblemBankProblemsByTopic/);

  const problemSrc = fs.readFileSync(
    path.join(portalRoot, "src/app/coding/practice/[topic]/[problem]/page.tsx"),
    "utf-8"
  );
  assert.match(problemSrc, /export function generateStaticParams\(\)/);
  assert.match(problemSrc, /export async function generateMetadata\(/);
  assert.match(problemSrc, /listProblemBankProblems/);
  assert.match(problemSrc, /loadProblemBankProblemContent/);
  assert.match(problemSrc, /Problem navigation/);
});
